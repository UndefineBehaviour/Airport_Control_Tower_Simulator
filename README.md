# Airport Control Tower Simulator - Web Edition

A web application that simulates an airport control tower. Flights arrive and depart, a priority scheduler decides who gets which runway, emergencies jump the queue, and everything is shown live in the browser: radar, runway rules, analytics charts and a runway timeline.

Built for the **Advanced Data Structures Lab (MCAL11), Practical 12**. Every decision is made by data structures written from scratch (no JDK `PriorityQueue`, `HashMap`, `Stack` or `LinkedList` in the core). Spring Boot only carries JSON between the browser and that code.

The interface is a dark control room with glass panels and neon accents (see `docs/UI_DESIGN.md`).

Version 2.0 (web). The original JavaFX desktop version is kept under the Git tag `v1.0-desktop`.

## 1. Problem statement
Airports handle hundreds of movements a day with few runways and gates. A wrong decision, such as letting a normal flight land before an aircraft that is low on fuel, is dangerous and costly. Student projects usually show data structures as console output, which hides how they behave. This project places each structure inside a realistic system and makes its behaviour visible.

## 2. Objectives
- Run a complete tower simulation on hand-written data structures covering all MCAL11 modules.
- Schedule by priority so emergencies are served first, and respect runway rules.
- Track flights, predict delays, detect runway conflicts and show analytics.
- Keep a clean layered design that is covered by automated JUnit 5 tests.

## 3. Technology stack
Java 17, Spring Boot 3 (web layer only), Maven, JUnit 5, plain HTML/CSS/JavaScript with canvas (no external libraries, works offline).

## 4. Architecture
```
Browser (HTML, CSS, JS, canvas)
   |  JSON over HTTP
Web layer     web, web.dto        controllers, service, JSON views
   |
Engine        engine              simulator, scheduler, runway rules, planner, tracker, analytics
   |
Data structures + model           ds.*, model   (no Spring, no web code)
```
Details: `docs/ARCHITECTURE.md`. REST endpoints: `docs/API.md`.

## 5. Data structures and algorithms

| Module | Structure or algorithm | Where it is used |
|---|---|---|
| 1 Sorting, searching | Bubble, insertion, selection, shell sort; linear and binary search | Flight table, ordering of the delay plan |
| 2 Hashing | Hash table, linear probe, load factor 0.7 | Flight ID lookup (radar flight panel) |
| 3 Stacks, queues | Array stack, array queue, circular queue, expression tools | Undo; takeoff queue; holding pattern; last 60 analytics readings |
| 4 Linked lists | Singly, doubly, circular, deque, priority queue | Event log, emergency history, flight history, runway rotation, gate boarding |
| 5 Trees | Binary search tree, max-heap | Schedule by time; priority and emergency scheduling |
| 6 Graphs | Adjacency matrix, BFS, DFS, Dijkstra, Prim MST | Route map, reachable cities, cheapest network (spanning forest if disconnected) |

## 6. Features
1. **Flight tracking.** Radar with zoom, pan and click-to-inspect; flight data panel (state, ID, origin, destination, simulated altitude, speed, heading, fuel, delay, estimated arrival); searchable, sortable flight table.
2. **Runway management.** Close a runway for maintenance or for a number of minutes; set it to arrivals only, departures only or mixed. A closed or unsuitable runway is never given a flight. Changes can be undone.
3. **Emergency management.** Five categories, history, automatic fuel-critical escalation for holding aircraft, and a rule that only flights that can still be rescheduled are affected.
4. **Analytics dashboard.** Total, completed and cancelled flights, average delay, runway and gate utilisation, emergency count, shown as KPI cards and charts.
5. **Scheduling.** Estimated landing and departure times, delay prediction, runway conflict detection, and a visual runway timeline.

Also restored from the desktop version:
- **Flights tab:** add a flight, add a random flight, cancel, remove, search by ID (hash table), by time (binary search) and by airline (linear search), sort with a chosen algorithm (bubble, insertion, selection, shell) and see its complexity and run time, and show the hash table.
- **Queues tab:** landing holding pattern, takeoff queue, next by priority, gate boarding deque, runway rotation, and flight history you can walk back and forward.
- **Schedule tab:** the schedule tree in in-order, pre-order and post-order, next to the runway timeline.
- **Routes tab:** animated BFS, DFS, Dijkstra and Prim on the airport network.
- Event log with a filter, heap priority order, undo, auto run.

## 7. Installation requirements
- JDK 17 or later (`java -version`)
- Maven 3.9 or later (`mvn -version`)
- A modern browser (Chrome, Edge, Firefox)

## 8. Run the application
```
mvn spring-boot:run
```
Open http://localhost:8080. On Windows you can double-click `run.bat`.

Run the tests:
```
mvn test
```

## 9. Using it
Switch tabs by clicking them or with the keys 1 to 9.

- **Dashboard:** TICK advances one simulated minute; AUTO RUN ticks every second; UNDO reverses the last emergency or runway change.
- **Radar:** scroll to zoom, drag to pan, click an aircraft or type its ID to inspect it.
- **Flights:** fill in the form and press Add; try the three searches; pick a sort algorithm and compare run times; click a row to cancel or remove it.
- **Queues:** press Tick or Auto run and watch the holding pattern fill; use Older and Newer to walk the flight history.
- **Routes:** pick two airports and press Dijkstra; Play, Pause and Step control the animation.
- **Runways:** close, reopen or restrict a runway and watch the Timeline and Dashboard react.
- **Emergencies:** choose a flight and a category, then DECLARE. Close the airport's runways for a while and watch holding aircraft run low on fuel.
- **Timeline:** blocks are predicted runway slots; amber marks a predicted delay, red a conflict.

## 10. Screenshots and demo video
1. Dashboard
<img width="1917" height="861" alt="DashBoard" src="https://github.com/user-attachments/assets/4657cf0d-8d1a-4490-90f2-aef48dcbdbbf" />

2. Radar
<img width="1917" height="936" alt="Screenshot 2026-12-12 111234" src="https://github.com/user-attachments/assets/11bcced2-b629-473c-9623-5b681b451281" />

3. Flights
<img width="1917" height="971" alt="Flight" src="https://github.com/user-attachments/assets/a2ddcad0-d027-4631-a05a-c00978d18078" />

4. Queues
<img width="1917" height="866" alt="Queue" src="https://github.com/user-attachments/assets/4541c346-4134-4213-b090-628d11f7b0db" />

5. Schedule
<img width="1917" height="942" alt="Screenshot 2026-12-12 111506" src="https://github.com/user-attachments/assets/541ab25a-e094-48b4-95f1-a9e81ecd74d1" />

6. Routes
<img width="1917" height="973" alt="Route" src="https://github.com/user-attachments/assets/ac57cc60-7b2a-4e08-bffa-831c19cae0e9" />

7. Runways
<img width="1917" height="725" alt="Runways" src="https://github.com/user-attachments/assets/f16aa3d3-d878-489e-80b7-e51aa8c6acd0" />

8. Emergencies
<img width="1917" height="747" alt="Emergency" src="https://github.com/user-attachments/assets/f3de538f-2d9b-4d92-b179-c68e22fa73e3" />

9. Analystics
<img width="1917" height="821" alt="Analytics" src="https://github.com/user-attachments/assets/248297b4-5975-49ba-8362-b8fbd3caaa7e" />

## 11. Team contributions
See `AGENTS.md` section 4 and `docs/ARCHITECTURE.md` section 3.

| Member | Module |
|---|---|
| Parth | Integration, statistics, analytics, testing, documents |
| Chandrakant | Flights, hashing, sorting |
| Pauravi | Queues, lists, stack and undo, event log |
| Mishthi | Scheduler, simulator, runway rules, emergencies, planning |
| Dhanashree | Graph, radar, flight tracking |

## Versioning
See `RELEASE_NOTES.md`. Tag a release with `git tag v2.0.0`.
