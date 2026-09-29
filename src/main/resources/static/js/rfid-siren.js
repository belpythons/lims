/*
 * Sirene alarm gerbang RFID (gerbang-stockout-29sep).
 *
 * Dipasang di seluruh halaman modul Laboratory Inventory (/inv) dan RFID (/rfid).
 * Tiap 3 detik menanyakan /rfid/alarm/status; selama ada alarm terbuka
 * (barang bertag lewat gerbang TANPA transaksi Stock Out / izin keluar) halaman
 * menampilkan bilah merah dan membunyikan sirene dua nada seperti gerbang toko.
 * Alarm berhenti sendiri begitu petugas menandainya selesai di /rfid/alarm.
 *
 * Catatan browser: suara baru boleh diputar setelah pengguna berinteraksi dengan
 * halaman, jadi ada tombol "Suara alarm" di bilah atas. Pilihannya diingat di
 * localStorage; bila sudah aktif tetapi browser masih menahan audio, sirene
 * menyala pada klik/ketikan pertama di halaman.
 *
 * Sirene fisik di pintu dinyalakan oleh reader lewat balasan /api/gate/scan
 * (alarm=true) - skrip ini untuk layar petugas / meja inventory.
 */
(function () {
    'use strict';
    var self = document.currentScript;
    var URL_STATUS = self && self.getAttribute('data-status');
    if (!URL_STATUS) return;

    var KUNCI = 'rfidSirenOn';
    var aktif = false;      // pengguna mengizinkan suara
    var senyap = false;     // dibisukan sementara oleh pengguna untuk alarm yang sama
    var ctx = null, osc = null, gain = null, timer = null;
    var terbuka = 0, terakhirId = null;
    var bar = null, tombol = null;

    try { aktif = window.localStorage.getItem(KUNCI) === '1'; } catch (e) { aktif = false; }

    function buatBilah() {
        bar = document.createElement('div');
        bar.id = 'rfidSirenBar';
        bar.setAttribute('role', 'alert');
        bar.style.cssText = 'display:none;position:sticky;top:0;z-index:9999;background:#c62828;color:#fff;'
            + 'padding:10px 18px;font:600 14px/1.3 system-ui,sans-serif;align-items:center;gap:14px;'
            + 'box-shadow:0 2px 10px rgba(0,0,0,.35);';
        document.body.insertBefore(bar, document.body.firstChild);
    }

    function buatTombol() {
        var slot = document.querySelector('.inv-headact, .rfid-headact');
        if (!slot) return;
        tombol = document.createElement('a');
        tombol.href = '#';
        tombol.style.cursor = 'pointer';
        tombol.addEventListener('click', function (ev) {
            ev.preventDefault();
            aktif = !aktif;
            try { window.localStorage.setItem(KUNCI, aktif ? '1' : '0'); } catch (e) { /* abaikan */ }
            senyap = false;
            if (aktif) { siapkanAudio(); nadaUji(); }
            perbarui();
        });
        slot.insertBefore(tombol, slot.firstChild);
        gambarTombol();
    }

    function gambarTombol() {
        if (!tombol) return;
        tombol.title = aktif ? 'Suara alarm gerbang AKTIF (klik untuk mematikan)'
                             : 'Suara alarm gerbang MATI (klik untuk mengaktifkan)';
        tombol.innerHTML = '<span class="material-icons">' + (aktif ? 'volume_up' : 'volume_off') + '</span>';
    }

    function siapkanAudio() {
        if (!ctx) {
            var AC = window.AudioContext || window.webkitAudioContext;
            if (!AC) return;
            ctx = new AC();
        }
        if (ctx.state === 'suspended') { try { ctx.resume(); } catch (e) { /* abaikan */ } }
    }

    function nadaUji() {
        if (!ctx) return;
        var o = ctx.createOscillator(), g = ctx.createGain();
        o.type = 'square'; o.frequency.value = 880; g.gain.value = 0.08;
        o.connect(g); g.connect(ctx.destination);
        o.start(); o.stop(ctx.currentTime + 0.25);
    }

    function mulaiSirene() {
        if (osc || !ctx) return;
        osc = ctx.createOscillator();
        gain = ctx.createGain();
        osc.type = 'square';
        gain.gain.value = 0.12;
        osc.connect(gain); gain.connect(ctx.destination);
        osc.start();
        var tinggi = false;
        function ganti() {
            if (!osc) return;
            tinggi = !tinggi;
            osc.frequency.setValueAtTime(tinggi ? 1050 : 720, ctx.currentTime);
        }
        ganti();
        timer = setInterval(ganti, 380);
    }

    function hentikanSirene() {
        if (timer) { clearInterval(timer); timer = null; }
        if (osc) { try { osc.stop(); } catch (e) { /* abaikan */ } osc = null; }
        gain = null;
    }

    function perbarui() {
        gambarTombol();
        if (!bar) return;
        if (terbuka > 0) {
            bar.style.display = 'flex';
            var judul = document.title.replace(/^\(!\)\s*/, '');
            document.title = '(!) ' + judul;
        } else {
            bar.style.display = 'none';
            document.title = document.title.replace(/^\(!\)\s*/, '');
        }
        if (terbuka > 0 && aktif && !senyap) {
            siapkanAudio();
            if (ctx && ctx.state === 'running') mulaiSirene();
        } else {
            hentikanSirene();
        }
    }

    function isiBilah(data) {
        var d = (data.latest && data.latest[0]) || null;
        var teks = document.createElement('span');
        teks.textContent = 'ALARM GERBANG RFID - ' + data.open + ' kejadian belum ditangani'
            + (d ? ': ' + d.label + ' (' + d.hasil + ', ' + d.waktu + ')' : '');
        teks.style.flex = '1';
        var lihat = document.createElement('a');
        lihat.href = URL_STATUS.replace('/status', '');
        lihat.textContent = 'Tangani';
        lihat.style.cssText = 'color:#fff;background:rgba(255,255,255,.22);padding:5px 12px;border-radius:6px;text-decoration:none;';
        var diam = document.createElement('button');
        diam.type = 'button';
        diam.textContent = 'Bisukan';
        diam.style.cssText = 'color:#fff;background:transparent;border:1px solid rgba(255,255,255,.6);'
            + 'padding:4px 12px;border-radius:6px;cursor:pointer;font:inherit;';
        diam.addEventListener('click', function () { senyap = true; perbarui(); });
        bar.innerHTML = '';
        bar.appendChild(teks); bar.appendChild(lihat); bar.appendChild(diam);
    }

    function tanya() {
        var x = new XMLHttpRequest();
        x.open('GET', URL_STATUS, true);
        x.setRequestHeader('Accept', 'application/json');
        x.onload = function () {
            if (x.status !== 200) return;
            var data;
            try { data = JSON.parse(x.responseText); } catch (e) { return; }
            terbuka = data.open || 0;
            var id = data.latest && data.latest[0] ? data.latest[0].id : null;
            if (id !== terakhirId) { senyap = false; terakhirId = id; }   // alarm baru -> bunyi lagi
            if (terbuka > 0) isiBilah(data);
            perbarui();
        };
        x.send();
    }

    function bukaKunciAudio() {
        if (aktif) { siapkanAudio(); perbarui(); }
    }

    function mulai() {
        buatBilah();
        buatTombol();
        document.addEventListener('click', bukaKunciAudio);
        document.addEventListener('keydown', bukaKunciAudio);
        tanya();
        setInterval(tanya, 3000);
    }

    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', mulai);
    else mulai();
})();
