/* BLIMS REVEAL — animasi masuk & keluar viewport untuk section/card di semua
   modul (QMS, MPS, Environment, Maintenance, Inventory, Lab Data). Menandai
   otomatis lewat pola nama class "<prefix>-card/-kpi/-panel/-stat/-widget/
   -box/-tile" yang dipakai konsisten di seluruh template, jadi tidak perlu
   menandai satu-satu di tiap halaman. Elemen di dalam tabel/form/nav sengaja
   dikecualikan supaya tidak mengganggu Result Entry/Validation/Approval atau
   navigasi.

   SENGAJA HANYA scroll-reveal (masuk & keluar viewport) -- TIDAK ada efek
   hover sorotan cursor/tilt di sini (client minta itu dihapus dari isi
   module, dinilai tidak cocok untuk bar/section kerja; efek hover semacam
   itu tetap ada khusus di kartu berita landing page dan carousel Module
   Selection, bukan di sini).

   Dua tingkat efek, dipilih otomatis per elemen:
   - .blv    : opacity-only (semua elemen tertandai). Elemen yang MEMBUNGKUS
               <table> (mis. .xl-panel/.xl-box di Result Entry, atau panel
               "detail sample" yang diisi async lewat fetch) tetap di tingkat
               ini saja -- transform/filter/will-change:transform pada
               wrapper akan membentuk containing block baru dan merusak
               thead position:sticky di .xl-table.
   - .blv-fx : + gerak masuk/keluar yang terasa (translateY+scale+blur),
               hanya utk elemen TANPA <table> bersarang saat ditandai --
               dan diturunkan lagi ke .blv polos lewat MutationObserver
               kalau ternyata belakangan diisi <table> secara async. */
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
            if (el.matches('input, select, textarea, svg, path, span, i, label')) return false;
            return true;
        });

        /* hanya tandai wrapper terluar -- hindari fade ganda saat card ada di dalam card */
        var els = candidates.filter(function (el) {
            return !candidates.some(function (other) { return other !== el && other.contains(el); });
        });
        if (!els.length) return;

        els.forEach(function (el) {
            el.classList.add('blv');
            if (!el.querySelector('table')) el.classList.add('blv-fx');
        });

        /* JARING PENGAMAN: sebagian panel (mis. #xlSubCard "detail sample" di
           layout.html) KOSONG saat DOMContentLoaded (display:none, tanpa <table>)
           dan baru diisi lewat JS halaman itu sendiri belakangan (fetch async).
           Kalau tabel baru itu ternyata punya thead position:sticky, .blv-fx
           yang sudah kadung terpasang akan merusaknya. MutationObserver ini
           menurunkan elemen ke opacity-only begitu <table> muncul di dalamnya,
           kapan pun itu terjadi -- bukan cuma dicek sekali di awal. */
        if (('MutationObserver' in window)) {
            var watched = els.filter(function (el) { return el.classList.contains('blv-fx'); });
            if (watched.length) {
                var mo = new MutationObserver(function () {
                    watched.forEach(function (el) {
                        if (el.classList.contains('blv-fx') && el.querySelector('table')) {
                            el.classList.remove('blv-fx');
                        }
                    });
                });
                mo.observe(document.body, { childList: true, subtree: true });
            }
        }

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

        function mark(el) {
            var r = el.getBoundingClientRect();
            var above = r.top + r.height / 2 < window.innerHeight / 2;
            el.classList.toggle('above', above);
        }

        var io = new IntersectionObserver(function (entries) {
            entries.forEach(function (en) {
                if (en.isIntersecting) {
                    en.target.classList.add('in');
                } else {
                    mark(en.target);
                    en.target.classList.remove('in');
                }
            });
        }, { threshold: 0, rootMargin: '0px 0px -12% 0px' });

        els.forEach(function (el) { mark(el); io.observe(el); });
    });
})();
