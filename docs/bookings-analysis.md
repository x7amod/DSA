# Bookings Module: Implementation, Complexity Analysis, and Testing

Scope: issues #14 (priority queue), #15 (FIFO request queue), #16 (`BookingService`), and #17 (this analysis and the unit tests). Empirically timed benchmarks are not included in this document; the complexity tables describe how each operation grows as its input gets larger.

Notation: **n** is the number of requests or bookings, **w** is the number of requests waiting for one room/slot, and **h** is the height of the binary heap (`h = O(log n)`).

---

## 1. How the bookings module works

The bookings module manages requests to reserve a campus resource for a time slot. It is built from three pieces:

- `BookingPriorityQueue`, an array-based binary heap that orders pending requests by priority and arrival time.
- `CircularQueue<T>` and `RequestQueue`, a growable circular array that keeps waiting students in FIFO order for each room/slot.
- `BookingService`, the facade that combines the two queues with `ResourceService` and the shared `Booking`, `StudentRequest`, `TimeSlot`, and `Priority` types.

### 1.1 Priority queue (`BookingPriorityQueue`)

`BookingPriorityQueue` stores `StudentRequest` objects in a 0-indexed binary heap. For the element at index `i`, its children sit at `2i + 1` and `2i + 2`, and its parent sits at `(i - 1) / 2`. The root is therefore always the request that should be served next.

Ordering is defined in four steps. A request with `Priority.HIGH` comes before `NORMAL`, which comes before `LOW`; the `Priority` enum is declared in that serving order, so comparing enum ordinals is enough. If two requests have the same priority, the earlier `requestTime` comes first. If both priority and time match, the student id, resource id, and time-slot id are compared in that order. These comparisons make ties deterministic. Because the shared `StudentRequest` type does not contain a separate booking id, the student id acts as the first identifier used to break a tie. The service maps each request to its generated booking id such as `BK-1`.

Insertion (`offer`) places the new request at the end of the heap and moves it upward (`siftUp`) while it is smaller than its parent. Removal of the root (`poll`) moves the last element into index 0 and moves it downward (`siftDown`) while a child is smaller. Removing an arbitrary request replaces it with the last element and then applies either `siftUp` or `siftDown`, depending on whether the replacement is smaller than its new parent. `peek` returns the root without changing the heap, and `poll` or `peek` on an empty heap throws `NoSuchElementException`.

The constructor that accepts a list copies the list and builds the heap in a bottom-up pass. Starting from the last non-leaf node and calling `siftDown` on each node is linear work, because each level of the tree contains fewer nodes and the nodes near the bottom have the shortest sift paths. The input list itself is left unchanged. `snapshot()` copies the backing array and repeatedly polls the copy, so it returns the requests in sorted priority order without altering the live heap.

### 1.2 FIFO request queue (`CircularQueue<T>`, `RequestQueue`)

`CircularQueue<T>` stores elements in an `Object[]` with two fields: `head`, the index of the front element, and `size`, the number of stored elements. The tail index is calculated as `(head + size) % capacity`. When an element is enqueued and the array is full, `grow()` allocates an array of twice the capacity, copies the logical FIFO order into indices `0..size-1`, and resets `head` to 0. When the front element is dequeued, its slot is cleared so the array does not retain a reference to it.

`contains` and `remove` walk the queue from head to tail using modular indexing. `remove` deletes the first equal element in FIFO order and shifts the later elements one position toward the front, which preserves order even when the queue wraps around the end of the array. If duplicate equal requests exist, each call removes only one copy. `snapshot()` returns a new list in FIFO order. `dequeue` and `peek` throw `NoSuchElementException` on an empty queue.

`RequestQueue` is a thin typed wrapper around `CircularQueue<StudentRequest>`. It is used for the waiting list of each occupied room/slot, so waiting requests are promoted in arrival order.

### 1.3 Booking service (`BookingService`)

`BookingService` receives a `ResourceService` and implements the shared `BookingRepository` interface. It keeps the following state:

- registered student ids;
- a map from booking id to a small record holding the `Booking` and its `StudentRequest`;
- maps from a room/slot pair to the confirmed booking id and to that slot's FIFO waiting list;
- the priority queue of pending requests, plus a map from request to booking id;
- a set of active student-room-slot triples to reject duplicate active requests;
- a count of confirmed bookings per resource, used to update the resource's availability flag.

The service does not store its own copy of resources. Instead, after validating a resource id, it reads and updates the room through `ResourceService`. Confirming a booking calls `setAvailability(resourceId, false)` and `incrementPopularity(resourceId)`. When the last confirmed booking for a resource is cancelled, it calls `setAvailability(resourceId, true)`.

**Making a request.** `requestBooking(studentId, resourceId, timeSlot, priority)` validates that the student and resource exist, that the student does not already have an active request for the same room and slot, and that none of the arguments is missing. A new booking id is generated and the request time is taken from the clock; if two calls happen in the same clock tick, the timestamp is advanced by one nanosecond so same-priority requests still have a strict arrival order.

If the room/slot has no confirmed booking and no waiting list, the booking is confirmed immediately. Otherwise the booking is created with status `WAITING`, placed in the room/slot's `RequestQueue`, and added to `BookingPriorityQueue`. This is how double-booking is prevented: a second request for the same room and slot can never be confirmed while the first one is confirmed, so it waits instead.

**Processing pending requests.** `processRequests()` checks the priority queue. If it is empty, the method returns an empty `Optional`. Otherwise it pops the highest-priority pending request. When the room/slot is free, the request is removed from its waiting list, its booking is confirmed, and the confirmed booking is returned. When the room/slot is still occupied, the request is placed back in the priority queue and the method returns an empty `Optional`, leaving the state unchanged. This method therefore serves pending requests by priority, while cancellation below serves them by FIFO order.

**Cancelling a booking.** `cancelBooking(bookingId)` looks up the booking and rejects an unknown id with `NotFoundException` and an already-cancelled booking with `InvalidOperationException`. For a waiting booking, it removes the request from both the waiting list and the priority queue, marks the booking `CANCELLED`, and returns an empty `Optional`. For a confirmed booking, it marks the booking `CANCELLED`, frees the room/slot, and updates the resource availability count. If a waiting list exists for the same room/slot, the head of that FIFO list is dequeued, removed from the priority queue, confirmed, and returned as the promoted booking. If the waiting list is empty, no promotion happens and the method returns an empty `Optional`.

**Queries and repository methods.** `confirmedFor(resourceId)` returns confirmed bookings for a resource ordered by slot start time and booking id. `waitingList(resourceId, slot)` returns a snapshot of the FIFO waiting list. `priorityOrder()` returns a snapshot of the pending requests in priority order. `bookingStatus(bookingId)` returns the current status. `BookingRepository` methods provide `save`, `remove`, `findById`, `findAll`, `findByStudentId`, and `findByResourceId`. Unlike `cancelBooking`, repository-level `remove` deletes a booking without automatically promoting the waiting list; this distinction lets `processRequests()` choose the highest-priority pending request. All list results are new lists, and the service never prints to standard output.

---

## 2. Complexity analysis

### 2.1 `BookingPriorityQueue`

| Operation | Time | Space / notes |
|---|---:|---|
| `offer` | O(log n) | One sift-up path of height h = O(log n). An occasional O(n) array growth is amortised over the sequence of offers. |
| `poll` | O(log n) | Replace the root, then one sift-down path. |
| `peek` | O(1) | Returns the root. |
| `remove(StudentRequest)` / `remove(String)` | O(n) worst case | Locating the element by equality or student id scans the heap; restoring the heap after the position is found takes O(log n). |
| `size`, `isEmpty` | O(1) | Stored fields. |
| `clear` | O(n) | Clears references held by the heap entries. |
| `snapshot` | O(n log n) | Copies the heap to a temporary array and polls all n elements. |
| Heapify constructor | O(n) | Bottom-up sift-down pass; O(n) space for the copied heap. |

The heap property is checked by the package-private `isHeapOrdered()` helper, which compares every element from index 1 onward with its parent. Every test mutation calls this helper through a test assertion.

### 2.2 `CircularQueue<T>` and `RequestQueue`

| Operation | Time | Notes |
|---|---:|---|
| `enqueue` | O(1) amortised | O(n) only on the rare growth step, which doubles capacity and copies n elements. |
| `dequeue` | O(1) | Advances `head` with a modulo operation. |
| `peek` | O(1) | Reads the head element. |
| `size`, `isEmpty` | O(1) | Stored fields. |
| `contains` | O(n) | Walks all logical positions in FIFO order. |
| `remove(T)` | O(n) worst case | Finds the first match in O(n) and shifts later elements left, also O(n) total. |
| `snapshot` | O(n) | Copies all elements in FIFO order. |
| `clear` | O(n) | Clears up to n stored references. |
| Space | O(n) | Circular array; capacity is at most twice the number of stored elements after growth. |

### 2.3 `BookingService`

Let n be the number of stored bookings, w the waiting-list length for one room/slot, and h = O(log n).

| Operation | Average / typical time | Worst-case notes |
|---|---:|---|
| `addStudent` | O(1) | Hash-set insertion; O(n) worst only if hashing degenerates, not expected with string ids. |
| `requestBooking` (immediate confirm) | O(1) | Hash lookups, check and confirm; updates `ResourceService` in O(1) average. |
| `requestBooking` (waiting) | O(log n) | Enqueue into the waiting list O(1) plus priority-queue offer O(log n). |
| `processRequests` | O(log n + w) | Poll/re-offer O(log n) and removal from one FIFO waiting list O(w); if the slot is occupied it only polls and re-offers, O(log n). |
| `cancelBooking` (empty or waiting list case) | O(w) average | Waiting-list removal is O(w); priority-queue removal scans O(log n) or O(n) in the worst case; promotion dequeues in O(1) plus priority-queue removal O(n) worst. |
| `confirmedFor` | O(n log n) | Filters n bookings and sorts the matches with merge sort; O(n) if order sorting were not needed. |
| `waitingList` | O(w) | Returns a copy of that slot's waiting list; resource lookup is O(1) average. |
| `priorityOrder` | O(n log n) | Snapshot polls a copy of the heap. |
| `bookingStatus`, `findById` | O(1) average | Hash-map lookup; throws `NotFoundException` for unknown ids. |
| `findAll`, `findByStudentId`, `findByResourceId` | O(n log n) | Scans entries and sorts the result by booking id. |
| `save`, `remove` | O(1) average plus cleanup | `remove` also scans a waiting list or priority queue when applicable. |

The full state uses O(n + w + students) space. Every mutation checks its preconditions before changing state, so rejected requests, duplicate active requests, and attempted double-bookings do not leave partial updates behind.

### 2.4 Design boundaries

Two rules define behaviour at the edges of the module. First, a room/slot is considered busy when it has a confirmed booking or a non-empty waiting list, using exact `TimeSlot` equality; overlapping time windows are the responsibility of the scheduling conflict detector (#21), not the booking service. Second, a resource's availability flag is global to that resource and is false while any confirmed booking exists for it. The popularity counter increases whenever a booking is confirmed or promoted and is not decreased on cancellation, so it reflects the number of successful reservations made for the resource.

---

## 3. Testing

The bookings tests use JUnit 5 and run with `mvn -B test`. In the recorded run, all 158 project tests passed, including 31 tests in the bookings package: 2 existing model tests, 9 priority-queue tests, 7 circular-queue tests, and 13 booking-service tests. The tests are deterministic and do not sleep or rely on execution order.

### 3.1 Priority queue tests (`BookingPriorityQueueTest`)

- Empty `poll` and `peek` throw `NoSuchElementException`.
- A single element can be offered, peeked, polled, and cleared.
- Priority ordering, request-time tie-breaking, and student/resource/slot id tie-breaking match the documented order.
- One hundred inserts with a fixed random seed are polled in sorted order; the heap property is checked after every offer and poll.
- All-equal priorities and duplicate requests are handled without losing elements.
- Heapifying a list matches repeated offers, leaves the input list unchanged, and handles an empty list.
- Arbitrary removal of root, middle, leaf, missing elements, and removal by student id restores or preserves the heap property.
- Offering more than the initial capacity grows the heap while keeping it valid.

### 3.2 Circular queue tests (`CircularQueueTest`)

- FIFO order, `peek`, `size`, `isEmpty`, and `clear` behave correctly.
- `dequeue` and `peek` on an empty queue throw `NoSuchElementException`; `enqueue(null)` is rejected.
- One hundred and twenty operations with alternating enqueues and dequeues force many wrap-arounds and preserve order.
- Growth from a small capacity doubles storage and preserves FIFO order, including growth after the queue has wrapped.
- `contains` and `remove` handle head, tail, middle, duplicate removal one at a time, and missing elements.
- Clearing a wrapped queue resets it cleanly, and `RequestQueue` delegates correctly as a typed waiting list.

### 3.3 Booking service tests (`BookingServiceTest`)

- A request for a free room/slot is confirmed immediately, updates the resource availability flag and popularity counter through `ResourceService`, and appears in `confirmedFor`.
- A second request for the same room/slot waits; only one booking is confirmed, and the waiting list and priority queue contain the waiting request.
- Three requests produce one confirmed booking and two waiting bookings; cancellation promotes the FIFO head, removes it from the waiting list, and updates the confirmed list; a second cancellation promotes the remaining request; cancelling the last booking restores resource availability.
- Same-priority waiting requests keep arrival order.
- `processRequests()` confirms a higher-priority request before an earlier lower-priority request, leaves the queue unchanged when the room/slot is occupied, and returns empty for an empty queue.
- Cancelling with an empty waiting list clears the booking state and restores availability; cancelling an already-cancelled booking is rejected.
- Cancelling a waiting booking removes it from both queues without disturbing a confirmed booking.
- The same resource can be booked in different non-overlapping slots, and availability becomes true only after the last confirmed booking is cancelled.
- Duplicate active requests and duplicate student registration are rejected without changing state, and blank student ids are rejected.
- Unknown student, resource, booking, and slot queries throw explicit exceptions.
- `BookingRepository` methods store, list, filter, find, and remove bookings with sorted results and explicit missing-id errors.
- The service produces no standard output.

### 3.4 Acceptance criteria coverage

| Area | Evidence |
|---|---|
| Heap property and priority ordering after every mutation | `BookingPriorityQueueTest` uses `assertHeap(queue)` after each offer, poll, remove, clear, and heapify setup. |
| FIFO across wrap-around and growth | `CircularQueueTest.wrapAroundKeepsOrderAcrossManyCycles` and `growthDoublesCapacityAndPreservesFifoOrder`. |
| Immediate confirm, waitlist, promotion, cancellation, rejection | `BookingServiceTest` covers each flow, including the three-request promotion scenario. |
| Resource integration without duplicate storage | `BookingServiceTest` checks availability and popularity through `ResourceService`. |
| Deterministic errors and no printing | Unknown-id tests, duplicate tests, and `nothingIsPrinted`. |
| Complexity and testing documentation | This document plus the Javadoc on `BookingPriorityQueue`, `CircularQueue`, and `BookingService`. |
