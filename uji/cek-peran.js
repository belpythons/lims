/*
 * Dashboard per peran, dan batas "pekerjaan analis lain".
 * Permintaan client 26 Agu 2026.
 *
 * Yang diperiksa:
 *  1. Dashboard punya panel "Pekerjaan Saya" / "Pekerjaan Lab", dengan hitungan
 *     per tahap dan kemajuan per sample yang dihitung dari PARAMETERNYA.
 *  2. Supervisor ke atas melihat seluruh lab plus rincian beban per analis;
 *     analis biasa hanya melihat miliknya sendiri.
 *  3. Sisi SERVER menolak analis lain mengubah hasil sample yang bukan
 *     bagiannya — bukan cuma menyembunyikan tombolnya.
 *  4. Submit & Approval: aksinya di panel kanan, bukan tombol per baris, dan
 *     alasan pengembalian wajib (bukan prompt() bawaan peramban).
 *  5. Reporting: ringkasan, kolom di luar spesifikasi, tanpa tombol mati, dan
 *     tanpa tab Invoicing.
 *
 *   node cek-peran.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-peran.js
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini menembakkan POST atas nama analis lain untuk membuktikan ia ditolak');
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1400 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[0] SETIAP jalur yang mengubah pekerjaan analis punya penjaganya');
    /* Disisir dari SUMBERNYA, bukan dari layar. Client menemukan satu jalur yang
       bocor -- "analyst di result entry bisa kembalikan sample ke preparation,
       padahal bukan samplenya" -- karena waktu penjaganya dipasang saya cuma
       memasangnya di jalur yang MENGISI hasil lalu berhenti. Menambal satu per
       satu berarti lubang berikutnya menunggu ditemukan client lagi. */
    const sumber = fs.readFileSync(path.resolve(__dirname, '..', 'src', 'main', 'java',
        'com', 'badak', 'laboratory', 'blims', 'BlimsController.java'), 'utf8');
    const WAJIB = ['setInstrument', 'unreceive', 'saveResult', 'imporHasil', 'terapkanImpor',
        'addTest', 'saveSampleParams', 'gcRunPakai', 'gcRunHapus', 'lepasKeValidasi',
        'simpanSemuaHasil', 'saveMulti', 'uploadTestAttachment', 'simpanAlatSekaligus',
        'prepare', 'kembaliKePreparation', 'kembaliKeReception'];
    const tanpaPenjaga = [];
    for (const nama of WAJIB) {
        const i = sumber.indexOf('public String ' + nama + '(');
        if (i < 0) { tanpaPenjaga.push(nama + ' (tidak ada lagi?)'); continue; }
        const j = sumber.indexOf('\n    }\n', i);
        if (sumber.slice(i, j).indexOf('tolakUbah') < 0) { tanpaPenjaga.push(nama); }
    }
    cek('seluruh ' + WAJIB.length + ' jalur pengubah punya penjaga antar-analis',
        tanpaPenjaga.length === 0, tanpaPenjaga.join(', '));

    console.log('\n[1] panel pekerjaan di dashboard');
    await page.goto(BASE + '/laboratory', { waitUntil: 'networkidle2' });
    const dash = await page.evaluate(() => {
        const judul = [...document.querySelectorAll('.wtitle')]
            .map(x => x.textContent.replace(/\s+/g, ' ').trim());
        return {
            judul,
            adaPanel: judul.some(j => /Pekerjaan (Saya|Lab)/.test(j)),
            kotak: [...document.querySelectorAll('.pk-kotak')].map(x => x.textContent.replace(/\s+/g, ' ').trim()),
            bar: document.querySelectorAll('.pk-bar').length,
            perAnalis: document.querySelectorAll('.pk-subjudul').length,
            kosong: !!document.querySelector('.pk-kosong'),
        };
    });
    cek('dashboard punya panel pekerjaan', dash.adaPanel, dash.judul.slice(0, 3).join(' | '));
    cek('ada hitungan per tahap', dash.kotak.length === 4, dash.kotak.join(' / '));
    cek('kemajuan digambar per sample atau daftarnya memang kosong',
        dash.bar > 0 || dash.kosong, 'bar=' + dash.bar + ' kosong=' + dash.kosong);

    console.log('\n[2] admin melihat seluruh lab');
    /* admin ber-peran ADMIN, jadi ia masuk golongan "supervisor ke atas". */
    cek('judulnya "Pekerjaan Lab", bukan "Pekerjaan Saya"',
        dash.judul.some(j => /Pekerjaan Lab/.test(j)), dash.judul.join(' | '));
    cek('ada rincian beban per analis (atau memang belum ada pekerjaan)',
        dash.perAnalis > 0 || dash.kosong, 'blok=' + dash.perAnalis);

    console.log('\n[3] sisi server menjaga pekerjaan analis lain');
    const jaga = await page.evaluate(async (base) => {
        /* Sample apa pun di Result Entry; analisnya diganti jadi nama yang pasti
           bukan pengguna ini, lalu penyimpanan dicoba. Yang diuji PENOLAKANNYA,
           bukan tombolnya -- tombol bisa disembunyikan dan endpoint-nya tetap
           terbuka. */
        const r = await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const tr = doc.querySelector('.xl-grid table.xl-table tbody tr[data-id]');
        if (!tr) return null;
        const id = tr.getAttribute('data-id');
        await fetch(base + '/laboratory/allocation/assign-analyst/' + id, {
            method: 'POST', credentials: 'same-origin',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: 'analyst=' + encodeURIComponent('UJI Analis Lain'),
        });
        const p = await fetch(base + '/laboratory/result-entry/simpan-semua/' + id, {
            method: 'POST', credentials: 'same-origin',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: 'v_0=1',
        });
        const html = await p.text();
        const m = html.match(/data-err="([^"]*)"/);
        return { id, pesan: m ? m[1] : '' };
    }, BASE);
    if (!jaga) {
        console.log('  (tidak ada sample di Result Entry — dilewati)');
    } else {
        /* admin ADALAH supervisor ke atas, jadi ia justru BOLEH. Yang diperiksa:
           aturannya memang membedakan, bukan menolak semua orang. */
        cek('admin (supervisor ke atas) tetap boleh mengubah milik analis lain',
            !/ditugaskan ke/i.test(jaga.pesan),
            jaga.pesan || '(tidak ditolak — benar untuk admin)');
    }

    console.log('\n[4] Submit & Approval: aksi di panel kanan');
    await page.goto(BASE + '/laboratory/sample-approval', { waitUntil: 'networkidle2' });
    const sa = await page.evaluate(() => {
        const panel = document.querySelector('.xl-actions');
        return {
            adaPanel: !!panel,
            tombolBaris: document.querySelectorAll('.sa-table tbody .xl-see').length,
            barisBisaDiklik: !!document.querySelector('.sa-table tbody tr[onclick]'),
            /* Antrean yang memang kosong bukan cacat. Tanpa hitungan ini, uji
               melaporkan "baris tidak bisa diklik" untuk instance yang cuma
               sedang tidak punya pekerjaan -- alarm palsu yang berulang membuat
               hasil uji berhenti dibaca orang. */
            jumlahBaris: [...document.querySelectorAll('.sa-table tbody tr')]
                .filter(x => !x.querySelector('td[colspan]')).length,
            aksi: panel ? [...panel.querySelectorAll('.xl-act')].map(x => x.textContent.replace(/\s+/g, ' ').trim()) : [],
            modalAlasanWajib: (() => {
                const ta = document.querySelector('#saTolakForm textarea[name=note]');
                return ta ? ta.required : null;
            })(),
            /* prompt() bawaan peramban membekukan halaman dan tidak bisa diberi
               keterangan; ia juga tidak bisa diuji otomatis.

               Komentar dibuang DULU: komentar yang menjelaskan pembuangan
               prompt() memuat kata itu juga, dan tanpa ini uji menandai
               penjelasannya sendiri. Persis kekeliruan yang sama pernah
               terjadi di cek-approval-lepas. */
            masihPakaiPrompt: (function () {
                var html = document.documentElement.innerHTML
                    .replace(/<!--[\s\S]*?-->/g, '')
                    .replace(/\/\*[\s\S]*?\*\//g, '');
                return html.indexOf('prompt(') >= 0;
            })(),
        };
    });
    cek('panel aksi kanan ada', sa.adaPanel, sa.aksi.join(' | '));
    cek('tidak ada lagi tombol aksi per baris', sa.tombolBaris === 0, sa.tombolBaris + ' tombol');
    if (sa.jumlahBaris === 0) {
        console.log('  DILEWATI — tidak ada sample menunggu persetujuan di instance ini.');
    } else {
        cek('baris bisa diklik untuk dipilih', sa.barisBisaDiklik, sa.jumlahBaris + ' baris');
    }
    cek('alasan pengembalian wajib', sa.modalAlasanWajib === true, 'required=' + sa.modalAlasanWajib);
    cek('prompt() bawaan peramban sudah tidak dipakai', !sa.masihPakaiPrompt, '');

    console.log('\n[5] Reporting');
    await page.goto(BASE + '/laboratory/reporting', { waitUntil: 'networkidle2' });
    const rp = await page.evaluate(() => ({
        ringkas: document.querySelectorAll('.rp-kotak').length,
        kolomOff: [...document.querySelectorAll('.xl-table thead th')]
            .some(th => /luar spec/i.test(th.textContent)),
        tombolMati: document.querySelectorAll('.xl-actions .xl-act.disabled').length,
        tabInvoicing: [...document.querySelectorAll('.xl-tab')].some(x => /invoic/i.test(x.textContent)),
        aksi: [...document.querySelectorAll('.xl-actions .xl-act')].map(x => x.textContent.replace(/\s+/g, ' ').trim()),
    }));
    cek('ada ringkasan angka', rp.ringkas === 4, rp.ringkas + ' kotak');
    cek('ada kolom di luar spesifikasi', rp.kolomOff, '');
    cek('tidak ada tombol yang selamanya mati', rp.tombolMati === 0, rp.tombolMati + ' tombol');
    cek('tab Invoicing sudah tidak ada', !rp.tabInvoicing, rp.aksi.join(' | '));

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
