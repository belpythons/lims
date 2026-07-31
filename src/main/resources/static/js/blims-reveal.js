/* BLIMS REVEAL — animasi masuk & keluar viewport untuk section/card di
   semua modul (QMS, MPS, Environment, Maintenance, Inventory, Lab Data).
   Menandai otomatis lewat pola nama class "<prefix>-card/-kpi/-panel/-stat/
   -widget/-box/-tile" yang dipakai konsisten di seluruh template, jadi tidak
   perlu menandai satu-satu di tiap halaman. Elemen di dalam tabel/form/nav
   sengaja dikecualikan supaya tidak mengganggu Result Entry/Validation/
   Approval atau navigasi. */
(function () {
    var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var SUFFIXES = ['card', 'kpi', 'panel', 'stat', 'widget', 'tile', 'box'];

    function hasSuffixClass(el) {
        var list = el.classList;
        for (var i = 0; i < list.length; i++) {
            var c = list[i];
            for (var j = 0; j < SUFFIXES.length; j++) {
                var suf = SUFFIXES[j];
                if (c.length > suf.length && c.slice(-suf.length) === suf) return true;
            }
        }
        return false;
    }

    document.addEventListener('DOMContentLoaded', function () {
        var PRE = '[class*="card" i],[class*="kpi" i],[class*="panel" i],' +
            '[class*="stat" i],[class*="widget" i],[class*="tile" i],[class*="box" i]';
        var pool = [].slice.call(document.querySelectorAll(PRE)).filter(hasSuffixClass);

        var candidates = pool.filter(function (el) {
            if (el.closest('table, thead, tbody, tr, td, th, form')) return false;
            if (el.closest('nav, header')) return false;
            if (el.matches('input, select, textarea, button, a, svg, path, span, i, label')) return false;
            return true;
        });

        /* hanya tandai wrapper terluar -- hindari fade ganda saat card ada di dalam card */
        var els = candidates.filter(function (el) {
            return !candidates.some(function (other) { return other !== el && other.contains(el); });
        });
        if (!els.length) return;

        els.forEach(function (el) { el.classList.add('blv'); });

        if (reduce || !('IntersectionObserver' in window)) {
            els.forEach(function (el) { el.classList.add('in'); });
            return;
        }

        els.forEach(function (el) {
            var sibs = el.parentNode ? [].slice.call(el.parentNode.children).filter(function (c) {
                return c.classList.contains('blv');
            }) : [];
            var idx = sibs.indexOf(el);
            if (idx > 0 && idx < 6) el.classList.add('bd' + (idx + 1));
        });

        var io = new IntersectionObserver(function (entries) {
            entries.forEach(function (en) {
                if (en.isIntersecting) en.target.classList.add('in');
                else en.target.classList.remove('in');
            });
        }, { threshold: 0, rootMargin: '0px 0px -10% 0px' });

        els.forEach(function (el) { io.observe(el); });
    });
})();
