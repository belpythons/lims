/* Uji ujung-ke-ujung impor GC di Result Entry.
 *
 *   node cek-gc.js
 *   BLIMS_BASE=http://127.0.0.1:8103/blims node cek-gc.js
 *
 * Alurnya persis seperti yang dikerjakan analis SESUDAH perombakan:
 * login, buka sample, unggah dua berkas CSV GC — nilainya LANGSUNG
 * mendarat di tabel hasil tanpa layar pratinjau dan tanpa tombol Terapkan
 * — lalu unggah lagi untuk memastikan injeksinya MENUMPUK jadi Running
 * berikutnya, dan keluarkan satu injeksi untuk memastikan rata-ratanya
 * dihitung ulang.
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini menghapus lalu menambah injeksi GC pada sample sungguhan');
/* Id-nya TIDAK dipaku. '66' dulu nomor dari basis data laptop yang lama; di
   basis data yang baru disemai ia tidak menunjuk apa pun dan seluruh uji ini
   gagal dengan "Sample tidak ditemukan". Diisi dari layar sesudah login. */
let SAMPLE = process.env.BLIMS_SAMPLE || '';
/* Hanya di localhost injeksi lama dihapus supaya uji ini bisa diulang.
   Di server sungguhan, Running yang ada bisa milik pekerjaan orang lain. */
const LOKAL = /localhost|127\.0\.0\.1/.test(BASE);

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

    // --- sample gas dicari di antrean, bukan dipaku ------------------------
    if (!SAMPLE) {
        SAMPLE = await page.evaluate(async (base) => {
            const d = new DOMParser().parseFromString(
                await (await fetch(base + '/laboratory/result-entry',
                    { credentials: 'same-origin' })).text(), 'text/html');
            const brs = [...d.querySelectorAll('.xl-table tbody tr[data-id]')];
            const gas = brs.find(x => (x.getAttribute('data-code') || '').startsWith('UJI-GAS-'));
            return (gas || brs[0]) ? (gas || brs[0]).getAttribute('data-id') : '';
        }, BASE);
    }
    if (!SAMPLE) {
        console.log('DILEWATI: tidak ada sample di antrean Result Entry.');
        await browser.close();
        process.exit(0);
    }

    // --- unggah dua berkas GC ---------------------------------------------
    await page.goto(BASE + '/laboratory/result-entry?selected=' + SAMPLE,
        { waitUntil: 'networkidle2' });

    /* Injeksi lama dihapus dulu supaya jalanan ke-N sama saja dengan jalanan
       pertama. Form hapusnya punya onsubmit=confirm(), tapi form.submit() dari
       skrip memang melewati handler onsubmit -- jadi tidak ada dialog yang
       menggantung sesi. */
    const bukaSample = () => page.goto(BASE + '/laboratory/result-entry?selected=' + SAMPLE,
        { waitUntil: 'networkidle2' });

    /* Menunggu sampai URL-nya benar-benar halaman Result Entry lagi. Dibaca dari
       sisi Node supaya tidak terganggu navigasi yang sedang berlangsung, dan
       tanpa memuat ulang supaya pesan flash pada halaman tujuan tidak hilang. */
    const tungguHalaman = async () => {
        for (let i = 0; i < 60; i++) {
            if (/\/laboratory\/result-entry(\?|$)/.test(page.url())) { return true; }
            await new Promise(r => setTimeout(r, 200));
        }
        return false;
    };
    let dibersihkan = 0;
    if (LOKAL) {
        for (let putaran = 0; putaran < 60; putaran++) {
            await bukaSample();
            const ada = await page.$('.gc-chip form[action*="/hapus"]');
            if (!ada) { break; }
            await Promise.all([
                page.waitForNavigation({ waitUntil: 'networkidle2' }),
                page.evaluate(() => document.querySelector('.gc-chip form[action*="/hapus"]').submit()),
            ]);
            await tungguHalaman();
            dibersihkan++;
        }
    }
    await bukaSample();
    const chipAwal = (await page.$$('.gc-chip')).length;
    console.log('  injeksi lama : ' + (LOKAL ? dibersihkan + ' dihapus, sisa ' + chipAwal
                                             : chipAwal + ' dibiarkan (bukan localhost)'));

    /* Nilai G-O2 sengaja dikotori dulu. Kalau tidak, uji "tersimpan 0.0485"
       bisa lolos hanya karena nilainya memang sudah ada dari jalanan
       sebelumnya -- bukan karena unggahannya benar-benar menimpanya. */
    /* Kode parameter dibaca dari .re-kode, bukan dari nomor kolom: sejak
       Gelombang F kolom "Parameter" menampilkan NAMA parameternya (pH) dan
       kodenya pindah ke baris kecil di bawahnya. */
    /* Dikotori lewat kotak nilai di baris rata-rata tabel komposisi, lalu
       disimpan dengan tombol Save yang sama seperti yang dipakai orang.

       Tombol Save PER PARAMETER yang dulu dipakai di sini sudah tidak ada --
       seluruh Langkah 1-3 kini satu formulir dengan satu tombol. Mencarinya
       akan selalu menghasilkan null, dan uji ini gagal tanpa ada yang rusak. */
    const idO2 = await page.evaluate(() => {
        const tbl = document.querySelector('.kp-tabel');
        if (!tbl) { return null; }
        const th = [...tbl.querySelectorAll('thead th')];
        const i = th.findIndex(h => /^O2$/i.test(
            ((h.querySelector('span') || {}).textContent || '').trim()));
        if (i < 0) { return null; }
        const rata = tbl.querySelector('tr.kp-rata');
        const inp = rata ? rata.children[i].querySelector('input') : null;
        return inp ? inp.name : null;
    });
    cek('parameter G-O2 terpasang di sample', !!idO2, 'kotak=' + idO2);
    if (idO2) {
        /* Diketik lalu disimpan lewat tombol Save yang sama seperti orang.
           Menyimpan sekarang terjadi DI TEMPAT, jadi yang ditunggu bukan
           navigasi melainkan sampai nilainya benar-benar tergambar ulang. */
        await page.evaluate((nama) => {
            const inp = document.querySelector('input[name="' + nama + '"]');
            if (inp) { inp.value = '999'; inp.dispatchEvent(new Event('input', { bubbles: true })); }
            const f = document.getElementById('reForm');
            const b = [...f.querySelectorAll('button[type=submit]')].find(x => !x.hasAttribute('name'));
            (b || f).click();
        }, idO2);
        await page.waitForFunction((nama) => {
            const inp = document.querySelector('input[name="' + nama + '"]');
            return inp && inp.value.trim() === '999';
        }, { timeout: 15000 }, idO2).catch(() => {});
        await new Promise(r => setTimeout(r, 700));
    }

    const input = await page.$('input[type=file]');
    cek('kotak unggah berkas ada', !!input, page.url());
    if (!input) { await browser.close(); process.exit(1); }
    await input.uploadFile(CSV1, CSV2);
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => {
            const f = document.querySelector('input[type=file]').closest('form');
            f.submit();
        }),
    ]);
    await tungguHalaman();

    // --- nilainya harus LANGSUNG tersimpan, tanpa Terapkan -----------------
    // Pesan server tidak digambar sebagai banner; layout menitipkannya di
    // atribut #xlFlashData lalu JS memunculkannya sebagai toast.
    const bacaFlash = () => page.$eval('#xlFlashData',
        e => ((e.getAttribute('data-ok') || '') + (e.getAttribute('data-err') || '')).trim())
        .catch(() => '');

    console.log('  pesan : ' + (await bacaFlash()).replace(/\s+/g, ' ').slice(0, 200));

    cek('TIDAK ada lagi layar pratinjau GC', !(await page.$('.gc-tbl')));
    const adaTerapkan = await page.$$eval('button', b => b.some(x => /Terapkan/i.test(x.textContent)));
    cek('TIDAK ada lagi tombol Terapkan', !adaTerapkan);

    /* Mengubah centang satu injeksi lalu menyimpannya. Penyimpanan sekarang
       terjadi DI TEMPAT (tidak berpindah halaman), jadi yang ditunggu bukan
       navigasi melainkan sampai chip-nya benar-benar tergambar ulang dengan
       keadaan yang diminta. Menunggu sekian milidetik lalu berharap akan
       menghasilkan uji yang lulus-gagal bergantian tanpa sebab. */
    const ubahCentang = async (indeks, mau) => {
        await page.evaluate((i, m) => {
            const cb = document.querySelectorAll('.gc-cb')[i];
            if (!cb) { return; }
            if (cb.checked !== m) { cb.click(); }
            const f = document.getElementById('reForm');
            const b = [...f.querySelectorAll('button[type=submit]')].find(x => !x.hasAttribute('name'));
            (b || f).click ? (b || f).click() : f.submit();
        }, indeks, mau);
        await page.waitForFunction((i, m) => {
            const cb = document.querySelectorAll('.gc-cb')[i];
            return cb && cb.checked === m;
        }, { timeout: 15000 }, indeks, mau).catch(() => {});
        await new Promise(r => setTimeout(r, 900));
    };

    const bacaChip = () => page.$$eval('.gc-chip', c => c.map(x => ({
        nama: ((x.querySelector('.gc-chip-nama b') || {}).textContent || '').trim(),
        dipakai: !x.classList.contains('gc-off'),
        manual: !!x.querySelector('.gc-manual'),
    })));

    let chip = await bacaChip();
    console.log('  injeksi : ' + chip.map(c => c.nama + (c.dipakai ? '[v]' : '[ ]')).join(' '));
    cek('dua injeksi tersimpan sebagai Running', chip.length === chipAwal + 2,
        'jumlah=' + chip.length + ' (sebelumnya ' + chipAwal + ')');
    cek('penanda Manual Mod. muncul dari berkas yang memang bertanda',
        chip.filter(c => c.manual).length >= 1,
        'jumlah=' + chip.filter(c => c.manual).length);

    /* Nilai dibaca dari DUA tempat, karena memang ada di dua tempat:
         - tabel tegak  -> parameter biasa
         - tabel komposisi, baris rata-rata -> senyawa gas
       Membaca satu tempat saja membuat seluruh pemeriksaan nilai berbunyi null
       dan menuduh tanpa dasar, padahal angkanya tersimpan dengan benar. */
    const bacaNilai = () => page.evaluate(() => {
        const out = [];
        document.querySelectorAll('table.xl-re tbody tr').forEach(r => {
            const k = r.querySelector('.re-kode');
            const v = r.querySelector('input.re-in');
            if (k && v) { out.push(k.textContent.trim() + '=' + v.value.trim()); }
        });
        document.querySelectorAll('.kp-tabel').forEach(tbl => {
            const th = [...tbl.querySelectorAll('thead th')];
            const rata = tbl.querySelector('tr.kp-rata');
            if (!rata) { return; }
            const td = [...rata.children];
            th.forEach((h, i) => {
                const judul = ((h.querySelector('span') || {}).textContent || '').trim();
                const inp = td[i] ? td[i].querySelector('input') : null;
                if (judul && inp) { out.push(judul + '=' + inp.value.trim()); }
            });
        });
        return out;
    });
    /* Judul kolom komposisi memakai kode pendek ("O2"), karena tabel melintang
       dengan judul panjang jadi selebar layar sendiri. Jadi dicoba kode penuh
       lebih dulu, lalu bentuk pendeknya. */
    const ambil = (arr, k) => {
        for (const kunci of [k, k.replace(/^G-/, '')]) {
            const s = arr.find(x => x.startsWith(kunci + '='));
            if (s) { return s.slice(kunci.length + 1); }
        }
        return null;
    };

    let nilai = await bacaNilai();
    console.log('  tersimpan : ' + nilai.filter(x => x.startsWith('G-')).join('  '));
    /* Angka pastinya hanya bermakna kalau injeksi yang ada TEPAT dua berkas
       contoh itu. Di server sungguhan Running lain ikut masuk rata-rata, jadi
       yang diperiksa cuma bahwa nilainya terisi angka. */
    if (chipAwal === 0) {
        cek('G-O2 = rata-rata 2 injeksi (0.0485)', ambil(nilai, 'G-O2') === '0.0485', 'dapat ' + ambil(nilai, 'G-O2'));
        cek('G-C1 = 93.205', ambil(nilai, 'G-C1') === '93.205', 'dapat ' + ambil(nilai, 'G-C1'));
        cek('G-C2 = 3.454', ambil(nilai, 'G-C2') === '3.454', 'dapat ' + ambil(nilai, 'G-C2'));
        cek('G-HHV = 1090.65', ambil(nilai, 'G-HHV') === '1090.65', 'dapat ' + ambil(nilai, 'G-HHV'));
    } else {
        cek('nilai rata-rata terisi angka',
            ['G-O2', 'G-C1', 'G-C2', 'G-HHV'].every(k => /^[0-9.]+$/.test(ambil(nilai, k) || '')),
            'DILEWATI angka pastinya: sudah ada ' + chipAwal + ' Running sebelumnya');
    }
    const o2DuaInjeksi = ambil(nilai, 'G-O2');

    // --- unggah LAGI: harus jadi Running berikutnya, bukan menimpa ----------
    const input2 = await page.$('input[type=file]');
    await input2.uploadFile(CSV1);
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => document.querySelector('input[type=file]').closest('form').submit()),
    ]);
    await tungguHalaman();
    chip = await bacaChip();
    console.log('  sesudah unggah ulang : ' + chip.map(c => c.nama).join(' '));
    cek('unggahan kedua MENAMBAH Running, bukan menimpa', chip.length === chipAwal + 3,
        'jumlah=' + chip.length);
    cek('nomor Running berurut tanpa bolong',
        chip.map((c, i) => c.nama === 'Running ' + (i + 1)).every(Boolean),
        chip.map(c => c.nama).join('|'));

    /* 1150 Oxygen 0.048, 1151 Oxygen 0.049, lalu 1150 lagi 0.048
       -> (0.048 + 0.049 + 0.048) / 3 = 0.048333 */
    nilai = await bacaNilai();
    cek('rata-rata ikut berubah sesudah injeksi ketiga',
        ambil(nilai, 'G-O2') !== o2DuaInjeksi,
        'dari ' + o2DuaInjeksi + ' jadi ' + ambil(nilai, 'G-O2'));
    const o2TigaInjeksi = ambil(nilai, 'G-O2');

    /* Mengeluarkan injeksi dari rata-rata = MENGUBAH CENTANG lalu menyimpan,
       persis seperti yang dilakukan orang.

       BUKAN `.gc-chip form` — sejak chip jadi kotak centang biasa, satu-satunya
       form yang tersisa di dalam chip adalah form HAPUS INJEKSI, dan baris lama
       di sini akan benar-benar menghapusnya. */
    await ubahCentang(0, false);
    chip = await bacaChip();
    cek('injeksi yang dikeluarkan TIDAK hilang, hanya ditandai',
        chip.length === chipAwal + 3 && chip.filter(c => !c.dipakai).length === 1,
        chip.map(c => c.nama + (c.dipakai ? '[v]' : '[ ]')).join(' '));
    nilai = await bacaNilai();
    cek('rata-rata dihitung ulang tanpa injeksi itu',
        ambil(nilai, 'G-O2') !== o2TigaInjeksi,
        'dari ' + o2TigaInjeksi + ' jadi ' + ambil(nilai, 'G-O2'));

    // --- kembalikan supaya sample-nya tidak ditinggal setengah jalan --------
    await ubahCentang(0, true);
    chip = await bacaChip();
    cek('bisa dipakai lagi', chip.filter(c => c.dipakai).length === chipAwal + 3,
        chip.map(c => c.nama + (c.dipakai ? '[v]' : '[ ]')).join(' '));
    nilai = await bacaNilai();
    cek('rata-ratanya pulih ke nilai tiga injeksi', ambil(nilai, 'G-O2') === o2TigaInjeksi,
        'dapat ' + ambil(nilai, 'G-O2') + ', diharapkan ' + o2TigaInjeksi);

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    if (galat.length) gagal++;
    console.log(gagal === 0 ? '\nSEMUA LOLOS' : '\n' + gagal + ' GAGAL');
    await browser.close();
    process.exit(gagal === 0 ? 0 : 1);
})();
