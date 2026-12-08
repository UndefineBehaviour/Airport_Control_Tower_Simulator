// Emergency tab: declare with a category, see fuel warnings, active emergencies, history and counts.
const Emergency = {
  filled: false,

  init(run) {
    $('emg-declare').onclick = () => {
      const id = $('emg-id').value.trim();
      if (!id) { showError('Enter a flight ID first', 'action'); return; }
      run(() => api.emergency(id, $('emg-category').value));
    };
    $('emg-id').onkeydown = (e) => { if (e.key === 'Enter') $('emg-declare').click(); };
  },

  /** waiting: flights from the state, used to suggest IDs in the input box. */
  suggest(waiting) {
    $('emg-flights').replaceChildren(...waiting.map((f) => { const o = el('option'); o.value = f.id; return o; }));
  },

  buildCategories(categories) {
    const box = $('emg-categories');
    categories.forEach((c) => {
      const b = el('button', phaseLabel(c), 'chip-btn' + (c === $('emg-category').value ? ' on' : ''));
      b.type = 'button'; b.dataset.cat = c; b.setAttribute('role', 'radio');
      b.onclick = () => {
        $('emg-category').value = c;
        Array.from(box.children).forEach((x) => x.classList.toggle('on', x.dataset.cat === c));
      };
      box.append(b);
    });
  },

  update(data) {
    if (!this.filled) { this.filled = true; this.buildCategories(data.categories); }
    $('emg-counts').replaceChildren(...data.counts.map((c) => {
      const chip = el('span', c.label, 'chip' + (c.count ? ' hot' : ''));
      chip.append(el('b', c.count));
      return chip;
    }));

    $('emg-fuel').replaceChildren(...data.fuelWarnings.map((t) => {
      const tr = el('tr'), cell = el('td'), gauge = el('span', undefined, 'mini-gauge'), fill = el('span');
      fill.style.width = Math.min(100, t.fuelPercent * 2.5) + '%'; fill.style.background = fuelColor(t.fuelLevel);
      gauge.append(fill); cell.append(gauge, document.createTextNode(t.fuelPercent + '%'));
      tr.append(el('td', t.flightId, 'mono'), cell, el('td', phaseLabel(t.phase)));
      return tr;
    }));
    if (data.fuelWarnings.length === 0) $('emg-fuel').append(rowMessage('No fuel warnings', 3));

    $('emg-active').replaceChildren(...data.active.map((t) => {
      const tr = el('tr');
      tr.append(el('td', t.flightId, 'mono pri-EMERGENCY'), el('td', t.emergencyCategory || 'General'), el('td', phaseLabel(t.phase)), el('td', fmtTime(t.etaMinute), 'mono'));
      return tr;
    }));
    if (data.active.length === 0) $('emg-active').append(rowMessage('No active emergencies', 4));

    $('emg-history').replaceChildren(...data.history.map((h) => {
      const tr = el('tr', undefined, h.reverted ? 'dim' : '');
      tr.append(el('td', fmtTime(h.minute), 'mono'), el('td', h.flightId, 'mono'), el('td', phaseLabel(h.category)),
        el('td', h.autoDeclared ? 'Automatic (fuel)' : 'Controller'), el('td', h.previousPriority),
        el('td', h.fuelPercent + '%', 'mono'), el('td', h.reverted ? 'Undone' : 'Active'));
      return tr;
    }));
    $('emg-heap').replaceChildren(...data.heapOrder.map((f, i) => {
      const tr = el('tr', undefined, i === 0 ? 'next-row' : '');
      tr.append(el('td', i === 0 ? 'next' : i + 1, 'mono'), el('td', f.id, 'mono pri-' + f.priority), el('td', f.priority, 'pri-' + f.priority),
        el('td', f.fuelPercent + '%', 'mono'), el('td', fmtTime(f.scheduledTime), 'mono'), el('td', f.type));
      return tr;
    }));
    if (data.heapOrder.length === 0) $('emg-heap').append(rowMessage('No flights waiting', 6));
    if (data.history.length === 0) $('emg-history').append(rowMessage('No emergencies declared yet', 7));
  },
};

function rowMessage(text, cols) {
  const tr = el('tr', undefined, 'empty-row'), td = el('td', text);
  td.colSpan = cols;
  tr.append(td);
  return tr;
}
