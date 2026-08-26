/*
 * Result Entry tanpa "Save dulu", mundur satu tahap, dan lompatan antar tahap.
 * Kumpulan permintaan client 26 Agu 2026.
 *
 * Yang diperiksa:
 *  1. Panel aksi kanan Result Entry sudah tidak ada (dua dari tiga tombolnya
 *     cuma menautkan ke halaman/tab yang sedang dibuka).
 *  2. Langkah 2 satu FORMULIR: tidak ada lagi tombol Save per baris, dan kotak
 *     nilai, satuan, metode, alat, serta centang Lanjut semuanya ikut satu
 *     tombol.
 *  3. Mengisi nilai lalu langsung "Simpan & Lanjutkan ke Validation" benar-benar
 *     bekerja TANPA menyimpan dulu — dan sample-nya berpindah ke Validation.
 *  4. Tombol mundur ada di Result Entry (ke Preparation) dan Preparation (ke
 *     Reception), keduanya menuntut alasan.
 *  5. Mundur DITOLAK kalau parameternya sudah dilanjutkan ke Validation —
 *     menariknya diam-diam dari antrean supervisor bukan hak analis.
 *
 * MENGUBAH DATA, jadi hanya untuk instance lokal.
 *
 *   node cek-alur-cepat.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
if (!/localhost|127\.0\.0\.1/.test(BASE)) {
    console.log('DIHENTIKAN: uji ini mengisi hasil dan memindahkan sample antar tahap,');
    console.log('            jadi hanya boleh dijalankan terhadap instance lokal.');
    process.exit(2);
}

let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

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

    console.log('\n[1] panel aksi kanan Result Entry sudah tidak ada');
    await page.goto(BASE + '/laboratory/result-entry', { waitUntil: 'networkidle2' });
    const panel = await page.evaluate(() => {
        const a = document.querySelector('.xl-body .xl-actions');
        return {
            adaPanel: !!a,
            isi: a ? [...a.querySelectorAll('.xl-act')].map(x => x.textContent.replace(/\s+/g, ' ').trim()) : [],
            adaEditSample: !!document.querySelector('.re-edit'),
        };
    });
    cek('panel aksi kanan dibuang', !panel.adaPanel, panel.isi.join(' | '));
    cek('Edit Sample — satu-satunya yang bekerja — tetap ada di judul panel',
        panel.adaEditSample, '');

    console.log('\n[2] Langkah 2 jadi satu formulir');
    /* Dibuka pada sample yang benar-benar punya TABEL TEGAK, bukan yang
       kebetulan pertama di daftar. Sample gas seluruh senyawanya ada di tabel
       komposisi, jadi tabel tegaknya memang tidak digambar -- memilihnya membuat
       pemeriksa di bawah menuduh kotak nilai/metode/alat hilang, padahal memang
       bukan di situ tempatnya. */
    const idTegak = await page.evaluate(async (base) => {
        const r0 = await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' });
        const d0 = new DOMParser().parseFromString(await r0.text(), 'text/html');
        const ids = [...d0.querySelectorAll('.xl-table tbody tr')]
            .map(x => x.getAttribute('data-id')).filter(Boolean);
        for (const i of ids) {
            const r = await fetch(base + '/laboratory/result-entry?selected=' + i, { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            if (d.querySelector('select[name^="metode_"]')) { return i; }
        }
        return ids[0] || null;
    }, BASE);
    if (idTegak) {
        await page.goto(BASE + '/laboratory/result-entry?selected=' + idTegak, { waitUntil: 'networkidle2' });
    }
    const bentuk = await page.evaluate(() => {
        const f = document.getElementById('reForm');
        if (!f) return { ada: false };
        return {
            ada: true,
            aksi: f.getAttribute('action'),
            /* Tombol Save per baris: kalau masih ada, berarti masih harus
               disimpan satu per satu sebelum boleh mencentang. */
            savePerBaris: [...document.querySelectorAll('.xl-re tbody button')]
                .filter(b => /save/i.test(b.textContent)).length,
            kotakNilai: f.querySelectorAll('input[name^="v_"]').length,
            kotakSatuan: f.querySelectorAll('input[name^="st_"]').length,
            pilihMetode: f.querySelectorAll('select[name^="metode_"]').length,
            pilihAlat: f.querySelectorAll('select[name^="alat_"]').length,
            centang: document.querySelectorAll('input.re-pick[name=pilih]').length,
            tombol: [...f.querySelectorAll('button[type=submit]')].map(b => b.textContent.replace(/\s+/g, ' ').trim()),
        };
    });
    if (!bentuk.ada) {
        console.log('  (tidak ada sample terpilih — bagian ini dilewati)');
    } else {
        cek('tidak ada lagi tombol Save per baris', bentuk.savePerBaris === 0,
            bentuk.savePerBaris + ' tombol');
        cek('nilai, satuan, metode, dan alat semuanya di satu formulir',
            bentuk.kotakNilai > 0 && bentuk.kotakSatuan > 0
            && bentuk.pilihMetode > 0 && bentuk.pilihAlat > 0,
            'nilai=' + bentuk.kotakNilai + ' satuan=' + bentuk.kotakSatuan
            + ' metode=' + bentuk.pilihMetode + ' alat=' + bentuk.pilihAlat);
        /* Label layar disamakan jadi Inggris 26 Agu ("kenapa beberapa menu jadi
           bahasa indonesia?"), jadi yang dicari "Send to Validation", bukan
           "Lanjutkan". */
        cek('ada dua tombol: simpan saja, dan simpan+lanjutkan',
            bentuk.tombol.length === 2 && /Send to Validation/i.test(bentuk.tombol.join(' ')),
            bentuk.tombol.join(' | '));
    }

    console.log('\n[3] isi lalu langsung lanjutkan, tanpa Save dulu');
    const sasaran = await page.evaluate(() => {
        const f = document.getElementById('reForm');
        if (!f) return null;
        /* Parameter yang BELUM ada nilainya: itulah keadaan yang dulu memaksa
           urutan ketik -> Save -> muat ulang -> centang. */
        for (const i of f.querySelectorAll('input[name^="v_"]')) {
            if (!i.value.trim()) {
                const id = i.name.slice(2);
                const cb = document.querySelector('input.re-pick[value="' + id + '"]');
                if (!cb) continue;
                i.value = '7.77';
                cb.checked = true;
                return { id, kotakCentangAda: true };
            }
        }
        return { id: null, kotakCentangAda: false };
    });
    if (!sasaran || !sasaran.id) {
        console.log('  (tidak ada parameter kosong yang bisa dipakai — dilewati)');
    } else {
        cek('parameter yang BELUM disimpan sudah punya kotak centang',
            sasaran.kotakCentangAda, 'test ' + sasaran.id);
        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
            page.evaluate(() => {
                const b = [...document.querySelectorAll('#reForm button[type=submit]')]
                    .find(x => /Lanjutkan/i.test(x.textContent));
                if (b) b.click();
            }),
        ]);
        await new Promise(r => setTimeout(r, 700));
        const hasil = await page.evaluate(() => {
            const f = document.querySelector('#xlFlashData');
            return {
                pesan: f ? ((f.getAttribute('data-ok') || '') + (f.getAttribute('data-err') || '')).trim() : '',
                url: location.pathname + location.search,
            };
        });
        console.log('  pesan : ' + hasil.pesan);
        console.log('  url   : ' + hasil.url);
        cek('nilainya tersimpan DAN dilanjutkan dalam satu tekan',
            /tersimpan/.test(hasil.pesan) && /dilanjutkan ke Validation/.test(hasil.pesan),
            hasil.pesan);
        cek('langsung dibawa ke Validation', /\/laboratory\/validation/.test(hasil.url), hasil.url);
    }

    console.log('\n[4] tombol mundur satu tahap');
    await page.goto(BASE + '/laboratory/result-entry', { waitUntil: 'networkidle2' });
    const mundurRe = await page.evaluate(() => {
        const b = [...document.querySelectorAll('.xl-act')]
            .find(x => /Return to Preparation/i.test(x.textContent));
        const f = document.querySelector('#reMundurModal form');
        const ta = f ? f.querySelector('textarea[name=reason]') : null;
        return { tombol: !!b, form: !!f, metode: f ? f.method : null, wajib: ta ? ta.required : null };
    });
    cek('Result Entry punya "Return to Preparation"', mundurRe.tombol, '');
    cek('alasannya wajib', mundurRe.form && mundurRe.metode === 'post' && mundurRe.wajib === true,
        mundurRe.metode + ' required=' + mundurRe.wajib);

    await page.goto(BASE + '/laboratory/preparation', { waitUntil: 'networkidle2' });
    const mundurPr = await page.evaluate(() => {
        const b = [...document.querySelectorAll('.xl-act')]
            .find(x => /Return to Reception/i.test(x.textContent));
        const ta = document.querySelector('#prMundurForm textarea[name=reason]');
        return { tombol: !!b, wajib: ta ? ta.required : null };
    });
    cek('Preparation punya "Return to Reception"', mundurPr.tombol, '');
    cek('alasannya wajib juga', mundurPr.wajib === true, 'required=' + mundurPr.wajib);

    console.log('\n[5] mundur ditolak kalau sudah masuk antrean supervisor');
    const uji = await page.evaluate(async (base) => {
        /* Sample berstatus Tested = parameternya sudah dilanjutkan ke Validation. */
        const r = await fetch(base + '/laboratory/validation', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const tr = doc.querySelector('.xl-tablewrap table tbody tr[data-id]');
        if (!tr) return null;
        const id = tr.getAttribute('data-id');
        const p = await fetch(base + '/laboratory/result-entry/kembali-preparation/' + id, {
            method: 'POST', credentials: 'same-origin',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: 'reason=UJI+otomatis',
        });
        const html = await p.text();
        const m = html.match(/data-err="([^"]*)"/);
        return { id, pesan: m ? m[1] : '' };
    }, BASE);
    if (!uji) {
        console.log('  (tidak ada sample di antrean Validation — dilewati)');
    } else {
        /* Dua bentuk penolakan, dua-duanya benar: kalau sample-nya sudah naik ke
           status Tested, penjaga status yang menolak lebih dulu; kalau masih
           Prepared tapi sebagian parameternya sudah dilanjutkan, penjaga
           per-parameter yang menolak. Yang penting ia DITOLAK dan sebabnya
           disebutkan. */
        cek('mundur ditolak, dan sebabnya disebutkan',
            /Validation|status sekarang/i.test(uji.pesan),
            uji.pesan || '(tidak ada pesan galat -- berarti mundurnya LOLOS)');
    }

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
