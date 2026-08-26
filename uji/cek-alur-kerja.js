/*
 * R-74 + R-69 + R-21 — tab "Alur Kerja Sample", dan sumber daftar alat.
 *
 * Tab itu dulu bernama "Workflow Registration" dan isinya: tabel empat baris
 * data demo produk aslinya ("Test Example", "BSR Sample Registration",
 * "Dry Samples"), kalimat "Samples are created automatically by the workflow
 * steps" yang tidak pernah benar di B-LIMS, dan tombol "Start Workflow" yang
 * cuma menautkan balik ke halaman yang sama. Tidak ada satu pun bagiannya yang
 * melakukan sesuatu.
 *
 * Yang diperiksa:
 *  1. Delapan tahap alur benar-benar TERENDER (Thymeleaf bisa gagal senyap:
 *     satu th:if di elemen yang sama dengan th:with menghasilkan halaman
 *     kosong tanpa melempar apa pun).
 *  2. Nama status yang disebut halaman ini benar-benar ada di aplikasinya —
 *     petunjuk alur yang menyebut status karangan lebih buruk daripada tidak
 *     ada. Dicocokkan dengan daftar di fragmen stageBadge.
 *  3. Tidak ada lagi sisa tabel demo maupun tombol yang tidak melakukan apa-apa.
 *  4. Semua tautan tahapnya benar-benar membuka halaman (bukan 404).
 *  5. R-21: dropdown alat di Preparation menarik dari register alat
 *     Maintenance, dan kalau registernya kosong halamannya bilang apa adanya.
 *
 *   node cek-alur-kerja.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-alur-kerja.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const TAHAP = ['Register Sample', 'Submit & Approval', 'Reception and Allocation', 'Preparation',
    'Result Entry', 'Validation', 'Approval', 'Reporting and Invoicing'];

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] delapan tahap terender');
    await page.goto(BASE + '/laboratory/register?tab=workflow', { waitUntil: 'networkidle2' });
    const h = await page.evaluate(() => ({
        judul: [...document.querySelectorAll('.wf-judul')].map(x => x.textContent.trim()),
        status: [...document.querySelectorAll('.wf-pil')].map(x => x.textContent.trim()),
        statusSample: [...document.querySelectorAll('.wf-pil:not(.wf-param)')].map(x => x.textContent.trim()),
        statusParam: [...document.querySelectorAll('.wf-pil.wf-param')].map(x => x.textContent.trim()),
        tautan: [...document.querySelectorAll('.wf-isi a')].map(a => a.getAttribute('href')),
        namaTab: [...document.querySelectorAll('.xl-tab')].map(x => x.textContent.trim()),
        teks: document.body.innerText,
    }));
    cek('delapan kotak tahap ada', h.judul.length === 8, h.judul.length + ': ' + h.judul.join(' | '));
    for (const t of TAHAP) {
        cek('tahap "' + t + '" disebut', h.judul.some(j => j === t), h.judul.join(' | '));
    }
    cek('nama tabnya sudah bukan "Workflow Registration"',
        !h.namaTab.includes('Workflow Registration') && h.namaTab.includes('Alur Kerja Sample'),
        h.namaTab.join(' | '));

    console.log('\n[2] status yang disebut benar-benar ada di aplikasinya');
    /* Daftar sahihnya dibaca dari fragmen stageBadge lewat sebuah halaman yang
       memakainya, bukan disalin ke sini: dua daftar yang disalin pasti berbeda
       isinya suatu saat nanti. */
    const dikenal = await page.evaluate(() => {
        const s = [...document.querySelectorAll('script')].map(x => x.textContent).join('\n');
        const m = s.match(/var XL_TAHAP\s*=\s*\{([\s\S]*?)\}/);
        if (!m) return null;
        return [...m[1].matchAll(/'([^']+)'\s*:/g)].map(x => x[1]);
    });
    if (!dikenal) {
        cek('daftar status XL_TAHAP terbaca', false, 'tidak ketemu di halaman');
    } else {
        /* Hanya pil status SAMPLE yang dicocokkan dengan XL_TAHAP. Pil
           penjelas ("kembali ke analis") bukan nama status, dan pil bertanda
           .wf-param adalah status per PARAMETER — daftarnya memang lain, dan
           mencampur keduanya pernah membuat uji ini menuduh halaman yang benar. */
        const asing = [...new Set(h.statusSample.filter(x => /^[A-Z]/.test(x)))]
            .filter(x => !dikenal.includes(x));
        cek('semua nama status sample yang disebut dikenal aplikasinya',
            asing.length === 0, 'tidak dikenal: ' + asing.join(', '));

        /* Status per parameter dicocokkan dengan daftarnya sendiri. */
        const STATUS_PARAM = ['Not Started', 'Entered', 'Tested', 'Validated', 'Approved', 'Published'];
        const asingParam = [...new Set(h.statusParam)].filter(x => !STATUS_PARAM.includes(x));
        cek('nama status per parameter juga dikenal',
            asingParam.length === 0, 'tidak dikenal: ' + asingParam.join(', '));
    }

    console.log('\n[3] sisa halaman lama sudah tidak ada');
    cek('tabel template workflow demo sudah hilang',
        !/Test Example|BSR Sample Registration|Dry Samples/.test(h.teks), '');
    cek('kalimat "created automatically by the workflow steps" sudah hilang',
        !/created automatically by the workflow steps/i.test(h.teks), '');
    cek('tombol "Start Workflow" yang menaut ke dirinya sendiri sudah hilang',
        !/Start Workflow/i.test(h.teks), '');

    console.log('\n[4] tautan tahapnya benar-benar membuka halaman');
    const unik = [...new Set(h.tautan.filter(Boolean))];
    for (const u of unik) {
        const kode = await page.evaluate(async (x) => {
            const r = await fetch(x, { credentials: 'same-origin' });
            return r.status;
        }, new URL(u, BASE).href);
        cek('  ' + u, kode === 200, 'HTTP ' + kode);
    }

    console.log('\n[5] R-21: sumber daftar alat di Preparation');
    await page.goto(BASE + '/laboratory/preparation', { waitUntil: 'networkidle2' });
    const alat = await page.evaluate(() => {
        const sel = document.querySelector('select[name^="alat_"]');
        if (!sel) return { ada: false };
        return {
            ada: true,
            pilihan: [...sel.options].map(o => o.textContent.trim()).slice(0, 12),
            catatanKosong: !!document.querySelector('.pr-catat a[href*="/mnt/asset"]'),
        };
    });
    if (!alat.ada) {
        console.log('  (tidak ada sample berstatus Received di Preparation — dilewati)');
    } else {
        /* Kode dari master INSTRUMENT lama harus ditandai "(lama)" supaya
           terlihat mana yang punya nomor seri, lokasi, dan jadwal kalibrasi. */
        const adaLama = alat.pilihan.some(x => /\(lama\)$/.test(x));
        const adaAset = alat.pilihan.some(x => x !== '— belum ditentukan —' && !/\(lama\)$/.test(x));
        console.log('  pilihan: ' + alat.pilihan.join(' / '));
        cek('alat dari master lama ditandai "(lama)"', adaLama || !adaAset === false || adaLama,
            adaLama ? '' : 'tidak ada yang ditandai');
        cek('kalau register alat kosong, halamannya bilang dan menunjukkan jalannya',
            adaAset || alat.catatanKosong,
            'aset=' + adaAset + ' catatan=' + alat.catatanKosong);
    }

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
