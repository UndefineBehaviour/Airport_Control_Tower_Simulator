# TEAM_WORKFLOW.md

How the five of us share code and stay in sync.

## 1. Branching
- `main` always compiles and passes `mvn test`. Nobody commits directly to it.
- Each member works on their own branch:
  - `s1-integration-analytics`
  - `s2-flights-hashing`
  - `s3-queues-undo`
  - `s4-scheduler-runways`
  - `s5-graph-radar`
- For a bigger task, branch off your branch: `s4-emergency-categories`, `s5-radar-zoom`.
- The old desktop version stays under the tag `v1.0-desktop`.

## 2. Commits
- Commit small and often, with a clear message in the present tense.
  - Good: `Add reheapUp to MaxHeap`
  - Avoid: `changes`, `final`, `fix`
- Do not commit `target/`, `.idea/`, `.vscode/`, `out/` or any `.class` file. The `.gitignore` already excludes them.

## 3. Merging
1. Pull the latest `main` into your branch.
2. Run `mvn test`. Fix anything red.
3. Open a pull request to `main`.
4. At least one other member reads it before merging.
5. Merge, then everybody pulls `main`.

Student 1 handles final integration, but everyone keeps their own tests green after a merge.

## 4. Shared Contracts
- The `Flight` model, engine method names and JSON fields live in docs/ARCHITECTURE.md and docs/API.md.
- Any change to them is announced in the group chat first, then updated in the file in the same commit.
- If your work depends on someone else's unfinished class, agree on the method signature first and write your tests against it.

## 5. Weekly Plan (adjust to your deadline)

| Week | Goal |
| --- | --- |
| 1 | Finalise the model and contracts. Each member writes their data structures with JUnit tests. |
| 2 | Build the scheduler, runway rules and engine. Connect data structures to the engine. |
| 3 | Build the REST endpoints and browser tabs and connect them to the engine. |
| 4 | Polish, test, write the report, rehearse the demo. |

## 6. Task Tracking
Keep a simple shared list (GitHub Issues or a shared sheet) with: task, owner, status (To do, In progress, Done), due date. Update it whenever you start or finish something.

## 7. Meetings
- A short check-in every 2 or 3 days: what is done, what is blocked, what is next.
- A full integration test together before each milestone.

## 8. Demo Plan
Rehearse the demo together. Each member explains their own part.
1. (S1) Start the app, show the dashboard and AUTO RUN, then the Analytics charts.
2. (S2) Flights tab: add a flight with the form, search it by ID and show the hash table view; search by time (binary search) and by airline (linear search); sort by time and by delay with different algorithms and compare the complexity and run time shown.
3. (S3) Queues tab: the holding pattern filling up (circular queue), takeoff queue, boarding deque, runway rotation, and walking back through the flight history. Dashboard: filter the event log. Undo an emergency (stack).
4. (S4) Runways tab: close a runway and change a mode; no flight is given a closed runway. Emergencies tab: declare a medical emergency and watch the heap order put it first; show a fuel warning becoming an automatic emergency.
5. (S4) Schedule tab: the schedule tree in all three traversals, then the timeline with predicted delay and a red conflict.
6. (S5) Radar: zoom, click an aircraft, show its data and the hash table lookup line.
7. (S5) Routes tab: BFS, DFS, Dijkstra shortest path and Prim MST, step by step.

## 9. Report Ownership
Each member writes the report section for their own modules (structure description, complexity, screenshots, test cases). Student 1 merges everything into the final document.

## 10. Things To Avoid
- Editing another member's files without telling them.
- Pushing code that does not compile or fails `mvn test`.
- Keeping the contracts only in your head.
- Leaving the report for the last day.
