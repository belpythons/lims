/*
 * Tidak ada lagi klik yang memuat ulang halaman, dan nilai Running bisa
 * dibetulkan.
 *
 * Client 26 Agu (malam):
 *   "Kok yang di Injeksi GC (8) ... kalau saya klik checklistnya itu kayak ke
 *    refresh ya?, saya gamau begitu, tolong anda periksa juga semuanya"
 *   "angkanya juga tetap bisa diubah yaa kayak running 1 N2 itu 0.052, saya mau
 *    ganti jadi 0,53"
 *   "Sample Trail ... dibuatkan tombol gitu nah baru bisa lihat semua log nya"
 *
 * Yang diperiksa:
 *   1. Tidak ada satu pun form POST toggle yang tersisa di layar (disisir dari
 *      HTML-nya, bukan dari ingatan).
 *   2. Centang di chip DAN di tabel: keduanya tidak memuat ulang, dan saling
 *      menyeragamkan.
 *   3. Nilai Running bisa diketik, rata-ratanya ikut berubah, dan nilainya
 *      BENAR-BENAR tersimpan sesudah Simpan.
 *   4. Sample Trail ada di balik tombol dan isinya terbaca sebagai daftar.
 *
 *   node cek-gc-tanpa-muat-ulang.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini menyunting nilai injeksi GC lalu menyimpannya');
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1750, height: 1300 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    const id = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' });
        const d = new DOMParser().parseFromString(await r.text(), 'text/html');
        const tr = [...d.querySelectorAll('.xl-table tbody tr')]
            .find(x => (x.getAttribute('data-code') || '').startsWith('UJI-GAS-'));
        return tr ? tr.getAttribute('data-id') : null;
    }, BASE);
    if (!id) { console.log('Sample UJI-GAS- tidak ada.'); await browser.close(); process.exit(1); }
    await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });

    console.log('\n[1] tidak ada form POST toggle yang tersisa');
    /* Disisir dari HTML halamannya, bukan dari ingatan: pola "satu klik = satu
       kiriman" gampang tertinggal di satu tempat sementara diperbaiki di
       tempat lain -- itu persis yang terjadi kemarin. */
    const toggle = await page.evaluate(() => {
        const buruk = [];
        document.querySelectorAll('form[method=post]').forEach(f => {
            const hid = f.querySelector('input[type=hidden]');
            const isian = f.querySelectorAll('input:not([type=hidden]), select, textarea').length;
            const tombol = f.querySelectorAll('button, input[type=submit]').length;
            /* Toggle = form tanpa isian sama sekali, hanya hidden + satu tombol. */
            if (hid && isian === 0 && tombol === 1) {
                buruk.push((f.getAttribute('action') || '?').replace(/^.*\/blims/, ''));
            }
        });
        return buruk;
    });
    cek('tidak ada tombol yang mengirim form hanya untuk mengubah saklar',
        toggle.length === 0, toggle.join(' | ') || 'bersih');

    console.log('\n[2] centang chip & tabel: tanpa muat ulang, dan seragam');
    const jml = await page.evaluate(() => ({
        chip: document.querySelectorAll('.gc-cb').length,
        tabel: document.querySelectorAll('.kp-cb').length,
    }));
    cek('kedua tempat centangnya ada', jml.chip > 0 && jml.tabel > 0,
        'chip ' + jml.chip + ', tabel ' + jml.tabel);

    await page.evaluate(() => { window.__tetap = 'ya'; });
    const hasilChip = await page.evaluate(() => {
        const c = document.querySelector('.gc-cb');
        const id = c.getAttribute('data-run');
        c.click();
        const pasangan = document.querySelector('.kp-cb[data-run="' + id + '"]');
        return { tetap: window.__tetap === 'ya', chip: c.checked, tabel: pasangan ? pasangan.checked : null };
    });
    cek('klik di CHIP tidak memuat ulang halaman', hasilChip.tetap, '');
    cek('centang tabel ikut berubah', hasilChip.tabel === hasilChip.chip,
        'chip=' + hasilChip.chip + ' tabel=' + hasilChip.tabel);

    const hasilTabel = await page.evaluate(() => {
        const c = document.querySelector('.kp-cb');
        const id = c.getAttribute('data-run');
        c.click();
        const pasangan = document.querySelector('.gc-cb[data-run="' + id + '"]');
        return { tetap: window.__tetap === 'ya', tabel: c.checked, chip: pasangan ? pasangan.checked : null };
    });
    cek('klik di TABEL tidak memuat ulang halaman', hasilTabel.tetap, '');
    cek('centang chip ikut berubah', hasilTabel.chip === hasilTabel.tabel,
        'tabel=' + hasilTabel.tabel + ' chip=' + hasilTabel.chip);

    console.log('\n[3] nilai Running bisa dibetulkan dan tersimpan');
    await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });
    const sasaran = await page.evaluate(() => {
        const inp = document.querySelector('tr[data-run] input.kp-in-run');
        return inp ? { nama: inp.name, lama: inp.value } : null;
    });
    cek('nilai Running berupa kotak isian, bukan teks mati', !!sasaran,
        sasaran ? sasaran.nama + ' = ' + sasaran.lama : 'tidak ada kotak isian');
    if (sasaran) {
        const BARU = '0.531';
        const efek = await page.evaluate((nama, baru) => {
            const inp = document.querySelector('input[name="' + nama + '"]');
            const rataSebelum = document.querySelector('tr.kp-rata input.kp-in').value;
            inp.value = baru;
            inp.dispatchEvent(new Event('input', { bubbles: true }));
            return { rataSebelum, rataSesudah: document.querySelector('tr.kp-rata input.kp-in').value };
        }, sasaran.nama, BARU);
        cek('rata-rata ikut berubah waktu angkanya diketik',
            efek.rataSebelum !== efek.rataSesudah,
            efek.rataSebelum + ' -> ' + efek.rataSesudah);

        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
            page.evaluate(() => { document.getElementById('reForm').submit(); }),
        ]);
        const tersimpan = await page.evaluate(async (base, id, nama) => {
            const r = await fetch(base + '/laboratory/result-entry?selected=' + id, { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            const inp = d.querySelector('input[name="' + nama + '"]');
            return inp ? inp.getAttribute('value') : null;
        }, BASE, id, sasaran.nama);
        cek('nilai yang dibetulkan benar-benar tersimpan',
            tersimpan === BARU, 'terbaca kembali: ' + tersimpan);

        /* Dikembalikan seperti semula supaya sample contohnya tidak ditinggal
           dengan angka karangan. */
        await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });
        await page.evaluate((nama, lama) => {
            const inp = document.querySelector('input[name="' + nama + '"]');
            if (inp) { inp.value = lama; inp.dispatchEvent(new Event('input', { bubbles: true })); }
            document.querySelectorAll('.gc-cb').forEach(c => { if (!c.checked) { c.click(); } });
            document.getElementById('reForm').submit();
        }, sasaran.nama, sasaran.lama);
        await new Promise(r => setTimeout(r, 1500));
    }

    console.log('\n[4] Sample Trail di balik tombol');
    await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });
    const jejak = await page.evaluate(() => {
        const tombol = document.querySelector('.jk-buka');
        if (!tombol) { return { ada: false }; }
        const preLama = document.querySelector('.re-jejak');
        const sebelum = document.getElementById('jkModal').classList.contains('on');
        tombol.click();
        const modal = document.getElementById('jkModal');
        return {
            ada: true,
            preLama: !!preLama,
            tertutupAwalnya: !sebelum,
            terbuka: modal.classList.contains('on'),
            baris: document.querySelectorAll('#jkIsi .jk-baris').length,
            hitung: (document.getElementById('jkHitung') || {}).textContent || '',
            adaCari: !!document.getElementById('jkCari'),
        };
    });
    cek('ada tombol Sample Trail', jejak.ada, '');
    cek('jejaknya TIDAK lagi menempel di halaman', jejak.ada && !jejak.preLama, '');
    cek('awalnya tertutup, terbuka waktu tombolnya ditekan',
        jejak.tertutupAwalnya && jejak.terbuka, '');
    cek('isinya terbaca sebagai daftar berwaktu, bukan satu paragraf',
        jejak.baris > 0, jejak.baris + ' baris | ' + jejak.hitung);
    cek('bisa dicari di dalamnya', jejak.adaCari, '');

    console.log('\n[5] Preparation: simpan alat kembali ke panelnya');
    const prep = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/preparation', { credentials: 'same-origin' });
        const d = new DOMParser().parseFromString(await r.text(), 'text/html');
        return { jangkar: !!d.getElementById('panel-alat') };
    }, BASE);
    cek('panel alat punya jangkar supaya tidak terlempar ke atas',
        prep.jangkar, '');

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
