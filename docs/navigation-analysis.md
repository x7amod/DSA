# Navigation Module: Implementation, Complexity Analysis, and Testing

Notation: **V** is the number of buildings (vertices), **E** the number of walkways (undirected edges), **deg** the number of walkways at one building, **n** the number of items in a stack or visits in the navigation history, and **k** the number of buildings on one route.

---

## 1. How the navigation module works

The campus map is a weighted, undirected graph. Buildings are the vertices, identified by the shared `Building` id, and walkways are the edges, weighted by their walking distance in whole meters. The module is built from five parts:

- `CampusGraph` stores the map as an adjacency list.
- `Dijkstra` finds the shortest route by distance.
- `BreadthFirstSearch` explores the map level by level, ignoring distances.
- `Stack<T>` and `NavigationHistory` remember the buildings a student has visited.
- `CampusNavigationService` is the facade that the rest of the system calls. It passes each request to one of the parts above and contains no algorithm of its own. It prints nothing and returns every result to the caller.

### 1.1 Campus graph (`CampusGraph`, `Edge`)

Each building id maps to its own neighbour map (`neighbour id -> Edge`), and each `Edge` stores the building it leads to and the distance. Every walkway is two-way, so it is stored once in each endpoint's map with the same weight.

An adjacency list suits a campus because the graph is sparse: each building connects to only a few others, so E is close to V rather than V². An adjacency matrix would need O(V²) memory and O(V) time to list one building's neighbours. The adjacency list needs O(V + E) memory and O(deg) time. Keying each neighbour list by the neighbour's id means a walkway can be found, added, updated or removed in O(1) average time. A repeated `addPath` therefore updates the distance instead of adding a duplicate edge.

The graph rejects a duplicate building id, an unknown id, a walkway from a building to itself, and a distance of zero or less. Both edges of a walkway are created before either neighbour map changes, so a rejected call leaves the graph unchanged. `LinkedHashMap` keeps buildings and walkways in the order they were added, which makes every traversal repeatable.

### 1.2 Shortest route (`Dijkstra`, `DijkstraResult`, `Route`)

Dijkstra's algorithm uses three arrays indexed by building: `dist[]` (best known distance, starting at infinity, with 0 for the start), `prev[]` (the building before it on the best route) and `visited[]`. Each round, a linear scan picks the unvisited building with the smallest distance and marks it visited; its distance is then final. Each walkway from it is checked, and a neighbour's distance is lowered if the walkway gives a shorter route (relaxation). The search ends when no reachable unvisited building is left. The route is rebuilt by following `prev[]` backwards from the destination and reversing the list.

The algorithm is correct only when every distance is non-negative, because a building's distance is treated as final once it is visited. The graph therefore rejects zero and negative distances.

Ties are deterministic. When two buildings have the same distance, the scan picks the one added to the graph first (strict `<`). When two routes to a building have the same length, the one found first is kept (strict `<` in relaxation). The same graph therefore always gives the same route.

If the destination cannot be reached, `shortestPath` returns an empty route: no buildings, and a distance of `-1` (`Route.NO_ROUTE`). A path is never made up.

### 1.3 Breadth-first search (`BreadthFirstSearch`)

BFS starts from one building and uses a FIFO queue (`ArrayDeque`) and a visited set. It visits every building one walkway away, then every building two walkways away, and so on, while recording the number of walkways (hops) to each one. Each building enters the visited set once, so cycles cannot cause an endless loop. From this one traversal, the class provides the visit order (`bfs`), the set of reachable buildings (`reachableFrom`), the fewest number of walkways between two buildings (`hopDistance`, or `-1` if unreachable), and whether every building can reach every other one (`isConnected`).

BFS ignores distances. Its fewest-stops route is not always the shortest in meters. On the test campus, Student Center to Engineering Hall takes 2 walkways via the Library (520 m), but Dijkstra's shortest route takes 3 walkways via the Library and Science Block and is only 370 m.

### 1.4 Navigation history (`Stack<T>`, `NavigationHistory`)

`Stack<T>` is a generic last-in, first-out stack stored in an array. It starts with room for 10 items and doubles the array when it is full, so it never runs out of space. `pop` and `peek` on an empty stack throw `NoSuchElementException`.

`NavigationHistory` stores visited building ids on that stack. The top is the current location. `back()` pops the current building and returns the one before it, like a browser's back button. At the first building there is nothing to go back to: `back()` returns `null` and changes nothing. `snapshot()` returns a new list from oldest to newest, so callers cannot change the stored history.

### 1.5 Navigation service (`CampusNavigationService`)

| Service method | Passes the work to |
|---|---|
| `addBuilding`, `addPath`, `removeBuilding`, `hasBuilding` | `CampusGraph` |
| `findRoute` | `Dijkstra.shortestPath` |
| `reachableBuildings` | `BreadthFirstSearch.bfs` |
| `walkTo`, `goBack`, `canGoBack`, `currentLocation`, `history`, `clearHistory` | `NavigationHistory` |

The service keeps only the map and the history. `walkTo` checks that the building exists before recording the visit, so a visit is recorded exactly once and an unknown building is never recorded. `describeRoute` turns a route into readable text using building names, for example `Library -> Science Block -> Engineering Hall (250 m)`.

---

## 2. Complexity by operation

Hash-map operations are O(1) on average. Their worst case is O(V), which happens only when many ids collide in the same bucket.

### 2.1 Campus graph

| Operation | Average time | Worst-case time | Notes |
|---|---:|---:|---|
| `addBuilding` | O(1) | O(V) | One insert into each of two hash maps. |
| `addPath`, `removePath` | O(1) | O(V) | Looks up both buildings, then inserts or removes one entry in each neighbour map. |
| `hasPath`, `weightBetween` | O(1) | O(V) | One lookup in the start building's neighbour map. |
| `hasBuilding`, `getBuilding` | O(1) | O(V) | One hash-map lookup. |
| `removeBuilding` | O(deg) | O(V) | Removes the building's map, then visits only its own neighbours to remove the walkways back to it. This is within the O(V + E) bound usually given for adjacency lists. |
| `neighborsOf` | O(deg) | O(V) | Returns a copy of the neighbour list. |
| `buildingIds` | O(V) | O(V) | Copies every id. |
| `buildingCount`, `pathCount` | O(1) | O(1) | Stored counters. |
| `toString` | O(V + E) | O(V + E) | Lists every building and walkway. |
| Memory | O(V + E) | O(V + E) | Each walkway is stored twice, once per direction. |

### 2.2 Dijkstra

| Operation | Best | Average and worst | Space | Notes |
|---|---:|---:|---:|---|
| `dijkstra` | O(V) | O(V²) | O(V) | Best case: the start has no walkways, so the second round finds nothing and stops. |
| `shortestPath` | O(V) | O(V²) | O(V) | `dijkstra`, plus O(k) to rebuild the route. |
| `distanceTo` | O(V) | O(V²) | O(V) | Calls `shortestPath`. |

**Why O(V²).** There are at most V rounds, because each round visits one building. Each round scans all V entries of `dist[]` to find the minimum, so the scans cost O(V²) in total. Relaxation checks each walkway once from each end, adding O(V + E). Since E is at most V², the total is O(V²). The arrays and the index map take O(V) space.

A binary-heap priority queue would give O((V + E) log V), which is faster on a sparse graph. The linear scan was chosen because it keeps the selection step explicit and simple, and campus maps are small enough that O(V²) is fast in practice.

### 2.3 Breadth-first search

| Operation | Time | Space | Notes |
|---|---:|---:|---|
| `bfs`, `reachableFrom` | O(V + E) | O(V) | Each reachable building is queued once, and each of its walkways is checked once. |
| `hopDistance` | O(V + E) | O(V) | One BFS from the start. |
| `isConnected` | O(V + E) | O(V) | One BFS from the first building, then compares the count with V. |

The time is the same in the best, average and worst cases for the part of the graph that is reachable from the start. If the start building is isolated, BFS does O(1) work.

### 2.4 Stack and navigation history

| Operation | Average time | Worst-case time | Notes |
|---|---:|---:|---|
| `Stack.push`, `NavigationHistory.recordVisit` | O(1) amortized | O(n) | The worst case happens only when the array is full and is copied into one twice its size. |
| `Stack.pop`, `peek`, `isEmpty`, `size` | O(1) | O(1) | Works only at the top of the array. |
| `NavigationHistory.currentLocation`, `back`, `canGoBack`, `size` | O(1) | O(1) | A stack peek, pop, or size check. |
| `Stack.clear`, `NavigationHistory.clearHistory` | O(n) | O(n) | Clears each slot so old items can be garbage collected. |
| `Stack.toList`, `NavigationHistory.snapshot` | O(n) | O(n) | Copies every item into a new list. |
| Memory | O(n) | O(n) | The array is at most twice as long as the number of items. |

**Why push is O(1) amortized.** A copy happens only when the array is full. The array starts at 10 and doubles each time, so while n items are pushed, the copies move 10 + 20 + 40 + … items, which is fewer than 2n in total. Spread over n pushes, that is a constant amount of extra work per push.

### 2.5 Navigation service

| Service operation | Average time | Worst-case time | Notes |
|---|---:|---:|---|
| `addBuilding`, `addPath`, `hasBuilding` | O(1) | O(V) | Graph operations. |
| `removeBuilding` | O(deg) | O(V) | Graph operation. Past visits stay in the history as a record. |
| `findRoute` | O(V²) | O(V²) | Dijkstra. |
| `reachableBuildings` | O(V + E) | O(V + E) | BFS, plus an O(V) copy that drops the start building. |
| `describeRoute` | O(k) | O(k·V) | One building lookup per stop. |
| `walkTo` | O(1) amortized | O(n + V) | Building lookup plus a stack push, which may grow the array. |
| `goBack`, `canGoBack`, `currentLocation` | O(1) | O(1) | Stack operations. |
| `history`, `clearHistory` | O(n) | O(n) | Copies or clears the stack. |

---

## 3. Testing

The JUnit 5 tests are in `src/test/java/g2/campussystem/navigation`. They use the four shared buildings from `TestFixtures`, joined by five walkways in `NavigationFixtures`:

```
  Student Center --120-- Library --400-- Engineering Hall
         \                  |                 /
          300              150             100
            \               |               /
             `-------- Science Block ------'
```

Expected distances and routes are worked out by hand from this drawing. For example, Student Center to Engineering Hall is 120 + 150 + 100 = 370 m, against 400 m and 520 m for the other routes.

| Test class | Tests | What it covers |
|---|---:|---|
| `CampusGraphTest` | 20 | Adding and removing buildings and walkways, undirected weights, updating an existing walkway, copies, and every rejection case. |
| `DijkstraTest` | 17 | Direct, multi-hop and tied routes; route distance equals the sum of its walkways for every pair; unreachable, unknown, single-building and disconnected graphs; the graph is not modified. |
| `BreadthFirstSearchTest` | 19 | Level-by-level order, cycles, an isolated building, disconnected parts, hop distances, an empty graph and a single building. |
| `StackTest` | 11 | LIFO order, empty-stack errors, growth past the initial capacity, clear, and copies. |
| `NavigationHistoryTest` | 10 | Visits, repeated `back()` down to the first building, snapshots, and clear. |
| `CampusNavigationServiceTest` | 23 | A full journey (build map → route → walk twice → back), every service method, exact `describeRoute` text, and error cases. |
| `NavigationValuesTest` | 10 | `Edge`, `Route` and `DijkstraResult`: values, equality, empty routes and read-only lists. |
| **Total** | **110** | |

Every public method has at least one positive test (valid input, checked result) and one negative test (invalid input, an empty or "no" result, or proof that a copy cannot change the original). The tests are independent: each one builds a new graph from `NavigationFixtures` and shares no changeable state, so they pass in any order. They are deterministic: there is no randomness and no `Thread.sleep`, and every graph keeps insertion order. Run them with `mvn -B test`, or in NetBeans with **Test Project**.

---

## 4. Design decisions and limits

- **Whole meters (`int`).** Distances are stored as whole meters, both in the graph and in Dijkstra, so they are exact and need no rounding.
- **Neighbour maps instead of neighbour lists.** Each adjacency list is a map keyed by neighbour id. This gives O(1) add, update and removal of a walkway with no duplicates, at the cost of a little more memory than a plain list.
- **O(V²) Dijkstra.** The linear-scan version was chosen for simplicity and is fast at campus scale. A priority-queue version would be better for very large maps.
- **Insertion order.** `LinkedHashMap` keeps the order in which buildings and walkways were added, so BFS order and Dijkstra's tie-breaking are always the same for the same map.
- **Empty results instead of exceptions.** An unreachable destination gives an empty route (`-1`), `hopDistance` gives `-1`, and `back()` at the first building returns `null`. Unknown building ids, however, always throw `NotFoundException`, so a mistake in an id is never silently ignored.
- **History after removal.** Removing a building does not change the history, because the history records where the student has been.
