/*
 * Tombol "Setujui & Lepas Hasil" benar-benar melepas hasil (24 Agu 2026).
 *
 * Bug yang ditangkap uji ini: tombolnya ada, kelihatan hidup, dan TIDAK PERNAH
 * mengirim apa pun. Sebabnya jebakan DOM — sebuah <input name="action"> di
 * dalam form MENUTUPI properti bawaan form.action, jadi
 *
 *     document.getElementById('xlApprForm').action
 *
 * mengembalikan ELEMEN input itu, bukan string URL-nya, dan baris berikutnya
 * (url.split('/')) melempar "url.split is not a function". Handler-nya mati di
 * situ. Log server 8103 memang nol permintaan approve selama dua hari.
 *
 * Yang diperiksa:
 *  1. Tombolnya submit sungguhan di dalam <form method=post>, bukan
 *     <button onclick=...> yang menyusun URL sendiri dari DOM.
 *  2. Tidak ada halaman yang membaca `.action` dari form yang memuat
 *     <input name="action"> — jebakan yang sama, di mana pun ia muncul.
 *  3. Menekannya benar-benar mengirim POST, dan sample-nya pindah ke Approved.
 *     (3) MENGUBAH DATA, jadi hanya dijalankan terhadap instance lokal.
 *
 *   node cek-approval-lepas.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-approval-lepas.js   # (1) & (2) saja
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const LOKAL = /localhost|127\.0\.0\.1/.test(BASE);
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    console.log('\n[1] jebakan form.action tidak ada lagi di templat mana pun');
    const dir = path.resolve(__dirname, '..', 'src', 'main', 'resources', 'templates');
    const berkas = [];
    (function sisir(d) {
        for (const f of fs.readdirSync(d, { withFileTypes: true })) {
            const j = path.join(d, f.name);
            if (f.isDirectory()) sisir(j);
            else if (f.name.endsWith('.html')) berkas.push(j);
        }
    })(dir);

    const tersangka = [];
    for (const f of berkas) {
        const mentah = fs.readFileSync(f, 'utf8');
        const punyaInput = /<input[^>]*name="action"/.test(mentah);
        if (!punyaInput) continue;
        /* Blok komentar HTML dibuang DULU — komentar yang menjelaskan jebakan ini
           memuat contoh kodenya, dan tanpa ini uji menandai penjelasannya sendiri.
           Diganti baris kosong sebanyak barisnya supaya nomor baris tetap benar. */
        const isi = mentah.replace(/<!--[\s\S]*?-->/g,
            m => m.split('\n').map(() => '').join('\n'));
        isi.split('\n').forEach((baris, i) => {
            const bersih = baris.trim();
            if (bersih.startsWith('*') || bersih.startsWith('//')) return;
            /* Membaca (bukan menugaskan) .action dari sebuah form. */
            if (/getElementById\((['"])[^'"]*\1\)\.action(?!\s*=)/.test(baris)) {
                tersangka.push(path.basename(f) + ':' + (i + 1) + '  ' + bersih.slice(0, 70));
            }
        });
    }
    cek('tidak ada yang membaca form.action pada form ber-<input name="action">',
        tersangka.length === 0, tersangka.join(' ; '));

    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));
    page.on('console', m => { if (m.type() === 'error') galat.push(m.text()); });
    const dikirim = [];
    page.on('request', r => { if (/approval\/approve/.test(r.url())) dikirim.push(r.method() + ' ' + r.url()); });
    page.on('dialog', async d => { await d.accept(); });

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[2] bentuk tombolnya');
    await page.goto(BASE + '/laboratory/approval', { waitUntil: 'networkidle2' });
    const bentuk = await page.evaluate(() => {
        /* Jumlah baris dihitung LEBIH DULU dan selalu dikembalikan. Sebelumnya
           ia cuma ada di cabang "tombolnya ketemu", jadi justru pada keadaan
           yang mau dibedakan (tombol tidak ada) nilainya undefined. */
        const baris = [...document.querySelectorAll('.xl-grid table.xl-table')[0]
            .querySelectorAll('tbody tr')].filter(x => !x.querySelector('td[colspan]')).length;
        const t = document.querySelector('.ap-lepas');
        if (!t) return { ada: false, baris: baris };
        const f = t.closest('form');
        return {
            ada: true,
            tipe: t.getAttribute('type'),
            onclick: t.getAttribute('onclick'),
            diForm: !!f,
            metode: f ? f.method : null,
            aksi: f ? f.getAttribute('action') : null,
            konfirmasi: f ? !!f.getAttribute('onsubmit') : false,
            /* Tabel PERTAMA saja: di bawah daftar sample ada tabel Associated
               Tests yang juga .xl-table, dan mencampurnya membuat hitungan baris
               tidak ada artinya. */
            baris: baris,
        };
    });
    if (!bentuk.ada && bentuk.baris === 0) {
        /* Antrean approval memang kosong. Itu keadaan data, bukan cacat:
           tombolnya tidak seharusnya ada kalau tidak ada yang bisa disetujui.
           Sebelumnya dilaporkan GAGAL, dan alarm palsu yang berulang membuat
           hasil uji berhenti dibaca orang. */
        console.log('  DILEWATI — tidak ada sample yang menunggu approval di instance ini.');
    } else if (!bentuk.ada) {
        cek('tombol Setujui & Lepas Hasil ada', false,
            'ada ' + bentuk.baris + ' sample di antrean tapi tombolnya tidak ada'
            + ' — akun ini mungkin tidak berhak melepas hasilnya');
    } else {
        cek('tombolnya submit, bukan onclick yang menyusun URL sendiri',
            bentuk.tipe === 'submit' && !bentuk.onclick,
            'type=' + bentuk.tipe + ' onclick=' + bentuk.onclick);
        cek('ia berada di dalam form POST ke endpoint approve',
            bentuk.diForm && bentuk.metode === 'post' && /\/approval\/approve\//.test(bentuk.aksi || ''),
            bentuk.metode + ' ' + bentuk.aksi);
        cek('ada konfirmasi sebelum hasil dilepas', bentuk.konfirmasi, '');
    }

    if (bentuk.ada && LOKAL && bentuk.baris > 0) {
        console.log('\n[3] menekan tombolnya sungguhan (basis data lokal)');
        const bacaDaftar = () => page.evaluate(() =>
            [...document.querySelectorAll('.xl-grid table.xl-table')[0].querySelectorAll('tbody tr')]
                .filter(x => !x.querySelector('td[colspan]'))
                .map(x => x.querySelector('td').textContent.trim()));
        const sebelum = await bacaDaftar();
        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
            page.click('.ap-lepas'),
        ]);
        await new Promise(r => setTimeout(r, 800));
        cek('POST benar-benar dikirim', dikirim.length === 1, dikirim.join(' ; ') || 'tidak ada request');

        await page.goto(BASE + '/laboratory/approval', { waitUntil: 'networkidle2' });
        const sesudah = await bacaDaftar();
        console.log('  daftar : ' + sebelum.length + ' -> ' + sesudah.length);
        cek('sample-nya benar-benar keluar dari antrean approval',
            sesudah.length === sebelum.length - 1 && !sesudah.includes(sebelum[0]),
            'yang disetujui: ' + sebelum[0]);

        /* Bukan cuma hilang dari daftar: statusnya harus BERUBAH. Dibaca dari
           layar Validation, yang memang menampilkan sample sampai Reported. */
        await page.goto(BASE + '/laboratory/validation', { waitUntil: 'networkidle2' });
        const status = await page.evaluate((kode) => {
            /* Dicari di KEDUA daftar Validation (belum & sudah), bukan di tabel
               parameter di bawahnya. */
            const tabel = [...document.querySelectorAll('.xl-grid .xl-tablewrap table.xl-table')].slice(0, 2);
            for (const t of tabel) {
                const tr = [...t.querySelectorAll('tbody tr')]
                    .find(x => x.querySelector('td') && x.querySelector('td').textContent.trim() === kode);
                if (tr) return (tr.querySelectorAll('td')[1] || {}).textContent.replace(/\s+/g, ' ').trim();
            }
            return null;
        }, sebelum[0]);
        cek('statusnya jadi disetujui manajer', /[Dd]isetujui|[Rr]eport/.test(status || ''),
            sebelum[0] + ' = ' + status);
    } else if (bentuk.ada) {
        console.log('\n[3] DILEWATI — mengubah data, jadi hanya dijalankan terhadap instance lokal'
            + (bentuk.baris === 0 ? ' (lagipula antreannya kosong)' : ''));
    }

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' || ') : 'tidak ada'));
    if (galat.length) gagal++;
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' PEMERIKSAAN GAGAL') + '\n');
    process.exit(gagal === 0 ? 0 : 1);
})();
