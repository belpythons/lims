/*
 * R-66 — halaman B-LIMS tidak meluber ke samping di ponsel dan tablet.
 *
 * Yang diperiksa bukan "kelihatan bagus" (itu tidak bisa diuji otomatis),
 * melainkan satu hal yang objektif dan selalu salah kalau terjadi: BADAN
 * halaman lebih lebar daripada layarnya, sehingga seluruh halaman bisa
 * digeser ke kanan dan tepi kanannya terpotong.
 *
 * Tabel lebar SENGAJA dikecualikan: .xl-tablewrap memang punya overflow
 * sendiri dan digeser di dalam kotaknya. Yang tidak boleh adalah <body> yang
 * ikut menggeser.
 *
 * Juga diperiksa: di layar sempit, panel filter dan panel aksi harus
 * bertumpuk (lebar penuh), bukan berdesakan di samping tabel.
 *
 *   node cek-responsif.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-responsif.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const HALAMAN = [
    ['Register', '/laboratory/register'],
    ['Alur Kerja Sample', '/laboratory/register?tab=workflow'],
    ['Register Routine', '/laboratory/register-routine'],
    ['Submit & Approval', '/laboratory/sample-approval'],
    ['Reception', '/laboratory/reception'],
    ['Preparation', '/laboratory/preparation'],
    ['Result Entry', '/laboratory/result-entry'],
    ['Validation', '/laboratory/validation'],
    ['Approval', '/laboratory/approval'],
    ['Reporting', '/laboratory/reporting'],
    /* Di luar alur sample: yang paling sering dibuka orang lab dari HP. */
    ['Dashboard', '/laboratory'],
    ['Shift Report', '/laboratory/shift-report'],
    ['Jadwal Rutin', '/laboratory/maintenance/general?tab=routine-sched'],
    ['Metode & Alat', '/laboratory/maintenance/technical?tab=param-map'],
    ['QMS', '/qms'],
    ['Maintenance', '/mnt'],
    ['MPS', '/mps'],
];

/* 390 = iPhone 14, 768 = iPad tegak, 1024 = iPad mendatar / laptop kecil,
   1920 = monitor kantor. 1920 ADA di daftar ini karena satu cacat tata letak
   pernah lolos justru karena pemeriksaannya berhenti di layar kecil: formulir
   Register menumbuhkan kolom KETIGA yang kosong di layar lebar, dan di 1600px
   pun belum kelihatan. Layar sempit bukan satu-satunya arah yang bisa rusak. */
const LEBAR = [390, 768, 1024, 1920];

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1400, height: 1000 });
    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    for (const lebar of LEBAR) {
        console.log('\n=== lebar ' + lebar + 'px ===');
        await page.setViewport({ width: lebar, height: 900 });
        for (const [nama, jalan] of HALAMAN) {
            await page.goto(BASE + jalan, { waitUntil: 'networkidle2' });
            const h = await page.evaluate(() => {
                const de = document.documentElement;
                const lebarLayar = de.clientWidth;
                /* Elemen mana yang menyebabkannya, kalau memang meluber.
                   Yang punya overflow sendiri (tabel yang memang bisa digeser)
                   dan keturunannya dilewati. */
                const biang = [];
                const punyaGeserSendiri = (el) => {
                    for (let n = el; n && n !== document.body; n = n.parentElement) {
                        const ov = getComputedStyle(n).overflowX;
                        if (ov === 'auto' || ov === 'scroll' || ov === 'hidden') return true;
                    }
                    return false;
                };
                for (const el of document.querySelectorAll('body *')) {
                    const r = el.getBoundingClientRect();
                    if (r.width === 0 || r.height === 0) continue;
                    if (r.right <= lebarLayar + 1) continue;
                    if (punyaGeserSendiri(el)) continue;
                    biang.push((el.tagName.toLowerCase())
                        + (el.className && typeof el.className === 'string'
                            ? '.' + el.className.trim().split(/\s+/).slice(0, 2).join('.') : '')
                        + ' [' + Math.round(r.right) + 'px]');
                    if (biang.length >= 4) break;
                }
                /* Panel filter & aksi: di layar sempit harus selebar badan
                   halaman, bukan kolom sempit di samping tabel. */
                const filter = document.querySelector('.xl-filter');
                const aksi = document.querySelector('.xl-actions');
                const badan = document.querySelector('.xl-body');
                const grid = document.querySelector('.xl-formgrid');
                let kolomForm = null;
                if (grid) {
                    const teks = getComputedStyle(grid).gridTemplateColumns;
                    /* Anak yang menempati baris PERTAMA saja: yang membentang
                       penuh (grid-column 1/-1) ada di baris berikutnya dan tidak
                       mengatakan apa pun soal berapa jalur yang terpakai. */
                    const atasPertama = grid.children.length
                        ? grid.children[0].getBoundingClientRect().top : 0;
                    const anakBarisPertama = [...grid.children]
                        .filter(el => Math.abs(el.getBoundingClientRect().top - atasPertama) < 2).length;
                    kolomForm = {
                        teks: teks,
                        jumlah: teks.trim().split(/\s+/).filter(Boolean).length,
                        anakBarisPertama: anakBarisPertama,
                    };
                }
                return {
                    kolomForm,
                    lebarLayar,
                    lebarBadan: de.scrollWidth,
                    biang,
                    arahBadan: badan ? getComputedStyle(badan).flexDirection : null,
                    lebarFilter: filter ? Math.round(filter.getBoundingClientRect().width) : null,
                    lebarAksi: aksi ? Math.round(aksi.getBoundingClientRect().width) : null,
                };
            });

            /* Toleransi 2px: pembulatan sub-piksel Chrome kadang menghasilkan
               scrollWidth satu piksel lebih besar tanpa ada yang terpotong. */
            const meluber = h.lebarBadan > h.lebarLayar + 2;
            cek(nama + ' tidak meluber ke samping', !meluber,
                meluber ? (h.lebarBadan + ' > ' + h.lebarLayar + (h.biang.length ? ' oleh ' + h.biang.join(', ') : '')) : '');

            /* Formulir Register: paling banyak DUA kolom, dan tiap kolom harus
               benar-benar terisi. auto-fit mengempiskan jalur kosong, tapi hanya
               yang benar-benar kosong -- kotak "Sample List" memakai
               grid-column: 1/-1 sehingga menempati seluruh jalur, dan jalur
               ketiga pun tidak pernah dikempiskan. Yang terlihat pemakai: ruang
               kosong selebar sepertiga halaman. */
            if (h.kolomForm) {
                cek(nama + ': formulir paling banyak dua kolom',
                    h.kolomForm.jumlah <= 2, h.kolomForm.jumlah + ' kolom: ' + h.kolomForm.teks);
                cek(nama + ': tiap kolom formulir ada isinya',
                    h.kolomForm.jumlah <= h.kolomForm.anakBarisPertama,
                    h.kolomForm.jumlah + ' kolom tapi baris pertamanya cuma '
                    + h.kolomForm.anakBarisPertama + ' kotak');
            }

            if (lebar <= 768 && h.arahBadan) {
                cek(nama + ': panel bertumpuk, bukan berdesakan',
                    h.arahBadan === 'column', 'flex-direction=' + h.arahBadan);
                if (h.lebarFilter != null) {
                    cek(nama + ': panel filter selebar layar',
                        h.lebarFilter > h.lebarLayar * 0.7,
                        h.lebarFilter + 'px dari ' + h.lebarLayar + 'px');
                }
            }
        }
    }

    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
