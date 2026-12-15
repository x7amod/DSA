# Scheduling and Sorting: Complexity Analysis

Scope: issues #19 (sorting), #20 (DFS and cycle detection), #21 (conflict
detection), #22 (course scheduler), #23 (sorting wired into resource
management), #24 (this analysis and the tests).

Notation: **n** = number of items (resources or courses), **V**/**E** = graph
vertices/edges, **K** = number of conflicts found, **s** = time slots, **k** = students enrolled in one course, **c** = courses one student takes.

---

## 1. Sorting (`MergeSort`, `ResourceComparators`)

**Algorithm choice: merge sort.** The brief allows merge sort or quick sort. Merge
sort was chosen because it is **stable**: resources that compare equal (for example
two rooms with the same capacity) keep their input order, so listings are
predictable. It also has no bad case and a recursion depth of only log n.

| Property | Merge sort (used) | Quick sort (not used) |
|---|---|---|
| Best time | O(n log n) (about n comparisons if already sorted, because merges are skipped) | O(n log n) |
| Average time | O(n log n) | O(n log n) |
| **Worst time** | **O(n log n)** | **O(n^2)** with a bad pivot, for example already-sorted input and a first-element pivot |
| Extra space | O(n) scratch buffer | O(log n) stack |
| Stable | **Yes** (a right element is taken only when strictly smaller) | No |
| Recursion depth | ceil(log2 n) | O(n) worst case |

Every merge copies the range into a buffer and merges back: O(n) work per level,
log n levels, so O(n log n). `sortedCopy`/`sortResources` add one O(n) copy of the
input, so the input list is never mutated and the total stays O(n log n) time,
O(n) space.

The three comparators (`byCapacityAsc`, `byAvailability`, `byPopularityDesc`) are
O(1) per comparison. They deliberately do not break ties: stability does.
`ResourceService.getResourcesSortedBy(SortKey)` is O(n log n): O(n) to copy the
resources out of the hash table, then the merge sort. `searchByCapacityAtLeast`
sorts once (O(n log n)) and then binary-searches (O(log n)).

---

## 2. Depth-first search (`Dfs`, `CourseConflictGraph`)

The graph is a directed adjacency list: O(V + E) space.

| Operation | Time | Extra space |
|---|---|---|
| `recursive` / `iterative` | O(V + E) | O(V) visited set, plus the stack (below) |
| `components` | O(V + E) (edges are copied into an undirected view, 2E entries) | O(V + E) |
| `hasCycle` / `findCycle` (three-colour DFS) | O(V + E) | O(V) |
| `pathExists` | O(V + E) worst case, stops early when found | O(V) |

**Recursive vs iterative.** Both visit neighbours in adjacency order, so they
produce the *same pre-order* (verified by test). The difference is where the
stack lives:

- `recursive` uses the Java call stack: one frame per level, so depth up to V.
  A long chain overflows the JVM stack. How long depends on the JVM and its stack
  size; in the measurement below a 10,000-vertex chain already threw
  `StackOverflowError` on a default JVM.
- `iterative` keeps its own stack of (vertex, next-neighbour) frames on the heap:
  O(V) space, no depth limit. A 10,000-vertex chain runs fine (and is covered by
  a unit test, including cycle detection on a 10,000-vertex cycle).

Time is identical, O(V + E); only the memory limit differs. All other methods in
`Dfs` are iterative.

**Cycle detection.** Colours: unvisited, on the current path (grey), finished
(black). An edge into a grey vertex closes a cycle; the cycle is read from the
explicit path stack. Because a timetable conflict is stored as two opposite edges,
every conflict is a 2-cycle, so `components` (not `hasCycle`) is what groups
conflicting courses.

---

## 3. Conflict detection (`ConflictDetector`)

Rule: two scheduled courses conflict if their slots overlap
(`a.start < b.end && b.start < a.end`). Partial overlap and containment count;
back-to-back slots do not. Each pair gets one conflict per reason
(`TIME_OVERLAP`, `STUDENT_OVERLAP`, `ROOM_OVERLAP`).

| Step | Cost |
|---|---|
| Sort scheduled courses by start time (own merge sort) | O(n log n) |
| Sweep: for each course, scan forward while the next course starts before it ends; each overlapping pair is visited exactly once | O(n + K) |
| Shared students per overlapping pair (set intersection of the smaller set) | O(min(k1, k2)) per pair |
| Sort the result by (course, course, reason) | O(K log K) |
| **Total** | **O(n log n + K log K + K * k)** |

The naive method compares every pair, O(n^2) however few conflicts there are. The
sweep is output-sensitive: with few overlaps it is close to O(n log n). In the worst
case, where every course overlaps every other, K = n(n-1)/2 and any algorithm that
lists all pairs must take O(n^2).

Clustering builds a conflict graph (O(n log n + K) to sort and add edges) and runs
DFS components in O(V + E). Courses with no conflict are left out of the clusters.

---

## 4. Course scheduler (`CourseScheduler`)

| Operation | Time |
|---|---|
| `addCourse`, `addStudent`, `addSlot`, `getCourse`, `findById`, `contains` | O(1) average (hash maps) |
| `canEnroll`, `enroll` | O(log k + c): k = students in the course, c = courses the student takes |
| `assignSlot` / `scheduleCourse`, `assignRoom`, `previewConflicts` | O(n): scan the other scheduled courses |
| `listCourses`, `findAll` | O(n log n) |
| `conflicts()` | O(n log n + K log K + K * k) |
| `timetable()` | O(n log n + s log s) |

Scheduling m courses one at a time therefore costs O(m * n), which is quadratic.
That is the price of rejecting conflicting assignments immediately with an exact
reason; a sorted interval structure would bring each check down to O(log n) if it
were ever needed. A rejected call changes nothing (all checks run before any write),
so there are no partial writes.

---

## 5. Empirical timings

Environment: Java 25.0.5.1 (OpenJDK 64-Bit Server VM), Windows 11 amd64, 12 logical
CPUs, max heap 4056 MB. Median of 9 runs after 5 warm-ups, in milliseconds
(`ComplexityBenchmark`). Individual figures are noisy (JIT warm-up and garbage
collection), so read them for the order of growth, not for exact values.

| Operation | n=100 | n=1,000 | n=10,000 |
|---|---:|---:|---:|
| Merge sort, resources by capacity | 0.17 | 0.37 | 2.84 |
| Merge sort, resources by popularity (many ties) | 0.07 | 0.92 | 4.03 |
| ResourceService.getResourcesSortedBy(CAPACITY) | 0.13 | 0.98 | 9.40 |
| DFS recursive, random graph (V=n, E=2n) | 0.16 | 0.66 | 3.19 |
| DFS iterative, random graph (V=n, E=2n) | 0.13 | 1.15 | 3.23 |
| DFS recursive, chain of n (deepest case) | <0.01 | 0.07 | StackOverflowError |
| DFS iterative, chain of n (deepest case) | 0.03 | 0.19 | 1.01 |
| Cycle detection (findCycle), acyclic graph (full scan) | 0.21 | 1.51 | 5.50 |
| Connected components, random graph | 0.46 | 4.94 | 8.01 |
| ConflictDetector.detect (n courses, ~2 overlaps each) | 1.11 | 5.82 | 34.99 |
| ConflictDetector.clusters (detect + DFS components) | 0.63 | 5.37 | 47.55 |
| CourseScheduler: add n courses + enroll n students | 0.20 | 1.29 | 10.47 |
| CourseScheduler: assignSlot for n courses (no conflicts) | 1.08 | 31.84 | 3407.96 |
| CourseScheduler: conflicts() + timetable() on n scheduled | 0.35 | 3.47 | 28.26 |

How the results line up with the theory (keeping the noise in mind):

- **Sorting** grows only a little faster than linearly: 10 times more data cost
  between about 4 and 10 times more time, which is consistent with O(n log n).
  Sorting by popularity (many ties) costs about the same as sorting by capacity:
  merge sort has no bad input.
- **DFS** is linear in V + E at most: 10 times more vertices cost about 3 to 5 times
  more time. Small inputs are dominated by fixed overhead and JIT warm-up, so the
  growth looks even gentler than linear. The 10,000-vertex chain overflows the call
  stack in the recursive version but takes about one millisecond in the iterative
  one.
- **Conflict detection** at 10 times more courses cost about 6 times more time,
  consistent with O(n log n + K) when each course overlaps about two others.
- **`assignSlot` for n courses** is the one clearly super-linear row: about 32 ms at
  n = 1,000 against about 3.4 s at n = 10,000, roughly 107 times more for 10 times
  more courses. That is the O(n^2) total predicted in section 4.

To re-run on your computer: build the project (NetBeans: Clean and Build, or
`mvn test-compile`), then run `ComplexityBenchmark` (NetBeans: right-click the
file under Test Packages and choose Run File; terminal:
`java -cp target/classes:target/test-classes g2.campussystem.scheduling.ComplexityBenchmark`).
It prints the Java version, the machine, and a ready-made Markdown table.

---

## 6. Design decisions and limits

- **Directed conflict graph.** Self-loops, 2-cycles and 3-cycles are meaningful for
  cycle detection; conflicts are added in both directions.
- **Time overlap alone is a conflict**, as specified in #21. The scheduler therefore
  allows at most one course in any overlapping time window, and `conflicts()` stays
  empty on a healthy scheduler. `previewConflicts` shows what a rejected
  assignment would have clashed with.
- **Rooms are optional.** With a `ResourceRepository` (the `ResourceService`),
  `assignRoom` checks that the room exists and has enough seats.
- **Quick sort and the brief:** only merge sort is implemented; the brief asks for
  "merge sort or quick sort".

---

## 7. Where each acceptance criterion is tested

| Area | Test class |
|---|---|
| Merge sort: empty, single, all equal, sorted, reverse, duplicates, stability, 200,000 elements | `MergeSortTest` |
| Comparators, ties, `sortResources` leaves its input untouched | `ResourceComparatorsTest` |
| Sorting through `ResourceService` for all three keys | `ResourceServiceSortingTest` |
| DFS (both variants), components, cycles, 10,000-vertex chain, path existence | `DfsTest` |
| Time/student/room conflicts, back-to-back, duplicate enrollment, ordering, clusters | `ConflictDetectorTest` |
| Enroll, capacity, rejected and accepted assignments, rollback, errors, rooms, end-to-end scenario | `CourseSchedulerTest` |
