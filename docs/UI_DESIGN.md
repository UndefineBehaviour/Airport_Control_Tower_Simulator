# UI_DESIGN.md

The visual design of the browser front end. Read this before adding or changing a screen.

## 1. Look
A dark control room (sharp data, monospace numerals, calm backgrounds) with glass panels and neon accents (frosted cards, glowing status lights, a lit tab underline). Status is always shown with colour AND text or shape, never colour alone.

## 2. Design tokens
All colours, radii and shadows are CSS variables at the top of `static/css/tower.css`. Do not hard-code a colour in HTML or in a CSS rule below the token block.

| Token | Use |
| --- | --- |
| `--bg-0`, `--bg-1`, `--bg-2` | Page and panel backgrounds |
| `--glass`, `--glass-strong` | Card and overlay backgrounds (with backdrop blur) |
| `--stroke`, `--stroke-strong` | Borders |
| `--text`, `--text-2`, `--text-3` | Primary, secondary, muted text |
| `--cyan` | Brand, selection, normal traffic |
| `--green` | OK, free, landing and takeoff |
| `--amber` | Warning, busy, holding |
| `--red` | Emergency, closed, conflict |
| `--violet` | VIP, delay figures |
| `--font`, `--mono` | Text, numerals and IDs |

Canvas drawing cannot read CSS variables cheaply, so `COLORS` in `js/util.js` mirrors them. Change both together.

## 3. Layout
- Top bar: brand, nine tabs (keys 1 to 9), simulation clock, Tick, Auto run, Undo, Reset.
- Alert strip under the bar: short non-blocking messages. Red = emergency or critical fuel, amber = closures and fuel warnings, cyan = information.
- Each tab is a `<main class="view">` using a 12 column grid. Cards use `span-4`, `span-5`, `span-6`, `span-7`, `span-8` or `span-12`. Below 1100 px every card goes full width.
- Hiding a tab uses the class `hidden`. It is `display: none !important` so it always beats `.view`, `.grid` and `.overlay` display rules. Do not remove the `!important`.

| Tab | Layout |
| --- | --- |
| Dashboard | Stat tiles, airfield (runway graphics and gates) beside statistics, waiting flights beside the event log with a filter box |
| Radar | Full-height radar with floating search, zoom, legend and aircraft count, and a flight data panel on the right |
| Flights | Left column: add form, search, hash table. Right column: filter and sort bar, table, flight data with Cancel, Remove and Declare emergency |
| Queues | Cards for the holding pattern (fixed slots), takeoff queue, priority list, boarding deque, flight history with Older and Newer, runway rotation |
| Schedule | Runway timeline, conflicts, flights without a runway, then the schedule tree with an in-order, pre-order and post-order switch |
| Routes | Network canvas with algorithm buttons, step banner and play controls; result and step list beside it |
| Runways | One control card per runway: graphic, mode selector, close and reopen actions |
| Emergencies | Declare card with category chips, fuel warnings, active emergencies, heap order, history |
| Analytics | KPI tiles and five charts in a two column grid |

## 4. Components
`toast` (non-blocking message, `toast-ok`, `toast-warn`, `toast-bad`), `qchip`, `q-slot`, `form-grid`, `field`, `card`, `card-head`, `tile` (+ colour class), `btn` (+ `btn-danger`, `btn-solid-danger`, `btn-lg`, `on`), `pill` (+ `pill-ok`, `pill-warn`, `pill-bad`), `seg` (segmented control), `chip-btn`, `led` (+ `led-ok`, `led-busy`, `led-closed`), `runway` and `runway-strip`, `gate`, `badge`, `cell` (labelled value), `gauge`, `table-wrap`, `overlay`.

## 5. Rules
- Build DOM with `el()` and `textContent`, never `innerHTML`.
- No inline `style=` in HTML. JavaScript may set a style only for a value that comes from data (a gauge width, a status colour).
- Every control is a real `<button>`, `<input>` or `<select>` with a visible focus ring. Icon-only buttons need an `aria-label`.
- Messages that confirm an action are toasts, which fade by themselves. Errors from a button the user pressed stay in the banner for a few seconds, and the background refresh must never clear them.
- Respect `prefers-reduced-motion` (already handled at the end of the stylesheet).
- After a visual change, check the page at about 1400 px, 1000 px and 600 px wide.
