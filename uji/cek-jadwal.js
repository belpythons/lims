/* Uji layar Jadwal Rutin (Maintenance > Jadwal Rutin) dan mesin polanya.
 *
 *   node cek-jadwal.js
 *   BLIMS_BASE=http://127.0.0.1:8103/blims node cek-jadwal.js
 *
 * Semua baris uji yang dibuat di sini memakai sample point/parameter yang
 * memang ada, dan baris ujinya DIHAPUS lagi di akhir — tidak ada jadwal
 * karangan yang tertinggal.
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini menyimpan dan menghapus baris jadwal rutin');
const URL = BASE + '/laboratory/maintenance/general?tab=routine-schedule';

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new',
        args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1300 });

    const galat = [];
    page.on('pageerror', e => galat.push('pageerror: ' + e.message));
    page.on('console', m => { if (m.type() === 'error') galat.push('console: ' + m.text()); });

    let gagal = 0;
    const cek = (nama, ok, ket) => {
        if (!ok) gagal++;
        console.log((ok ? '  OK   ' : '  GAGAL') + ' ' + nama + (ket ? '  -- ' + ket : ''));
    };
    const bacaFlash = () => page.$eval('#xlFlashData',
        e => ((e.getAttribute('data-ok') || '') + (e.getAttribute('data-err') || '')).trim())
        .catch(() => '');

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    // ------------------------------------------------ 1. tabel jadwal
    console.log('\n[1] tabel jadwal');
    await page.goto(URL, { waitUntil: 'networkidle2' });

    const jml = await page.$$eval('.jr-tbl tbody tr', r => r.length);
    cek('ada baris jadwal', jml >= 50, 'baris=' + jml);

    const kolom = await page.$$eval('.jr-tbl thead tr:first-child th', th =>
        th.map(x => x.textContent.trim() + (x.colSpan > 1 ? '(' + x.colSpan + ')' : '')));
    console.log('  kepala : ' + kolom.join(' | '));
    cek('tujuh hari jadi kolom', kolom.filter(x => /\(3\)$/.test(x)).length === 7,
        'kolom hari=' + kolom.filter(x => /\(3\)$/.test(x)).length);

    /* Baris contoh yang jadwalnya sudah diketahui dari Parameter.jpeg dan
       harus terlihat persis begitu di kisi -- bukan sekadar "ada barisnya". */
    const ambilBaris = (sub, par) => page.evaluate((sub, par) => {
        for (const tr of document.querySelectorAll('.jr-tbl tbody tr')) {
            const kode = tr.querySelectorAll('.jr-kode');
            if (kode.length >= 2 && kode[0].textContent.trim() === sub
                && kode[1].textContent.trim() === par) {
                const sel = tr.querySelectorAll('.jr-sel');
                const on = [];
                sel.forEach((td, i) => { if (td.classList.contains('jr-on')) on.push(i); });
                return {
                    baca: tr.children[2].firstElementChild
                        ? tr.children[2].textContent.trim().split('\n')[0].trim()
                        : tr.children[2].textContent.trim(),
                    pola: kode[2] ? kode[2].textContent.trim() : '',
                    onIndex: on,
                    ragu: tr.classList.contains('jr-ragu'),
                };
            }
        }
        return null;
    }, sub, par);

    // Kisi dibaca kiri->kanan: index = hari*3 + shift, hari 0=Senin, shift 0=P,1=S,2=M.
    const idx = (hari, shift) => hari * 3 + shift;

    const fo = await ambilBaris('WL-P48-FO', 'W-PH-A');
    cek('P48 Filter Outlet / pH ada', !!fo);
    if (fo) {
        console.log('  P48-FO pH : pola=' + fo.pola + '  sel aktif=' + fo.onIndex.join(','));
        cek('  polanya *:S', fo.pola === '*:S', fo.pola);
        // sore tiap hari = 7 sel, tepat di kolom shift S tiap hari
        cek('  tepat 7 sel menyala', fo.onIndex.length === 7, 'jumlah=' + fo.onIndex.length);
        cek('  semuanya kolom Sore',
            fo.onIndex.every(i => i % 3 === 1), fo.onIndex.join(','));
    }

    const ft = await ambilBaris('WL-P36-FT', 'W-PH-A');
    cek('P36 Filter Tank / pH ada', !!ft);
    if (ft) {
        console.log('  P36-FT pH : pola=' + ft.pola + '  sel aktif=' + ft.onIndex.join(','));
        cek('  polanya RABU:S;MINGGU:S', ft.pola === 'RABU:S;MINGGU:S', ft.pola);
        cek('  Rabu sore + Minggu sore saja',
            ft.onIndex.length === 2 && ft.onIndex[0] === idx(2, 1) && ft.onIndex[1] === idx(6, 1),
            ft.onIndex.join(','));
    }

    const bw = await ambilBaris('WL-P31-BW', 'W-COND-B');
    cek('P31 Boiler Water / Conduct ada', !!bw);
    if (bw) {
        cek('  Senin pagi + Kamis pagi',
            bw.onIndex.length === 2 && bw.onIndex[0] === idx(0, 0) && bw.onIndex[1] === idx(3, 0),
            bw.onIndex.join(','));
    }

    const jw = await ambilBaris('WL-JW', 'W-MO');
    cek('Jacket Water / Mo ditandai perlu konfirmasi', !!jw && jw.ragu === true);

    // ------------------------------------------------ 2. yang belum dijadwalkan
    console.log('\n[2] pasangan yang belum punya jadwal');
    const chip = await page.$$eval('.jr-chip', c => c.map(x => x.textContent.trim()));
    console.log('  ' + chip.join('  |  '));
    /* Jumlah totalnya TIDAK diuji: basis data lokal masih memuat substance demo
       lama (FP0005, GC, MILK01, RAW-W01) yang di 8103 sudah dihapus waktu
       Gelombang B, jadi angkanya beda antar lingkungan. Yang diuji adalah hal
       yang harus benar di dua-duanya: keempat pasangan ❓ muncul, dan tidak ada
       pasangan yang SUDAH punya jadwal ikut terdaftar. */
    const wajib = ['(W-FE-UG)', '(W-CU)', '(W-FE-D)', '(W-NA-B)'];
    wajib.forEach(w => cek('pasangan ❓ ' + w + ' terdaftar',
        chip.some(c => c.endsWith(w)), chip.length + ' chip'));
    cek('tidak ada pasangan yang sudah dijadwalkan ikut terdaftar',
        !chip.some(c => /\(W-PH-A\)$|\(W-PO4\)$|\(W-SIO2-C\)$/.test(c)),
        chip.filter(c => /\(W-PH-A\)$|\(W-PO4\)$|\(W-SIO2-C\)$/.test(c)).join(' | '));

    // ------------------------------------------------ 3. penyunting kisi
    console.log('\n[3] penyunting kisi centang');
    await page.click('.xl-actions .xl-act.primary');
    await page.waitForSelector('#jrModal.show', { timeout: 5000 });

    const bacaPratinjau = () => page.$eval('#jrBaca', e => e.textContent.trim());
    cek('pratinjau awal kosong', (await bacaPratinjau()) === '(belum dijadwalkan)');

    // centang baris "Pagi" penuh lewat tombol ✓ -> harus jadi "Pagi tiap hari"
    await page.evaluate(() => {
        const t = Array.from(document.querySelectorAll('#jrForm .jr-btn'))
            .find(b => b.dataset.shift === 'P');
        t.click();
    });
    cek('centang sebaris jadi "Pagi tiap hari"',
        (await bacaPratinjau()) === 'Pagi tiap hari', await bacaPratinjau());

    // tambah Selasa malam -> "Pagi tiap hari + Selasa malam"
    await page.evaluate(() => {
        const c = Array.from(document.querySelectorAll('#jrForm .jr-cb'))
            .find(x => x.value === 'SELASA:M');
        c.checked = true;
        c.dispatchEvent(new Event('change', { bubbles: true }));
    });
    cek('tambah satu sel jadi "Pagi tiap hari + Selasa malam"',
        (await bacaPratinjau()) === 'Pagi tiap hari + Selasa malam', await bacaPratinjau());

    // ------------------------------------------------ 4. simpan lalu hapus lagi
    console.log('\n[4] simpan baris uji lalu hapus lagi');
    // Pasangan uji: sample point yang ada + parameter yang ada, tapi kombinasi
    // yang tidak dipakai jadwal asli, jadi tidak menimpa data sungguhan.
    await page.select('#jrSub', 'WL-JW');
    await page.select('#jrPar', 'W-PH-A');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => document.getElementById('jrForm').submit()),
    ]);
    const pesan = await bacaFlash();
    console.log('  pesan : ' + pesan);
    cek('tersimpan dengan kalimat jadwal yang benar',
        /Pagi tiap hari \+ Selasa malam/.test(pesan), pesan);

    const baru = await ambilBaris('WL-JW', 'W-PH-A');
    cek('baris uji muncul di tabel', !!baru);
    cek('  polanya dipadatkan jadi *:P;SELASA:M',
        !!baru && baru.pola === '*:P;SELASA:M', baru ? baru.pola : '-');
    cek('  8 sel menyala', !!baru && baru.onIndex.length === 8,
        baru ? String(baru.onIndex.length) : '-');

    // Ubah: kisi harus terisi ulang dari pola tersimpan (bolak-balik utuh)
    await page.evaluate(() => {
        for (const tr of document.querySelectorAll('.jr-tbl tbody tr')) {
            const k = tr.querySelectorAll('.jr-kode');
            if (k.length >= 2 && k[0].textContent.trim() === 'WL-JW'
                && k[1].textContent.trim() === 'W-PH-A') {
                tr.querySelector('.jr-btn').click();
                return;
            }
        }
    });
    await page.waitForSelector('#jrModal.show', { timeout: 5000 });
    cek('Ubah memuat ulang kisi dengan benar',
        (await bacaPratinjau()) === 'Pagi tiap hari + Selasa malam', await bacaPratinjau());
    await page.evaluate(() => document.getElementById('jrModal').classList.remove('show'));

    // hapus baris uji
    page.on('dialog', async d => { await d.accept(); });
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => {
            for (const tr of document.querySelectorAll('.jr-tbl tbody tr')) {
                const k = tr.querySelectorAll('.jr-kode');
                if (k.length >= 2 && k[0].textContent.trim() === 'WL-JW'
                    && k[1].textContent.trim() === 'W-PH-A') {
                    tr.querySelector('form').submit();
                    return;
                }
            }
        }),
    ]);
    console.log('  pesan : ' + await bacaFlash());
    cek('baris uji sudah tidak ada lagi', (await ambilBaris('WL-JW', 'W-PH-A')) === null);

    const akhir = await page.$$eval('.jr-tbl tbody tr', r => r.length);
    cek('jumlah baris kembali seperti semula', akhir === jml, 'awal=' + jml + ' akhir=' + akhir);

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    if (galat.length) gagal++;
    console.log(gagal === 0 ? '\nSEMUA LOLOS' : '\n' + gagal + ' GAGAL');
    await browser.close();
    process.exit(gagal === 0 ? 0 : 1);
})();
