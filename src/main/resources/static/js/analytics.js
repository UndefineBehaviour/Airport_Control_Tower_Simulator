// Analytics tab: KPI tiles and charts.
const Analytics = {
  update(a) {
    const k = a.kpis;
    const tiles = [
      ['Total flights', k.totalFlights, 'cyan'], ['Completed', k.completed, 'green'], ['Cancelled', k.cancelled, 'red'],
      ['Waiting', k.waiting, 'amber'], ['Emergencies', k.emergencies, 'red'], ['Average delay', k.averageDelay + ' min', 'violet'],
      ['Predicted delay', k.predictedAverageDelay + ' min', 'violet'], ['Runway use', k.runwayUtilisation + '%', 'blue'],
      ['Gate use', k.gateUtilisation + '%', 'blue'],
    ];
    $('kpis').replaceChildren(...tiles.map(([label, value, color]) => {
      const t = el('div', undefined, 'tile tile-' + color);
      t.append(el('div', value, 'tile-value'), el('div', label, 'tile-label'));
      return t;
    }));

    const colors = { Completed: COLORS.ok, 'On runway': COLORS.accent, Waiting: COLORS.warn, Cancelled: COLORS.danger };
    Charts.doughnut($('ch-status'), a.statusCounts.map((s) => ({ label: s.status, value: s.count, color: colors[s.status] })));

    const xs = a.samples.map((s) => s.minute);
    Charts.line($('ch-queue'), xs, [
      { label: 'Waiting', color: COLORS.warn, values: a.samples.map((s) => s.waiting) },
      { label: 'Emergencies', color: COLORS.danger, values: a.samples.map((s) => s.emergencies) },
      { label: 'Busy runways', color: COLORS.accent, values: a.samples.map((s) => s.busyRunways) },
    ]);
    Charts.line($('ch-delay'), xs, [{ label: 'Average delay', color: COLORS.vip, values: a.samples.map((s) => s.averageDelay) }]);

    const util = a.runways.map((r) => ({ label: r.name, value: r.percent, color: COLORS.accent }))
      .concat(a.gates.map((g) => ({ label: g.name, value: g.percent, color: COLORS.ok })));
    Charts.bar($('ch-util'), util, { max: 100 });
    Charts.bar($('ch-emg'), a.emergenciesByCategory.map((c) => ({ label: c.label, value: c.count, color: COLORS.danger })));
  },
};
