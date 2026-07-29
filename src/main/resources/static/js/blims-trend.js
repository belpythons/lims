/* BLIMS Graphic Trend engine — dipakai halaman Trending Data & Graphic Trend di Dashboard.
   Butuh Chart.js (chart.umd.js) yang di-bundle lokal. Tanpa koneksi internet. */
(function (w) {
    'use strict';

    var PALETTE = ['#0e9384', '#4155b8', '#e11d48', '#a4681a', '#7c3aed', '#0891b2', '#65a30d', '#db2777'];
    var charts = {};

    function $(id) { return document.getElementById(id); }

    function selected(sel) {
        if (!sel) return [];
        return Array.prototype.slice.call(sel.selectedOptions || []).map(function (o) { return o.value; });
    }

    function avg(a) { return a.reduce(function (x, y) { return x + y; }, 0) / a.length; }

    /* rows -> {labels, datasets} untuk chart sumbu (line/bar/area/scatter) */
    function buildAxis(rows, xMode, type) {
        var byTest = {}, labels = [];
        rows.forEach(function (r) {
            var x = xMode === 'sample' ? r.s : r.d;
            if (labels.indexOf(x) < 0) labels.push(x);
            (byTest[r.t] = byTest[r.t] || {})[x] = (byTest[r.t][x] || []).concat([r.v]);
        });
        labels.sort();
        var datasets = Object.keys(byTest).sort().map(function (t, i) {
            var c = PALETTE[i % PALETTE.length];
            return {
                label: t,
                data: labels.map(function (x) { return byTest[t][x] ? avg(byTest[t][x]) : null; }),
                borderColor: c,
                backgroundColor: type === 'area' ? c + '33' : c,
                fill: type === 'area',
                tension: (type === 'line' || type === 'area') ? 0.32 : 0,
                spanGaps: true,
                pointRadius: type === 'bar' ? 0 : 3,
                borderWidth: 2
            };
        });
        return { labels: labels, datasets: datasets };
    }

    /* rows -> pie/doughnut: rata-rata per parameter (atau per sample bila hanya 1 parameter) */
    function buildPie(rows) {
        var tests = [];
        rows.forEach(function (r) { if (tests.indexOf(r.t) < 0) tests.push(r.t); });
        var key = tests.length === 1 ? 's' : 't';
        var g = {};
        rows.forEach(function (r) { (g[r[key]] = g[r[key]] || []).push(r.v); });
        var labels = Object.keys(g).sort();
        return {
            labels: labels,
            datasets: [{
                data: labels.map(function (k) { return Math.round(avg(g[k]) * 1000) / 1000; }),
                backgroundColor: labels.map(function (_, i) { return PALETTE[i % PALETTE.length]; }),
                borderColor: '#fff',
                borderWidth: 2
            }]
        };
    }

    function summarize(rows, el) {
        if (!el) return;
        if (!rows.length) { el.textContent = ''; return; }
        var vals = rows.map(function (r) { return r.v; });
        var unit = (rows[0].u || '').trim();
        var f = function (n) { return (Math.round(n * 1000) / 1000) + (unit ? ' ' + unit : ''); };
        el.innerHTML = '<b>' + rows.length + '</b> titik data &middot; rata-rata <b>' + f(avg(vals)) +
            '</b> &middot; min <b>' + f(Math.min.apply(null, vals)) +
            '</b> &middot; max <b>' + f(Math.max.apply(null, vals)) + '</b>';
    }

    function render(pid, rows, cfg) {
        var type = cfg ? cfg.type : $(pid + '-type').value;
        var xMode = cfg ? (cfg.x || 'date') : (($(pid + '-x') || {}).value || 'date');
        var canvas = $(pid + '-canvas');
        var empty = $(pid + '-empty');

        if (charts[pid]) { charts[pid].destroy(); delete charts[pid]; }
        summarize(rows, $(pid + '-sum'));

        if (!rows.length) {
            canvas.style.display = 'none';
            if (empty) { empty.style.display = 'block'; empty.textContent = 'Tidak ada data numerik untuk filter ini. Coba ubah parameter, sample, atau periode.'; }
            return;
        }
        canvas.style.display = '';
        if (empty) empty.style.display = 'none';

        var isPie = (type === 'pie' || type === 'doughnut');
        var data = isPie ? buildPie(rows) : buildAxis(rows, xMode, type);
        var unit = (rows[0].u || '').trim();

        charts[pid] = new w.Chart(canvas.getContext('2d'), {
            type: isPie ? type : (type === 'area' ? 'line' : type),
            data: data,
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: { mode: 'nearest', intersect: false },
                plugins: {
                    legend: { position: isPie ? 'right' : 'top', labels: { boxWidth: 12, font: { size: 11 } } },
                    tooltip: {
                        callbacks: {
                            label: function (c) {
                                var v = isPie ? c.parsed : c.parsed.y;
                                return (c.dataset.label || c.label) + ': ' + v + (unit ? ' ' + unit : '');
                            }
                        }
                    }
                },
                scales: isPie ? {} : {
                    x: { title: { display: true, text: xMode === 'sample' ? 'Sample' : 'Tanggal', font: { size: 11 } }, ticks: { font: { size: 10 } } },
                    y: { title: { display: true, text: unit ? 'Nilai (' + unit + ')' : 'Nilai', font: { size: 11 } }, ticks: { font: { size: 10 } } }
                }
            }
        });
    }

    function fetchRows(api, q, pid, cfg) {
        var empty = $(pid + '-empty');
        if (empty) { empty.style.display = 'block'; empty.textContent = 'Memuat data...'; }
        fetch(api + (q.length ? '?' + q.join('&') : ''), { credentials: 'same-origin' })
            .then(function (r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
            .then(function (j) { render(pid, j.rows || [], cfg); })
            .catch(function (e) {
                if (charts[pid]) { charts[pid].destroy(); delete charts[pid]; }
                var c = $(pid + '-canvas');
                if (c) c.style.display = 'none';
                if (empty) { empty.style.display = 'block'; empty.textContent = 'Gagal memuat data: ' + e.message; }
            });
    }

    function load(pid) {
        var api = $(pid).getAttribute('data-api');
        var q = [];
        var t = selected($(pid + '-tests')), s = selected($(pid + '-samples'));
        if (t.length) q.push('tests=' + encodeURIComponent(t.join(',')));
        if (s.length) q.push('samples=' + encodeURIComponent(s.join(',')));
        var f = $(pid + '-from'), to = $(pid + '-to');
        if (f && f.value) q.push('from=' + f.value);
        if (to && to.value) q.push('to=' + to.value);
        fetchRows(api, q, pid, null);
    }

    function reset(pid) {
        ['-tests', '-samples'].forEach(function (k) {
            var el = $(pid + k);
            if (el) Array.prototype.slice.call(el.options).forEach(function (o) { o.selected = false; });
        });
        ['-from', '-to'].forEach(function (k) { if ($(pid + k)) $(pid + k).value = ''; });
        if ($(pid + '-type')) $(pid + '-type').value = 'line';
        if ($(pid + '-x')) $(pid + '-x').value = 'date';
        load(pid);
    }

    w.XlTrend = {
        /* Widget grafik tetap (tanpa kontrol) untuk Your Own Dashboard.
           cfg: {pid, api, tests, samples, from, to, type, x} */
        widget: function (cfg) {
            var q = [];
            if (cfg.tests) q.push('tests=' + encodeURIComponent(cfg.tests));
            if (cfg.samples) q.push('samples=' + encodeURIComponent(cfg.samples));
            if (cfg.from) q.push('from=' + cfg.from);
            if (cfg.to) q.push('to=' + cfg.to);
            fetchRows(cfg.api, q, cfg.pid, { type: cfg.type || 'line', x: cfg.x || 'date' });
        },
        init: function (pid) {
            ['-type', '-x'].forEach(function (k) {
                if ($(pid + k)) $(pid + k).addEventListener('change', function () { load(pid); });
            });
            if ($(pid + '-apply')) $(pid + '-apply').addEventListener('click', function () { load(pid); });
            if ($(pid + '-reset')) $(pid + '-reset').addEventListener('click', function () { reset(pid); });
            load(pid);
        },
        reload: load
    };
})(window);
