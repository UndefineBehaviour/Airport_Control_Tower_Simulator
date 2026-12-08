# ARCHITECTURE.md

How the application is organised, who owns what, and the contracts between the five parts.

## 1. Overview
A timer-driven simulation (the engine) generates flights, the scheduler chooses who uses a runway, data structures hold all state, and the web layer exposes that state as JSON. The browser only displays it and sends user actions back.

```
Browser (HTML, CSS, JS, canvas)
        |  JSON over HTTP
Web layer (Spring Boot controllers, services, DTOs)      package web, web.dto
        |  plain method calls
Engine (simulator, scheduler, planners, trackers)        package engine
        |
Data structures (ds)  +  Model                           packages ds.*, model
```

Dependencies point downwards only. `ds` and `model` depend on nothing else. Nothing below `web` may import Spring.

## 2. Package Structure
Root: `src/main/java/com/airporttower/airporttower/`. Front end: `src/main/resources/static/`. Tests mirror the packages under `src/test/java/...`.

```
com.airporttower.airporttower/
  AirportTowerApplication
  model/    Flight, FlightType, Priority, FlightStatus, SortField, Airport,
            Runway, RunwayMode, RunwayStatus, Gate, EmergencyCategory, FuelLevel
  ds/
    sorting/  SortingAlgorithms, SearchAlgorithms, SortAlgorithm
    hash/     FlightHashTable
    stack/    ArrayStack
    queue/    ArrayQueue, CircularQueue
    list/     SinglyLinkedList, DoublyLinkedList, CircularLinkedList, LinkedDeque, LinkedPriorityQueue
    tree/     MaxHeap, FlightBST
    graph/    AirportGraph, GraphAlgorithms, AlgorithmResult, AlgorithmStep, Route, IntQueue, IntStack
    expr/     ExpressionTools
  engine/   Simulator, Scheduler, FlightRegistry, FlightGenerator, EventLogger, UndoManager, UndoableAction,
            FlightQueues, RouteService, TowerStats,
            RunwayManager, EmergencyRecord, DelayPredictor, ConflictDetector, SchedulePlan, PlannedSlot,
            RunwayConflict, FlightTracker, FlightTelemetry, FlightPhase, AnalyticsRecorder, AnalyticsSample,
            RadarFlight, RadarFlightFeed, SimulatorFlightFeed
  web/      SimulationService, ViewFactory, TowerConfig, ApiExceptionHandler, ApiError, FlightNotFoundException,
            SimulationController, FlightController, QueueController, RunwayController, InsightController, RouteController
  web/dto/  FlightView, RunwayView, GateView, StatsView, SimulationState, SimulationMapper, RadarView, RadarMark,
            FlightDetailView, NewFlightRequest, ActionResult, SearchResultView, SortedFlightsView, HashTableView,
            QueuesView, BstView, LogView, GraphView, RouteRunView, EmergencyView, AnalyticsView, TimelineView, MstView

static/     index.html, css/tower.css (design system),
            js/ api.js, util.js, charts.js, details.js, radar.js, flights.js, queues.js, schedule.js, routes.js,
                runways.js, emergency.js, analytics.js, timeline.js, app.js
```

## 3. Ownership

| Member | Packages, classes and files |
| --- | --- |
| Student 1 (Parth) | `model` (shared classes), `engine/TowerStats`, `engine/AnalyticsRecorder`, `web/SimulationService`, `web/ViewFactory`, `web/dto/SimulationMapper`, `AirportTowerApplication`, `index.html`, `tower.css`, `app.js`, `analytics.js`, `charts.js`, pom, run.bat, docs |
| Student 2 | `ds/sorting`, `ds/hash`, `engine/FlightRegistry`, `engine/FlightGenerator`, `web/FlightController` (add, random, cancel, remove, search, sort, hash table, lookup), `flights.js` (the Flights tab) |
| Student 3 | `ds/stack`, `ds/queue`, `ds/list`, `ds/expr`, `engine/EventLogger`, `engine/UndoManager`, `engine/FlightQueues`, `web/QueueController` (queues, history, log filter), `queues.js` (the Queues tab) |
| Student 4 | `ds/tree`, `engine/Scheduler`, `engine/Simulator`, `engine/RunwayManager`, `engine/DelayPredictor`, `engine/ConflictDetector`, `engine/EmergencyRecord`, `model/Runway*`, `model/EmergencyCategory`, `web/RunwayController`, `web/InsightController` (emergencies, timeline, schedule tree), `runways.js`, `emergency.js`, `timeline.js`, `schedule.js` (the Schedule tab) |
| Student 5 | `ds/graph`, `engine/RouteService`, `engine/FlightTracker`, `engine/Radar*`, `web/RouteController` (graph, route runs, MST), `radar.js`, `details.js`, `routes.js` (the Routes tab) |

The assignment of the five new feature modules (tracking, runway rules, emergencies, analytics, timeline) follows the table above. Change it here if the group agrees on a different split.

## 4. Shared Model Contract (Flight)
Do not change field names without agreement from all five members.

```java
public class Flight {
    String flightId;                    // unique, e.g. "AI-101"
    String airline, originCity, destinationCity;
    FlightType type;                    // ARRIVAL or DEPARTURE
    Priority priority;                  // EMERGENCY, VIP, NORMAL, CARGO
    int fuelPercent;                    // 0 to 100
    int scheduledTime;                  // minutes since simulation start
    int delayMinutes;                   // delay when the flight got its runway
    FlightStatus status;                // SCHEDULED, WAITING, CLEARED, COMPLETED, CANCELLED
    EmergencyCategory emergencyCategory; // null unless an emergency was declared
    int completedAtMinute;              // -1 until the runway is released
}
```
Enums: `Priority { EMERGENCY, VIP, NORMAL, CARGO }` (highest first), `EmergencyCategory { MEDICAL, FUEL_CRITICAL, TECHNICAL, SECURITY, GENERAL }` (most urgent first), `RunwayMode { MIXED, ARRIVALS_ONLY, DEPARTURES_ONLY }`, `RunwayStatus { OPEN, MAINTENANCE, TEMPORARILY_UNAVAILABLE }`.

## 5. Engine Contracts
**FlightRegistry (Student 2)** - hash table behind it: `add` (refuses duplicates), `find` (case-insensitive), `remove`, `cancel`, `allSortedBy(field, algorithm)`, `searchByTime`, `findFirstByAirline`, `describeLookup`, `dumpHashTable`, `capacity`. Flight IDs are always stored trimmed and upper case (the `Flight` constructor does this), so `ai-101` and `AI-101` are one flight.

**EventLogger and UndoManager (Student 3):** `log(message)`, `recent(n)` newest first; `record(UndoableAction)`, `undoLast()`, `canUndo()`, `peekLastDescription()`.

**Simulator flight management (Student 4):** `addFlight` (registry then scheduler, logs it), `addRandomFlight`, `cancelFlight`, `removeFlight`. Generated flights skip any ID a user already took.

**Scheduler (Student 4)**
- `submit(Flight)` puts a flight into the heap and the BST.
- `nextForRunway(Runway, clockMinutes)` returns the best flight this runway may take now: the runway must accept the flight's type, and the flight must be due (scheduled time reached; emergencies are always due). Skipped flights stay in the heap. `nextForRunway()` (no arguments) returns the best flight regardless of rules.
- `declareEmergency(id, category)` refuses completed, cancelled and already-cleared flights (`IllegalStateException`), unknown IDs and fuel emergencies on departures (`IllegalArgumentException`). Records undo and history.
- `burnFuel(clock)`: holding arrivals lose 1% every 2 minutes; at 10% a non-emergency flight is escalated automatically (history entry, not undoable).
- `emergencyHistory()` newest first, `emergencyCount(category)`, `fuelWarnings()`, `scheduleInTimeOrder()` (BST in-order).

**RunwayManager (Student 4):** `closeForMaintenance`, `closeTemporarily(n, minutes)`, `reopen`, `setMode`, `tick`, `capacityFor(type)`. Every change is logged and undoable. Safety rule: at least one open runway must accept arrivals.

**DelayPredictor and ConflictDetector (Student 4):** `DelayPredictor.plan(Simulator)` replays the simulator's own rules to give each waiting flight a runway slot, estimated landing or departure time and predicted delay. `ConflictDetector.detect(...)` finds minutes where more flights are scheduled than runways can take.

**FlightTracker (Student 5):** `track(Flight, clock, plan)` returns `FlightTelemetry` (phase, simulated altitude, speed, heading, ETA, delay, radar position).

**RouteService (Student 5):** `getReachableCitiesBFS/DFS`, `getShortestRoute(from, to)`, `getCheapestNetwork(start)`. An unknown airport returns `null`. Invalid indexes passed to `GraphAlgorithms` throw `IllegalArgumentException`.

**AnalyticsRecorder (Student 1):** one reading per tick in a `CircularQueue` (last 60), plus busy-minute counters for runway and gate utilisation.

## 6. Simulator Tick (one simulated minute)
1. Clock +1; scheduler learns the time; temporary runway closures count down.
2. Runways release finished flights (landed arrivals go to a gate, status COMPLETED, completion minute stored); gates release finished turnarounds.
3. New flights are generated.
4. Holding arrivals burn fuel; critical fuel escalates to an emergency.
5. Each free, OPEN runway asks `nextForRunway(runway, clock)`; delay is set to `max(0, clock - scheduledTime)`.
6. Analytics records one reading.

A runway holds a flight for 2 minutes. Auto run calls this once per second from `SimulationService.autoTick`.

## 7. Heap Ordering Rule
Higher `Priority` first; between two emergencies the more urgent `EmergencyCategory` first (no category counts as GENERAL); then lower `fuelPercent`; then earlier `scheduledTime`; then flight ID.

## 8. Data Flow Example: Emergency Landing
1. The user picks a category and clicks DECLARE on the Emergencies tab.
2. `emergency.js` calls `POST /api/sim/emergency/{id}?category=MEDICAL`.
3. `SimulationController` calls `SimulationService`, which calls `Simulator.triggerEmergency`.
4. `Scheduler.declareEmergency` finds the flight through the hash table, re-orders it in the heap, writes the history entry, logs it and records an undo action on the stack.
5. On the next tick the free runway gets that flight even before its scheduled time; the radar shows it pulsing red.
6. Errors (unknown flight, flight already cleared) come back as HTTP 400 or 409 and appear in the banner.

## 9. Screens (browser tabs)
Nine tabs, switched by clicking or by keys 1 to 9:

| Tab | Shows | Structures on show |
| --- | --- | --- |
| Dashboard | Stat tiles, runways and gates, statistics, waiting flights, event log with filter | Event log (linked list) |
| Radar | Live radar with zoom, pan, selection and flight data | Hash table (lookup) |
| Flights | Add form, random flight, search (ID, time, airline), sort with a chosen algorithm, hash table view, table, cancel and remove | Hash table, 4 sorts, linear and binary search |
| Queues | Holding pattern, takeoff queue, next by priority, gate boarding, runway rotation, flight history with back and forward | Circular queue, array queue, linked priority queue, deque, circular and doubly linked lists |
| Schedule | Runway timeline with conflicts, schedule tree with the three traversals | BST, planner |
| Routes | Airport network with animated BFS, DFS, Dijkstra and Prim | Adjacency-matrix graph |
| Runways | Close, reopen and restrict runways | Undo stack |
| Emergencies | Declare with category, fuel warnings, active, heap priority order, history | Max-heap, stack, singly linked list |
| Analytics | KPI tiles and charts | Circular queue |

The look is a dark control room with glass panels and neon accents; tokens, layouts and components are described in docs/UI_DESIGN.md.

## 10. Change Rule
Any change to sections 4 or 5, or to a JSON field in docs/API.md, must be agreed in the group chat and updated here in the same commit.
