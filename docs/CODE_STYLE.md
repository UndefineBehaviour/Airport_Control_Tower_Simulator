# CODE_STYLE.md

Conventions so that code written by five people looks like one person wrote it.

## 1. Purpose
New code follows existing patterns unless this file says otherwise.

## 2. Stack
- Java 17 or later, Maven, Spring Boot 3 (web layer only)
- Plain JavaScript (no framework, no build step) and CSS in `src/main/resources/static/`
- IntelliJ IDEA, Eclipse, NetBeans or VS Code, using the standard Java formatter

## 3. General Principles
- Readable code over clever code.
- Small methods that do one thing.
- Reuse an existing class before creating a new one.
- No duplicated logic. If two members need the same helper, put it in one place and tell the group.
- Keep the code simple enough that its owner can explain every line during the viva.

## 4. Naming

| Item | Style | Example |
| --- | --- | --- |
| Classes, enums, interfaces, records | PascalCase | `FlightHashTable`, `RunwayMode` |
| Methods and variables | camelCase | `nextForRunway`, `fuelPercent` |
| Constants | UPPER_SNAKE_CASE | `RUNWAY_OCCUPANCY_MINUTES` |
| Packages | lowercase | `ds.hash`, `engine`, `web.dto` |
| Booleans | read like a question | `isEmpty`, `isAvailable`, `canUndo` |
| JS files and functions | camelCase, one tab per file | `radar.js`, `renderState` |

## 5. Java File and Class Rules
- One public class per file (a record or small enum may live with its owner only if tiny), file name equals class name.
- Fields are `private`. Expose them through getters. Never return an internal array or matrix; return a copy.
- Use `final` for values that never change.
- Validate every public argument and throw `IllegalArgumentException` (bad input) or `IllegalStateException` (not allowed now) with a clear message. Never catch and ignore an exception.
- `model`, `ds` and `engine` must not import Spring.

## 6. Web Layer Rules
- Controllers are thin: parse parameters, call `SimulationService`, return a view.
- `SimulationService` methods are `synchronized` because the engine is not thread-safe.
- JSON views are Java records in `web.dto` or immutable engine records. Document every field change in docs/API.md.
- Error mapping lives in `ApiExceptionHandler` (400, 404, 409). Do not return raw stack traces.

## 7. Front End Rules
The full visual rules are in docs/UI_DESIGN.md. In short:
- Colours, spacing and fonts live in `css/tower.css` as variables and classes. No inline `style=` in HTML. In canvas code use the `COLORS` object in `util.js` (it mirrors the CSS variables).
- Build DOM with `el()` and `textContent`, never `innerHTML`, so flight data can never inject HTML.
- All network calls go through `api.js`. User actions go through `run()` in `app.js` so errors show in the banner.
- Each tab has its own file with one `update(data)` function.
- `.hidden` is `display: none !important`. Never remove the `!important`: tab sections also carry display rules and would otherwise stay visible.
- The page and the scripts must always be released together. If you add, rename or remove an element id, bump the version in three places: `UI_VERSION` in `app.js`, the `ui-version` meta tag, and the `?v=` on the css and js links in `index.html`. Use `$('id')` (never `document.getElementById` directly) so a missing element gives a clear message.
- `element.children` is an HTMLCollection and has no `forEach`. Use `Array.from(el.children)`.
- Check the page at about 1400, 1000 and 600 px wide after UI changes.

## 8. Formatting
- 4 spaces for indentation in Java, 2 in JavaScript, CSS and HTML. No tabs.
- Opening brace on the same line. One statement per line.
- Maximum line length about 120 characters.
- Remove unused imports. Do not reformat files you do not own.

## 9. Comments
Explain WHY, not the obvious WHAT.

Good:
```java
// Mark the slot as deleted instead of empty so linear probing still finds later keys.
```
Avoid:
```java
// increase i
i++;
```
Every public method of a data structure or engine class also carries its time complexity (see DATA_STRUCTURES.md).

## 10. Before Finishing a Task
- `mvn test` passes with no failures.
- The app starts (`mvn spring-boot:run`) and the screen you touched still works.
- Remove debug prints and commented-out code.
- Update the relevant .md file if you changed a contract or endpoint.
