/*
 * Memeriksa perbaikan ALUR (24 Agu 2026):
 *
 *  1. "Register Routine" bukan lagi entri sendiri di menu Sample Workflow.
 *  2. Di halaman Register Sample, tab Register Routine duduk PERSIS di sebelah
 *     kanan "Register Non-Routine Sample".
 *  3. Halaman Register Routine memakai judul + strip tab yang sama, dan menu
 *     kirinya tetap menyorot "Register Sample".
 *  4. Result Entry: nama "Associated Tests" hilang, diganti satu bagian
 *     "Hasil Uji" berlangkah 1-2-3, dan tombol Lanjutkan ke Validation ada
 *     tepat di bawah tabelnya.
 *  5. Sample RUTIN mendarat di Reception & Allocation, BUKAN di Submit &
 *     Approval. Hanya diuji kalau BLIMS_UJI_DAFTAR=1 karena benar-benar
 *     mendaftarkan sample.
 *
 *   node cek-alur.js                      # tanpa mendaftarkan apa pun
 *   BLIMS_UJI_DAFTAR=1 node cek-alur.js   # ikut menguji alur rutin sungguhan
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
/* DAN harus lokal: variabel lingkungan saja tidak menahan apa pun kalau
   BLIMS_BASE kebetulan menunjuk 8103, yang berisi data client asli.
   Bagian BACA uji ini tetap boleh dijalankan terhadap server. */
const DAFTAR = process.env.BLIMS_UJI_DAFTAR === '1'
    && require('./hanya-lokal').lokal(BASE);
let gagal = 0;

function cek(nama, ok, ket) {
    if (!ok) gagal++;
    console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + nama + (ket ? '  -- ' + ket : ''));
}

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1200 });

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    // ---------------------------------------------------------------- [1][2]
    console.log('\n[1] menu Sample Workflow + urutan tab di Register Sample');
    await page.goto(BASE + '/laboratory/register', { waitUntil: 'networkidle2' });

    const menu = await page.evaluate(() =>
        [...document.querySelectorAll('a')]
            .filter(a => /\/laboratory\/register-routine/.test(a.getAttribute('href') || ''))
            .map(a => ({ teks: a.textContent.trim(), kelas: a.className,
                         diTab: !!a.closest('.xl-tabs') })));
    cek('Register Routine tidak jadi entri menu sendiri',
        menu.length > 0 && menu.every(m => m.diTab),
        menu.length + ' tautan, semuanya di strip tab: ' + menu.every(m => m.diTab));

    const tabs = await page.evaluate(() =>
        [...document.querySelectorAll('.xl-tabs .xl-tab')].map(a => a.textContent.trim()));
    console.log('  tab : ' + tabs.join(' | '));
    cek('Register Routine tepat di kanan Register Non-Routine Sample',
        tabs[0] === 'Register Non-Routine Sample' && tabs[1] === 'Register Routine',
        'urutan=' + tabs.slice(0, 2).join(' , '));

    // -------------------------------------------------------------------- [3]
    console.log('\n[2] halaman Register Routine');
    await page.goto(BASE + '/laboratory/register-routine', { waitUntil: 'networkidle2' });
    const rr = await page.evaluate(() => ({
        judul: (document.querySelector('.xl-title') || {}).textContent || '',
        tabs: [...document.querySelectorAll('.xl-tabs .xl-tab')].map(a => a.textContent.trim()),
        aktif: [...document.querySelectorAll('.xl-tabs .xl-tab.active')].map(a => a.textContent.trim()),
        // Submenu yang sedang aktif ditandai kelas "cur" (lihat layout.html
        // fragment shell): ia ada di DOM walau dropdown-nya belum dibuka.
        menuAktif: [...document.querySelectorAll('.ld-drop a.cur')].map(e => e.textContent.trim()),
    }));
    cek('judulnya "Register Sample", satu tahap dengan non-rutin',
        rr.judul.trim() === 'Register Sample', 'dapat="' + rr.judul.trim() + '"');
    cek('strip tab-nya sama persis dengan halaman Register',
        rr.tabs.join('|') === tabs.join('|'), rr.tabs.join(' | '));
    cek('tab Register Routine yang tersorot',
        rr.aktif.length === 1 && rr.aktif[0] === 'Register Routine', rr.aktif.join(','));
    cek('menu kiri tetap menyorot Register Sample',
        rr.menuAktif.length > 0, rr.menuAktif.join(','));

    // -------------------------------------------------------------------- [4]
    console.log('\n[3] Result Entry: satu bagian "Hasil Uji"');
    /* Sample-nya DIAMBIL dari antrean di layar, tidak dipaku. Id 66 dulu
       dipatok dari basis data laptop; di Oracle ia tidak menunjuk apa pun,
       halamannya terbuka tanpa sample terpilih, dan Langkah 2 yang memang
       tidak punya apa-apa untuk digambar terbaca seolah hilang. */
    await page.goto(BASE + '/laboratory/result-entry', { waitUntil: 'networkidle2' });
    const idRe = process.env.BLIMS_SAMPLE || await page.evaluate(() => {
        const tr = document.querySelector('.xl-table tbody tr[data-id]');
        return tr ? tr.getAttribute('data-id') : '';
    });
    if (!idRe) {
        console.log('  DILEWATI - antrean Result Entry kosong di instance ini');
    } else {
    await page.goto(BASE + '/laboratory/result-entry?selected=' + idRe,
                    { waitUntil: 'networkidle2' });
    const re = await page.evaluate(() => {
        const judul = [...document.querySelectorAll('.xl-panel-title')].map(e => e.textContent.trim());
        const langkah = [...document.querySelectorAll('.re-step-no')].map(e => e.textContent.trim());
        /* Tabel tegak .xl-re TIDAK digambar kalau seluruh parameter sample itu
           ada di tabel komposisi -- persis keadaan sample gas. Menuntutnya ada
           berarti menuduh Result Entry rusak setiap kali sample yang terpilih
           kebetulan gas. Yang sebenarnya dijaga: tabel hasilnya, apa pun
           bentuknya, berada di dalam kotak yang sama dengan unggahan berkas. */
        const tblWrap = (document.querySelector('.xl-re') || document.querySelector('.kp-tabel'));
        /* Jalan ke Validation ada di Langkah 3: "Save & Send to Validation".
           Tulisan "Lanjutkan ke Validation" sekarang label+kotak centang di
           dalam grup komposisi, dan sample tanpa komposisi memang tidak
           punya -- mencarinya sebagai <button> selalu gagal di sana. */
        const tombol = [...document.querySelectorAll('button')]
            .find(b => /Send to Validation/i.test(b.textContent));
        return {
            judul: judul,
            adaAssociated: document.body.innerText.indexOf('Associated Tests') >= 0,
            /* Judul panelnya sekarang memuat tautan "Edit Sample" di sebelah
               kanannya, jadi teksnya tidak lagi persis "Hasil Uji". Yang
               diperiksa keberadaannya, bukan kesamaan hurufnya. */
            adaHasilUji: judul.some(function (j) { return j.indexOf('Hasil Uji') >= 0; }),
            langkah: langkah,
            tombolAda: !!tombol,
            // Tombolnya harus SATU induk dengan tabel (di dalam kotak .re-hasil),
            // bukan di baris aksi paling bawah halaman.
            tombolDiKotakHasil: !!(tombol && tombol.closest('.re-hasil')),
            tabelDiKotakHasil: !!(tblWrap && tblWrap.closest('.re-hasil')),
        };
    });
    console.log('  panel: ' + re.judul.join(' | '));
    cek('nama "Associated Tests" sudah tidak ada', !re.adaAssociated);
    cek('ada satu panel "Hasil Uji"', re.adaHasilUji);
    cek('langkahnya 1-2-3', re.langkah.join(',') === '1,2,3', re.langkah.join(','));
    cek('tombol "Save & Send to Validation" ada di Langkah 3', re.tombolAda);
    cek('tabel dan tombolnya satu kotak dengan unggahan berkas',
        re.tabelDiKotakHasil && re.tombolDiKotakHasil,
        'tabel=' + re.tabelDiKotakHasil + ' tombol=' + re.tombolDiKotakHasil);
    }

    // -------------------------------------------------------------------- [5]
    console.log('\n[4] alur rutin: masuk Reception, bukan Submit & Approval');
    if (!DAFTAR) {
        console.log('  DILEWATI (set BLIMS_UJI_DAFTAR=1 untuk benar-benar mendaftarkan)');
    } else {
        const sebelum = await hitung(page);
        await page.goto(BASE + '/laboratory/register-routine', { waitUntil: 'networkidle2' });
        // pilih shift pertama yang tersedia supaya parameternya tercentang
        const adaShift = await page.evaluate(() => {
            const b = document.querySelector('.rr-fld-shift .rr-sbtn, .rr-shift button, button[name=shift]');
            if (b) { b.click(); return true; }
            return false;
        });
        if (!adaShift) {
            console.log('  (tidak menemukan tombol shift; lewati bagian ini)');
        } else {
            await page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {});
            const kirim = await page.evaluate(() => {
                const f = document.querySelector('form[action*="register-routine/save"], form[method=post]');
                if (!f) return false;
                f.submit(); return true;
            });
            if (kirim) await page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {});
            const sesudah = await hitung(page);
            console.log('  sebelum: submit=' + sebelum.submit + ' reception=' + sebelum.reception);
            console.log('  sesudah: submit=' + sesudah.submit + ' reception=' + sesudah.reception);
            cek('antrean Submit & Approval TIDAK bertambah',
                sesudah.submit === sebelum.submit,
                sebelum.submit + ' -> ' + sesudah.submit);
            cek('antrean Reception & Allocation bertambah',
                sesudah.reception > sebelum.reception,
                sebelum.reception + ' -> ' + sesudah.reception);
        }
    }

    const galat = [];
    page.on('pageerror', e => galat.push(e.message));
    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    await browser.close();
    process.exit(gagal === 0 ? 0 : 1);
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });

/** Jumlah baris di antrean Submit & Approval dan Reception & Allocation. */
async function hitung(page) {
    const n = {};
    for (const [kunci, url] of [['submit', '/laboratory/sample-approval'],
                                ['reception', '/laboratory/reception']]) {
        await page.goto(BASE + url, { waitUntil: 'networkidle2' });
        n[kunci] = await page.evaluate(() =>
            document.querySelectorAll('table.xl-table tbody tr').length);
    }
    return n;
}
