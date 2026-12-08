// Queues screen: six of our structures at work (circular queue, array queue, linked priority queue, linked deque,
// circular linked list, doubly linked list with a cursor).
const Queues = {
  run: null,

  setRun(run) { this.run = run; },

  head(box, title, structure, count) {
    const head = el('div', undefined, 'card-head');
    const left = el('div');
    left.append(el('h2', title), el('div', structure, 'muted small'));
    head.append(left);
    if (count !== undefined) head.append(el('span', count, 'pill pill-ok'));
    box.replaceChildren(head);
  },

  /** A numbered list of flights (first few only). */
  list(box, section, empty) {
    const ol = el('ol', undefined, 'qlist');
    section.flights.forEach((f, i) => {
      const li = el('li');
      li.append(el('span', i + 1, 'qnum'), flightChip(f), el('span', f.type.toLowerCase() + ', fuel ' + f.fuelPercent + '%, ' + fmtTime(f.scheduledTime), 'muted small'));
      ol.append(li);
    });
    if (section.flights.length === 0) ol.append(el('li', empty, 'muted'));
    if (section.total > section.flights.length) ol.append(el('li', '+ ' + (section.total - section.flights.length) + ' more', 'muted small'));
    box.append(ol);
  },

  update(v) {
    // landing holding pattern: a fixed number of slots, like the circular queue itself
    const landing = $('q-landing');
    this.head(landing, 'Landing holding pattern', v.landing.structure, v.landing.total + ' / ' + v.landingCapacity);
    const slots = el('div', undefined, 'q-slots');
    for (let i = 0; i < v.landingCapacity; i++) {
      const slot = el('div', undefined, 'q-slot' + (i < v.landing.flights.length ? ' filled' : ''));
      slot.append(i < v.landing.flights.length ? flightChip(v.landing.flights[i]) : el('span', 'free', 'muted small'));
      slots.append(slot);
    }
    landing.append(slots);
    landing.append(el('div', v.landingOverflow > 0
      ? v.landingOverflow + ' more arrival(s) are waiting outside the holding pattern.' : 'The holding pattern has room.', 'hint'));

    this.head($('q-takeoff'), v.takeoff.title, v.takeoff.structure, String(v.takeoff.total));
    this.list($('q-takeoff'), v.takeoff, 'No departures waiting.');

    this.head($('q-priority'), v.priority.title, v.priority.structure, String(v.priority.total));
    this.list($('q-priority'), v.priority, 'Nothing waiting.');

    this.head($('q-boarding'), v.boarding.title, v.boarding.structure, String(v.boarding.total));
    this.list($('q-boarding'), v.boarding, 'No aircraft at the gates.');

    // flight history: a doubly linked list with a cursor
    const hist = $('q-history'), h = v.history;
    this.head(hist, 'Flight history', 'Doubly linked list with a cursor', h.size + ' flights');
    const cur = el('div', undefined, 'history-current');
    if (h.current) {
      cur.append(flightChip(h.current), el('span', h.current.airline + ', ' + h.current.origin + ' \u2192 ' + h.current.destination, 'muted'));
    } else {
      cur.append(el('span', 'No flight has completed yet.', 'muted'));
    }
    const nav = el('div', undefined, 'actions');
    const back = el('button', '\u2190 Older', 'btn');
    back.disabled = !h.hasPrevious;
    back.onclick = () => this.run(async () => { const r = await api.historyBack(); this.update(r); return null; });
    const fwd = el('button', 'Newer \u2192', 'btn');
    fwd.disabled = !h.hasNext;
    fwd.onclick = () => this.run(async () => { const r = await api.historyForward(); this.update(r); return null; });
    nav.append(back, el('span', h.size === 0 ? '' : 'Flight ' + h.position + ' of ' + h.size, 'muted'), fwd);
    hist.append(cur, nav);

    // runway rotation: a circular linked list
    const rot = $('q-rotation');
    this.head(rot, 'Runway rotation', 'Circular linked list');
    rot.append(el('div', 'RWY-' + v.nextRunway, 'rotation-value'), el('div', 'is next in the rotation', 'muted'));
  },
};
