/*
 * Memeriksa perombakan layar VALIDATION (24 Agu 2026):
 *
 *  1. Tidak ada lagi strip tab "By Sample" / "By Test"; satu layar saja.
 *  2. Ada DUA daftar: "Belum divalidasi" dan "Sudah divalidasi", masing-masing
 *     dengan angka jumlah.
 *  3. URL lama ?tab=by-test tidak lagi memunculkan tampilan yang berbeda —
 *     parameternya diabaikan, bukan melempar galat.
 *  4. Kolom "Lolos" menunjukkan x/y parameter.
 *  5. Tombol progres sample ada di kolom paling kanan (.re-progres).
 *  6. Aksi seluruh-sample berupa FORM sungguhan (bukan fetch xlStatusAction
 *     yang mengumumkan berhasil pada respons apa pun).
 *  7. Aksi per parameter ada di baris parameter, dan hanya untuk yang
 *     berstatus Tested.
 *  8. Status parameter TIDAK memakai badge status sample: "Not Started" tidak
 *     boleh tampil hijau tua seolah selesai.
 *  9. Panel filter tertutup secara bawaan.
 * 10. Jumlah kolom thead == tbody di ketiga tabel.
 *
 *   node cek-validation.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-validation.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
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
    await page.setViewport({ width: 1600, height: 1300 });

    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));
    page.on('console', m => { if (m.type() === 'error') galat.push(m.text()); });

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] satu layar, tanpa tab');
    await page.goto(BASE + '/laboratory/validation', { waitUntil: 'networkidle2' });

    const tabs = await page.$$eval('.xl-tabs .xl-tab', a => a.map(x => x.textContent.trim()));
    cek('strip tab By Sample/By Test hilang', tabs.length === 0, 'tab: [' + tabs.join(', ') + ']');

    const judul = await page.$$eval('.va-judul', d => d.map(x => x.textContent.replace(/\s+/g, ' ').trim()));
    cek('ada judul "Belum divalidasi"', judul.some(j => /Belum divalidasi/.test(j)), judul.join(' | '));
    cek('ada judul "Sudah divalidasi"', judul.some(j => /Sudah divalidasi/.test(j)), '');

    const angka = await page.$$eval('.va-count', s => s.map(x => x.textContent.trim()));
    cek('kedua daftar punya angka jumlah', angka.length === 2 && angka.every(a => /^\d+$/.test(a)),
        'angka: [' + angka.join(', ') + ']');

    console.log('\n[2] URL lama ?tab=by-test tidak lagi memberi tampilan lain');
    const r = await page.goto(BASE + '/laboratory/validation?tab=by-test', { waitUntil: 'networkidle2' });
    cek('halaman tetap 200', r.status() === 200, 'status ' + r.status());
    const judul2 = await page.$$eval('.va-judul', d => d.map(x => x.textContent.replace(/\s+/g, ' ').trim()));
    cek('tetap dua daftar yang sama', judul2.length === judul.length && judul2.some(j => /Belum divalidasi/.test(j)),
        judul2.length + ' judul');

    console.log('\n[3] isi tabel');
    await page.goto(BASE + '/laboratory/validation', { waitUntil: 'networkidle2' });

    const tabel = await page.$$eval('.xl-grid .xl-tablewrap table.xl-table', t => t.map(x => ({
        kolomHead: x.querySelectorAll('thead th').length,
        kolomBody: (function () {
            const tr = x.querySelector('tbody tr');
            if (!tr) return -1;
            if (tr.querySelector('td[colspan]')) return -2;   // baris "kosong"
            return tr.querySelectorAll('td').length;
        })(),
        baris: x.querySelectorAll('tbody tr').length,
        progresDiUjung: (function () {
            const th = [...x.querySelectorAll('thead th')];
            return th.length > 0 && th[th.length - 1].classList.contains('re-progres');
        })(),
    })));
    cek('ada tiga tabel (belum, sudah, parameter)', tabel.length === 3, tabel.length + ' tabel');
    tabel.forEach((t, i) => {
        const nama = ['belum', 'sudah', 'parameter'][i] || ('#' + i);
        cek('kolom thead == tbody pada tabel ' + nama,
            t.kolomBody < 0 || t.kolomHead === t.kolomBody,
            t.kolomHead + ' vs ' + (t.kolomBody === -1 ? 'tidak ada baris'
                : t.kolomBody === -2 ? 'baris kosong' : t.kolomBody));
    });
    cek('tombol progres di kolom paling kanan pada kedua daftar sample',
        tabel.length >= 2 && tabel[0].progresDiUjung && tabel[1].progresDiUjung, '');

    const lolos = await page.$$eval('.va-lolos', s => s.map(x => x.textContent.trim()));
    cek('kolom Lolos berbentuk x/y', lolos.length === 0 || lolos.every(v => /^\d+\/\d+$/.test(v)),
        lolos.length ? lolos.join(' ') : 'tidak ada baris sample');

    console.log('\n[4] aksi');
    const aksi = await page.evaluate(() => {
        const kol = document.querySelector('.xl-actions');
        return {
            adaKolom: !!kol,
            formValidasi: !!(kol && kol.querySelector('form[action*="/validation/validate/"]')),
            pakaiStatusAction: !!(kol && /xlStatusAction/.test(kol.innerHTML)),
            tombol: kol ? [...kol.querySelectorAll('.xl-act')].map(b => b.textContent.replace(/\s+/g, ' ').trim()) : [],
            blok: kol ? [...kol.querySelectorAll('.va-blok')].map(b => b.textContent.replace(/\s+/g, ' ').trim()) : [],
        };
    });
    cek('kolom aksi ada', aksi.adaKolom, '');
    cek('validasi memakai FORM, bukan xlStatusAction',
        !aksi.pakaiStatusAction && (aksi.formValidasi || aksi.blok.length > 0),
        'form=' + aksi.formValidasi + ' blok=' + aksi.blok.length);
    console.log('    tombol : ' + aksi.tombol.join(' | '));
    if (aksi.blok.length) console.log('    catatan: ' + aksi.blok.join(' | ').slice(0, 160));

    const perParam = await page.evaluate(() => {
        const baris = [...document.querySelectorAll('.xl-grid table.xl-table')].pop();
        if (!baris) return null;
        return [...baris.querySelectorAll('tbody tr')].map(tr => ({
            status: (tr.querySelector('.va-st') || {}).textContent
                ? tr.querySelector('.va-st').textContent.trim() : null,
            kelas: (tr.querySelector('.va-st') || {}).className || '',
            adaAksi: !!tr.querySelector('.va-aksi-baris'),
        })).filter(x => x.status !== null);
    });
    if (perParam && perParam.length) {
        console.log('    parameter: ' + perParam.map(p => p.status + (p.adaAksi ? '[aksi]' : '')).join(' , '));
        /* Aturan layarnya (validation.html): tombol per baris muncul kalau
           menunggu validasi DAN parameternya LEBIH DARI SATU. Untuk sample
           berparameter satu ia cuma menduplikasi "Validasi seluruh parameter"
           di panel kanan, jadi memang tidak digambar.

           Aturannya ditulis utuh di sini, bukan disederhanakan jadi "menunggu
           validasi = harus ada tombol": versi sederhana itu melaporkan GAGAL
           untuk perilaku yang benar begitu sample terpilihnya berparameter
           satu. Bentuk === menjaga kedua arah sekaligus -- tombol yang hilang
           waktu seharusnya ada, dan tombol yang muncul waktu seharusnya
           tidak. */
        const banyakParam = perParam.length > 1;
        cek('aksi per parameter hanya untuk yang menunggu validasi'
            + (banyakParam ? '' : ' (parameter tunggal: tombol per baris memang tidak digambar)'),
            perParam.every(p => p.adaAksi === (banyakParam && /Menunggu validasi/.test(p.status))),
            perParam.length + ' parameter'); 
        cek('"Belum diisi" tidak tampil sebagai badge selesai',
            perParam.every(p => !/Belum diisi/.test(p.status) || !/va-st-done/.test(p.kelas)), '');
    } else {
        cek('aksi per parameter', true, 'DILEWATI - sample terpilih tidak punya parameter');
    }

    console.log('\n[5] panel filter tertutup bawaan');
    /* Saat menciut, yang SENGAJA tetap terlihat cuma tombol lipat dan label
       tegaknya (blims.css: .xl-filter.collapsed > *:not(.xl-filter-toggle)
       :not(.xl-filter-vlabel){display:none}). Jadi yang diperiksa: kelas
       collapsed terpasang, dan tidak ada kolom filter yang ikut terlihat. */
    const filter = await page.evaluate(() => {
        const f = document.querySelector('.xl-filter');
        if (!f) return null;
        const sisa = [...f.children].filter(c =>
            c.offsetParent !== null
            && !c.classList.contains('xl-filter-toggle')
            && !c.classList.contains('xl-filter-vlabel'));
        return {
            collapsed: f.classList.contains('collapsed'),
            sisa: sisa.map(c => c.tagName.toLowerCase() + (c.className ? '.' + c.className : '')),
        };
    });
    cek('panel filter menciut secara bawaan',
        filter != null && filter.collapsed && filter.sisa.length === 0,
        filter ? 'collapsed=' + filter.collapsed + ' sisa terlihat=[' + filter.sisa.join(', ') + ']' : 'tidak ada panel');

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' || ') : 'tidak ada'));
    if (galat.length) gagal++;

    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' PEMERIKSAAN GAGAL') + '\n');
    process.exit(gagal === 0 ? 0 : 1);
})();
