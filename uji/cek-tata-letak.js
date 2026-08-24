/*
 * Memeriksa perapihan tata letak (24 Agu 2026):
 *   1. Panel "Filter Results" TERTUTUP secara bawaan di setiap halaman alur.
 *   2. Tombol "Lihat progres sample" ada di kolom PALING KANAN, bukan menempel
 *      pada lencana status.
 *   3. Catatan roster di Approval sudah tidak ada.
 *   4. Tidak ada kolom yang meleset antara kepala tabel dan barisnya.
 */
const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;

function cek(nama, ok, ket) {
    if (!ok) gagal++;
    console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + nama + (ket ? '  -- ' + ket : ''));
}

const HALAMAN = ['reception', 'preparation', 'result-entry', 'approval', 'validation', 'register'];

(async () => {
    const b = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const p = await b.newPage();
    await p.setViewport({ width: 1600, height: 1100 });

    await p.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await p.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await p.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        p.waitForNavigation({ waitUntil: 'networkidle2' }),
        p.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] panel Filter tertutup secara bawaan');
    for (const h of HALAMAN) {
        await p.goto(BASE + '/laboratory/' + h, { waitUntil: 'networkidle2' });
        await new Promise(r => setTimeout(r, 250));
        const s = await p.evaluate(() => {
            const f = document.querySelector('.xl-filter');
            if (!f) return null;
            return {
                terlipat: f.classList.contains('collapsed'),
                lebar: Math.round(f.getBoundingClientRect().width),
                adaTombol: !!f.querySelector('.xl-filter-toggle'),
            };
        });
        if (!s) { console.log('  (tidak ada panel filter di ' + h + ')'); continue; }
        cek(h + ': filter tertutup', s.terlipat, 'lebar=' + s.lebar + 'px');
        cek(h + ': tombol buka/tutupnya ada', s.adaTombol);
    }

    console.log('\n[2] tombol progres di kolom paling kanan');
    /* validation ikut sejak layarnya dirombak jadi dua daftar: tabel PERTAMA
       di halaman itu adalah daftar "Belum divalidasi", dan kolom terakhirnya
       juga harus tombol progres. */
    for (const h of ['reception', 'preparation', 'result-entry', 'approval', 'validation']) {
        await p.goto(BASE + '/laboratory/' + h, { waitUntil: 'networkidle2' });
        const s = await p.evaluate(() => {
            const tbl = document.querySelector('table.xl-table');
            if (!tbl) return null;
            const th = [...tbl.querySelectorAll('thead th')];
            /* Baris pertama yang BUKAN baris "kosong" berkolspan: tabel yang
               datanya nihil merender satu <td colspan=N> berisi keterangan, dan
               itu bukan baris data yang jumlah kolomnya bisa dibandingkan. */
            const baris = [...tbl.querySelectorAll('tbody tr')]
                .find(tr => !tr.querySelector('td[colspan]')) || null;
            const td = baris ? [...baris.querySelectorAll('td')] : [];
            const tombol = tbl.querySelector('.xl-see');
            return {
                jmlTh: th.length,
                jmlTd: td.length,
                adaTombol: !!tombol,
                indeksTombol: tombol && tombol.closest('td') ? td.indexOf(tombol.closest('td')) : -1,
                // tombolnya tidak boleh lagi satu sel dengan lencana tahap
                seSelDenganStatus: !!(tombol && tombol.closest('td') &&
                                      tombol.closest('td').querySelector('.xl-stage')),
            };
        });
        if (!s) { console.log('  (tidak ada tabel di ' + h + ')'); continue; }
        cek(h + ': kolom kepala = kolom baris', s.jmlTd === 0 || s.jmlTh === s.jmlTd,
            'th=' + s.jmlTh + ' td=' + s.jmlTd);
        if (s.jmlTd === 0) { console.log('  (tabel ' + h + ' kosong, letak tombol tidak bisa diuji)'); continue; }
        cek(h + ': tombol progres di sel TERAKHIR', s.indeksTombol === s.jmlTd - 1,
            'indeks=' + s.indeksTombol + ' dari ' + s.jmlTd);
        cek(h + ': tidak lagi menempel pada lencana status', !s.seSelDenganStatus);
    }

    console.log('\n[3] Approval: catatan roster sudah tidak ada');
    await p.goto(BASE + '/laboratory/approval', { waitUntil: 'networkidle2' });
    const ap = await p.evaluate(() => ({
        adaCatatanRoster: document.body.innerText.indexOf('Roster hari ini') >= 0,
        adaTombolLepas: !!document.querySelector('.ap-lepas'),
        pesanBlok: (document.querySelector('.ap-blok') || {}).innerText || null,
    }));
    cek('kalimat "Roster hari ini" sudah hilang', !ap.adaCatatanRoster);
    console.log('  tombol Setujui ada : ' + ap.adaTombolLepas +
                (ap.pesanBlok ? ' | pesan: ' + ap.pesanBlok.replace(/\s+/g, ' ').trim().slice(0, 90) : ''));

    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    await b.close();
    process.exit(gagal === 0 ? 0 : 1);
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
