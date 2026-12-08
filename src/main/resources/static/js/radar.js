// Radar screen: zoom, pan, click to select, smooth movement, rotating sweep. World coordinates are -1..1 with the
// home airport at (0,0); the server sends them, we only draw.
const Radar = {
  canvas: null, flights: [], marks: [], home: 'Home', selected: null,
  zoom: 1, panX: 0, panY: 0, sweep: 0, drag: null, shown: {}, trails: {}, started: false,

  init() {
    this.canvas = $('radar-canvas');
    this.canvas.addEventListener('wheel', (e) => { e.preventDefault(); this.zoomAt(e.deltaY < 0 ? 1.15 : 1 / 1.15, e); });
    this.canvas.addEventListener('mousedown', (e) => { this.drag = { x: e.clientX, y: e.clientY, moved: false }; });
    window.addEventListener('mousemove', (e) => this.onMove(e));
    window.addEventListener('mouseup', (e) => this.onUp(e));
    $('radar-zoom-in').onclick = () => this.zoomAt(1.3);
    $('radar-zoom-out').onclick = () => this.zoomAt(1 / 1.3);
    $('radar-reset').onclick = () => { this.zoom = 1; this.panX = 0; this.panY = 0; };
    $('radar-search').onkeydown = (e) => { if (e.key === 'Enter') this.select($('radar-search').value.trim().toUpperCase()); };
    window.addEventListener('resize', () => { if (this.visible()) this.draw(performance.now()); });

    const legend = $('radar-legend');
    [['Emergency', COLORS.danger], ['VIP', COLORS.vip], ['Normal', COLORS.accent], ['Cargo', COLORS.muted]].forEach(([label, color]) => {
      const item = el('span', undefined, 'legend-item');
      const sw = el('span', '', 'swatch'); sw.style.background = color; sw.style.boxShadow = '0 0 8px ' + color;
      item.append(sw, document.createTextNode(label));
      legend.append(item);
    });
    Details.empty($('flight-details'));
  },

  visible() { return !$('tab-radar').classList.contains('hidden'); },

  /** New data from the server: remember where each aircraft should be; the animation eases towards it. */
  update(data) {
    this.home = data.homeCity;
    this.marks = data.marks;
    this.flights = data.flights;
    const seen = {};
    data.flights.forEach((f) => {
      seen[f.flightId] = true;
      const cur = this.shown[f.flightId];
      if (!cur) {
        this.shown[f.flightId] = { x: f.radarX, y: f.radarY, tx: f.radarX, ty: f.radarY };
        this.trails[f.flightId] = [];
      } else {
        cur.tx = f.radarX; cur.ty = f.radarY;
        const trail = this.trails[f.flightId];
        trail.push({ x: cur.x, y: cur.y });
        if (trail.length > 8) trail.shift();
      }
    });
    Object.keys(this.shown).forEach((id) => { if (!seen[id]) { delete this.shown[id]; delete this.trails[id]; } });
    $('radar-count').textContent = data.flights.length + ' aircraft';
    if (!this.started) { this.started = true; requestAnimationFrame((t) => this.loop(t)); }
    if (this.selected) this.refreshDetails();
  },

  loop(now) {
    if (this.visible()) this.draw(now);
    requestAnimationFrame((t) => this.loop(t));
  },

  geometry(w, h) {
    const R = (Math.min(w, h) / 2) * 0.86;
    return { cx: w / 2 + this.panX, cy: h / 2 + this.panY, R: R * this.zoom };
  },

  zoomAt(factor, evt) {
    const next = Math.max(0.6, Math.min(8, this.zoom * factor));
    const real = next / this.zoom;
    if (evt) {
      const rect = this.canvas.getBoundingClientRect();
      const mx = evt.clientX - rect.left - rect.width / 2, my = evt.clientY - rect.top - rect.height / 2;
      this.panX = mx - (mx - this.panX) * real;
      this.panY = my - (my - this.panY) * real;
    } else {
      this.panX *= real; this.panY *= real;
    }
    this.zoom = next;
  },

  onMove(e) {
    if (!this.drag) return;
    const dx = e.clientX - this.drag.x, dy = e.clientY - this.drag.y;
    if (Math.abs(dx) + Math.abs(dy) > 3) this.drag.moved = true;
    this.panX += dx; this.panY += dy;
    this.drag.x = e.clientX; this.drag.y = e.clientY;
  },

  onUp(e) {
    const d = this.drag;
    this.drag = null;
    if (!d || d.moved) return;
    const rect = this.canvas.getBoundingClientRect();
    const g = this.geometry(rect.width, rect.height);
    const mx = e.clientX - rect.left, my = e.clientY - rect.top;
    let best = null, bestDist = 18;
    this.flights.forEach((f) => {
      const p = this.shown[f.flightId];
      if (!p) return;
      const dist = Math.hypot(g.cx + p.x * g.R - mx, g.cy + p.y * g.R - my);
      if (dist < bestDist) { best = f.flightId; bestDist = dist; }
    });
    if (best) this.select(best);
  },

  select(id) {
    if (!id) return;
    this.selected = id;
    this.refreshDetails();
  },

  refreshDetails() {
    Details.show($('flight-details'), this.selected);
  },

  draw(now) {
    const { ctx, w, h } = fitCanvas(this.canvas, 560);
    const g = this.geometry(w, h);
    ctx.clearRect(0, 0, w, h);

    // range rings with glow, minute labels and cross hair
    ctx.lineWidth = 1; ctx.font = '10px ui-monospace, Consolas, monospace'; ctx.textAlign = 'left';
    [0.25, 0.5, 0.75, 1].forEach((f, i) => {
      ctx.strokeStyle = i === 3 ? 'rgba(34,211,238,0.38)' : 'rgba(34,211,238,0.16)';
      ctx.beginPath(); ctx.arc(g.cx, g.cy, g.R * f, 0, Math.PI * 2); ctx.stroke();
      ctx.fillStyle = COLORS.muted; ctx.fillText(Math.round(f * 45) + ' min', g.cx + 5, g.cy - g.R * f + 12);
    });
    ctx.strokeStyle = 'rgba(34,211,238,0.12)';
    ctx.beginPath(); ctx.moveTo(g.cx - g.R, g.cy); ctx.lineTo(g.cx + g.R, g.cy); ctx.moveTo(g.cx, g.cy - g.R); ctx.lineTo(g.cx, g.cy + g.R); ctx.stroke();
    for (let a = 0; a < 360; a += 30) {   // compass ticks on the outer ring
      const rad = ((a - 90) * Math.PI) / 180;
      ctx.beginPath(); ctx.moveTo(g.cx + Math.cos(rad) * g.R, g.cy + Math.sin(rad) * g.R);
      ctx.lineTo(g.cx + Math.cos(rad) * (g.R - 7), g.cy + Math.sin(rad) * (g.R - 7)); ctx.stroke();
    }

    // sweep
    this.sweep = (now / 2600) * Math.PI * 2;
    ctx.save(); ctx.translate(g.cx, g.cy); ctx.rotate(this.sweep);
    const grad = ctx.createLinearGradient(0, 0, g.R, 0);
    grad.addColorStop(0, 'rgba(52,245,161,0.30)'); grad.addColorStop(1, 'rgba(52,245,161,0)');
    ctx.fillStyle = grad; ctx.beginPath(); ctx.moveTo(0, 0); ctx.arc(0, 0, g.R, -0.5, 0); ctx.closePath(); ctx.fill();
    ctx.strokeStyle = 'rgba(52,245,161,0.75)'; ctx.beginPath(); ctx.moveTo(0, 0); ctx.lineTo(g.R, 0); ctx.stroke();
    ctx.restore();

    // city marks on the rim
    ctx.fillStyle = COLORS.text2; ctx.font = '600 11px ui-monospace, Consolas, monospace'; ctx.textAlign = 'center';
    this.marks.forEach((m) => ctx.fillText(m.code, g.cx + m.x * g.R * 1.06, g.cy + m.y * g.R * 1.06 + 4));

    // home airport
    ctx.save(); ctx.shadowColor = COLORS.ok; ctx.shadowBlur = 14; ctx.fillStyle = COLORS.ok;
    roundRect(ctx, g.cx - 5, g.cy - 5, 10, 10, 2); ctx.fill(); ctx.restore();
    ctx.fillStyle = COLORS.text; ctx.font = '600 11px sans-serif'; ctx.textAlign = 'left'; ctx.fillText(this.home, g.cx + 11, g.cy + 17);

    // aircraft
    this.flights.forEach((f) => {
      const p = this.shown[f.flightId];
      if (!p) return;
      p.x += (p.tx - p.x) * 0.08; p.y += (p.ty - p.y) * 0.08;   // smooth movement
      const sx = g.cx + p.x * g.R, sy = g.cy + p.y * g.R;
      const color = priorityColor(f.priority);

      const trail = this.trails[f.flightId] || [];
      ctx.strokeStyle = color; ctx.globalAlpha = 0.3; ctx.lineWidth = 2; ctx.beginPath();
      trail.forEach((t, i) => { const tx = g.cx + t.x * g.R, ty = g.cy + t.y * g.R; if (i === 0) ctx.moveTo(tx, ty); else ctx.lineTo(tx, ty); });
      ctx.lineTo(sx, sy); ctx.stroke(); ctx.globalAlpha = 1; ctx.lineWidth = 1;

      ctx.save(); ctx.translate(sx, sy); ctx.rotate((f.headingDeg * Math.PI) / 180);
      ctx.shadowColor = color; ctx.shadowBlur = 12; ctx.fillStyle = color;
      ctx.beginPath(); ctx.moveTo(0, -8); ctx.lineTo(5.5, 7); ctx.lineTo(0, 3.5); ctx.lineTo(-5.5, 7); ctx.closePath(); ctx.fill();
      ctx.restore();

      if (f.priority === 'EMERGENCY') {
        ctx.strokeStyle = COLORS.danger; ctx.globalAlpha = 0.5 + 0.4 * Math.sin(now / 220);
        ctx.beginPath(); ctx.arc(sx, sy, 11 + 4 * Math.sin(now / 220), 0, Math.PI * 2); ctx.stroke(); ctx.globalAlpha = 1;
      }
      if (f.flightId === this.selected) {   // selection reticle
        ctx.strokeStyle = '#ffffff'; ctx.lineWidth = 1.5; const s = 15, l = 6;
        [[-1, -1], [1, -1], [1, 1], [-1, 1]].forEach(([dx, dy]) => {
          ctx.beginPath(); ctx.moveTo(sx + dx * s, sy + dy * (s - l)); ctx.lineTo(sx + dx * s, sy + dy * s); ctx.lineTo(sx + dx * (s - l), sy + dy * s); ctx.stroke();
        });
        ctx.lineWidth = 1;
      }
      if (this.zoom >= 1 || f.flightId === this.selected) {   // label tag
        const alt = f.altitudeFt > 0 ? f.altitudeFt.toLocaleString() + ' ft' : 'GND';
        ctx.font = '600 10.5px ui-monospace, Consolas, monospace';
        const tw = Math.max(ctx.measureText(f.flightId).width, ctx.measureText(alt).width) + 12;
        ctx.fillStyle = 'rgba(6,12,22,0.8)'; roundRect(ctx, sx + 12, sy - 14, tw, 28, 5); ctx.fill();
        ctx.strokeStyle = color; ctx.globalAlpha = 0.5; ctx.stroke(); ctx.globalAlpha = 1;
        ctx.fillStyle = COLORS.text; ctx.textAlign = 'left'; ctx.fillText(f.flightId, sx + 18, sy - 2);
        ctx.fillStyle = COLORS.muted; ctx.fillText(alt, sx + 18, sy + 10);
      }
    });
  },
};
