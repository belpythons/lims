/* BLIMS REVEAL - animasi fade in & fade out untuk isi section module
   (Laboratory Data, QMS, MPS, Environment, Maintenance, Inventory, Library,
   Media Center). TIDAK dipakai di landing/login page - halaman itu punya
   sistem sendiri (.rv di landing.js).

   SENGAJA HANYA scroll-reveal (fade in saat masuk, fade out saat keluar) --
   TIDAK ada efek hover sorotan cursor/tilt di sini (client menilai itu tidak
   cocok untuk bar/section kerja; efek hover semacam itu tetap ada khusus di
   kartu berita landing page dan carousel Module Selection, bukan di sini).

   ---------------------------------------------------------------------------
   CARA MEMILIH ELEMEN
   ---------------------------------------------------------------------------
   Dua sumber, digabung, lalu hanya yang TERLUAR yang dipakai:

   1. Kartu bernama pola "<prefix>-card/-kpi/-panel/-stat/-widget/-box/-tile"
      (qms-card, mps-stat, xl-box, pr-card, ...) - dipakai konsisten di semua
      template modul.
   2. Anak langsung dari .xl-body -- pembungkus isi halaman yang SELALU ada di
      setiap halaman modul (.xl-filter / .xl-grid / .xl-actions / .xl-formgrid /
      .xl-trend / .xl-plan / ...). Tanpa ini, halaman yang isinya tidak memakai
      pola nama kartu (Register, Reporting, Trending, Contact Person, Lab
      Management, Lab Layout) TIDAK dapat animasi sama sekali -- itu yang dulu
      bikin animasi terasa "cuma di sebagian halaman".

   Kalau sebuah anak .xl-body sudah berisi kartu bernama pola di atas, yang
   dianimasikan adalah kartu-kartunya (biar staggernya kelihatan), bukan
   pembungkusnya.

   ---------------------------------------------------------------------------
   DUA TINGKAT EFEK
   ---------------------------------------------------------------------------
   - .blv    : opacity saja. Dipakai untuk elemen yang TIDAK BOLEH kena
               transform, yaitu:
                 a. elemen yang membungkus <table> -- .xl-table punya thead
                    position:sticky; transform/filter pada pembungkus membentuk
                    containing block baru dan MERUSAK sticky itu;
                 b. elemen yang dirinya sendiri (atau isinya) position:sticky --
                    .xl-filter/.xl-actions/.xl-quick sticky di top:75px
                    (blims.css baris ~351); transform akan membuatnya lepas.
   - .blv-fx : + gerak masuk/keluar (translateY) supaya fade-nya benar-benar
               terasa. Hanya untuk elemen yang aman dari dua syarat di atas.

   MutationObserver menurunkan .blv-fx -> .blv kalau <table> atau elemen sticky
   baru muncul belakangan (panel "detail sample" diisi async lewat fetch).

   ---------------------------------------------------------------------------
   AMBANG MASUK/KELUAR (kenapa dua IntersectionObserver)
   ---------------------------------------------------------------------------
   Versi lama memakai SATU observer dengan rootMargin '0px 0px -12% 0px'.
   Akibatnya pita setinggi 12% layar (114px pada layar 950px) di bagian bawah
   viewport jadi "zona mati": kartu yang JELAS TERLIHAT di layar tetap
   opacity:0 dan tidak pernah muncul selama halaman tidak bisa di-scroll lagi.
   Terbukti di /blims/laboratory/modules (4 kartu), /blims/qms (2 kartu),
   /blims/media (1 kartu) -- terlihat seperti area kosong / gagal render.

   Sekarang ambang masuk dan keluar DIPISAH (histeresis):
   - MASUK  (ioIn)  rootMargin 0 -> begitu 1px elemen menyentuh viewport, dia
                    langsung diminta muncul. Tidak mungkin lagi ada elemen
                    terlihat tapi transparan.
   - KELUAR (ioOut) rootMargin +30% -> baru fade out setelah elemen benar-benar
                    jauh di luar layar. Jadi isi tidak "menghilang" mendadak
                    padahal masih di pinggir layar, dan tidak kedip-kedip saat
                    scroll bolak-balik di ambang.
*/
(function () {
    'use strict';

    var reduce = window.matchMedia &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    var SUFFIXES = ['card', 'kpi', 'panel', 'stat', 'widget', 'tile', 'box'];

    /* elemen yang membuat transform berbahaya kalau ada di dalam kandidat */
    var NO_TRANSFORM_INSIDE = 'table, .xl-filter, .xl-actions, .xl-quick';

    /* modal: display:none + position:fixed. Kalau ikut ditandai, isi dialog
       muncul kosong dulu lalu baru fade in (~0.5s) tiap kali dibuka. */
    var EXCLUDE_INSIDE = 'nav, header, .xl-modal-bg, .xl-side, .xl-topbar';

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

    /* transform aman? tidak, kalau elemen ini membungkus tabel/elemen sticky,
       atau elemen ini SENDIRI sticky/fixed */
    function transformSafe(el) {
        if (el.querySelector(NO_TRANSFORM_INSIDE)) return false;
        var pos = getComputedStyle(el).position;
        if (pos === 'sticky' || pos === 'fixed') return false;
        return true;
    }

    function usable(el) {
        if (el.closest(EXCLUDE_INSIDE)) return false;
        /* isi tabel jangan dianimasikan satu-satu -- merusak baris & sticky thead */
        if (el.closest('table, thead, tbody, tr, td, th')) return false;
        if (el.matches('input, select, textarea, button, svg, path, span, i, label')) return false;
        var r = el.getBoundingClientRect();
        /* elemen 0x0 (wrapper kosong/tersembunyi permanen) tidak perlu dianimasikan */
        if (r.width < 8 || r.height < 8) return false;
        return true;
    }

    document.addEventListener('DOMContentLoaded', function () {

        /* ---------- 1. kumpulkan kandidat ---------- */
        var PRE = '[class*="card" i],[class*="kpi" i],[class*="panel" i],' +
            '[class*="stat" i],[class*="widget" i],[class*="tile" i],[class*="box" i]';
        var cards = [].slice.call(document.querySelectorAll(PRE))
            .filter(hasSuffixClass).filter(usable);

        /* anak langsung .xl-body -- hanya kalau di dalamnya tidak ada kartu bernama */
        var blocks = [];
        [].slice.call(document.querySelectorAll('.xl-body')).forEach(function (body) {
            [].slice.call(body.children).forEach(function (child) {
                if (!usable(child)) return;
                var inner = cards.some(function (c) { return child.contains(c); });
                if (!inner) blocks.push(child);
            });
        });

        var candidates = cards.concat(blocks);
        if (!candidates.length) return;

        /* hanya pembungkus TERLUAR -- hindari fade ganda saat kartu di dalam kartu */
        var els = candidates.filter(function (el) {
            return !candidates.some(function (o) { return o !== el && o.contains(el); });
        });
        if (!els.length) return;

        /* ---------- 2. tandai + tentukan tingkat efek ---------- */
        els.forEach(function (el) {
            el.classList.add('blv');
            if (transformSafe(el)) el.classList.add('blv-fx');
        });

        /* prefers-reduced-motion / browser tanpa IntersectionObserver:
           tampilkan semua, jangan ada yang tersembunyi */
        if (reduce || !('IntersectionObserver' in window)) {
            els.forEach(function (el) { el.classList.add('in'); });
            return;
        }

        /* ---------- 3. stagger (hanya saat MASUK, lihat blims.css) ---------- */
        els.forEach(function (el) {
            var sibs = el.parentNode ? [].slice.call(el.parentNode.children)
                .filter(function (c) { return c.classList.contains('blv'); }) : [];
            var idx = sibs.indexOf(el);
            if (idx > 0 && idx < 6) el.classList.add('bd' + (idx + 1));
        });

        /* arah keluar: ke atas atau ke bawah layar */
        function mark(el) {
            var r = el.getBoundingClientRect();
            el.classList.toggle('above', r.top + r.height / 2 < window.innerHeight / 2);
        }

        function show(el) {
            if (!el.classList.contains('in')) el.classList.add('in');
        }

        /* MASUK: rootMargin 0 -- 1px menyentuh viewport sudah cukup.
           Tidak akan pernah ada elemen terlihat tapi transparan. */
        var ioIn = new IntersectionObserver(function (entries) {
            entries.forEach(function (en) { if (en.isIntersecting) show(en.target); });
        }, { threshold: 0, rootMargin: '0px' });

        /* KELUAR: baru sembunyikan setelah 30% tinggi layar di luar viewport */
        var ioOut = new IntersectionObserver(function (entries) {
            entries.forEach(function (en) {
                if (!en.isIntersecting) {
                    mark(en.target);
                    en.target.classList.remove('in');
                }
            });
        }, { threshold: 0, rootMargin: '30% 0px 30% 0px' });

        els.forEach(function (el) { mark(el); ioIn.observe(el); ioOut.observe(el); });

        /* ---------- 4. jaring pengaman ---------- */

        /* (a) <table>/elemen sticky yang baru muncul async -> turunkan ke opacity-only */
        if ('MutationObserver' in window) {
            var mo = new MutationObserver(function () {
                els.forEach(function (el) {
                    if (el.classList.contains('blv-fx') &&
                        el.querySelector(NO_TRANSFORM_INSIDE)) {
                        el.classList.remove('blv-fx');
                    }
                });
            });
            mo.observe(document.body, { childList: true, subtree: true });
        }

        /* (b) fokus keyboard / validasi form / anchor #id: kalau kursor masuk ke
           elemen yang sedang fade out, tampilkan SEKARANG -- jangan sampai user
           mengetik di field yang tidak kelihatan. */
        document.addEventListener('focusin', function (e) {
            var host = e.target && e.target.closest ? e.target.closest('.blv') : null;
            if (host) show(host);
        }, true);

        /* (c) elemen yang dituju anchor #id */
        function revealTarget() {
            if (!location.hash || location.hash.length < 2) return;
            var t;
            try { t = document.querySelector(location.hash); } catch (err) { return; }
            var host = t && t.closest ? t.closest('.blv') : null;
            if (host) show(host);
        }
        window.addEventListener('hashchange', revealTarget);
        revealTarget();

        /* (d) window.print(): pastikan semua terlihat sebelum dialog cetak.
           CSS @media print sudah menangani, ini untuk browser yang menghitung
           layout cetak dari state runtime. */
        window.addEventListener('beforeprint', function () {
            els.forEach(function (el) { el.classList.add('in'); });
        });
    });
})();
