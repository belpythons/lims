/* Uji ujung-ke-ujung impor GC di Result Entry.
 *
 *   node cek-gc.js
 *   BLIMS_BASE=http://127.0.0.1:8103/blims node cek-gc.js
 *
 * Alurnya persis seperti yang dikerjakan analis: login, buka sample,
 * unggah dua berkas CSV GC, lihat baris rata-rata yang dihitung halaman,
 * lepas centang satu injeksi untuk memastikan rata-ratanya ikut berubah,
 * pasang lagi, lalu tekan Terapkan dan periksa nilai yang tersimpan.
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const SAMPLE = process.env.BLIMS_SAMPLE || '66';

/* Berkas contoh GC DICARI, bukan dipatok jalurnya. Skrip ini hidup di dua
   tempat — di dalam repo (`uji/`, berkas contohnya ikut terversi) dan di sandbox
   kerja (`LIMS/kerja/uicheck/`, yang punya node_modules tapi tidak punya berkas
   contohnya). Isinya harus sama persis di dua tempat itu, jadi jalurnya dicari
   dan yang pertama ketemu dipakai. */
const GC1 = '1150 LCS 20260820 071912_2_3 Decimal.csv';
const GC2 = '1151 LCS 20260820 071914_2_3 Decimal.csv';
function cariBerkasGc() {
    const dicoba = [];
    const calon = [
        process.env.BLIMS_CSV_DIR,
        path.join(__dirname, 'contoh-gc'),
        path.resolve(__dirname, '..', '..', 'B-LIMS', 'uji', 'contoh-gc'),
        path.resolve(__dirname, '..', '..', 'Berkas Update Besar 1 B-LIMS'),
    ].filter(Boolean);
    for (const dir of calon) {
        dicoba.push(dir);
        const langsung = [path.join(dir, GC1), path.join(dir, GC2)];
        if (langsung.every(fs.existsSync)) { return langsung; }
        // atau masih di dalam folder .sirslt asli keluaran alat
        const sirslt = [
            path.join(dir, '1150 LCS 20260820 071912.sirslt', GC1),
            path.join(dir, '1151 LCS 20260820 071914.sirslt', GC2),
        ];
        if (sirslt.every(fs.existsSync)) { return sirslt; }
    }
    /* Melempar dengan menyebut semua tempat yang dicoba — bukan mengembalikan
       jalur yang tidak ada — supaya kegagalannya terbaca sebagai "berkas
       contohnya tidak ada", bukan "fitur GC-nya rusak". */
    throw new Error('Berkas contoh GC tidak ketemu. Sudah dicoba:\n  '
        + dicoba.join('\n  ') + '\nSetel BLIMS_CSV_DIR ke folder yang memuatnya.');
}
const [CSV1, CSV2] = cariBerkasGc();

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new',
        args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });

    const galat = [];
    page.on('pageerror', e => galat.push('pageerror: ' + e.message));
    page.on('console', m => { if (m.type() === 'error') galat.push('console: ' + m.text()); });

    const lapor = (nama, ok, ket) =>
        console.log((ok ? '  OK   ' : '  GAGAL') + ' ' + nama + (ket ? '  -- ' + ket : ''));
    let gagal = 0;
    const cek = (nama, ok, ket) => { if (!ok) gagal++; lapor(nama, ok, ket); };

    // --- login -------------------------------------------------------------
    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    // --- unggah dua berkas GC ---------------------------------------------
    await page.goto(BASE + '/laboratory/result-entry?selected=' + SAMPLE,
        { waitUntil: 'networkidle2' });

    /* Nilai G-O2 sengaja dikotori dulu. Kalau tidak, uji "tersimpan 0.0485"
       bisa lolos hanya karena nilainya memang sudah ada dari jalanan
       sebelumnya -- bukan karena tombol Terapkan benar-benar menimpanya. */
    /* Kode parameter dibaca dari .re-kode, bukan dari nomor kolom: sejak
       Gelombang F kolom "Parameter" menampilkan NAMA parameternya (pH) dan
       kodenya pindah ke baris kecil di bawahnya. */
    const idO2 = await page.$$eval('table.xl-re tbody tr', tr => {
        for (const r of tr) {
            const k = r.querySelector('.re-kode');
            if (k && k.textContent.trim() === 'G-O2') {
                const f = r.querySelector('form[action*="/result-entry/save/"]');
                return f ? f.getAttribute('action').replace(/.*\/save\//, '') : null;
            }
        }
        return null;
    });
    cek('parameter G-O2 terpasang di sample', !!idO2, 'id=' + idO2);
    if (idO2) {
        await page.evaluate((id, base) => {
            const f = document.createElement('form');
            f.method = 'post';
            f.action = base + '/laboratory/result-entry/save/' + id;
            f.innerHTML = '<input name="selected" value="' + (new URL(location.href)).searchParams.get('selected') + '">'
                        + '<input name="value" value="999">';
            document.body.appendChild(f);
            f.submit();
        }, idO2, BASE);
        await page.waitForNavigation({ waitUntil: 'networkidle2' });
    }

    const input = await page.$('input[type=file]');
    cek('kotak unggah berkas ada', !!input);
    if (!input) { await browser.close(); process.exit(1); }
    await input.uploadFile(CSV1, CSV2);
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => {
            const f = document.querySelector('input[type=file]').closest('form');
            f.submit();
        }),
    ]);

    // --- pratinjau ---------------------------------------------------------
    // Pesan server tidak digambar sebagai banner; layout menitipkannya di
    // atribut #xlFlashData lalu JS memunculkannya sebagai toast.
    const bacaFlash = () => page.$eval('#xlFlashData',
        e => ((e.getAttribute('data-ok') || '') + (e.getAttribute('data-err') || '')).trim())
        .catch(() => '');

    const pesan = await bacaFlash();
    console.log('  pesan : ' + pesan.replace(/\s+/g, ' ').slice(0, 200));

    const ada = await page.$('.gc-tbl');
    cek('tabel Running tampil', !!ada);

    const baris = await page.$$eval('.gc-row', r => r.length).catch(() => 0);
    cek('dua injeksi terbaca', baris === 2, 'baris=' + baris);

    const manual = await page.$$eval('.gc-manual', r => r.length).catch(() => 0);
    cek('penanda Manual Mod. muncul 1x', manual === 1, 'jumlah=' + manual);

    const kolomTanpaParam = await page.$$eval('.gc-nomatch', r => r.length).catch(() => 0);
    cek('semua senyawa punya parameter', kolomTanpaParam === 0,
        'kolom tanpa parameter=' + kolomTanpaParam);

    // --- baris rata-rata dihitung halaman ----------------------------------
    const avg2 = await page.$$eval('.gc-avg [data-avg]',
        t => t.map(x => x.getAttribute('data-avg') + '=' + x.textContent.trim()));
    console.log('  rata-rata (2 injeksi) : ' + avg2.join('  '));
    const cariAvg = (k, arr) => {
        const s = arr.find(x => x.startsWith(k + '='));
        return s === undefined ? null : s.slice(k.length + 1);
    };
    // Oxygen: 0.048 dan 0.049 -> 0.0485
    cek('rata-rata Oxygen 0.0485', cariAvg('0', avg2) === '0.0485', 'dapat ' + cariAvg('0', avg2));
    // HHV: 1090.6 dan 1090.7 -> 1090.65
    cek('rata-rata HHV 1090.65', cariAvg('hhv', avg2) === '1090.65', 'dapat ' + cariAvg('hhv', avg2));

    // --- lepas centang injeksi kedua, rata-rata harus ikut berubah ---------
    await page.evaluate(() => {
        const c = document.querySelectorAll('.gc-pick');
        c[1].checked = false;
        c[1].dispatchEvent(new Event('change', { bubbles: true }));
    });
    const avg1 = await page.$$eval('.gc-avg [data-avg]',
        t => t.map(x => x.getAttribute('data-avg') + '=' + x.textContent.trim()));
    cek('lepas centang -> Oxygen jadi 0.048', cariAvg('0', avg1) === '0.048',
        'dapat ' + cariAvg('0', avg1));
    cek('lepas centang -> HHV jadi 1090.6', cariAvg('hhv', avg1) === '1090.6',
        'dapat ' + cariAvg('hhv', avg1));

    // --- pasang lagi lalu Terapkan -----------------------------------------
    await page.evaluate(() => {
        const c = document.querySelectorAll('.gc-pick');
        c[1].checked = true;
        c[1].dispatchEvent(new Event('change', { bubbles: true }));
    });
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => {
            document.querySelector('.gc-tbl').closest('form').submit();
        }),
    ]);

    const pesan2 = await bacaFlash();
    console.log('  pesan : ' + pesan2.replace(/\s+/g, ' ').slice(0, 220));
    cek('ada pesan "diterapkan"', /diterapkan/i.test(pesan2));

    // --- nilai tersimpan di Associated Tests -------------------------------
    const tersimpan = await page.$$eval('table.xl-re tbody tr', tr => tr.map(r => {
        const k = r.querySelector('.re-kode');
        const kode = k ? k.textContent.trim() : '';
        const inp = r.querySelector('input[name=value].re-in');
        return kode + '=' + (inp ? inp.value.trim() : '');
    }));
    const nilai = k => {
        const s = tersimpan.find(x => x.startsWith(k + '='));
        return s === undefined ? null : s.slice(k.length + 1);
    };
    console.log('  tersimpan : ' + tersimpan.filter(x => x.startsWith('G-')).join('  '));
    cek('G-O2 tersimpan 0.0485', nilai('G-O2') === '0.0485', 'dapat ' + nilai('G-O2'));
    cek('G-C1 tersimpan 93.205', nilai('G-C1') === '93.205', 'dapat ' + nilai('G-C1'));
    cek('G-C2 tersimpan 3.454', nilai('G-C2') === '3.454', 'dapat ' + nilai('G-C2'));
    cek('G-HHV tersimpan 1090.65', nilai('G-HHV') === '1090.65', 'dapat ' + nilai('G-HHV'));

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    if (galat.length) gagal++;
    console.log(gagal === 0 ? '\nSEMUA LOLOS' : '\n' + gagal + ' GAGAL');
    await browser.close();
    process.exit(gagal === 0 ? 0 : 1);
})();
