// Runway rules tab: one control card per runway, with the runway graphic, a mode selector and actions.
const Runways = {
  /** run(fn) is supplied by app.js so every change goes through the same error handling. */
  render(state, run) {
    $('runway-control').replaceChildren(...state.runways.map((r) => {
      const card = el('section', undefined, 'card rwy-card');
      const head = el('div', undefined, 'card-head');
      const closed = !r.available;
      const pill = el('span', r.status === 'OPEN' ? 'Open' : r.status === 'MAINTENANCE' ? 'Closed \u00b7 maintenance' : 'Closed \u00b7 ' + r.unavailableMinutes + ' min left',
        'pill ' + (closed ? 'pill-bad' : r.free ? 'pill-ok' : 'pill-warn'));
      head.append(el('div', 'RWY-' + r.number, 'rwy-title'), pill);
      card.append(head);

      const wrap = el('div', undefined, 'runway runway-solo' + (r.free ? '' : ' busy') + (closed ? ' closed' : ''));
      wrap.append(runwayStrip(r));
      card.append(wrap);
      card.append(el('div', r.free ? (closed ? 'No flight can use this runway.' : 'Free, waiting for the next flight.')
        : 'In use: ' + r.flight.id + ', ' + r.minutesLeft + ' min left', 'hint'));

      card.append(el('label', 'Accepts', 'field-label'));
      const seg = el('div', undefined, 'seg');
      [['MIXED', 'Mixed'], ['ARRIVALS_ONLY', 'Arrivals'], ['DEPARTURES_ONLY', 'Departures']].forEach(([value, label]) => {
        const b = el('button', label, value === r.mode ? 'on' : '');
        b.type = 'button';
        b.onclick = () => { if (value !== r.mode) run(() => api.runwayMode(r.number, value)); };
        seg.append(b);
      });
      card.append(seg);

      const actions = el('div', undefined, 'actions');
      if (r.available) {
        const temp = el('button', 'Close 15 min', 'btn');
        temp.onclick = () => run(() => api.closeRunway(r.number, 'TEMPORARY', 15));
        const maint = el('button', 'Close for maintenance', 'btn btn-danger');
        maint.onclick = () => { if (confirm('Close RWY-' + r.number + ' for maintenance?')) run(() => api.closeRunway(r.number, 'MAINTENANCE')); };
        actions.append(temp, maint);
      } else {
        const open = el('button', 'Reopen runway', 'btn on');
        open.onclick = () => run(() => api.openRunway(r.number));
        actions.append(open);
      }
      card.append(actions);
      return card;
    }));
  },
};
