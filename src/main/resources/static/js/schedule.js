// Schedule screen, binary search tree part: walk the tree in-order, pre-order or post-order.
const Schedule = {
  order: 'INORDER',

  init() {
    Array.from($('bst-seg').children).forEach((b) => {
      b.onclick = () => { this.order = b.dataset.order; run(() => null); };
    });
  },

  update(v) {
    Array.from($('bst-seg').children).forEach((b) => b.classList.toggle('on', b.dataset.order === v.order));
    $('bst-label').textContent = v.orderLabel;
    $('bst-summary').replaceChildren(
      tile('Flights in the tree', v.count, 'cyan'),
      tile('Earliest', v.smallest ? v.smallest.id + ' at ' + fmtTime(v.smallest.scheduledTime) : 'none', 'green'),
      tile('Latest', v.largest ? v.largest.id + ' at ' + fmtTime(v.largest.scheduledTime) : 'none', 'amber'));
    $('bst-body').replaceChildren(...v.flights.map((f, i) => {
      const tr = el('tr');
      tr.append(el('td', i + 1, 'mono'), el('td', f.id, 'mono pri-' + f.priority), el('td', fmtTime(f.scheduledTime), 'mono'),
        el('td', f.type), el('td', f.priority, 'pri-' + f.priority), el('td', f.fuelPercent + '%', 'mono'));
      return tr;
    }));
    if (v.flights.length === 0) $('bst-body').append(rowMessage('The tree is empty', 6));
  },
};
