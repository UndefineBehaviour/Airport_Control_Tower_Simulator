# DATA_STRUCTURES.md

The rules for every data structure in the project. This is the most important file for marking, because the syllabus is about implementing these ourselves.

## 1. Core Rule
All structures below are implemented by us from scratch. Do not use the JDK's ready-made versions in `model`, `ds` or `engine` (see AGENTS.md, Hard Rules). The web layer only copies results into arrays and records for JSON.

## 2. Structure Checklist and Where It Is Used

| Member | Structure or algorithm | Syllabus module | Used for |
| --- | --- | --- | --- |
| 2 | Bubble, Insertion, Selection, Shell sort | 1 | The Flights tab sorts by time, delay or priority with the algorithm the user picks (and shows its complexity and run time); the heap order list and `DelayPredictor` use Shell sort |
| 2 | Linear search, Binary search | 1 | Search by time (binary search on the time-sorted flights) and by airline (linear search) on the Flights tab |
| 2 | Hash table: modulo division, digit extraction, linear probe | 2 | Flight ID lookup, the search box on the Flights tab, the "Show hash table" view, and the radar's flight data panel |
| 3 | Array stack | 3 | Undo of emergencies and runway changes |
| 3 | Ordinary queue (array) | 3 | Takeoff queue (Queues tab) |
| 3 | Circular queue (array) | 3 | Landing holding pattern with 6 slots (Queues tab); the last 60 analytics readings |
| 3 | Infix to postfix, postfix evaluation, parenthesis balancing | 3 | Delay-penalty formula (optional feature, not yet on a screen) |
| 3 | Singly linked list | 4 | Event log; emergency history (newest first) |
| 3 | Doubly linked list | 4 | Flight history with Older and Newer buttons (Queues tab) |
| 3 | Circular linked list | 4 | Runway rotation (Queues tab) |
| 3 | Linked-list priority queue and deque | 4 | Next-by-priority list and gate boarding deque (Queues tab) |
| 4 | Binary search tree (insert, delete, preorder, inorder, postorder, largest, smallest, count) | 5 | Schedule tree with in-order, pre-order and post-order views (Schedule tab); input of the conflict detector |
| 4 | Max-heap (reheapUp, reheapDown, delete) | 5 | Priority and emergency scheduling |
| 5 | Graph as adjacency matrix | 6 | Airport network on the Routes tab, radar city directions |
| 5 | BFS and DFS | 6 | Reachable cities, animated on the Routes tab |
| 5 | Prim's MST (tree, or forest when disconnected) | 6 | Cheapest way to connect all airports, animated on the Routes tab |
| 5 | Dijkstra's shortest path | 6 | Shortest route between two airports, animated on the Routes tab |

## 3. Implementation Rules
- Use Java generics (`<T>`) where a structure holds any type, and a `Comparator<T>` where ordering matters.
- Arrays are allowed as the internal storage of array-based structures (stack, queue, heap, hash table). Resize by creating a bigger array and copying.
- Linked structures use our own `Node` class. No JDK list classes inside them.
- Throw a clear exception for invalid use (pop from an empty stack, invalid airport index). Never fail silently.
- Never return a reference to internal mutable state. Return copies (see `AirportGraph.getAdjMatrix`, `AlgorithmResult`).
- Keep the public method names standard: `push`, `pop`, `peek`, `enqueue`, `dequeue`, `insert`, `delete`, `search`, `isEmpty`, `size`.

## 4. Hash Table Rules (Student 2)
- Key: flight ID string converted to an integer, then reduced by modulo division.
- Collision resolution: linear probe. Deleted slots are marked, not left empty, so searches do not break.
- Resize to the next prime when the load factor passes 0.7.
- `describeLookup(id)` explains the slot and number of probes. The radar's flight panel shows it.

## 5. Heap Rules (Student 4)
- Max-heap stored in an array. `insert` uses reheapUp, `deleteMax` uses reheapDown.
- Ordering follows ARCHITECTURE.md section 7.
- `update(flight)` re-positions a flight after its priority or fuel changed (emergency, fuel burn).
- `Scheduler.nextForRunway(runway, clock)` pops flights the runway may not take, then re-inserts them. Cost O(k log n) for k skipped flights.

## 6. BST Rules (Student 4)
- Ordered by scheduled time, ties by flight ID. Re-inserting an existing ID replaces the old entry.
- `delete(id)` finds the node by ID through the tree, not by time, so it still works if a flight's time was edited after insertion. Cost O(n).

## 7. Graph Rules (Student 5)
- Airports are nodes, distances (km) are weights. The adjacency matrix never leaves `AirportGraph`.
- BFS uses our own queue, DFS our own stack. Every algorithm validates its start and destination index.
- Every run records steps so the UI can animate it.
- Prim's MST: if not every airport was reached, the graph is disconnected, so no single tree exists. The result then says so, counts the separate networks and returns the minimum spanning forest.

## 8. Documentation Per Structure
Each class starts with a short comment giving what it is, where it is used in the simulator, and the time complexity of its main operations.

## 9. Testing Rules
Every structure and engine class gets JUnit 5 tests. Minimum cases:
- empty structure behaviour
- insert and delete a few items
- order of results (heap order, BST traversals, queue order)
- boundary and invalid input (full array, duplicate key, collision, invalid index, disconnected graph)
- anything a user can trigger from the web layer (unknown ID, wrong state)

`mvn test` must pass before every push.

## 10. Report Material
Each member keeps a list of their structures, complexities and screenshots. These go straight into the project report.
