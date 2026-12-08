# Release notes

## 2.0.0 - Web edition

**New**
- Restored all screens of the desktop version in the web app: Flights (add, random, cancel, remove, three searches, four sorts, hash table view), Queues (six structures and the flight history), Schedule tree (three traversals), Routes (animated BFS, DFS, Dijkstra, Prim), event log filter and heap priority order.
- Toast messages for confirmations; action errors stay readable.
- Web application (Spring Boot + browser front end) replaces the JavaFX window.
- Flight tracking: radar with zoom, pan and selection; flight data panel; flight table with filter and sort.
- Runway management: maintenance closure, temporary closure, arrivals-only and departures-only modes, all undoable.
- Emergency management: five categories, history, fuel burn for holding arrivals with automatic fuel-critical escalation, refusal for flights that can no longer be rescheduled.
- Analytics dashboard with KPI cards and charts (canvas, no external library).
- Scheduling: predicted landing and departure times, delay prediction, runway conflict detection, runway timeline.
- REST API (see docs/API.md) and updated documentation for five members.

**Changed**
- New interface: top tabs with keyboard shortcuts, glass panels with neon accents, runway graphics, a full-height radar with floating controls, segmented runway controls, emergency category chips, restyled charts and timeline. Design guide in docs/UI_DESIGN.md.
- Flights are now cleared only when their scheduled time has come (emergencies excepted). Delay is the time a flight waited past its scheduled time.
- The scheduler heap ranks emergency categories (medical first).

**Fixed**
- A flight added by hand could get the same ID as a flight the generator created later, leaving two different flights under one ID. Generated IDs now skip any ID in use.
- Flight IDs differing only in case (`ai-101`, `AI-101`) could both be stored. IDs are now always trimmed upper case.
- The background refresh cleared error messages within a second, so a validation error could not be read.
- Mixing an old `index.html` with the new scripts crashed the page silently and left the Auto run button showing the wrong state. The page now checks its own version, reports a missing element clearly, updates the clock and Auto run state first, and uses a version query on css and js links so a stale browser cache cannot serve old files.
- Tabs did not switch: `.hidden` was overridden by later `display: grid` rules, so every tab showed at once.
- Prim MST no longer reports a complete network for a disconnected graph; it returns a minimum spanning forest.
- Dijkstra crashed on a graph with a single airport.
- BST delete could corrupt the tree if a flight's time was edited after insertion.
- Graph classes no longer expose internal arrays; invalid airport indexes are rejected.
- Removed swallowed `UnsupportedOperationException` fallbacks in the simulator and scheduler.

**Testing**
- The five console programs became a JUnit 5 suite covering every data structure, the scheduler, simulator, planner, tracker, analytics and the REST layer.

## 1.0.0 - Desktop edition
JavaFX version, kept under the Git tag `v1.0-desktop`.
