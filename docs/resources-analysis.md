# Resources Module Complexity Analysis

## Scope and notation

Let **n** be the number of resources, **C** the number of distinct categories, **k** the number of resources returned or stored in one category, and **h** the current BST height.

## Complexity by structure

| Structure and operation | Average time | Worst-case time | Notes |
|---|---:|---:|---|
| Hash table: `put` | O(1) amortized | O(n) | Separate chaining; an insertion may trigger an O(n) rehash. |
| Hash table: `get`, `remove`, `containsKey` | O(1) | O(n) | Long collision chains cause the worst case. |
| Hash table: `size`, `isEmpty`, `loadFactor` | O(1) | O(1) | Read or calculate stored metadata. |
| Hash table: `keys` | O(n) | O(n) | Visits every bucket and entry. |
| Hash table: `clear` | O(1) | O(1) | Replaces the bucket array with the default-sized array. |
| Linear search: `indexOf`, `findFirstByName` | O(n) | O(n) | May examine every resource. |
| Linear search: `findAll` | O(n) | O(n) | Examines every resource and returns the matches. |
| Binary search: `indexOf`, `firstCapacityAtLeast` | O(log n) | O(log n) | Requires input sorted by the search comparator or by ascending capacity. |
| Binary search after sorting | O(n log n) | O(n log n) | Sorting the view dominates the O(log n) search. |
| BST: `insert`, `search`, `contains`, `delete` | O(log C) | O(C) | Worst case occurs when the tree is skewed. Searching or copying a category’s resource list also costs O(k). |
| BST: `inOrder` | O(C) | O(C) | Visits each category node. |
| BST: `size` | O(1) | O(1) | Reads the stored category count. |
| BST: `height` | O(C) | O(C) | Visits nodes to calculate height. |
| BST: `rangeQuery` | O(h + k) | O(C) | Prunes nodes outside the range; k is the number of matching categories. |

## Resource service

| Service operation | Average time | Worst-case time | Notes |
|---|---:|---:|---|
| `getById`, `contains`, `setAvailability`, `incrementPopularity` | O(1) | O(n) | ID access uses the hash table. |
| `addResource` | O(log C) | O(C) | Hash-table work is O(1) average; adding the category to the BST adds tree work. A hash-table rehash can take O(n). |
| `updateResource`, `removeResource` | O(log C + k) | O(C + k) | Hash lookup is O(1) average; updating the category index also scans that category’s resource list. |
| `searchByName` | O(n) | O(n) | Delegates to linear search. |
| `searchByCapacityAtLeast` | O(n log n) | O(n log n) | Sorts a defensive copy on demand, then uses binary search. |
| `resourcesByCategory` | O(log C + k) | O(C + k) | Uses the BST and returns a copy of the category’s resources. |
| `categoriesSorted` | O(C) | O(C) | Uses BST in-order traversal. |
| `getAll` | O(n) | O(n) | Creates defensive copies of all resources. |

The `ResourceRepository` methods delegate to the corresponding service methods.

## Hash-table load factor and collisions

The hash table uses separate chaining: entries with the same bucket index are stored in a linked chain. This keeps collisions correct, but a long chain can make lookup, insertion, and removal O(n) in the worst case.

The table rehashes when the projected load factor reaches 0.75. Rehashing doubles the bucket-array capacity and redistributes the entries. A rehash takes O(n), while insertion remains O(1) amortized over a sequence of operations.

## BST shape

The BST is not self-balancing. Its height is O(log C) on average for a reasonably distributed insertion order, but sorted category insertions can produce a chain of height C. In that case, insert, search, and delete degrade to O(C). The sorted-insertion test demonstrates this skew.

## Linear versus binary search

| Search | Input requirement | Search time | If sorting is needed first |
|---|---|---:|---:|
| Linear | None | O(n) | O(n) |
| Binary | Sorted by the same comparator used for the search | O(log n) | O(n log n) total |

Binary search requires sorted input. The service sorts a defensive copy before performing a capacity search.

## Empirical search timings

The benchmark searched for the resource with the greatest capacity. Both algorithms searched by capacity; the binary-search input was sorted by capacity.

The runner warmed up the methods, took five timed samples, and reported the median. Values are microseconds per search.

| Resources | Linear search (µs/op) | Binary search (µs/op) |
|---:|---:|---:|
| 100 | 0.182 | 0.041 |
| 1,000 | 0.705 | 0.019 |
| 10,000 | 7.201 | 0.028 |

**Environment:** Java 24.0.1; Windows 11, amd64; 13th Gen Intel Core i5-13420H; 12 processors available to the JVM.

These are measurements from one run on this machine. Actual times vary with JVM warm-up, system load, and hardware; the asymptotic analysis describes how the work grows as the input gets larger.
