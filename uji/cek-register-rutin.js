/* Uji ujung-ke-ujung Register Routine.
 *
 *   node cek-register-rutin.js
 *   BLIMS_BASE=http://127.0.0.1:8103/blims node cek-register-rutin.js
 *
 * Yang diperiksa:
 *   - shift TIDAK ditebak dari jam sistem (R-38)
 *   - parameter tercentang sendiri menurut hari + shift (R-36)
 *   - centangnya berubah kalau shiftnya diganti
 *   - sample point dicentang manual, parameter ikut mati kalau titiknya dilepas (R-37)
 *   - pendaftaran menghasilkan satu RLS rutin bernomor >= 5001 (R-02)
 *
 * PENTING: dengan BLIMS_UJI_DAFTAR=1 skrip ini benar-benar MENDAFTARKAN sample.
 * Tanpa itu, langkah pendaftarannya dilewati dan hanya layarnya yang diperiksa,
 * supaya bisa dijalankan di 8103 tanpa meninggalkan data.
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
/* DAN harus lokal: variabel lingkungan saja tidak menahan apa pun kalau
   BLIMS_BASE kebetulan menunjuk 8103, yang berisi data client asli.
   Bagian BACA uji ini tetap boleh dijalankan terhadap server. */
const DAFTAR = process.env.BLIMS_UJI_DAFTAR === '1'
    && require('./hanya-lokal').lokal(BASE);

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new',
        args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1400 });

    const galat = [];
    page.on('pageerror', e => galat.push('pageerror: ' + e.message));
    page.on('console', m => { if (m.type() === 'error') galat.push('console: ' + m.text()); });
    page.on('dialog', async d => { await d.accept(); });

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

    // Senin 24 Agustus 2026 dipilih karena jadwalnya paling padat dan paling
    // banyak variasinya (ada yang "Senin pagi saja", ada yang "tiap hari").
    const TGL = '2026-08-24';

    // -------------------------------------------------- 1. tanpa shift
    console.log('\n[1] shift belum dipilih');
    await page.goto(BASE + '/laboratory/register-routine?tanggal=' + TGL, { waitUntil: 'networkidle2' });

    /* Jenis yang diperiksa DISEBUTKAN, tidak menumpang bawaan. Bawaan halaman
       ini adalah jenis dengan sample point terbanyak; begitu Gas menang (7
       titik di basis data yang baru disemai), seluruh pemeriksaan yang menyebut
       titik Wet Lab gagal padahal tidak ada yang rusak.

       Namanya dicari dari layar, bukan dipaku "Liquid", supaya tetap ikut kalau
       lab mengganti namanya lewat master. */
    const JENIS = await page.evaluate(() => {
        const tb = [...document.querySelectorAll('.rr-fld-jenis .rr-sbtn')]
            .map(b => ({
                nama: (b.querySelector('span') || b).textContent.replace(/\s+/g, ' ').trim().split(' ')[0],
                jml: parseInt((b.textContent.match(/(\d+)\s*$/) || [0, '0'])[1], 10),
            }))
            .filter(x => x.jml > 0 && !/gas/i.test(x.nama));
        return tb.length ? tb[0].nama : '';
    });
    const qJenis = JENIS ? '&jenis=' + encodeURIComponent(JENIS) : '';
    console.log('  jenis diperiksa : ' + (JENIS || '(bawaan)'));
    if (qJenis) {
        await page.goto(BASE + '/laboratory/register-routine?tanggal=' + TGL + qJenis,
            { waitUntil: 'networkidle2' });
    }

    const hari = await page.$eval('.rr-hari', e => e.textContent.trim());
    cek('hari diturunkan dari tanggal', hari === 'SENIN', hari);
    /* Sejak 27 Agu 2026 sample point TAMPIL tanpa memilih shift (client: "saya
       ingin FEED GAS 1E-1 atau semuanya itu langsung muncul tanpa harus klik
       shift dulu"), dan blok petunjuk ".rr-kosong" dibuang. Jadi dua
       pemeriksaan lama di sini -- ada peringatan, form belum muncul -- memang
       tidak berlaku lagi.

       Yang justru dijaga sekarang: tanpa shift TIDAK ADA satu parameter pun
       yang tercentang. Mendaftarkan sample rutin dengan centang atas dasar
       tebakan berarti mencatat pengambilan yang tidak pernah terjadi. */
    cek('sample point tampil walau shift belum dipilih',
        (await page.$$('.rr-titik')).length > 0);
    cek('form pendaftaran ikut tampil', (await page.$('#rrForm')) !== null);
    cek('bilah kirim mengatakan shift belum dipilih',
        (await page.$('.rr-perlu-shift')) !== null);
    /* Yang dijaga: tidak ada apa pun yang BISA TERKIRIM sebelum orang memilih.
       Titik tidak tercentang, dan parameter apa pun yang tergambar menyala
       tetap dimatikan selama titiknya belum dicentang -- itu yang membuat
       ringkasannya berbunyi "0 sample point · 0 parameter". */
    const tanpaShift = await page.evaluate(() => ({
        titik: document.querySelectorAll('.rr-titik-cb:checked').length,
        paramAktif: document.querySelectorAll('.rr-param-cb:checked:not(:disabled)').length,
        ringkas: (document.getElementById('rrRingkas2') || {}).textContent || '',
    }));
    cek('tanpa shift tidak ada sample point yang tercentang',
        tanpaShift.titik === 0, 'titik=' + tanpaShift.titik);
    cek('tanpa shift tidak ada parameter yang bisa terkirim',
        tanpaShift.paramAktif === 0, 'aktif=' + tanpaShift.paramAktif);
    cek('ringkasannya berbunyi nol',
        /(^|\D)0 sample point/.test(tanpaShift.ringkas), tanpaShift.ringkas.trim());
    /* Dipersempit ke .rr-fld-shift: .rr-sbtn juga dipakai tombol JENIS rutin,
       dan salah satunya selalu aktif. */
    const shiftAktif = await page.$$eval('.rr-fld-shift .rr-sbtn.on', b => b.length);
    cek('tidak ada shift yang tertebak sendiri', shiftAktif === 0, 'aktif=' + shiftAktif);

    // -------------------------------------------------- 2. Senin pagi
    console.log('\n[2] Senin PAGI — parameter tercentang otomatis');
    await page.goto(BASE + '/laboratory/register-routine?tanggal=' + TGL + '&shift=P' + qJenis,
        { waitUntil: 'networkidle2' });

    cek('form muncul setelah shift dipilih', !!(await page.$('#rrForm')));
    cek('tombol Pagi tersorot',
        (await page.$eval('.rr-fld-shift .rr-sbtn.on', e => e.textContent.trim())) === 'Pagi');

    const plant = await page.$$eval('.rr-plant-judul > span:first-child', s => s.map(x => x.textContent.trim()));
    console.log('  plant : ' + plant.join(' | '));
    cek('dikelompokkan per plant', plant.length >= 4, 'jumlah=' + plant.length);

    const kartu = (kode) => page.evaluate(kode => {
        for (const k of document.querySelectorAll('.rr-titik')) {
            if (k.querySelector('.rr-titik-cb').value === kode) {
                return {
                    titikDicentang: k.querySelector('.rr-titik-cb').checked,
                    mati: k.classList.contains('rr-titik-off'),
                    param: Array.from(k.querySelectorAll('.rr-pchip')).map(c => ({
                        nama: c.querySelector('span').textContent.trim(),
                        kode: c.querySelector('.rr-param-cb').value,
                        centang: c.querySelector('.rr-param-cb').checked,
                    })),
                };
            }
        }
        return null;
    }, kode);

    /* Polisher Inlet dijadwalkan "Senin pagi saja" untuk keempat parameternya —
       jadi Senin pagi semuanya harus tercentang, dan Senin sore tidak satupun. */
    const pinP = await kartu('WL-DM-PIN');
    cek('Polisher Inlet ada di layar', !!pinP);
    if (pinP) {
        console.log('  WL-DM-PIN Senin P : ' + pinP.param.map(p => p.kode + (p.centang ? '[v]' : '[ ]')).join(' '));
        cek('  titiknya tercentang otomatis', pinP.titikDicentang === true);
        cek('  keempat parameter tercentang',
            pinP.param.length === 4 && pinP.param.every(p => p.centang),
            pinP.param.filter(p => p.centang).length + '/' + pinP.param.length);
    }

    /* Filter Outlet Plant 48: pH sore tiap hari, Iron pagi-sore-malam tiap hari.
       Senin pagi -> hanya Iron yang tercentang. Ini yang membuktikan centangnya
       benar-benar per-parameter, bukan "semua parameter titik itu". */
    const foP = await kartu('WL-P48-FO');
    cek('P48 Filter Outlet ada', !!foP);
    if (foP) {
        console.log('  WL-P48-FO Senin P : ' + foP.param.map(p => p.kode + (p.centang ? '[v]' : '[ ]')).join(' '));
        cek('  hanya Iron yang tercentang (pH cuma sore)',
            foP.param.filter(p => p.centang).length === 1
            && foP.param.find(p => p.centang).kode === 'W-FE-A',
            foP.param.filter(p => p.centang).map(p => p.kode).join(','));
    }

    const ringkasP = await page.$eval('#rrRingkas', e => e.textContent.trim());
    console.log('  ringkas : ' + ringkasP);

    // -------------------------------------------------- 3. Senin sore
    console.log('\n[3] Senin SORE — centangnya harus berubah');
    await page.goto(BASE + '/laboratory/register-routine?tanggal=' + TGL + '&shift=S' + qJenis,
        { waitUntil: 'networkidle2' });

    const pinS = await kartu('WL-DM-PIN');
    if (pinS) {
        console.log('  WL-DM-PIN Senin S : ' + pinS.param.map(p => p.kode + (p.centang ? '[v]' : '[ ]')).join(' '));
        cek('Polisher Inlet tidak dijadwalkan sore',
            pinS.param.every(p => !p.centang) && pinS.mati === true,
            'tercentang=' + pinS.param.filter(p => p.centang).length + ' mati=' + pinS.mati);
    }
    const foS = await kartu('WL-P48-FO');
    if (foS) {
        console.log('  WL-P48-FO Senin S : ' + foS.param.map(p => p.kode + (p.centang ? '[v]' : '[ ]')).join(' '));
        cek('P48 Filter Outlet sore: pH DAN Iron dua-duanya',
            foS.param.filter(p => p.centang).length === 2,
            foS.param.filter(p => p.centang).map(p => p.kode).join(','));
    }

    // -------------------------------------------------- 4. lepas centang titik
    console.log('\n[4] lepas centang sample point (R-37)');
    const sebelum = await page.$eval('#rrRingkas', e => e.textContent.trim());
    await page.evaluate(() => {
        for (const k of document.querySelectorAll('.rr-titik')) {
            const cb = k.querySelector('.rr-titik-cb');
            if (cb.checked) { cb.checked = false; cb.dispatchEvent(new Event('change', { bubbles: true })); return; }
        }
    });
    const sesudah = await page.$eval('#rrRingkas', e => e.textContent.trim());
    console.log('  sebelum : ' + sebelum + '\n  sesudah : ' + sesudah);
    cek('ringkasan berkurang setelah satu titik dilepas', sebelum !== sesudah);
    const matiSemua = await page.evaluate(() => {
        for (const k of document.querySelectorAll('.rr-titik')) {
            if (!k.querySelector('.rr-titik-cb').checked) {
                return Array.from(k.querySelectorAll('.rr-param-cb')).every(c => c.disabled);
            }
        }
        return null;
    });
    cek('parameter ikut nonaktif kalau titiknya dilepas', matiSemua === true, String(matiSemua));

    // -------------------------------------------------- 5. daftarkan
    if (!DAFTAR) {
        console.log('\n[5] pendaftaran DILEWATI (set BLIMS_UJI_DAFTAR=1 untuk menjalankannya)');
    } else {
        console.log('\n[5] daftarkan satu sample point saja');
        await page.goto(BASE + '/laboratory/register-routine?tanggal=' + TGL + '&shift=P' + qJenis,
            { waitUntil: 'networkidle2' });
        // Sisakan satu titik saja supaya jumlah sample yang dibuat terkendali.
        await page.evaluate(() => {
            let pertama = true;
            for (const k of document.querySelectorAll('.rr-titik')) {
                const cb = k.querySelector('.rr-titik-cb');
                if (cb.checked && pertama) { pertama = false; continue; }
                if (cb.checked) { cb.checked = false; cb.dispatchEvent(new Event('change', { bubbles: true })); }
            }
        });
        const sisa = await page.$eval('#rrRingkas', e => e.textContent.trim());
        console.log('  akan didaftarkan : ' + sisa);

        await page.type('#rrSubm', 'UJI RUTIN');
        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }),
            page.evaluate(() => document.getElementById('rrForm').submit()),
        ]);
        const pesan = await bacaFlash();
        console.log('  pesan : ' + pesan.slice(0, 260));
        cek('pendaftaran berhasil', /Register Routine berhasil/.test(pesan), pesan.slice(0, 120));

        const rls = (pesan.match(/RLS-\d{4}-\d{5}/) || [])[0];
        cek('nomor RLS berbentuk RLS-<tahun>-<5 digit>', !!rls, rls || '-');
        if (rls) {
            const nomor = parseInt(rls.slice(-5), 10);
            cek('nomor rutin mulai 5001 (R-02)', nomor >= 5001, String(nomor));
        }
        const baris = await page.$$eval('.xl-tablewrap table tbody tr', r => r.length).catch(() => 0);
        cek('sample-nya terdaftar dan tampil', baris >= 1, 'baris=' + baris);

        /* R-03 (transkrip [50]): "substance code strip tahunnya berapa tahun
           analisa, tahun sama unik uniknya", dan nomor uniknya BEDA dari nomor
           unik RLS karena satu RLS bisa menaungi sepuluh sample. */
        const kodeBaru = await page.evaluate(() => {
            const kolomKode = [...document.querySelectorAll('.xl-tablewrap table tbody tr')]
                .map(tr => tr.querySelector('td'))
                .filter(Boolean).map(td => td.textContent.trim());
            return kolomKode.slice(0, 5);
        });
        console.log('  kode sample : ' + kodeBaru.join(', '));
        const bentukR03 = /^[A-Z0-9][A-Z0-9-]*-\d{4}-\d{4}$/;
        const cocok = kodeBaru.filter(k => bentukR03.test(k));
        cek('kode sample berbentuk <SubstanceCode>-<tahun>-<unik>',
            cocok.length >= 1, kodeBaru.join(', ') || '(tidak ada baris)');
        if (cocok.length && rls) {
            /* Nomor unik sample tidak boleh sekadar menyalin nomor RLS. */
            const unikSample = cocok[0].slice(-4);
            const unikRls = rls.slice(-5);
            cek('nomor unik sample berbeda dari nomor unik RLS',
                parseInt(unikSample, 10) !== parseInt(unikRls, 10),
                'sample=' + unikSample + ' rls=' + unikRls);
        }
    }

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    if (galat.length) gagal++;
    console.log(gagal === 0 ? '\nSEMUA LOLOS' : '\n' + gagal + ' GAGAL');
    await browser.close();
    process.exit(gagal === 0 ? 0 : 1);
})();
