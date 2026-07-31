/* BLIMS PAGE TRANSITION -- efek transisi masuk/keluar saat berpindah halaman
   di dalam module (mis. klik "Lanjut" dari Register Sample ke Reception &
   Allocation). Aplikasi ini server-rendered klasik (multi-page, bukan SPA),
   jadi transisinya manual: fade-out singkat sebelum navigasi, fade-in saat
   halaman baru selesai dimuat.

   Fade-in dipicu oleh CSS ANIMATION murni (bukan transition+JS-toggle): kelas
   "pt-enter" ditambahkan secara SINKRON di <head> (lihat blims/layout.html,
   sebelum script defer ini) supaya halaman mulai tak-terlihat tanpa kedipan,
   lalu animasinya selesai SENDIRI lewat CSS walau script defer ini gagal
   dimuat -- halaman tidak akan pernah "nyangkut" tak terlihat. Script ini
   cuma membersihkan kelasnya setelah itu (kosmetik) dan menangani klik untuk
   memicu fade-out sebelum navigasi.

   SENGAJA HANYA opacity (tanpa transform) -- <body> adalah leluhur SEMUA
   elemen termasuk header/nav position:sticky di setiap module; transform/
   filter/will-change:transform pada <body> akan membentuk containing block
   baru dan merusak sticky itu di semua halaman sekaligus (pelajaran yang sama
   seperti kasus .blv-fx & #xlSubCard). */
(function () {
    document.addEventListener('DOMContentLoaded', function () {
        setTimeout(function () { document.documentElement.classList.remove('pt-enter'); }, 450);
    });

    window.addEventListener('pageshow', function (ev) {
        /* halaman diambil dari bfcache (tombol back/forward) -- bersihkan sisa kelas
           supaya halaman tidak nampak pudar/salah animasi. */
        if (ev.persisted) document.documentElement.classList.remove('pt-exit', 'pt-enter');
    });

    var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduce) return;

    document.addEventListener('click', function (e) {
        if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
        var a = e.target.closest ? e.target.closest('a[href]') : null;
        if (!a) return;
        if (a.target && a.target !== '' && a.target !== '_self') return;
        if (a.hasAttribute('download')) return;
        var href = a.getAttribute('href');
        if (!href || href.charAt(0) === '#') return;
        if (href.indexOf('javascript:') === 0 || href.indexOf('mailto:') === 0 || href.indexOf('tel:') === 0) return;
        var url;
        try { url = new URL(href, location.href); } catch (err) { return; }
        if (url.origin !== location.origin) return;
        if (url.href === location.href) return;

        e.preventDefault();
        document.documentElement.classList.add('pt-exit');
        setTimeout(function () { location.href = url.href; }, 170);
    });
})();
