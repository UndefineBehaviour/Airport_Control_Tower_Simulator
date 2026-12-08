// Flights screen: add and random flights, search (hash table, binary and linear search), sorting with OUR four
// algorithms, the hash table view, and the flight table with filters. The selected flight can be cancelled or removed.
const Flights = {
  data: [], spec: null, sortKey: 'etaMinute', sortDir: 1, phasesFilled: false, formReady: false,
  home: '', hashOpen: false, selected: null,

  init() {
    ['flt-search', 'flt-type', 'flt-priority', 'flt-phase'].forEach((id) => {
      $(id).oninput = () => this.render();
      $(id).onchange = () => this.render();
    });
    document.querySelectorAll('#flt-table th').forEach((th) => {
      th.onclick = () => {
        const key = th.dataset.sort;
        this.clearSort();   // clicking a column header sorts in the browser instead
        if (this.sortKey === key) this.sortDir = -this.sortDir; else { this.sortKey = key; this.sortDir = 1; }
        this.render();
      };
    });
    $('add-submit').onclick = () => this.submitForm();
    $('add-random').onclick = () => run(() => api.addRandom());
    $('search-go').onclick = () => this.runSearch();
    $('search-q').onkeydown = (e) => { if (e.key === 'Enter') this.runSearch(); };
    $('sort-apply').onclick = () => { this.spec = { field: $('sort-field').value, algo: $('sort-algo').value }; run(() => null); };
    $('sort-clear').onclick = () => { this.clearSort(); run(() => null); };
    $('hash-toggle').onclick = () => { this.hashOpen = !this.hashOpen; run(() => null); };
    Details.empty($('flt-details'), 'Click a flight in the table to see its data.');
  },

  clearSort() {
    this.spec = null;
    $('sort-info').classList.add('hidden');
    $('sort-clear').classList.add('hidden');
  },

  /** Loads the table (in the server's sorted order when a sort is active), the hash table view and the form lists. */
  async refresh() {
    await this.prepareForm();
    if (this.spec) {
      const r = await api.sorted(this.spec.field, this.spec.algo);
      this.data = r.flights;
      const info = $('sort-info');
      info.textContent = 'Sorted by ' + r.field.toLowerCase() + ' with ' + r.algorithmLabel.toLowerCase() + ' (' + r.complexity + '): '
        + r.count + ' flights in ' + r.micros + ' \u00b5s.';
      info.classList.remove('hidden');
      $('sort-clear').classList.remove('hidden');
    } else {
      this.data = await api.flights();
    }
    if (this.hashOpen) await this.loadHash();
    this.renderHashToggle();
    this.fillPhases();
    this.render();
  },

  /** Fills the city list from the airport network the first time (the home city is the other end of every flight). */
  async prepareForm() {
    if (this.formReady) return;
    const g = await api.graph();
    this.home = g.homeCity;
    $('add-city').replaceChildren(...g.airports.filter((a) => a.city !== g.homeCity).map((a) => {
      const o = el('option', a.city); o.value = a.city; return o;
    }));
    this.formReady = true;
  },

  fillPhases() {
    if (this.phasesFilled) return;
    this.phasesFilled = true;
    ['EN_ROUTE', 'HOLDING', 'LANDING', 'LANDED', 'BOARDING', 'HOLDING_POINT', 'TAKEOFF', 'CLIMBING', 'DEPARTED', 'CANCELLED']
      .forEach((p) => { const o = el('option', phaseLabel(p)); o.value = p; $('flt-phase').append(o); });
  },

  submitForm() {
    const city = $('add-city').value;
    const arrival = $('add-type').value === 'ARRIVAL';
    const num = (id) => { const v = $(id).value.trim(); return v === '' ? null : Number(v); };
    const body = {
      flightId: $('add-id').value, airline: $('add-airline').value,
      origin: arrival ? city : this.home, destination: arrival ? this.home : city,
      type: $('add-type').value, priority: $('add-priority').value, fuelPercent: num('add-fuel'), scheduledTime: num('add-time'),
    };
    run(async () => {
      const r = await api.addFlight(body);
      $('add-id').value = '';
      return r;
    });
  },

  runSearch() {
    run(async () => {
      const r = await api.search($('search-mode').value, $('search-q').value);
      this.showSearch(r);
      return null;
    });
  },

  showSearch(r) {
    const box = $('search-result');
    box.classList.remove('hidden', 'found', 'missing');
    box.classList.add(r.found ? 'found' : 'missing');
    box.replaceChildren(el('div', r.found ? 'Found' : 'Not found', 'search-title'), el('div', r.explanation, 'muted small'));
    if (r.found) {
      const f = r.flight;
      const row = el('button', f.id + '  ' + f.airline + ', ' + f.origin + ' \u2192 ' + f.destination + ', ' + fmtTime(f.scheduledTime), 'btn search-hit');
      row.onclick = () => this.select(f.id);
      box.append(row);
    }
  },

  async loadHash() {
    const h = await api.hashTable();
    $('hash-info').replaceChildren(...[['Slots', h.capacity], ['Flights', h.size], ['Load factor', h.loadFactor]].map(([k, v]) => {
      const c = el('span', k, 'chip'); c.append(el('b', v)); return c;
    }));
    $('hash-dump').textContent = h.dump;
  },

  renderHashToggle() {
    $('hash-toggle').textContent = this.hashOpen ? 'Hide hash table' : 'Show hash table';
    $('hash-dump').classList.toggle('hidden', !this.hashOpen);
    if (!this.hashOpen) $('hash-info').replaceChildren();
  },

  filtered() {
    const q = $('flt-search').value.trim().toLowerCase();
    const type = $('flt-type').value, pri = $('flt-priority').value, phase = $('flt-phase').value;
    return this.data.filter((f) =>
      (!q || (f.flightId + ' ' + f.airline + ' ' + f.origin + ' ' + f.destination).toLowerCase().includes(q))
      && (!type || f.type === type) && (!pri || f.priority === pri) && (!phase || f.phase === phase));
  },

  render() {
    const rows = this.filtered();
    if (!this.spec) {   // without a server sort the browser sorts by the chosen column
      const key = this.sortKey, dir = this.sortDir;
      rows.sort((a, b) => {
        const x = a[key], y = b[key];
        return (typeof x === 'number' ? x - y : String(x).localeCompare(String(y))) * dir;
      });
    }
    $('flt-count').textContent = rows.length + ' of ' + this.data.length + ' flights';
    $('flt-body').replaceChildren(...rows.map((f) => {
      const tr = el('tr', undefined, 'clickable' + (f.flightId === this.selected ? ' selected' : ''));
      tr.append(el('td', f.flightId, 'mono pri-' + f.priority), el('td', f.airline), el('td', f.origin), el('td', f.destination),
        statusCell(phaseLabel(f.phase), phaseColor(f.phase)),
        el('td', f.altitudeFt > 0 ? f.altitudeFt.toLocaleString() + ' ft' : '-', 'mono'),
        statusCell(f.fuelPercent + '%', fuelColor(f.fuelLevel)),
        el('td', f.delayMinutes + ' min', 'mono'), el('td', fmtTime(f.etaMinute), 'mono'));
      tr.onclick = () => this.select(f.flightId);
      return tr;
    }));
    if (rows.length === 0) $('flt-body').append(rowMessage('No flights match', 9));
  },

  select(id) {
    this.selected = id;
    Details.show($('flt-details'), id, (box, t) => this.actions(box, t));
    this.render();
  },

  /** Cancel, remove or declare an emergency for the flight shown in the panel. */
  actions(container, t) {
    const done = t.status === 'CANCELLED' || t.status === 'COMPLETED';
    const row = el('div', undefined, 'actions');
    const cancel = el('button', 'Cancel flight', 'btn btn-danger');
    cancel.disabled = done;
    cancel.onclick = () => run(async () => { const r = await api.cancelFlight(t.flightId); this.select(t.flightId); return r; });
    const remove = el('button', 'Remove from registry', 'btn btn-danger');
    remove.onclick = () => {
      if (!confirm('Remove ' + t.flightId + ' from the registry? It is cancelled first.')) return;
      run(async () => {
        const r = await api.removeFlight(t.flightId);
        this.selected = null;
        Details.empty($('flt-details'), r.message);
        return r;
      });
    };
    const emergency = el('button', 'Declare emergency', 'btn');
    emergency.disabled = done || t.status === 'CLEARED';
    emergency.onclick = () => { $('emg-id').value = t.flightId; showTab('emergency'); };
    row.append(cancel, remove, emergency);
    container.append(row);
  },
};
