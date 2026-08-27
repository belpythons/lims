/*
 * Tujuh permintaan client 27 Agu 2026, diperiksa ke aplikasi yang berjalan.
 *
 *   1. "kenapa kalau saya kayak klik lanjut ke tahap berikutnya selalu ke scroll
 *       kebawah gitu, saya gamau begitu"
 *   2. "kenapa kalau saya save instrument itu kayak ke refresh"
 *   3. "dan begitu juga kalau saya klik save & send to validation"
 *   4. "di Validation ... komposisi atau sub parameternya kayak O2 N2 dll,
 *       harusnya itu juga ditampilin khusus untuk GC ini biar spv bisa melihat"
 *   5. "Pilih shift dulu — Pagi, Sore, atau Malam. ... itu dihapus"
 *   6. "FEED GAS 1E-1 atau semuanya itu langsung muncul tanpa harus klik shift dulu"
 *   7. "di reporting itu harus didetailkan gitu nah hasil dari analystnya"
 *
 * Yang dijaga di sini BUKAN cuma "ada elemennya", tapi perilakunya: posisi gulir
 * benar-benar diukur, dan penyimpanan benar-benar dibaca kembali dari server.
 *
 *   node cek-tanpa-lompat.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini menyimpan alat, hasil, dan memindahkan tahap sample');

let gagal = 0;
const cek = (n, ok, k) => {
    if (!ok) { gagal++; }
    console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : ''));
};

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 900 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    /* ================================================================== [1] */
    console.log('\n[1] pindah tahap tidak melempar halaman ke bawah');
    const HAL = ['/laboratory/reception', '/laboratory/preparation', '/laboratory/result-entry',
                 '/laboratory/validation', '/laboratory/approval', '/laboratory/reporting'];
    for (const h of HAL) {
        await page.goto(BASE + h, { waitUntil: 'networkidle2' });
        /* Ditunggu: yang menggulir terjadi SESUDAH load (kartu detail diambil
           lewat fetch lalu scrollIntoView), jadi mengukur seketika selalu 0
           dan uji ini akan lulus tanpa membuktikan apa pun. */
        await page.waitForFunction(
            () => {
                const k = document.getElementById('xlSubCard');
                return !document.querySelector('.xl-table tbody tr.sel[data-sub]')
                    || (k && !/Memuat detail/.test(k.textContent || ''));
            }, { timeout: 9000 },
        ).catch(() => {});
        await new Promise(r => setTimeout(r, 700));
        const y = await page.evaluate(() => Math.round(window.scrollY));
        cek(h.replace('/laboratory/', '') + ' mulai dari atas', y === 0, 'scrollY=' + y);
    }

    /* Yang berguna TIDAK ikut dibuang: mengklik baris tetap membawa kartunya
       ke pandangan. Kalau bagian ini ikut mati, perbaikannya kebablasan.

       Diperiksa di RECEPTION, bukan Result Entry: baris Result Entry berpindah
       halaman (onclick location.href), jadi tidak ada klik-di-tempat untuk
       diukur di sana -- dan mengukurnya di situ malah mematikan konteks
       evaluate di tengah jalan. */
    await page.goto(BASE + '/laboratory/reception', { waitUntil: 'networkidle2' });
    const klik = await page.evaluate(async () => {
        const brs = [...document.querySelectorAll('.xl-table tbody tr[data-sub][data-id]')];
        const tr = brs[brs.length - 1];
        if (!tr) { return null; }
        window.scrollTo(0, 0);
        /* BUKAN td pertama: di Reception itu kolom kotak centang alokasi, yang
           sengaja memanggil event.stopPropagation() supaya mencentang tidak ikut
           membuka kartu. Sama seperti kolom .re-progres di layar lain. Mengklik
           sel itu lalu menyimpulkan "kartunya tidak terbuka" adalah salah baca,
           bukan temuan. */
        const sel = [...tr.querySelectorAll('td')]
            .find(td => !td.classList.contains('rc-cbcol')
                     && !td.classList.contains('re-progres')
                     && !td.querySelector('input, button'));
        (sel || tr).click();
        await new Promise(r => setTimeout(r, 1800));
        const k = document.getElementById('xlSubCard');
        const r = k ? k.getBoundingClientRect() : null;
        return {
            tampil: !!k && getComputedStyle(k).display !== 'none',
            /* TERLIHAT di layar, bukan "halaman bergerak". Kalau kartunya memang
               sudah terlihat, scrollIntoView({block:'nearest'}) tidak menggulir
               apa pun -- dan itu benar. Menuntut scrollY>0 berarti menuntut
               halaman bergoyang tanpa alasan. */
            terlihat: !!r && r.top < window.innerHeight && r.bottom > 0,
            terisi: !!k && !/Memuat detail/.test(k.textContent || ''),
        };
    });
    cek('mengklik baris membuka kartu detail dan membawanya ke pandangan',
        klik === null || (klik.tampil && klik.terlihat && klik.terisi),
        klik ? 'tampil=' + klik.tampil + ' terlihat=' + klik.terlihat + ' terisi=' + klik.terisi
             : 'tidak ada baris');

    /* ================================================================== [2] */
    console.log('\n[2] Simpan Alat di Preparation: tanpa muat ulang');
    let idPrep = await page.evaluate(async (base) => {
        const d = new DOMParser().parseFromString(
            await (await fetch(base + '/laboratory/preparation', { credentials: 'same-origin' })).text(), 'text/html');
        const tr = d.querySelector('.xl-table tbody tr[data-id]');
        return tr ? tr.getAttribute('data-id') : null;
    }, BASE);
    if (!idPrep) {
        /* Antrean Preparation kosong: satu sample dikembalikan dari Result Entry
           lewat jalur yang memang dipakai orang. Hanya sample berawalan UJI-. */
        const kandidat = await page.evaluate(async (base) => {
            const d = new DOMParser().parseFromString(
                await (await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' })).text(), 'text/html');
            const tr = [...d.querySelectorAll('.xl-table tbody tr[data-id]')]
                .find(x => (x.getAttribute('data-code') || '').startsWith('UJI-CONTOH-'));
            return tr ? tr.getAttribute('data-id') : null;
        }, BASE);
        if (kandidat) {
            await page.evaluate(async (base, id) => {
                await fetch(base + '/laboratory/result-entry/kembali-preparation/' + id, {
                    method: 'POST', credentials: 'same-origin',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: 'reason=' + encodeURIComponent('UJI otomatis: menyiapkan antrean Preparation'),
                });
            }, BASE, kandidat);
            idPrep = kandidat;
            console.log('  (menyiapkan: UJI-CONTOH dikembalikan ke Preparation)');
        }
    }
    if (!idPrep) {
        cek('antrean Preparation ada isinya', false, 'tidak ada sample yang bisa dipakai');
    } else {
        await page.goto(BASE + '/laboratory/preparation?selected=' + idPrep, { waitUntil: 'networkidle2' });
        const siap = await page.evaluate(() => {
            const f = document.getElementById('prAlatForm');
            if (!f) { return null; }
            const sel = f.querySelector('select[name^="alat_"]');
            if (!sel) { return { tanpaSelect: true }; }
            const pilihan = [...sel.options].map(o => o.value).filter(v => v);
            return { nama: sel.name, sekarang: sel.value, pilihan: pilihan.slice(0, 3) };
        });
        cek('panel alat memakai penyimpan di tempat', !!siap, siap ? 'form=prAlatForm' : 'form tidak ada');
        if (siap && siap.pilihan && siap.pilihan.length) {
            const baru = siap.pilihan.find(v => v !== siap.sekarang) || siap.pilihan[0];
            const hasil = await page.evaluate(async (nama, nilai) => {
                window.__tetap = 'ya';
                /* Digulir sejauh yang halamannya izinkan, lalu posisi NYATA-nya
                   dicatat. Memakai angka patokan 260 membuat uji ini
                   membandingkan 0 lawan 0 di halaman yang lebih pendek dari itu
                   -- lulus tanpa membuktikan apa pun, atau gagal tanpa ada yang
                   rusak. */
                window.scrollTo(0, 260);
                const y0 = Math.round(window.scrollY);
                const sel = document.querySelector('select[name="' + nama + '"]');
                sel.value = nilai;
                document.getElementById('prAlatForm').requestSubmit
                    ? document.getElementById('prAlatForm').requestSubmit()
                    : document.getElementById('prAlatForm').querySelector('button[type=submit]').click();
                await new Promise(r => setTimeout(r, 2600));
                const lagi = document.querySelector('select[name="' + nama + '"]');
                return {
                    tetap: window.__tetap === 'ya',
                    y0: y0,
                    y: Math.round(window.scrollY),
                    terbaca: lagi ? lagi.value : null,
                };
            }, siap.nama, baru);
            cek('menyimpan alat TIDAK memuat ulang halaman', hasil.tetap, '');
            cek('posisi gulir tidak hilang', Math.abs(hasil.y - hasil.y0) < 40,
                'sebelum=' + hasil.y0 + ' sesudah=' + hasil.y
                + (hasil.y0 === 0 ? ' (halaman tidak bisa digulir)' : ''));
            cek('nilai baru tergambar dari render server', hasil.terbaca === baru,
                'diminta=' + baru + ' terbaca=' + hasil.terbaca);

            /* Dibaca ULANG dari server: yang tergambar bisa saja benar sementara
               yang tersimpan tidak. Inilah bedanya dengan "mengumumkan berhasil". */
            const tersimpan = await page.evaluate(async (base, id, nama) => {
                const d = new DOMParser().parseFromString(
                    await (await fetch(base + '/laboratory/preparation?selected=' + id,
                        { credentials: 'same-origin' })).text(), 'text/html');
                const s = d.querySelector('select[name="' + nama + '"]');
                if (!s) { return null; }
                const o = [...s.options].find(x => x.hasAttribute('selected'));
                return o ? o.value : '';
            }, BASE, idPrep, siap.nama);
            cek('benar-benar tersimpan di server', tersimpan === baru,
                'terbaca kembali: ' + tersimpan);
        }
    }

    /* ================================================================== [3] */
    console.log('\n[3] Result Entry: Save di tempat, Save & Send memang pindah');
    const idRe = await page.evaluate(async (base) => {
        const d = new DOMParser().parseFromString(
            await (await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' })).text(), 'text/html');
        const tr = [...d.querySelectorAll('.xl-table tbody tr[data-id]')]
            .find(x => (x.getAttribute('data-code') || '').startsWith('UJI-GAS-'))
            || d.querySelector('.xl-table tbody tr[data-id]');
        return tr ? tr.getAttribute('data-id') : null;
    }, BASE);
    if (!idRe) {
        cek('antrean Result Entry ada isinya', false, '');
    } else {
        await page.goto(BASE + '/laboratory/result-entry?selected=' + idRe, { waitUntil: 'networkidle2' });
        const bentuk = await page.evaluate(() => {
            const f = document.getElementById('reForm');
            return {
                ada: !!f,
                sasaran: f ? f.getAttribute('data-simpan-ditempat') : null,
                tombolKirim: [...document.querySelectorAll('#reForm button[type=submit]')]
                    .map(b => b.textContent.replace(/\s+/g, ' ').trim()),
            };
        });
        cek('Langkah 1-3 memakai penyimpan di tempat', bentuk.sasaran === '.re-hasil',
            'sasaran=' + bentuk.sasaran);
        cek('kedua tombol simpan ada', bentuk.tombolKirim.length >= 2,
            bentuk.tombolKirim.join(' | '));

        const simpan = await page.evaluate(async () => {
            window.__tetap = 'ya';
            window.scrollTo(0, 300);
            const f = document.getElementById('reForm');
            /* Tombol "Save" biasa: TIDAK bernama lanjutkan, jadi server
               mengembalikan ke halaman yang sama. */
            const b = [...f.querySelectorAll('button[type=submit]')]
                .find(x => !x.hasAttribute('name'));
            if (!b) { return { tanpaTombol: true }; }
            b.click();
            await new Promise(r => setTimeout(r, 3000));
            return {
                tetap: window.__tetap === 'ya',
                y: Math.round(window.scrollY),
                masihAdaForm: !!document.getElementById('reForm'),
                jalan: location.pathname,
            };
        });
        cek('Save biasa TIDAK memuat ulang halaman', simpan.tetap === true, '');
        cek('tetap di Result Entry', /result-entry/.test(simpan.jalan || ''), simpan.jalan);
        cek('formulirnya tergambar ulang, bukan hilang', simpan.masihAdaForm === true, '');
        cek('posisi gulir tidak hilang', Math.abs((simpan.y || 0) - 300) < 60, 'scrollY=' + simpan.y);
    }

    /* ================================================================== [4] */
    console.log('\n[4] Validation: komposisi GC terlihat supervisor');
    const idGas = await page.evaluate(async (base) => {
        for (const j of ['/laboratory/validation', '/laboratory/result-entry']) {
            const d = new DOMParser().parseFromString(
                await (await fetch(base + j, { credentials: 'same-origin' })).text(), 'text/html');
            const tr = [...d.querySelectorAll('.xl-table tbody tr[data-id]')]
                .find(x => (x.getAttribute('data-code') || '').startsWith('UJI-GAS-'));
            if (tr) { return tr.getAttribute('data-id'); }
        }
        return null;
    }, BASE);
    if (!idGas) {
        cek('ada sample gas untuk diperiksa', false, '');
    } else {
        await page.goto(BASE + '/laboratory/validation?selected=' + idGas, { waitUntil: 'networkidle2' });
        const komp = await page.evaluate(() => {
            const p = document.querySelector('.vk');
            if (!p) { return { ada: false }; }
            return {
                ada: true,
                judul: (p.querySelector('.vk-judul b') || {}).textContent || '',
                kolom: [...p.querySelectorAll('.vk-tabel thead th')]
                    .map(x => x.textContent.replace(/\s+/g, ' ').trim()),
                running: p.querySelectorAll('.vk-tabel tbody tr:not(.vk-rata)').length,
                adaRata: !!p.querySelector('.vk-rata'),
                totalRata: (p.querySelector('.vk-total-rata') || {}).textContent || '',
                /* Hanya-baca sungguhan: satu kotak isian pun berarti supervisor
                   bisa mengubah angka dari layar persetujuan. */
                isian: p.querySelectorAll('input, select, textarea').length,
            };
        });
        cek('panel komposisi ada di Validation', komp.ada, komp.judul);
        if (komp.ada) {
            cek('senyawanya jadi KOLOM (O2, N2, dst)', komp.kolom.length > 4,
                komp.kolom.slice(0, 8).join(' , '));
            cek('tiap injeksi jadi satu baris', komp.running > 0, komp.running + ' baris Running');
            cek('ada baris rata-rata dengan Total', komp.adaRata && !!komp.totalRata.trim(),
                'total=' + komp.totalRata.trim());
            cek('HANYA BACA - tidak ada satu pun kotak isian', komp.isian === 0,
                komp.isian + ' isian');
        }
    }

    /* ================================================================== [5][6] */
    console.log('\n[5][6] Register Routine: titik tampil tanpa memilih shift');
    await page.goto(BASE + '/laboratory/register-routine', { waitUntil: 'networkidle2' });
    const rr = await page.evaluate(() => ({
        /* innerText, BUKAN textContent: textContent ikut memuat isi <script>,
           jadi kalimat yang kebetulan ada di dalam kode JS terbaca seolah
           tergambar di layar. Jebakan yang sama dengan innerHTML yang memuat
           komentar HTML. */
        teksPetunjuk: /Pilih shift dulu\s*—\s*Pagi, Sore, atau Malam/.test(document.body.innerText || ''),
        titik: document.querySelectorAll('.rr-titik').length,
        form: !!document.getElementById('rrForm'),
        kirim: !!document.getElementById('rrKirim'),
        shiftAktif: document.querySelectorAll('.rr-fld-shift .rr-sbtn.on').length,
        peringatan: !!document.querySelector('.rr-perlu-shift'),
    }));
    cek('teks "Pilih shift dulu — Pagi, Sore, atau Malam" sudah dibuang',
        !rr.teksPetunjuk, '');
    cek('sample point langsung tampil tanpa memilih shift', rr.titik > 0,
        rr.titik + ' sample point');
    cek('formulir & tombol kirim ikut tampil', rr.form && rr.kirim, '');
    cek('shift TIDAK ditebak (tidak ada yang tersorot)', rr.shiftAktif === 0,
        rr.shiftAktif + ' tersorot');
    cek('bilah kirim mengingatkan shift belum dipilih', rr.peringatan, '');

    /* Gas ikut bisa dibuka langsung, dan itu yang client sebut FEED GAS 1E-1. */
    const gasJenis = await page.evaluate(() => {
        const b = [...document.querySelectorAll('.rr-fld-jenis .rr-sbtn')]
            .find(x => /gas/i.test(x.textContent));
        return b ? b.textContent.replace(/\s+/g, ' ').trim().split(' ')[0] : null;
    });
    if (gasJenis) {
        await page.goto(BASE + '/laboratory/register-routine?jenis=' + encodeURIComponent(gasJenis),
                        { waitUntil: 'networkidle2' });
        const g = await page.evaluate(() => ({
            titik: [...document.querySelectorAll('.rr-titik b')]
                .map(x => x.textContent.replace(/\s+/g, ' ').trim()),
            chip: document.querySelectorAll('.rr-pchip').length,
        }));
        cek('titik GAS tampil tanpa memilih shift', g.titik.length > 0,
            g.titik.slice(0, 4).join(' , '));
        cek('parameternya ikut tergambar', g.chip > 0, g.chip + ' chip');
    }

    /* Pendaftaran tetap DITAHAN sampai shift dipilih -- kalau ini lolos, layar
       ini jadi bisa mendaftarkan sample rutin tanpa shift. */
    const tertahan = await page.evaluate(async () => {
        const cb = document.querySelector('.rr-titik-cb');
        if (!cb) { return null; }
        cb.checked = true;
        let pesan = null;
        window.alert = (m) => { pesan = m; };
        const hasil = window.rrValidasi ? window.rrValidasi() : 'tidak ada rrValidasi';
        return { hasil: hasil, pesan: pesan };
    });
    cek('mendaftar TANPA shift ditolak di layar',
        tertahan === null || tertahan.hasil === false,
        tertahan ? String(tertahan.pesan || '').split('\n')[0] : 'tidak ada titik');

    /* ================================================================== [7] */
    console.log('\n[7] Reporting: hasil analis didetailkan');
    await page.goto(BASE + '/laboratory/reporting', { waitUntil: 'networkidle2' });
    const rep = await page.evaluate(() => {
        const p = document.querySelector('.rp-detail');
        if (!p) { return { ada: false, baris: document.querySelectorAll('.xl-table tbody tr[data-id]').length }; }
        const kepala = [...p.querySelectorAll('.rp-dtabel thead th')]
            .map(x => x.textContent.replace(/\s+/g, ' ').trim());
        return {
            ada: true,
            sample: (p.querySelector('.rp-dhead b') || {}).textContent || '',
            kepala: kepala,
            baris: p.querySelectorAll('.rp-dtabel tbody tr').length,
            adaHasil: kepala.includes('Hasil'),
            adaSpec: kepala.includes('Spesifikasi'),
            adaSiapa: kepala.some(k => /Diisi oleh/i.test(k))
                   && kepala.some(k => /Divalidasi oleh/i.test(k)),
        };
    });
    if (!rep.ada && rep.baris === 0) {
        console.log('  n/a   daftar Reporting kosong di instance ini');
    } else {
        cek('panel hasil muncul untuk sample terpilih', rep.ada, rep.sample);
        if (rep.ada) {
            cek('kolom Hasil & Spesifikasi ada', rep.adaHasil && rep.adaSpec,
                rep.kepala.join(' | '));
            cek('siapa yang mengisi dan memvalidasi ikut tertulis', rep.adaSiapa, '');
            cek('ada baris parameter', rep.baris > 0, rep.baris + ' baris');
        }
    }

    console.log('');
    cek('tidak ada galat JS', galat.length === 0, galat.slice(0, 3).join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
