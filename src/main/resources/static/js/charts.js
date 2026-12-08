// Tiny canvas chart library (no external dependency, works offline). Each function clears and redraws one canvas.
const Charts = {
  palette: ['#22d3ee', '#34f5a1', '#ffc24d', '#ff5470', '#b58cff', '#5aa2ff'],

  doughnut(canvas, items) {
    const { ctx, w, h } = fitCanvas(canvas, 270);
    ctx.clearRect(0, 0, w, h);
    const total = items.reduce((s, i) => s + i.value, 0);
    const r = Math.min(h / 2 - 16, w * 0.28), cx = Math.min(w * 0.36, r + 28), cy = h / 2;
    ctx.lineCap = 'butt';
    if (total === 0) {
      ctx.strokeStyle = COLORS.line; ctx.lineWidth = r * 0.3;
      ctx.beginPath(); ctx.arc(cx, cy, r * 0.82, 0, Math.PI * 2); ctx.stroke();
      ctx.fillStyle = COLORS.muted; ctx.font = '13px sans-serif'; ctx.textAlign = 'center';
      ctx.fillText('No data yet', cx, cy + 4);
    } else {
      let start = -Math.PI / 2;
      items.forEach((item, i) => {
        const color = item.color || Charts.palette[i % Charts.palette.length];
        const angle = (item.value / total) * Math.PI * 2;
        if (angle > 0) {
          ctx.save(); ctx.shadowColor = color; ctx.shadowBlur = 14;
          ctx.strokeStyle = color; ctx.lineWidth = r * 0.3;
          ctx.beginPath(); ctx.arc(cx, cy, r * 0.82, start + 0.015, start + angle - 0.015); ctx.stroke();
          ctx.restore();
        }
        start += angle;
      });
      ctx.fillStyle = COLORS.text; ctx.font = '700 26px ui-monospace, Consolas, monospace'; ctx.textAlign = 'center';
      ctx.fillText(String(total), cx, cy + 6);
      ctx.fillStyle = COLORS.muted; ctx.font = '11px sans-serif'; ctx.fillText('FLIGHTS', cx, cy + 24);
    }
    ctx.textAlign = 'left'; ctx.font = '13px sans-serif';
    items.forEach((item, i) => {
      const color = item.color || Charts.palette[i % Charts.palette.length];
      const y = cy - items.length * 13 + i * 26 + 12, x = cx + r + 30;
      ctx.fillStyle = color; roundRect(ctx, x, y - 9, 12, 12, 3); ctx.fill();
      ctx.fillStyle = COLORS.text2; ctx.fillText(item.label, x + 20, y + 1);
      ctx.fillStyle = COLORS.text; ctx.textAlign = 'right'; ctx.fillText(String(item.value), x + 150, y + 1); ctx.textAlign = 'left';
    });
  },

  /** series: [{label, color, values[]}]; xs: x labels (numbers or strings), same length as values. */
  line(canvas, xs, series, opts) {
    opts = opts || {};
    const { ctx, w, h } = fitCanvas(canvas, 270);
    ctx.clearRect(0, 0, w, h);
    const pad = { l: 40, r: 14, t: 28, b: 28 };
    const pw = w - pad.l - pad.r, ph = h - pad.t - pad.b;
    let max = opts.max || 0;
    series.forEach((s) => s.values.forEach((v) => { if (v > max) max = v; }));
    max = niceMax(max || 1);
    ctx.font = '11px ui-monospace, Consolas, monospace'; ctx.textAlign = 'right'; ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
      const y = pad.t + ph - (ph * i) / 4;
      ctx.strokeStyle = COLORS.grid; ctx.beginPath(); ctx.moveTo(pad.l, y); ctx.lineTo(w - pad.r, y); ctx.stroke();
      ctx.fillStyle = COLORS.muted; ctx.fillText(String(Math.round((max * i) / 4 * 10) / 10), pad.l - 8, y + 4);
    }
    series.forEach((s, si) => {   // legend
      const color = s.color || Charts.palette[si % Charts.palette.length];
      ctx.fillStyle = color; ctx.beginPath(); ctx.arc(pad.l + si * 118 + 4, 12, 4, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = COLORS.text2; ctx.textAlign = 'left'; ctx.font = '12px sans-serif'; ctx.fillText(s.label, pad.l + si * 118 + 14, 16);
    });
    if (xs.length === 0) {
      ctx.fillStyle = COLORS.muted; ctx.textAlign = 'center'; ctx.font = '13px sans-serif';
      ctx.fillText('No data yet. Press Tick or Auto run.', w / 2, h / 2);
      return;
    }
    const xAt = (i) => pad.l + (xs.length === 1 ? pw / 2 : (pw * i) / (xs.length - 1));
    const yAt = (v) => pad.t + ph - (ph * v) / max;
    ctx.textAlign = 'center'; ctx.fillStyle = COLORS.muted; ctx.font = '11px ui-monospace, Consolas, monospace';
    [0, Math.floor((xs.length - 1) / 2), xs.length - 1].forEach((i) => ctx.fillText('T+' + xs[i], xAt(i), h - 8));
    series.forEach((s, si) => {
      const color = s.color || Charts.palette[si % Charts.palette.length];
      if (si === 0 && xs.length > 1) {   // soft area under the first series
        const grad = ctx.createLinearGradient(0, pad.t, 0, pad.t + ph);
        grad.addColorStop(0, color + '44'); grad.addColorStop(1, color + '00');
        ctx.fillStyle = grad; ctx.beginPath(); ctx.moveTo(xAt(0), pad.t + ph);
        s.values.forEach((v, i) => ctx.lineTo(xAt(i), yAt(v)));
        ctx.lineTo(xAt(s.values.length - 1), pad.t + ph); ctx.closePath(); ctx.fill();
      }
      ctx.save(); ctx.shadowColor = color; ctx.shadowBlur = 8; ctx.strokeStyle = color; ctx.lineWidth = 2; ctx.lineJoin = 'round'; ctx.beginPath();
      s.values.forEach((v, i) => { if (i === 0) ctx.moveTo(xAt(i), yAt(v)); else ctx.lineTo(xAt(i), yAt(v)); });
      ctx.stroke(); ctx.restore();
      const last = s.values.length - 1;   // end point marker
      ctx.fillStyle = color; ctx.beginPath(); ctx.arc(xAt(last), yAt(s.values[last]), 3.5, 0, Math.PI * 2); ctx.fill();
    });
  },

  /** items: [{label, value, color}]; opts.max fixes the top of the scale (for percentages). */
  bar(canvas, items, opts) {
    opts = opts || {};
    const { ctx, w, h } = fitCanvas(canvas, 270);
    ctx.clearRect(0, 0, w, h);
    const pad = { l: 40, r: 14, t: 22, b: 40 };
    const pw = w - pad.l - pad.r, ph = h - pad.t - pad.b;
    const max = opts.max || niceMax(Math.max(1, ...items.map((i) => i.value)));
    ctx.font = '11px ui-monospace, Consolas, monospace'; ctx.textAlign = 'right';
    for (let i = 0; i <= 4; i++) {
      const y = pad.t + ph - (ph * i) / 4;
      ctx.strokeStyle = COLORS.grid; ctx.lineWidth = 1; ctx.beginPath(); ctx.moveTo(pad.l, y); ctx.lineTo(w - pad.r, y); ctx.stroke();
      ctx.fillStyle = COLORS.muted; ctx.fillText(String(Math.round((max * i) / 4 * 10) / 10), pad.l - 8, y + 4);
    }
    const slot = pw / Math.max(1, items.length), bw = Math.min(48, slot * 0.58);
    items.forEach((item, i) => {
      const color = item.color || Charts.palette[i % Charts.palette.length];
      const x = pad.l + slot * i + (slot - bw) / 2;
      const bh = Math.max(2, (ph * Math.min(item.value, max)) / max);
      const grad = ctx.createLinearGradient(0, pad.t + ph - bh, 0, pad.t + ph);
      grad.addColorStop(0, color); grad.addColorStop(1, color + '55');
      ctx.save(); ctx.shadowColor = color; ctx.shadowBlur = 10; ctx.fillStyle = grad;
      roundRect(ctx, x, pad.t + ph - bh, bw, bh, 5); ctx.fill(); ctx.restore();
      ctx.fillStyle = COLORS.text; ctx.textAlign = 'center'; ctx.font = '600 11px ui-monospace, Consolas, monospace';
      ctx.fillText(String(item.value), x + bw / 2, pad.t + ph - bh - 6);
      ctx.fillStyle = COLORS.muted; ctx.font = '11px sans-serif';
      ctx.fillText(item.label.length > 10 ? item.label.slice(0, 9) + '.' : item.label, x + bw / 2, h - 18);
    });
  },
};

/** Round a maximum up to 1, 2, 5 or 10 times a power of ten so the axis looks tidy. */
function niceMax(v) {
  const pow = Math.pow(10, Math.floor(Math.log10(v)));
  const n = v / pow;
  return (n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10) * pow;
}
