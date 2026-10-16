/* BLIMS Dashboard Builder (ala PI Vision)
   - grid drag & drop + resize (Gridstack)
   - visualisasi: line / area / bar / pie / doughnut / scatter / gauge / kpi / table
   - multi parameter & multi sample dalam satu visualisasi
   - layout & konfigurasi tersimpan per dashboard
   Butuh: chart.umd.js, gridstack-all.js (di-bundle lokal). */
(function (w) {
    'use strict';

    var PALETTE = ['#0e9384', '#4155b8', '#e11d48', '#a4681a', '#7c3aed', '#0891b2', '#65a30d', '#db2777'];
    var charts = {};
    var grid = null;
    var saveTimer = null;

    function avg(a) { return a.reduce(function (x, y) { return x + y; }, 0) / a.length; }
    function round(n) { return Math.round(n * 1000) / 1000; }

    function cfgOf(el) {
        var opts = {};
        try { opts = JSON.parse(el.getAttribute('data-opts') || '{}'); } catch (e) { opts = {}; }
        return {
            id: el.getAttribute('data-wid'),
            api: el.getAttribute('data-api'),
            type: el.getAttribute('data-type') || 'line',
            tests: el.getAttribute('data-tests') || '',
            samples: el.getAttribute('data-samples') || '',
            from: el.getAttribute('data-from') || '',
            to: el.getAttribute('data-to') || '',
            legend: opts.legend !== false,
            labels: opts.labels !== false,
            unit: opts.unit !== false,
            agg: opts.agg || 'avg',
            xMode: opts.x || 'date'
        };
    }

    function qs(c) {
        var q = [];
        if (c.tests) q.push('tests=' + encodeURIComponent(c.tests));
        if (c.samples) q.push('samples=' + encodeURIComponent(c.samples));
        if (c.from) q.push('from=' + c.from);
        if (c.to) q.push('to=' + c.to);
        return c.api + (q.length ? '?' + q.join('&') : '');
    }

    /* ---------- transformasi data ---------- */
    function axisData(rows, c) {
        var byTest = {}, labels = [];
        rows.forEach(function (r) {
            var x = c.xMode === 'sample' ? r.s : r.d;
            if (labels.indexOf(x) < 0) labels.push(x);
            (byTest[r.t] = byTest[r.t] || {})[x] = (byTest[r.t][x] || []).concat([r.v]);
        });
        labels.sort();
        var ds = Object.keys(byTest).sort().map(function (t, i) {
            var col = PALETTE[i % PALETTE.length];
            return {
                label: t,
                data: labels.map(function (x) { return byTest[t][x] ? avg(byTest[t][x]) : null; }),
                borderColor: col,
                backgroundColor: c.type === 'area' ? col + '33' : col,
                fill: c.type === 'area',
                tension: (c.type === 'line' || c.type === 'area') ? 0.32 : 0,
                spanGaps: true,
                pointRadius: c.type === 'bar' ? 0 : 3,
                borderWidth: 2
            };
        });
        return { labels: labels, datasets: ds };
    }

    function pieData(rows) {
        var tests = [];
        rows.forEach(function (r) { if (tests.indexOf(r.t) < 0) tests.push(r.t); });
        var key = tests.length === 1 ? 's' : 't';
        var g = {};
        rows.forEach(function (r) { (g[r[key]] = g[r[key]] || []).push(r.v); });
        var labels = Object.keys(g).sort();
        return {
            labels: labels,
            datasets: [{
                data: labels.map(function (k) { return round(avg(g[k])); }),
                backgroundColor: labels.map(function (_, i) { return PALETTE[i % PALETTE.length]; }),
                borderColor: '#fff', borderWidth: 2
            }]
        };
    }

    function aggVal(rows, agg) {
        var v = rows.map(function (r) { return r.v; });
        if (!v.length) return null;
        if (agg === 'last') return rows[rows.length - 1].v;
        if (agg === 'min') return Math.min.apply(null, v);
        if (agg === 'max') return Math.max.apply(null, v);
        if (agg === 'sum') return v.reduce(function (a, b) { return a + b; }, 0);
        if (agg === 'count') return v.length;
        return avg(v);
    }

    /* ---------- render per jenis ---------- */
    function unitOf(rows) { return rows.length ? (rows[0].u || '').trim() : ''; }

    function drawChart(body, rows, c) {
        var cv = document.createElement('canvas');
        body.appendChild(cv);
        var isPie = (c.type === 'pie' || c.type === 'doughnut');
        var unit = c.unit ? unitOf(rows) : '';
        var data = isPie ? pieData(rows) : axisData(rows, c);
        charts[c.id] = new w.Chart(cv.getContext('2d'), {
            type: isPie ? c.type : (c.type === 'area' ? 'line' : c.type),
            data: data,
            options: {
                responsive: true, maintainAspectRatio: false,
                interaction: { mode: 'nearest', intersect: false },
                plugins: {
                    legend: { display: c.legend, position: isPie ? 'right' : 'top', labels: { boxWidth: 11, font: { size: 10 } } },
                    tooltip: {
                        callbacks: {
                            label: function (x) {
                                var v = isPie ? x.parsed : x.parsed.y;
                                return (x.dataset.label || x.label) + ': ' + v + (unit ? ' ' + unit : '');
                            }
                        }
                    }
                },
                scales: isPie ? {} : {
                    x: { title: { display: c.labels, text: c.xMode === 'sample' ? 'Sample' : 'Tanggal', font: { size: 10 } }, ticks: { font: { size: 9 } } },
                    y: { title: { display: c.labels, text: unit ? 'Nilai (' + unit + ')' : 'Nilai', font: { size: 10 } }, ticks: { font: { size: 9 } } }
                }
            }
        });
    }

    var gaugeText = {
        id: 'xlGaugeText',
        afterDraw: function (ch) {
            var o = ch.config.options.xlGauge;
            if (!o) return;
            var ctx = ch.ctx, x = (ch.chartArea.left + ch.chartArea.right) / 2, y = ch.chartArea.bottom - 4;
            ctx.save();
            ctx.textAlign = 'center';
            ctx.fillStyle = '#14312c';
            ctx.font = '700 22px system-ui, sans-serif';
            ctx.fillText(o.val, x, y);
            if (o.unit) { ctx.fillStyle = '#7d8a86'; ctx.font = '600 11px system-ui, sans-serif'; ctx.fillText(o.unit, x, y + 15); }
            ctx.restore();
        }
    };

    function drawGauge(body, rows, c) {
        var v = aggVal(rows, c.agg);
        var vals = rows.map(function (r) { return r.v; });
        var max = Math.max.apply(null, vals), min = Math.min.apply(null, vals);
        var lo = Math.min(0, min), hi = max > lo ? max * 1.15 : lo + 1;
        var pct = Math.max(0, Math.min(1, (v - lo) / (hi - lo)));
        var cv = document.createElement('canvas');
        body.appendChild(cv);
        charts[c.id] = new w.Chart(cv.getContext('2d'), {
            type: 'doughnut',
            data: {
                labels: ['', ''],
                datasets: [{ data: [pct, 1 - pct], backgroundColor: [PALETTE[0], '#e9edec'], borderWidth: 0 }]
            },
            options: {
                responsive: true, maintainAspectRatio: false,
                rotation: -90, circumference: 180, cutout: '72%',
                plugins: { legend: { display: false }, tooltip: { enabled: false } },
                xlGauge: { val: round(v), unit: c.unit ? unitOf(rows) : '' }
            },
            plugins: [gaugeText]
        });
    }

    function drawKpi(body, rows, c) {
        var v = aggVal(rows, c.agg);
        var unit = c.unit ? unitOf(rows) : '';
        var lbl = { avg: 'Rata-rata', last: 'Terakhir', min: 'Minimum', max: 'Maksimum', sum: 'Total', count: 'Jumlah data' }[c.agg] || 'Rata-rata';
        var d = document.createElement('div');
        d.className = 'xl-kpi';
        d.innerHTML = '<div class="kv">' + round(v) + (unit ? ' <span class="ku">' + unit + '</span>' : '') + '</div>' +
            '<div class="kl">' + lbl + (c.legend && c.tests ? ' &middot; ' + c.tests : '') + '</div>';
        body.appendChild(d);
    }

    function drawTable(body, rows, c) {
        var unit = c.unit ? unitOf(rows) : '';
        var h = '<div class="xl-wtable"><table><thead><tr><th>Tanggal</th><th>Sample</th><th>Parameter</th><th>Nilai</th></tr></thead><tbody>';
        rows.slice(0, 200).forEach(function (r) {
            h += '<tr><td>' + r.d + '</td><td>' + r.s + '</td><td>' + r.t + '</td><td><b>' + round(r.v) +
                (unit || r.u ? ' ' + (unit || r.u) : '') + '</b></td></tr>';
        });
        h += '</tbody></table></div>';
        var d = document.createElement('div');
        d.innerHTML = h;
        body.appendChild(d.firstChild);
    }

    function renderWidget(el) {
        var c = cfgOf(el);
        var body = el.querySelector('.wbody');
        if (charts[c.id]) { charts[c.id].destroy(); delete charts[c.id]; }
        body.innerHTML = '<div class="wmsg">Memuat data...</div>';

        fetch(qs(c), { credentials: 'same-origin' })
            .then(function (r) { if (!r.ok) throw new Error('HTTP ' + r.status); return r.json(); })
            .then(function (j) {
                var rows = j.rows || [];
                body.innerHTML = '';
                if (!rows.length) {
                    body.innerHTML = '<div class="wmsg">Tidak ada data numerik untuk filter ini.<br>' +
                        'Ubah parameter / sample / periode, atau isi hasil lewat Result Entry.</div>';
                    return;
                }
                if (c.type === 'kpi') drawKpi(body, rows, c);
                else if (c.type === 'gauge') drawGauge(body, rows, c);
                else if (c.type === 'table') drawTable(body, rows, c);
                else drawChart(body, rows, c);
            })
            .catch(function (e) {
                body.innerHTML = '<div class="wmsg">Gagal memuat data: ' + e.message + '</div>';
            });
    }

    function renderAll() {
        document.querySelectorAll('.xl-w[data-wid]').forEach(renderWidget);
    }

    /* ---------- simpan layout ---------- */
    function saveLayout() {
        if (!grid) return;
        var items = [];
        grid.engine.nodes.forEach(function (n) {
            var id = n.el.getAttribute('data-wid');
            if (id) items.push({ id: +id, x: n.x, y: n.y, w: n.w, h: n.h });
        });
        if (!items.length) return;
        var url = document.getElementById('xlGrid').getAttribute('data-save');
        var body = new URLSearchParams();
        body.set('layout', JSON.stringify(items));
        setStatus('Menyimpan...');
        fetch(url, { method: 'POST', credentials: 'same-origin', body: body })
            .then(function (r) { return r.text(); })
            .then(function (t) { setStatus(t.trim() === 'ok' ? 'Tersimpan' : 'Gagal simpan: ' + t); })
            .catch(function (e) { setStatus('Gagal simpan: ' + e.message); });
    }

    function setStatus(t) {
        var el = document.getElementById('xlSaveStat');
        if (!el) return;
        el.textContent = t;
        el.style.opacity = '1';
        if (t === 'Tersimpan') setTimeout(function () { el.style.opacity = '.45'; }, 1600);
    }

    function queueSave() {
        clearTimeout(saveTimer);
        saveTimer = setTimeout(saveLayout, 600);
    }

    /* ---------- init ---------- */
    w.XlDash = {
        init: function (editable) {
            var host = document.getElementById('xlGrid');
            if (!host) return;
            grid = w.GridStack.init({
                column: 12,
                cellHeight: 72,
                margin: 6,
                float: false,
                animate: true,
                disableDrag: !editable,
                disableResize: !editable,
                acceptWidgets: editable,
                handle: '.whead'
            }, host);

            renderAll();

            grid.on('resizestop', function (e, el) {
                var id = el.getAttribute('data-wid');
                if (charts[id]) charts[id].resize();
                renderWidget(el);
            });

            if (!editable) return;

            grid.on('change', queueSave);

            /* drag parameter dari sidebar -> buat widget baru */
            if (w.GridStack.setupDragIn) {
                w.GridStack.setupDragIn('.paldrag', { appendTo: 'body', helper: 'clone' });
            }
            grid.on('dropped', function (e, prev, node) {
                if (!node || !node.el) return;
                var param = node.el.getAttribute('data-param') || '';
                var x = node.x, y = node.y;
                grid.removeWidget(node.el, true);
                var f = document.getElementById('dropForm');
                f.querySelector('[name=tests]').value = param;
                /* 16-10: kartu parameter membawa sample point hasil saringan Sub Unit */
                var smp = f.querySelector('[name=samples]');
                if (smp) smp.value = node.el.getAttribute('data-samples') || '';
                var jdl = f.querySelector('[name=title]');
                if (jdl) jdl.value = node.el.getAttribute('data-title') || '';
                f.querySelector('[name=gx]').value = x;
                f.querySelector('[name=gy]').value = y;
                f.submit();
            });
        },
        rerender: renderWidget,
        save: saveLayout
    };
})(window);
