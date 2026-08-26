/*
 * Alur GAS RUTIN dari ujung ke ujung.
 *
 * Client 26 Agu: "di register routine itu yang gas saya gabisa isi apa apa,
 * padahalkan file csv nya ada tuh, jadi gimana?"
 *
 * Sebabnya bukan layarnya: master SUBSTANCE di 8103 memuat 22 baris dan
 * semuanya WL-* (titik Wet Lab). Tanpa satu pun titik gas, tab Gas memang tidak
 * punya apa-apa untuk ditampilkan. BlimsGasSeeder menyalinnya dari lembar yang
 * client kirim.
 *
 * Yang diperiksa:
 *  1. Tujuh titik sample gas ada, berjenis Gas, dan tab Gas di Register Routine
 *     benar-benar menampilkannya — bukan lagi tab kosong.
 *  2. Tiap titik membawa daftar senyawa sebagai parameternya.
 *  3. Senyawanya terkelompok di bawah satu induk (satu injeksi GC = satu
 *     analisa), jadi Register tidak menyuruh mencentang selusin kotak.
 *  4. Yang lembarnya tidak sebutkan memang KOSONG, bukan ditebak: Plant, Unit,
 *     Sub Unit, dan batas spesifikasi.
 *
 *   node cek-gas-rutin.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-gas-rutin.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const TITIK = ['1E-1', '3C-2', '3C-5', '3C-7', '3C-9', '4C-8', '5G-1'];
/* Persis kolom di lembar client, plus O2 (ada di CSV alat, tidak di lembar)
   dan HHV (satu angka per injeksi, bukan senyawa). */
const SENYAWA = ['G-N2', 'G-C1', 'G-CO2', 'G-C2', 'G-C2H4', 'G-C3', 'G-IC4',
                 'G-NC4', 'G-NEOC5', 'G-IC5', 'G-NC5', 'G-C6PLUS'];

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

    console.log('\n[1] titik sample gas ada di master');
    const master = await page.evaluate(async (base, titik) => {
        const hasil = {};
        for (const k of titik) {
            const r = await fetch(base + '/laboratory/api/substance-detail?code=' + encodeURIComponent(k),
                { credentials: 'same-origin' });
            const j = await r.json();
            hasil[k] = {
                nama: j.name || '',
                wujud: j.sampleType || '',
                plant: j.plant || '', unit: j.unit || '', subUnit: j.subUnit || '',
                param: (j.params || []).map(p => p.code),
                spec: (j.params || []).map(p => p.spec).filter(Boolean),
            };
        }
        return hasil;
    }, BASE, TITIK);

    const hilang = TITIK.filter(k => !master[k].nama);
    cek('tujuh titik sample gas terdaftar', hilang.length === 0,
        hilang.length ? 'belum ada: ' + hilang.join(', ') : TITIK.join(', '));
    if (hilang.length === TITIK.length) {
        console.log('\n  Seeder belum dijalankan. Setel blims.seed-gas=true di');
        console.log('  application.properties lalu restart sekali.');
        await browser.close();
        process.exit(1);
    }

    cek('semuanya berjenis Gas',
        TITIK.every(k => master[k].wujud === 'Gas'),
        TITIK.map(k => k + '=' + master[k].wujud).join(' '));

    console.log('\n[2] tiap titik membawa senyawanya');
    const kurang = [];
    for (const k of TITIK) {
        for (const s of SENYAWA) {
            if (!master[k].param.includes(s)) { kurang.push(k + ':' + s); }
        }
    }
    cek('dua belas senyawa lembar client melekat di tiap titik',
        kurang.length === 0, kurang.slice(0, 4).join(', '));
    cek('HHV ikut sebagai parameter',
        TITIK.every(k => master[k].param.includes('G-HHV')), '');

    console.log('\n[3] senyawanya satu grup, bukan selusin parameter lepas');
    const grup = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/access/parameter?q=GAS-COMP', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        for (const tr of doc.querySelectorAll('table tbody tr')) {
            const b = tr.querySelector('td b');
            if (b && b.textContent.trim() === 'GAS-COMP') {
                return (tr.querySelector('.pm-grup') || {}).textContent || '';
            }
        }
        return '';
    }, BASE);
    cek('ada parameter induk "Komposisi Gas (GC)" dengan sub-parameternya',
        /sub-parameter/.test(grup), grup.trim() || 'induk tidak ketemu');

    console.log('\n[4] Register Routine: tab Gas tidak kosong lagi');
    const rr = await page.evaluate(async (base) => {
        /* Shift wajib: tanpa shift halamannya sengaja belum menggambar formulir
           apa pun ("belum dipilih", bukan tebakan dari jam server). */
        const r = await fetch(base + '/laboratory/register-routine?jenis=Gas&shift=P', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const jenis = [...doc.querySelectorAll('.rr-seg a, .rr-seg button')]
            .map(x => x.textContent.replace(/\s+/g, ' ').trim());
        return {
            jenis,
            titik: [...doc.querySelectorAll('.rr-titik .rr-titik-cb')].map(x => x.value),
            param: [...doc.querySelectorAll('.rr-titik .rr-param-cb')].map(x => x.value),
            banner: !!doc.querySelector('.rr-belumjadwal'),
            tercentang: [...doc.querySelectorAll('.rr-titik-cb')].filter(x => x.hasAttribute('checked')).length,
            teks: (doc.body.innerText || '').slice(0, 400),
        };
    }, BASE);
    console.log('  pilihan jenis: ' + rr.jenis.join(' | '));
    console.log('  titik di tab Gas: ' + (rr.titik.length ? rr.titik.join(', ') : '(kosong)'));
    cek('tab Gas menampilkan titik sample gasnya',
        rr.titik.length > 0 && TITIK.some(k => rr.titik.includes(k)),
        rr.titik.join(', ') || 'tidak ada satu pun');
    /* Kartu yang muncul tanpa satu chip parameter pun tidak bisa didaftarkan:
       POST-nya menolak dengan "tidak ada parameter yang dicentang". */
    cek('tiap titik membawa chip parameternya di layar Register',
        SENYAWA.every(s => rr.param.includes(s)),
        rr.param.length + ' chip');
    cek('layarnya mengatakan jadwalnya belum ada', rr.banner, '');
    /* Tidak ada jadwal berarti tidak ada dasar untuk mencentang: mencentang
       sendiri = mendaftarkan sample yang belum tentu diambil. */
    cek('tidak ada titik yang tercentang otomatis', rr.tercentang === 0,
        rr.tercentang + ' tercentang');

    console.log('\n[5] yang lembarnya tidak sebutkan memang dibiarkan kosong');
    /* Ini BUKAN kekurangan yang harus diperbaiki diam-diam: lembar client cuma
       menyebut kode titik dan nama stream. Mengisinya dengan tebakan akan
       menghasilkan penanda "di luar spesifikasi" yang tidak pernah dihitung
       siapa pun, dan Plant yang salah di laporan resmi. */
    const adaPlant = TITIK.filter(k => master[k].plant || master[k].unit || master[k].subUnit);
    cek('Plant/Unit/Sub Unit dibiarkan kosong, bukan ditebak',
        adaPlant.length === 0, adaPlant.join(', ') || 'semuanya kosong — menunggu Lab');
    const adaSpec = TITIK.filter(k => master[k].spec.length > 0);
    cek('batas spesifikasi dibiarkan kosong, bukan ditebak',
        adaSpec.length === 0, adaSpec.join(', ') || 'semuanya kosong — menunggu Lab');

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
