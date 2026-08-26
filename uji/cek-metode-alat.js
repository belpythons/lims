/* Uji pemetaan Metode Uji & Alat per parameter (R-12, R-16, R-17, R-18)
 * dan penggantian nama kolom (R-10..R-15).
 *
 *   node cek-metode-alat.js
 *
 * Pemetaan uji yang dibuat DIKEMBALIKAN ke keadaan semula di akhir, jadi tidak
 * ada pemetaan karangan yang tertinggal.
 *
 * HANYA UNTUK INSTANCE LOKAL. Uji ini MENULIS pemetaan metode dan alat, dan
 * pemetaan metode-uji adalah keputusan mutu laboratorium -- pemetaan karangan
 * yang sempat mampir di basis data client, walau sebentar, tetap pemetaan
 * karangan. Kalau BLIMS_BASE menunjuk ke luar localhost, uji ini berhenti.
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const MAP = BASE + '/laboratory/maintenance/general?tab=param-mapping';

if (!/localhost|127\.0\.0\.1/.test(BASE)) {
    console.log('DIHENTIKAN: uji ini menulis pemetaan metode & alat, jadi hanya boleh');
    console.log('            dijalankan terhadap instance lokal. BLIMS_BASE = ' + BASE);
    process.exit(2);
}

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

    // ------------------------------------------------ 1. penggantian nama kolom
    console.log('\n[1] penggantian nama kolom (Gelombang F)');
    const kepala = (url, sel) => page.goto(url, { waitUntil: 'networkidle2' })
        .then(() => page.$$eval(sel, th => th.map(x => x.textContent.trim().replace(/\s*⇅\s*/g, ''))));

    const kPrep = await kepala(BASE + '/laboratory/preparation', 'table.xl-re thead th');
    console.log('  Preparation   : ' + (kPrep.length ? kPrep.join(' | ') : '(tabelnya kosong)'));
    /* Kepala tabel Preparation baru dirender kalau ADA sample di tahap itu.
       Di instance yang kebetulan sedang tidak punya sample Preparation, ketiga
       pemeriksaan di bawah akan gagal padahal aplikasinya baik-baik saja --
       dan uji yang berteriak palsu lebih buruk daripada tidak ada uji. Jadi
       dilewati dengan terang-terangan, bukan dihitung gagal. */
    if (!kPrep.length) {
        console.log('  DILEWATI  penggantian nama kolom Preparation ' +
                    '(tidak ada sample di tahap Preparation, kepala tabelnya belum dirender)');
    } else {
        cek('Preparation: Order -> Number', kPrep.includes('Number'));
        cek('Preparation: Test Code -> Parameter', kPrep.includes('Parameter'));
        cek('Preparation: ada kolom Metode Uji', kPrep.includes('Metode Uji'));
    }
    cek('Preparation: tidak ada lagi "Test Code"/"Test Description"',
        !kPrep.some(h => /Test Code|Test Description/i.test(h)), kPrep.join(','));

    const kRe = await kepala(BASE + '/laboratory/result-entry', 'table.xl-re thead th');
    console.log('  Result Entry  : ' + kRe.join(' | '));
    cek('Result Entry: ada kolom Unit (R-15)', kRe.includes('Unit'));
    cek('Result Entry: Parameter + Metode Uji',
        kRe.includes('Parameter') && kRe.includes('Metode Uji'));

    const kReg = await kepala(BASE + '/laboratory/register', '.xl-tabs .xl-tab');
    console.log('  tab Register  : ' + kReg.join(' | '));
    cek('tab "Bulk Sample Registration" sudah tidak ada (R-14)',
        !kReg.some(t => /Bulk Sample/i.test(t)), kReg.join(','));
    cek('ada tab Register Routine', kReg.some(t => /Register Routine/i.test(t)));

    const label = await page.$$eval('.xl-field > label', l => l.map(x => x.textContent.trim()));
    cek('label "Source Location" sudah jadi "Sample Type" (R-10)',
        !label.some(t => /Source Location/i.test(t)) && label.some(t => /^Sample Type/.test(t)),
        label.slice(0, 6).join(' | '));
    cek('tidak ada dua label "Sample Type" yang bertabrakan',
        label.filter(t => /^Sample Type/.test(t)).length === 1,
        label.filter(t => /Sample Type|Wujud/.test(t)).join(' | '));

    // ------------------------------------------------ 2. layar pemetaan
    console.log('\n[2] layar Metode & Alat per Parameter');
    await page.goto(MAP, { waitUntil: 'networkidle2' });

    const baris = await page.$$eval('.xl-tablewrap table tbody tr', r => r.length);
    cek('daftar parameter tampil', baris > 10, 'baris=' + baris);
    const belum = await page.$$eval('.pm-semua', s => s.length);
    cek('parameter yang belum dipetakan ditandai apa adanya', belum > 0, 'jumlah=' + belum);

    const metodeTersedia = await page.$$eval('.pm-cb-metode', c => c.length);
    console.log('  metode di daftar : ' + metodeTersedia);
    cek('daftar metode diambil dari master QMS', metodeTersedia > 100, 'jumlah=' + metodeTersedia);

    /* Parameter ujinya diambil dari yang MEMANG ADA di layar Preparation,
       bukan kode tetap: kalau kodenya dipatok dan kebetulan tidak dipakai sample
       mana pun, uji "dropdown ikut menyempit" terlewat diam-diam dan kelihatan
       seperti lolos. */
    /* Kandidatnya diambil dari Preparation, lalu disaring ke yang BENAR-BENAR
       ada di layar pemetaan. Parameter nonaktif tetap tampil di Preparation
       untuk sample lama yang sudah memakainya, tapi tidak lagi bisa dipetakan --
       dan memilihnya membuat uji ini gagal di "tombol Petakan ada" seolah
       layarnya rusak. Itu persis yang terjadi waktu parameter "GC"
       dinonaktifkan (GC itu instrumen, bukan parameter). */
    await page.goto(BASE + '/laboratory/preparation', { waitUntil: 'networkidle2' });
    const kandidat = await page.evaluate(() =>
        [...document.querySelectorAll('table.xl-re tbody .pr-kode')].map(k => k.textContent.trim()));
    await page.goto(MAP, { waitUntil: 'networkidle2' });
    const bisaDipetakan = await page.evaluate(() =>
        [...document.querySelectorAll('.xl-tablewrap table tbody .pm-kode')].map(k => k.textContent.trim()));
    const PARAM = kandidat.find(k => bisaDipetakan.includes(k)) || null;
    if (kandidat.length && !PARAM) {
        console.log('  parameter di Preparation: ' + kandidat.join(', '));
        console.log('  yang bisa dipetakan     : ' + bisaDipetakan.slice(0, 8).join(', ') + ' ...');
    }
    console.log('\n  parameter uji yang dipakai : ' + (PARAM || '(tidak ada sample di Preparation)'));
    if (!PARAM) {
        console.log('  TIDAK BISA DIUJI: tidak ada parameter di Preparation yang juga'
            + ' bisa dipetakan (mungkin tidak ada sample, atau semuanya nonaktif).');
        await browser.close();
        process.exit(2);
    }

    // ------------------------------------------------ 3. petakan lalu kembalikan
    console.log('\n[3] petakan ' + PARAM + ' ke dua metode, lalu kembalikan');
    await page.goto(MAP, { waitUntil: 'networkidle2' });
    const bukaPetakan = (kode) => page.evaluate(kode => {
        for (const tr of document.querySelectorAll('.xl-tablewrap table tbody tr')) {
            const k = tr.querySelector('.pm-kode');
            if (k && k.textContent.trim() === kode) { tr.querySelector('.jr-btn').click(); return true; }
        }
        return false;
    }, kode);

    cek('tombol Petakan ' + PARAM + ' ada', await bukaPetakan(PARAM));
    await page.waitForSelector('#pmModal.show', { timeout: 5000 });

    // saring dulu, untuk membuktikan penyaringnya bekerja
    await page.type('#pmCari', 'pH');
    const tampak = await page.$$eval('#pmForm .pm-baris[data-teks]',
        b => b.filter(x => !x.classList.contains('pm-sembunyi')).length);
    console.log('  metode yang lolos saring "pH" : ' + tampak);
    cek('penyaring metode bekerja', tampak > 0 && tampak < metodeTersedia,
        tampak + ' dari ' + metodeTersedia);

    const duaKode = await page.$$eval('#pmForm .pm-baris[data-teks]', b => {
        const out = [];
        for (const x of b) {
            if (!x.classList.contains('pm-sembunyi')) {
                out.push(x.querySelector('input').value);
                if (out.length === 2) break;
            }
        }
        return out;
    });
    console.log('  akan dipetakan : ' + duaKode.join(' , '));
    await page.evaluate(kode => {
        document.querySelectorAll('.pm-cb-metode').forEach(c => { c.checked = kode.indexOf(c.value) >= 0; });
    }, duaKode);
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => document.getElementById('pmForm').submit()),
    ]);
    console.log('  pesan : ' + await bacaFlash());

    const chip = await page.evaluate(param => {
        for (const tr of document.querySelectorAll('.xl-tablewrap table tbody tr')) {
            const k = tr.querySelector('.pm-kode');
            if (k && k.textContent.trim() === param) {
                return Array.from(tr.querySelectorAll('.pm-chip')).map(c => c.textContent.trim());
            }
        }
        return null;
    }, PARAM);
    console.log('  chip ' + PARAM + ' : ' + (chip || []).join(' , '));
    cek('pemetaan tersimpan dan tampil',
        !!chip && duaKode.every(k => chip.indexOf(k) >= 0), (chip || []).join(','));

    // dropdown Preparation harus ikut menyempit
    console.log('\n[4] dropdown Preparation ikut menyempit');
    await page.goto(BASE + '/laboratory/preparation', { waitUntil: 'networkidle2' });
    const pil = await page.evaluate(param => {
        for (const tr of document.querySelectorAll('table.xl-re tbody tr')) {
            const kode = tr.querySelector('.pr-kode');
            if (kode && kode.textContent.trim() === param) {
                const sel = tr.querySelector('select[name^="metode_"]');
                return {
                    jumlah: sel ? sel.options.length : -1,
                    /* .pr-catat-metode, bukan .pr-catat: kolom Alat sekarang
                       punya catatannya sendiri dengan kelas dasar yang sama,
                       dan selektor lama ikut mengenainya. */
                    catat: !!tr.querySelector('.pr-catat-metode'),
                };
            }
        }
        return null;
    }, PARAM);
    cek('parameter ' + PARAM + ' ketemu di Preparation', !!pil);
    if (pil) {
        console.log('  ' + PARAM + ': ' + pil.jumlah + ' opsi, catatan "belum dipetakan"=' + pil.catat);
        cek('dropdown menyempit ke 2 metode + "belum ditentukan"', pil.jumlah === 3, String(pil.jumlah));
        cek('catatan "belum dipetakan" hilang setelah dipetakan', pil.catat === false);
    }

    // kembalikan: kosongkan lagi pemetaannya
    console.log('\n[5] kembalikan ke keadaan semula');
    await page.goto(MAP, { waitUntil: 'networkidle2' });
    await bukaPetakan(PARAM);
    await page.waitForSelector('#pmModal.show', { timeout: 5000 });
    await page.evaluate(() => {
        document.querySelectorAll('.pm-cb-metode, .pm-cb-alat').forEach(c => { c.checked = false; });
    });
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => document.getElementById('pmForm').submit()),
    ]);
    console.log('  pesan : ' + await bacaFlash());
    const chipAkhir = await page.evaluate(param => {
        for (const tr of document.querySelectorAll('.xl-tablewrap table tbody tr')) {
            const k = tr.querySelector('.pm-kode');
            if (k && k.textContent.trim() === param) {
                return Array.from(tr.querySelectorAll('.pm-chip')).map(c => c.textContent.trim());
            }
        }
        return null;
    }, PARAM);
    cek('pemetaan uji sudah dibersihkan', !!chipAkhir && chipAkhir.length === 0,
        (chipAkhir || []).join(','));

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    if (galat.length) gagal++;
    console.log(gagal === 0 ? '\nSEMUA LOLOS' : '\n' + gagal + ' GAGAL');
    await browser.close();
    process.exit(gagal === 0 ? 0 : 1);
})();
