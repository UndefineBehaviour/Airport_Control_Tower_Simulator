# API.md

REST endpoints of the web edition. All responses are JSON. Errors have the form `{"status":400,"error":"Bad Request","message":"..."}`.
`400` = invalid input (unknown flight, bad parameter), `404` = flight not found in a lookup, `409` = valid request that is not allowed now.

## Simulation
| Method and path | Purpose | Errors |
| --- | --- | --- |
| GET `/api/sim/state` | Full dashboard state: clock, runways (status, mode), gates, waiting flights, stats, log, alerts, undo | |
| POST `/api/sim/tick` | Advance one simulated minute | |
| POST `/api/sim/auto?enabled=true` | Auto run on or off (1 tick per second) | |
| POST `/api/sim/emergency/{flightId}?category=MEDICAL` | Declare an emergency. Category: MEDICAL, FUEL_CRITICAL, TECHNICAL, SECURITY, GENERAL (default) | 400 unknown flight or category, fuel on a departure; 409 flight completed, cancelled or already cleared |
| POST `/api/sim/undo` | Undo the last action (emergency, runway change) | 409 nothing to undo |
| POST `/api/sim/reset` | New tower | |

## Flights (add, search, sort, hash table)
| Method and path | Purpose | Errors |
| --- | --- | --- |
| POST `/api/flights` | Add a flight. JSON body: `flightId, airline, origin, destination, type, priority, fuelPercent, scheduledTime`. An arrival must land at the home airport and a departure must leave from it. The flight goes into the hash table, the heap and the BST | 400 invalid input (same rules as the old desktop form), duplicate ID, emergency priority on a departure |
| POST `/api/flights/random` | Add a randomly generated flight with a free ID | |
| POST `/api/flights/{id}/cancel` | Cancel; the scheduler skips it | 404 unknown, 409 already cancelled or completed |
| DELETE `/api/flights/{id}` | Cancel (if needed) and remove from the registry; its hash slot is marked deleted | 404 unknown |
| GET `/api/flights/search?mode=ID&q=AI-101` | `mode` = ID (hash table), TIME (binary search), AIRLINE (linear search). Always 200 with `found` and an `explanation` | 400 empty query, bad mode, time not a number |
| GET `/api/flights/sorted?field=TIME&algorithm=SHELL` | All flights sorted by OUR algorithm. `field` = TIME, DELAY, PRIORITY; `algorithm` = BUBBLE, INSERTION, SELECTION, SHELL. Also returns the complexity text and the time in microseconds | 400 bad field or algorithm |
| GET `/api/flights/hash-table` | Slots, flights, load factor and the table dump | |

## Flight tracking
| Method and path | Purpose |
| --- | --- |
| GET `/api/radar` | Flights on the radar with simulated telemetry and radar position, plus city marks |
| GET `/api/flights` | All flights, newest first, at most 150, with telemetry |
| GET `/api/flights/{flightId}` | One flight found through the hash table: telemetry, lookup description, planned runway slot. 404 if unknown |

## Queues, schedule tree and log
| Method and path | Purpose |
| --- | --- |
| GET `/api/queues` | Landing holding pattern (circular queue, capacity 6) with overflow, takeoff queue (array queue), next by priority (linked priority queue), gate boarding (linked deque), next runway (circular linked list), flight history (doubly linked list with cursor) |
| POST `/api/queues/history/back` and `/forward` | Move the history cursor; it stops at the ends |
| GET `/api/schedule/bst?order=INORDER` | The schedule tree walked in INORDER, PREORDER or POSTORDER, with count, earliest and latest. 400 bad order |
| GET `/api/log?filter=emergency` | Event log entries (newest first, at most 200) containing the text, plus the log size |

## Runway management
| Method and path | Purpose | Errors |
| --- | --- | --- |
| POST `/api/runways/{n}/close?reason=MAINTENANCE` | Close until reopened | 409 already closed, or last runway accepting arrivals |
| POST `/api/runways/{n}/close?reason=TEMPORARY&minutes=15` | Close for 1 to 240 minutes | 400 missing or bad minutes |
| POST `/api/runways/{n}/open` | Reopen | 409 already open |
| POST `/api/runways/{n}/mode?value=ARRIVALS_ONLY` | MIXED, ARRIVALS_ONLY or DEPARTURES_ONLY | 400 bad value; 409 same mode, or no arrivals runway left |

All four return the new `SimulationState`. Unknown runway number is 400.

## Insight views
| Method and path | Purpose |
| --- | --- |
| GET `/api/emergencies` | Active emergencies, fuel warnings, history (newest first), counts per category, and `heapOrder`: waiting flights in the order the max-heap hands them out |
| GET `/api/analytics` | KPIs, last 60 readings, runway and gate utilisation (%), status counts, emergencies by category |
| GET `/api/schedule/timeline` | One row per runway with planned slots, unassigned flights, conflicts, average predicted delay |
| GET `/api/routes/graph` | The airport network: airports with map positions and the home city, and the routes with their km |
| GET `/api/routes/run?algorithm=BFS&from=DEL` | One run of BFS, DFS, DIJKSTRA (also needs `to`) or MST (Prim) with every recorded step (visited airports and highlighted routes) for the animation. 400 unknown airport or missing parameter |
| GET `/api/routes/mst?start=DEL` | Cheapest network. `spanningTree` is false when the graph is disconnected (then it is a minimum spanning forest) |

## Notes
- Altitude, speed, heading and radar positions are simulated from the flight phase and the clock.
- Times are simulation minutes (`T+45m`), not clock time.
- Estimated landing/departure time and predicted delay come from `DelayPredictor`, which replays the simulator rules. A new emergency or a closure can change them.
