// Schedule timeline: one row per runway, flight blocks along the time axis, conflicts in red.
const Timeline = {
  data: null, blocks: [],

  init() {
    const canvas = $('tl-canvas');
    canvas.addEventListener('mousemove', (e) => this.hover(e));
    canvas.addEventListener('mouseleave', () => $('tl-tip').classList.add('hidden'));
    window.addEventListener('resize', () => { if (this.data && !$('tab-schedule').classList.contains('hidden')) this.draw(); });
    const legend = $('tl-legend');
    [['Arrival', COLORS.accent], ['Departure', COLORS.ok], ['Emergency', COLORS.danger], ['VIP', COLORS.vip],
      ['Conflict', '#ff2d55'], ['Closed runway', '#3a4660']].forEach(([label, color]) => {
      const item = el('span', undefined, 'legend-item');
      const sw = el('span', '', 'swatch'); sw.style.background = color; sw.style.boxShadow = '0 0 8px ' + color;
      item.append(sw, document.createTextNode(label));
      legend.append(item);
    });
  },

  update(data) {
    this.data = data;
    this.draw();
    $('tl-summary').textContent = 'Now ' + fmtTime(data.clockMinutes) + '  \u00b7  average predicted delay ' + data.averagePredictedDelay + ' min';

    $('tl-conflicts').replaceChildren(...data.conflicts.map((c) => {
      const text = c.kind === 'NO_RUNWAY'
        ? 'No open runway accepts ' + c.pool.toLowerCase() + ' traffic: ' + c.flightIds.join(', ')
        : c.demand + ' ' + (c.pool === 'ALL' ? '' : c.pool.toLowerCase() + ' ') + 'flights want a runway between ' + fmtTime(c.startMinute)
          + ' and ' + fmtTime(c.endMinute) + ' but only ' + c.capacity + ' can take them: ' + c.flightIds.join(', ');
      return el('li', text, 'alert');
    }));
    if (data.conflicts.length === 0) $('tl-conflicts').append(el('li', 'No conflicts in the current schedule', 'muted'));
    $('tl-unassigned').replaceChildren(...data.unassigned.map((s) => el('li', s.flightId + ' (' + s.type.toLowerCase() + ')')));
    if (data.unassigned.length === 0) $('tl-unassigned').append(el('li', 'Every waiting flight has a runway slot', 'muted'));
  },

  draw() {
    const d = this.data;
    const canvas = $('tl-canvas');
    const rowH = 64, top = 34, left = 96;
    canvas.style.height = (top + d.rows.length * rowH + 10) + 'px';
    const { ctx, w, h } = fitCanvas(canvas, top + d.rows.length * rowH + 10);
    ctx.clearRect(0, 0, w, h);
    const span = Math.max(1, d.windowEnd - d.windowStart);
    const xAt = (m) => left + ((m - d.windowStart) / span) * (w - left - 12);
    this.blocks = [];

    // time axis
    ctx.font = '11px ui-monospace, Consolas, monospace'; ctx.textAlign = 'center'; ctx.lineWidth = 1;
    const step = span > 60 ? 10 : 5;
    for (let m = Math.ceil(d.windowStart / step) * step; m <= d.windowEnd; m += step) {
      ctx.strokeStyle = COLORS.grid; ctx.beginPath(); ctx.moveTo(xAt(m), top - 6); ctx.lineTo(xAt(m), h - 4); ctx.stroke();
      ctx.fillStyle = COLORS.muted; ctx.fillText('T+' + m, xAt(m), 16);
    }

    // conflict bands behind the rows
    d.conflicts.forEach((c) => {
      if (c.kind !== 'OVERLOAD') return;
      ctx.fillStyle = 'rgba(255,45,85,0.13)';
      ctx.fillRect(xAt(c.startMinute), top - 6, Math.max(4, xAt(c.endMinute) - xAt(c.startMinute)), h - top + 2);
    });

    d.rows.forEach((row, i) => {
      const y = top + i * rowH;
      ctx.fillStyle = 'rgba(4,9,18,0.55)'; roundRect(ctx, left, y, w - left - 12, rowH - 10, 10); ctx.fill();
      ctx.strokeStyle = COLORS.line; ctx.stroke();
      ctx.fillStyle = COLORS.text; ctx.textAlign = 'left'; ctx.font = '800 14px ui-monospace, Consolas, monospace';
      ctx.fillText('RWY-' + row.runway, 6, y + 24);
      ctx.fillStyle = COLORS.muted; ctx.font = '11px sans-serif';
      ctx.fillText(row.mode === 'ARRIVALS_ONLY' ? 'arrivals only' : row.mode === 'DEPARTURES_ONLY' ? 'departures only' : 'mixed', 6, y + 40);

      if (row.status !== 'OPEN') {   // hatch the closed period
        const until = row.status === 'MAINTENANCE' ? d.windowEnd : Math.min(d.windowEnd, d.clockMinutes + row.unavailableMinutes);
        ctx.save(); roundRect(ctx, left, y, w - left - 12, rowH - 10, 10); ctx.clip();
        ctx.fillStyle = 'rgba(58,70,96,0.6)'; ctx.fillRect(xAt(d.clockMinutes), y, Math.max(0, xAt(until) - xAt(d.clockMinutes)), rowH - 10);
        ctx.restore();
        ctx.fillStyle = '#ffb3c0'; ctx.font = '600 11px sans-serif';
        ctx.fillText(row.status === 'MAINTENANCE' ? 'closed for maintenance' : 'closed, ' + row.unavailableMinutes + ' min', xAt(d.clockMinutes) + 8, y + 33);
      }

      row.slots.forEach((s) => {
        const x0 = xAt(Math.max(s.startMinute, d.windowStart)), x1 = xAt(Math.min(s.endMinute, d.windowEnd));
        const bw = Math.max(8, x1 - x0), by = y + 8, bh = rowH - 26;
        const color = s.priority === 'EMERGENCY' ? COLORS.danger : s.priority === 'VIP' ? COLORS.vip : s.type === 'ARRIVAL' ? COLORS.accent : COLORS.ok;
        ctx.save();
        ctx.shadowColor = s.conflict ? '#ff2d55' : color; ctx.shadowBlur = s.conflict ? 16 : 8;
        ctx.fillStyle = color; ctx.globalAlpha = s.current ? 1 : 0.88;
        roundRect(ctx, x0, by, bw, bh, 6); ctx.fill();
        ctx.restore();
        if (s.predictedDelay > 0 && !s.current) { ctx.fillStyle = COLORS.warn; roundRect(ctx, x0 + 2, by + bh - 5, Math.max(2, bw - 4), 3, 1.5); ctx.fill(); }
        if (s.conflict) { ctx.strokeStyle = '#ff2d55'; ctx.lineWidth = 2; roundRect(ctx, x0, by, bw, bh, 6); ctx.stroke(); ctx.lineWidth = 1; }
        if (s.current) { ctx.strokeStyle = '#ffffff'; ctx.lineWidth = 1.5; roundRect(ctx, x0, by, bw, bh, 6); ctx.stroke(); ctx.lineWidth = 1; }
        if (bw > 46) { ctx.fillStyle = '#04101c'; ctx.font = '700 10.5px ui-monospace, Consolas, monospace'; ctx.textAlign = 'left'; ctx.fillText(s.flightId, x0 + 6, by + 18); }
        this.blocks.push({ x: x0, y: by, w: bw, h: bh, slot: s });
      });
    });

    // now line
    ctx.save(); ctx.shadowColor = '#ff2d55'; ctx.shadowBlur = 10; ctx.strokeStyle = '#ff2d55'; ctx.lineWidth = 2;
    ctx.beginPath(); ctx.moveTo(xAt(d.clockMinutes), top - 10); ctx.lineTo(xAt(d.clockMinutes), h - 4); ctx.stroke(); ctx.restore();
    ctx.fillStyle = '#ff2d55'; ctx.font = '700 10px ui-monospace, Consolas, monospace'; ctx.textAlign = 'center';
    ctx.fillText('NOW', xAt(d.clockMinutes), top - 14);
  },

  hover(e) {
    const rect = $('tl-canvas').getBoundingClientRect();
    const x = e.clientX - rect.left, y = e.clientY - rect.top;
    const hit = this.blocks.find((b) => x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h);
    const tip = $('tl-tip');
    if (!hit) { tip.classList.add('hidden'); return; }
    const s = hit.slot;
    tip.textContent = s.flightId + ' (' + s.type.toLowerCase() + ', ' + s.priority.toLowerCase() + ')  scheduled ' + fmtTime(s.scheduledTime)
      + ', runway ' + fmtTime(s.startMinute) + ' to ' + fmtTime(s.endMinute)
      + (s.current ? ', on the runway now' : ', predicted delay ' + s.predictedDelay + ' min') + (s.conflict ? ' - CONFLICT' : '');
    tip.style.left = Math.max(0, Math.min(x + 14, rect.width - 300)) + 'px';
    tip.style.top = (y + 16) + 'px';
    tip.classList.remove('hidden');
  },
};
