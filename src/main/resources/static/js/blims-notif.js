/* ==========================================================================
   Lonceng notifikasi B-LIMS: klik = panel dropdown di tempat (28 Sep 2026).

   Sebelumnya lonceng adalah <a> ke /laboratory/notifications, jadi setiap
   ingin melihat notifikasi orang harus pindah halaman. Kini klik membuka
   panel berisi daftar notifikasi; halaman lengkap tetap bisa dibuka lewat
   "Lihat semua notifikasi".

   Satu berkas untuk dua lonceng di layout.html (header .ld-notifwrap dan
   topbar lama .xl-notifwrap) supaya perilakunya tidak menyimpang.
   Panel TIDAK boleh diletakkan di dalam <a> lonceng (tautan bersarang tidak
   sah di HTML), jadi lonceng dibungkus <span class="bn-box"> dan panel
   menjadi saudaranya.
   ========================================================================== */
(function () {
    /* bisa termuat dua kali bila satu halaman memakai topbar lama DAN header baru */
    if (window.__bnInit) return;
    window.__bnInit = true;
    var API ='/blims/laboratory/api/notifications/panel';
    var IKON = { over: 'error', today: 'schedule', soon: 'event', week: 'event', reject: 'undo' };
    var data = null;
    var panels = [];

    function esc(s) {
        return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
            return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
        });
    }

    function isi(p) {
        var head = p.querySelector('.bn-sum');
        var list = p.querySelector('.bn-list');
        if (!data) {
            head.textContent = 'Tidak dapat memuat';
            list.innerHTML = '<div class="bn-none">Notifikasi gagal dimuat. Coba muat ulang halaman.</div>';
            return;
        }
        var items = data.items || [];
        if (!items.length) {
            head.textContent = '';
            list.innerHTML = '<div class="bn-none">Tidak ada notifikasi.</div>';
            return;
        }
        head.textContent = data.count + ' item' + (data.over ? ' · ' + data.over + ' terlambat' : '');
        list.innerHTML = items.map(function (r) {
            return '<a class="bn-item" href="' + esc(r.href) + '">' +
                '<span class="material-icons bn-ic ' + esc(r.kelas) + '">' + esc(IKON[r.kelas] || 'notifications') + '</span>' +
                '<span class="bn-tx"><b>' + esc(r.title) +
                (r.prioritas ? ' <em class="bn-prio">PRIORITAS</em>' : '') + '</b>' +
                '<small>' + esc(r.meta) + '</small></span>' +
                '<span class="bn-badge ' + esc(r.kelas) + '">' + esc(r.badge) + '</span></a>';
        }).join('');
    }

    function tutupSemua(kecuali) {
        panels.forEach(function (p) {
            if (p !== kecuali && !p.hidden) {
                p.hidden = true;
                p.bnBell.setAttribute('aria-expanded', 'false');
            }
        });
    }

    function pasang(bell) {
        if (!bell || bell.getAttribute('data-bn')) return;
        bell.setAttribute('data-bn', '1');
        bell.setAttribute('role', 'button');
        bell.setAttribute('aria-haspopup', 'true');
        bell.setAttribute('aria-expanded', 'false');

        var box = document.createElement('span');
        box.className = 'bn-box';
        bell.parentNode.insertBefore(box, bell);
        box.appendChild(bell);

        var p = document.createElement('div');
        p.className = 'bn-panel';
        p.hidden = true;
        p.innerHTML = '<div class="bn-head"><b>Notifikasi</b><span class="bn-sum">Memuat…</span></div>' +
            '<div class="bn-list"></div>' +
            '<a class="bn-all" href="' + esc(bell.getAttribute('href')) + '">Lihat semua notifikasi &rarr;</a>';
        p.bnBell = bell;
        box.appendChild(p);
        panels.push(p);

        bell.addEventListener('click', function (e) {
            /* Ctrl/Cmd/tengah-klik tetap membuka halaman lengkap di tab baru */
            if (e.ctrlKey || e.metaKey || e.shiftKey || e.button === 1) return;
            e.preventDefault();
            e.stopPropagation();
            var buka = p.hidden;
            tutupSemua(p);
            p.hidden = !buka;
            bell.setAttribute('aria-expanded', buka ? 'true' : 'false');
            if (buka) isi(p);
        });
    }

    function badge() {
        var n = data && data.count ? data.count : 0;
        ['ldNotifBadge', 'xlNotifBadge'].forEach(function (id) {
            var b = document.getElementById(id);
            if (!b) return;
            if (!n) { b.style.display = 'none'; return; }
            b.textContent = n > 9 ? '9+' : n;
            b.style.display = 'flex';
        });
    }

    function mulai() {
        [].slice.call(document.querySelectorAll('a.ld-notifwrap, a.xl-notifwrap')).forEach(pasang);
        fetch(API, { headers: { 'Accept': 'application/json' }, credentials: 'same-origin' })
            .then(function (r) { return r.ok ? r.json() : null; })
            .then(function (d) {
                data = d;
                badge();
                panels.forEach(function (p) { if (!p.hidden) isi(p); });
            })
            .catch(function () { /* jaringan bermasalah: lonceng tetap ada, tanpa angka */ });

        document.addEventListener('click', function (e) {
            panels.forEach(function (p) {
                if (!p.hidden && !p.parentNode.contains(e.target)) {
                    p.hidden = true;
                    p.bnBell.setAttribute('aria-expanded', 'false');
                }
            });
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape') tutupSemua(null);
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', mulai);
    } else {
        mulai();
    }
})();
