/*
 * R-25 + R-26 — Lab boleh menolak sample, dan alasannya wajib.
 *
 * Transkrip [81]: "lab itu boleh menolak sampel ... kita evaluate kita receive
 * kemudian mengevaluasi ini sanggup atau tidak, ini cukup atau tidak."
 * Notulensi 43: tiap return/reject wajib disertai notes.
 *
 * Yang diperiksa:
 *  1. Tombol "Reject Sample" ada di Reception dan membuka formulir beralasan.
 *  2. Kotak alasannya `required` — tidak bisa terkirim kosong dari formulir.
 *  3. Sisi SERVER juga menolak alasan kosong, bukan cuma kotaknya. Kotak
 *     required hanya menjaga orang yang memakai formulir itu.
 *  4. Menekannya sungguhan memindahkan sample ke "Ditolak lab", dan lencananya
 *     MERAH — bukan hijau. Status yang tidak dikenal fragmen stageBadge dulu
 *     jatuh ke kelas 'g-done' (hijau pekat, artinya selesai), sehingga sample
 *     yang ditolak akan terlihat persis seperti sample yang beres.
 *
 * (3) dan (4) MENGUBAH DATA, jadi hanya dijalankan terhadap instance lokal.
 *
 *   node cek-tolak-sample.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-tolak-sample.js   # (1) & (2)
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const LOKAL = /localhost|127\.0\.0\.1/.test(BASE);
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));
    const dikirim = [];
    page.on('request', r => { if (/reception\/reject/.test(r.url())) dikirim.push(r.method()); });
    page.on('dialog', async d => { await d.accept(); });

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] bentuk tombol dan formulirnya');
    await page.goto(BASE + '/laboratory/reception', { waitUntil: 'networkidle2' });
    const bentuk = await page.evaluate(() => {
        const tombol = [...document.querySelectorAll('.xl-actions .xl-act')]
            .find(a => /reject sample/i.test(a.textContent));
        const f = document.getElementById('xlTolakForm');
        const ta = f ? f.querySelector('textarea[name=reason]') : null;
        return {
            adaTombol: !!tombol,
            adaForm: !!f,
            metode: f ? f.method : null,
            wajib: ta ? ta.required : null,
            /* Fungsi mati yang komentarnya bilang hidup: xlReceive() sudah tidak
               punya pemanggil sejak tombol "Allocate & Receive" dihapus. */
            xlReceiveMasihAda: typeof window.xlReceive === 'function',
            barisSample: [...document.querySelectorAll('.xl-table tbody tr')]
                .filter(x => !x.querySelector('td[colspan]')).length,
        };
    });
    cek('tombol "Reject Sample" ada di panel aksi', bentuk.adaTombol, '');
    cek('formulir penolakan berupa POST', bentuk.adaForm && bentuk.metode === 'post', bentuk.metode);
    cek('kotak alasan ditandai wajib', bentuk.wajib === true, 'required=' + bentuk.wajib);
    cek('xlReceive() yang sudah tak dipanggil siapa pun sudah dibuang',
        !bentuk.xlReceiveMasihAda, '');

    if (!LOKAL) {
        console.log('\n[2] DILEWATI — mengubah data, jadi hanya dijalankan terhadap instance lokal.');
        cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
        await browser.close();
        console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
        process.exit(gagal === 0 ? 0 : 1);
    }

    console.log('\n[2] sisi server juga menolak alasan kosong');
    const idPertama = await page.evaluate(() => {
        const tr = [...document.querySelectorAll('.xl-table tbody tr')]
            .filter(x => !x.querySelector('td[colspan]'))[0];
        return tr ? tr.dataset.id : null;
    });
    if (!idPertama) {
        console.log('  (tidak ada sample di Reception — bagian ini dilewati)');
    } else {
        /* Dikirim LANGSUNG tanpa lewat formulirnya, meniru orang yang membuang
           atribut required lewat devtools atau memanggil endpoint-nya sendiri. */
        const balas = await page.evaluate(async (base, id) => {
            /* fetch MENGIKUTI redirect 302-nya sendiri, jadi flash-nya ada di
               badan balasan INI. Membacanya lewat permintaan GET kedua tidak
               akan ketemu: pesan flash hanya bertahan satu kali baca, dan
               permintaan pertama sudah menghabiskannya. */
            const r = await fetch(base + '/laboratory/reception/reject/' + id, {
                method: 'POST', credentials: 'same-origin',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: 'reason=',
            });
            const html = await r.text();
            const m = html.match(/data-err="([^"]*)"/);
            return { status: r.status, pesan: m ? m[1] : '' };
        }, BASE, idPertama);
        cek('penolakan tanpa alasan ditolak server',
            /wajib/i.test(balas.pesan), 'pesan: ' + (balas.pesan || '(tidak ada)') + ' / HTTP ' + balas.status);

        console.log('\n[3] menolak sungguhan (basis data lokal)');
        /* data-code, BUKAN td pertama: sejak Allocation bisa mencentang banyak
           sample, kolom pertama adalah kotak centang dan teksnya kosong. Kode
           yang kosong lalu dicocokkan dengan baris mana pun -> uji ini menuduh
           sample "masih di daftar" padahal penolakannya berhasil. */
        const kodeSebelum = await page.evaluate(() => {
            const tr = [...document.querySelectorAll('.xl-table tbody tr')]
                .filter(x => !x.querySelector('td[colspan]'))[0];
            return tr ? (tr.dataset.code || '').trim() : null;
        });
        await page.evaluate(() => {
            const tr = [...document.querySelectorAll('.xl-table tbody tr')]
                .filter(x => !x.querySelector('td[colspan]'))[0];
            if (tr) tr.click();
            xlTolakSample();
        });
        await new Promise(r => setTimeout(r, 300));
        await page.type('#xlTolakForm textarea[name=reason]', 'UJI otomatis — volume sample tidak cukup');
        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
            page.click('#xlTolakForm button[type=submit]'),
        ]);
        await new Promise(r => setTimeout(r, 600));
        cek('POST penolakan benar-benar terkirim', dikirim.length >= 1, dikirim.join(','));

        const sesudah = await page.evaluate((kode) => {
            const ada = kode ? [...document.querySelectorAll('.xl-table tbody tr')]
                .some(x => (x.dataset.code || '').trim() === kode) : false;
            const flash = document.querySelector('#xlFlashData');
            return {
                masihDiDaftar: ada,
                pesan: flash ? (flash.getAttribute('data-ok') || flash.getAttribute('data-err') || '') : '',
            };
        }, kodeSebelum);
        cek('sample keluar dari antrean Reception', !sesudah.masihDiDaftar, kodeSebelum);
        cek('pemberitahuan pemohon dilaporkan apa adanya',
            /Pemberitahuan ke pemohon/i.test(sesudah.pesan), sesudah.pesan);

        console.log('\n[4] lencananya merah, bukan hijau');
        await page.goto(BASE + '/laboratory/lab-management?sampleCode=' + encodeURIComponent(kodeSebelum),
            { waitUntil: 'networkidle2' });
        const lencana = await page.evaluate((kode) => {
            const tr = [...document.querySelectorAll('.xl-table tbody tr')]
                .find(x => x.querySelector('td') && x.querySelector('td').textContent.trim() === kode);
            if (!tr) return null;
            const b = tr.querySelector('.xl-stage');
            if (!b) return { teks: tr.textContent.replace(/\s+/g, ' ').slice(0, 80), kelas: null };
            return { teks: b.textContent.trim(), kelas: b.className, warna: getComputedStyle(b).backgroundColor };
        }, kodeSebelum);
        if (!lencana) {
            console.log('  (sample tidak ketemu di Fast Track — lencana tidak diperiksa)');
        } else {
            cek('statusnya diterjemahkan jadi "Ditolak lab"',
                /ditolak lab/i.test(lencana.teks), lencana.teks);
            cek('kelasnya g-tolak, bukan g-done',
                /g-tolak/.test(lencana.kelas || ''), lencana.kelas + ' / ' + lencana.warna);
        }
    }

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
