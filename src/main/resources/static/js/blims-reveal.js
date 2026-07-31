/* BLIMS REVEAL — animasi masuk & keluar viewport + interaksi hover (sorotan
   cursor + tilt/lift) untuk section/card di semua modul (QMS, MPS,
   Environment, Maintenance, Inventory, Lab Data). Menandai otomatis lewat
   pola nama class "<prefix>-card/-kpi/-panel/-stat/-widget/-box/-tile" yang
   dipakai konsisten di seluruh template, jadi tidak perlu menandai satu-satu
   di tiap halaman. Elemen di dalam tabel/form/nav sengaja dikecualikan
   supaya tidak mengganggu Result Entry/Validation/Approval atau navigasi.

   Dua tingkat efek, dipilih otomatis per elemen:
   - .blv       : opacity-only (semua elemen tertandai). Elemen yang MEMBUNGKUS
                  <table> (mis. .xl-panel/.xl-box di Result Entry) tetap di
                  tingkat ini saja -- transform/filter/will-change:transform
                  pada wrapper akan membentuk containing block baru dan
                  merusak thead position:sticky di .xl-table.
   - .blv-fx    : + gerak masuk/keluar (translateY+scale), hanya utk elemen
                  TANPA <table> bersarang.
   - .blv-lift  : + tilt & naik saat hover (transform), subset dari blv-fx.
   - .blv-glow  : + sorotan mengikuti cursor (::before), hanya jika elemen
                  SUDAH punya positioning context (position != static) --
                  supaya tidak menambah position:relative baru yang bisa
                  mengubah konteks penempatan elemen absolute di dalamnya. */
(function () {
    var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var noHover = window.matchMedia && window.matchMedia('(hover: none)').matches;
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
            var hasTable = !!el.querySelector('table');
            if (!hasTable) {
                el.classList.add('blv-fx');
                if (!noHover && !reduce) el.classList.add('blv-lift');
            }
            if (!noHover && !reduce && getComputedStyle(el).position !== 'static') {
                el.classList.add('blv-glow');
            }
        });

        /* JARING PENGAMAN: sebagian panel (mis. #xlSubCard "detail sample" di
           layout.html) KOSONG saat DOMContentLoaded (display:none, tanpa <table>)
           dan baru diisi lewat JS halaman itu sendiri belakangan saat user klik.
           Kalau tabel baru itu ternyata punya thead position:sticky, blv-fx/
           blv-lift yang sudah kadung terpasang akan merusaknya. MutationObserver
           ini menurunkan elemen ke opacity-only begitu <table> muncul di
           dalamnya, kapan pun itu terjadi -- bukan cuma dicek sekali di awal. */
        if (('MutationObserver' in window)) {
            var watched = els.filter(function (el) {
                return el.classList.contains('blv-fx') || el.classList.contains('blv-lift');
            });
            if (watched.length) {
                var mo = new MutationObserver(function () {
                    watched.forEach(function (el) {
                        if (el.classList.contains('blv-fx') && el.querySelector('table')) {
                            el.classList.remove('blv-fx', 'blv-lift', 'blv-hot');
                        }
                    });
                });
                mo.observe(document.body, { childList: true, subtree: true });
            }
        }

        /* hover: sorotan cursor + tilt, pola sama seperti kartu berita di landing page */
        if (!noHover && !reduce) {
            els.forEach(function (el) {
                if (!el.classList.contains('blv-lift') && !el.classList.contains('blv-glow')) return;
                el.addEventListener('mousemove', function (e) {
                    var r = el.getBoundingClientRect();
                    var px = (e.clientX - r.left) / r.width;
                    var py = (e.clientY - r.top) / r.height;
                    el.style.setProperty('--bmx', (px * 100) + '%');
                    el.style.setProperty('--bmy', (py * 100) + '%');
                    if (el.classList.contains('blv-lift')) {
                        el.style.setProperty('--btx', ((.5 - py) * 5) + 'deg');
                        el.style.setProperty('--bty', ((px - .5) * 5) + 'deg');
                    }
                    el.classList.add('blv-hot');
                });
                el.addEventListener('mouseleave', function () { el.classList.remove('blv-hot'); });
            });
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
        }, { threshold: 0, rootMargin: '0px 0px -10% 0px' });

        els.forEach(function (el) { mark(el); io.observe(el); });
    });
})();
