// Flight details panel, shared by the radar and the flight table. Data comes from GET /api/flights/{id},
// which looks the flight up in our hash table.
const Details = {
  empty(container, message) {
    const box = el('div', undefined, 'details-empty');
    box.append(el('span', '\u2708', 'glyph'), el('div', message || 'Select an aircraft on the radar or a row in the Flights tab.'));
    container.replaceChildren(el('h2', 'Flight data'), box);
  },

  cell(label, value, extra) {
    const c = el('div', undefined, 'cell' + (extra ? ' ' + extra : ''));
    c.append(el('div', label, 'cell-label'), el('div', value, 'cell-value'));
    return c;
  },

  /** actions: optional function(container, telemetry) that adds buttons under the data. */
  render(container, detail, actions) {
    const t = detail.telemetry;
    container.replaceChildren(el('h2', 'Flight data'));

    const top = el('div', undefined, 'detail-top');
    const left = el('div');
    left.append(el('div', t.flightId, 'detail-id'), el('div', t.origin + ' \u2192 ' + t.destination, 'detail-route'), el('div', t.airline, 'muted small'));
    const badges = el('div', undefined, 'badges');
    badges.append(el('span', t.priority, 'badge pri-' + t.priority));
    if (t.emergencyCategory) badges.append(el('span', t.emergencyCategory, 'badge pri-EMERGENCY'));
    top.append(left, badges);
    container.append(top);

    const chip = el('div', undefined, 'phase-chip');
    const dot = el('span', '', 'dot');
    dot.style.background = phaseColor(t.phase); dot.style.color = phaseColor(t.phase);
    chip.append(dot, document.createTextNode(' ' + phaseLabel(t.phase)));
    container.append(chip);

    const grid = el('div', undefined, 'detail-grid');
    grid.append(
      this.cell('Altitude', t.altitudeFt > 0 ? t.altitudeFt.toLocaleString() + ' ft' : 'Ground'),
      this.cell('Ground speed', t.groundSpeedKt + ' kt'),
      this.cell('Heading', t.headingDeg + '\u00b0'),
      this.cell('Runway', t.runwayNumber ? 'RWY-' + t.runwayNumber : 'none'),
      this.cell('Scheduled', fmtTime(t.scheduledTime)),
      this.cell('Est. ' + (t.type === 'ARRIVAL' ? 'landing' : 'departure'), fmtTime(t.etaMinute) + (t.minutesToEta > 0 ? ' (in ' + t.minutesToEta + 'm)' : '')),
      this.cell('Delay now', t.delayMinutes + ' min'),
      this.cell('Predicted delay', t.predictedDelayMinutes + ' min'),
    );
    const fuel = this.cell('Fuel', t.fuelPercent + '% \u00b7 ' + t.fuelLevel.toLowerCase(), 'wide');
    const gauge = el('div', undefined, 'gauge');
    const fill = el('div');
    fill.style.width = Math.max(0, Math.min(100, t.fuelPercent)) + '%';
    fill.style.background = fuelColor(t.fuelLevel); fill.style.color = fuelColor(t.fuelLevel);
    gauge.append(fill); fuel.append(gauge);
    grid.append(fuel);
    container.append(grid);

    if (t.fuelLevel !== 'NORMAL') container.append(el('div', 'Fuel ' + t.fuelLevel.toLowerCase() + ' warning', 'warn-line'));
    if (detail.hashLookup) {
      container.append(el('h3', 'Hash table lookup'), el('pre', detail.hashLookup, 'lookup'));
    }
    if (actions) actions(container, t);
  },

  /** Fetch and show one flight; shows the server's message if the flight does not exist. */
  async show(container, flightId, actions) {
    try {
      this.render(container, await api.flight(flightId), actions);
    } catch (e) {
      this.empty(container, e.message);
    }
  },
};
