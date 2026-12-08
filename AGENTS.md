# AGENTS.md - Airport Control Tower Simulator (Web Edition)

Read this file first. It is the entry point for every group member and every AI coding agent working on this project.

## 1. Project Summary
Airport Control Tower Simulator is a Java + Spring Boot web application built for the Advanced Data Structures Lab (MCAL11), Practical 12. It simulates a control tower that schedules landings and takeoffs, manages runways and gates, tracks flights on a radar, handles emergencies, predicts delays and finds routes between airports. All core logic runs on data structures that WE implement from scratch. Spring Boot only serves HTTP and JSON; the browser shows the result.

Version 1 was a JavaFX desktop app (kept under the Git tag `v1.0-desktop`). Version 2 is this web edition.

## 2. Tech Stack
- Java 17 or later, Maven 3.9 or later
- Spring Boot 3 (web layer only), JUnit 5 for tests
- Browser front end: plain HTML, CSS and JavaScript with `<canvas>` for the radar, charts and timeline (no external libraries, works offline)
- Git and GitHub for sharing code
- No database and no login. All data is in memory.

## 3. Documentation Map
Read the relevant file before changing code.

| File | Read it when |
| --- | --- |
| docs/ARCHITECTURE.md | You add a class, package, screen or connect two modules |
| docs/DATA_STRUCTURES.md | You write or use any data structure or algorithm |
| docs/API.md | You add or change a REST endpoint or a JSON field |
| docs/UI_DESIGN.md | You add or change a browser screen, colour or component |
| docs/CODE_STYLE.md | You write any Java or JavaScript code |
| docs/TEAM_WORKFLOW.md | You commit, branch, merge or pick up a task |

## 4. Team Split (five members)
Replace "Student 2" to "Student 5" with the real names.

| Member | Module | Main data structures | Main screens |
| --- | --- | --- | --- |
| Student 1: Parth (Leader) | Integration, statistics, analytics, testing, documents | Flight model, TowerStats, AnalyticsRecorder (uses CircularQueue) | Dashboard, Analytics tab |
| Student 2 | Flights, hashing, sorting | Hash table, 4 sorts, linear and binary search | Flights tab |
| Student 3 | Queues, lists, stack and undo, event log | Array queue, circular queue, 4 linked lists, deque, stack | Queues, Event log |
| Student 4 | Scheduler, simulator, runway rules, emergencies, planning | Max-heap, BST, RunwayManager, DelayPredictor, ConflictDetector | Runways, Emergencies, Timeline tabs |
| Student 5 | Graph, radar, flight tracking | Adjacency-matrix graph, BFS, DFS, Dijkstra, Prim MST, FlightTracker | Radar tab, route map |

Every member owns at least one syllabus data structure, one screen that shows it, one test class and one section of the report. Exact file ownership is in docs/ARCHITECTURE.md section 3. Only edit files in your own area. If you need a change in someone else's area, ask them or open an issue.

## 5. Hard Rules (never break these)
1. Do NOT use `java.util.PriorityQueue`, `HashMap`, `HashSet`, `Stack`, `LinkedList`, `ArrayDeque`, `TreeMap` or `Collections.sort` in `model`, `ds` or `engine`. The syllabus requires our own implementations. `java.util.Arrays.copyOf` and `clone()` are fine.
2. The `web` package must not hold decisions. Controllers call the engine and return JSON. The web layer uses arrays and Java records for JSON, not collections that replace a required structure.
3. `model`, `ds` and `engine` must not import Spring or any web class.
4. Do not change the shared `Flight` class fields or any public method signature listed in docs/ARCHITECTURE.md without telling the whole group first.
5. Every data structure and every engine class has JUnit 5 tests. Run `mvn test` before every push.
6. Do not commit directly to `main`. Follow docs/TEAM_WORKFLOW.md.
7. Do not commit `target/`, `.idea/`, `.vscode/` or any `.class` file.

## 6. Rules for AI Coding Agents
- Read the documentation files above before implementing a feature.
- Inspect the existing code for patterns, and reuse them.
- Do not invent new packages, dependencies or public APIs unless the task requires them.
- If a request conflicts with these files, say so and ask before proceeding.
- Never replace a hand-written data structure with a JDK collection to "simplify" code.
- Update the relevant .md file whenever you change a shared contract or an endpoint.

## 7. Definition of Done for a Task
- `mvn test` passes with tests for the new code, including boundary and invalid inputs.
- Time complexity is written in a comment on each public method of a data structure or engine class.
- No unused code or debug prints.
- The relevant .md file is updated if a contract or endpoint changed.
