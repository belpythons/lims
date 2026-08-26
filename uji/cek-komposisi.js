/*
 * Sub-parameter & tabel komposisi melintang (koreksi client 26 Agu 2026).
 *
 * Client: "parameternya itu kayak pH dll, sedangkan komposisi itu kayak oxygen,
 * nitrogen dll itu SUB PARAMETER nya" — dan Result Entry-nya harus berupa tabel
 * ringkas, dengan Running 1, Running 2.
 *
 * Sebelumnya tiap senyawa jadi parameter tersendiri yang setara dengan pH, jadi
 * mendaftarkan satu sample gas berarti mencentang selusin kotak senyawa satu per
 * satu di Register — "parameternya nggak nyambung".
 *
 * Yang diperiksa:
 *  1. Master parameter punya kolom Induk, dan menetapkannya benar-benar tersimpan.
 *  2. Pengelompokan dibatasi SATU tingkat: induk tidak boleh punya induk.
 *  3. Sesudah dikelompokkan, Result Entry menampilkan senyawa sebagai KOLOM
 *     (bukan belasan baris tegak), satu baris per Running, plus baris rata-rata.
 *  4. Baris rata-rata benar-benar tersimpan sebagai hasil uji per senyawa —
 *     itulah yang dibaca Validation/Approval/Report.
 *  5. Parameter yang sudah masuk grup TIDAK muncul dua kali (di tabel melintang
 *     dan di tabel tegak sekaligus) — dua kotak nilai untuk angka yang sama.
 *
 * MENGUBAH DATA MASTER, jadi hanya untuk instance lokal.
 *
 *   node cek-komposisi.js
 */
const puppeteer = require('puppeteer-core');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
if (!/localhost|127\.0\.0\.1/.test(BASE)) {
    console.log('DIHENTIKAN: uji ini mengubah master parameter (induk/sub-parameter),');
    console.log('            jadi hanya boleh dijalankan terhadap instance lokal.');
    console.log('            BLIMS_BASE = ' + BASE);
    process.exit(2);
}

let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const INDUK = 'UJI-GAS-COMP';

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

    const kirim = (jalan, isi) => page.evaluate(async (base, j, b) => {
        const r = await fetch(base + j, {
            method: 'POST', credentials: 'same-origin',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: b,
        });
        const html = await r.text();
        const ok = html.match(/data-ok="([^"]*)"/);
        const err = html.match(/data-err="([^"]*)"/);
        return { status: r.status, ok: ok ? ok[1] : '', err: err ? err[1] : '' };
    }, BASE, jalan, isi);

    console.log('\n[1] buat induk lalu kelompokkan senyawa di bawahnya');
    /* Induk dibuat dengan prefiks UJI supaya jelas ia data uji, dan dibersihkan
       di akhir. Master parameter ASLI client tidak disentuh. */
    await kirim('/laboratory/master/save',
        'module=TEST&code=' + encodeURIComponent(INDUK)
        + '&name=' + encodeURIComponent('UJI Komposisi Gas (GC)')
        + '&back=' + encodeURIComponent('/laboratory/access/parameter'));

    const daftar = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/access/parameter?q=G-', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        return [...doc.querySelectorAll('table tbody tr')].map(tr => {
            const f = tr.querySelector('form[action*="/induk"]');
            /* Induk ASLI dicatat sekarang, sebelum apa pun diubah. Tanpa ini
               pembersihan di langkah [5] mengosongkan induk senyawa yang memang
               SUDAH punya induk sah sebelum uji ini berjalan (GAS-COMP dari
               BlimsGasSeeder) -- uji yang meninggalkan keadaan lebih buruk
               daripada yang ia temukan. */
            const terpilih = f ? f.querySelector('option[selected]') : null;
            return {
                kode: tr.querySelector('td b') ? tr.querySelector('td b').textContent.trim() : '',
                aksiInduk: f ? f.getAttribute('action') : null,
                indukAsli: terpilih ? (terpilih.value || '') : '',
                opsi: f ? [...f.querySelectorAll('option')].map(o => ({ v: o.value, t: o.textContent.trim() })) : [],
            };
        }).filter(x => /^G-/.test(x.kode));
    }, BASE);
    console.log('  senyawa G-* ketemu: ' + daftar.length);
    cek('kolom Induk ada di layar parameter',
        daftar.length > 0 && !!daftar[0].aksiInduk, daftar[0] ? String(daftar[0].aksiInduk) : '-');

    const opsiInduk = daftar.length ? daftar[0].opsi.find(o => o.t === INDUK) : null;
    cek('induk yang baru dibuat tampil sebagai pilihan', !!opsiInduk, opsiInduk ? opsiInduk.v : 'tidak ada');
    if (!opsiInduk) { await browser.close(); console.log('\n' + gagal + ' GAGAL'); process.exit(1); }

    let dikelompokkan = 0;
    for (const d of daftar) {
        if (!d.aksiInduk) continue;
        const h = await kirim(d.aksiInduk.replace(/^.*\/blims/, ''), 'indukId=' + opsiInduk.v);
        if (!h.err) dikelompokkan++;
    }
    cek('semua senyawa G-* berhasil dikelompokkan', dikelompokkan === daftar.length,
        dikelompokkan + ' dari ' + daftar.length);

    console.log('\n[2] pengelompokan dibatasi satu tingkat');
    const indukRow = await page.evaluate(async (base, kode) => {
        const r = await fetch(base + '/laboratory/access/parameter?q=' + encodeURIComponent(kode),
            { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        for (const tr of doc.querySelectorAll('table tbody tr')) {
            const b = tr.querySelector('td b');
            if (b && b.textContent.trim() === kode) {
                return {
                    grup: tr.querySelector('.pm-grup') ? tr.querySelector('.pm-grup').textContent.trim() : '',
                    adaSelect: !!tr.querySelector('form[action*="/induk"]'),
                    id: (tr.querySelector('form[action*="/toggle"]') || {}).getAttribute
                        ? tr.querySelector('form[action*="/toggle"]').getAttribute('action').match(/parameter\/(\d+)\//)[1] : null,
                };
            }
        }
        return null;
    }, BASE, INDUK);
    cek('induk ditandai sebagai induk, bukan diberi pilihan induk lagi',
        !!indukRow && /sub-parameter/.test(indukRow.grup) && !indukRow.adaSelect,
        indukRow ? (indukRow.grup + ' | select=' + indukRow.adaSelect) : 'baris induk tidak ketemu');

    if (indukRow && indukRow.id) {
        const tolak = await kirim('/laboratory/access/parameter/' + indukRow.id + '/induk',
            'indukId=' + opsiInduk.v);
        cek('induk tidak bisa jadi induk dirinya sendiri',
            /tidak bisa|sendiri/i.test(tolak.err), tolak.err || tolak.ok);
    }

    console.log('\n[3] Result Entry: senyawa jadi KOLOM, Running jadi BARIS');
    /* Sample uji DIBUAT SENDIRI, bukan menumpang sample yang sudah ada.
       Basis data lokal ini sudah lama dipakai uji lain dan sebagian sample-nya
       terlanjur punya baris parameter kembar dari sebelum add-test menolaknya;
       menguji di atasnya cuma menghasilkan alarm palsu tentang kolom berjajar
       dua kali. Sample baru selalu bersih, dan ia juga membuktikan bahwa
       mendaftarkan komposisi lewat Register memang bisa satu jalan. */
    /* Substance apa pun boleh: yang diuji tabel komposisinya, bukan cocok atau
       tidaknya senyawa gas dengan titik sample tertentu. Diambil dari daftar
       yang benar-benar ada supaya tidak mengarang kode. */
    await page.goto(BASE + '/laboratory/register', { waitUntil: 'networkidle2' });
    const substance = await page.evaluate(() => {
        const o = document.querySelector('#xlSubstanceOptions select option, select[name=substanceCode] option');
        if (o && o.value) return o.value;
        const tr = document.querySelector('.xl-table tbody tr[data-sub]');
        return tr ? tr.dataset.sub : null;
    });

    const daftarKode = daftar.map(d => d.kode);
    const badan = 'substanceCode=' + encodeURIComponent(substance || 'WL-CT')
        + '&submitterCode=' + encodeURIComponent('UJI KOMPOSISI')
        + '&description=' + encodeURIComponent('UJI otomatis tabel komposisi')
        + '&amountOfSample=1'
        + daftarKode.map(k => '&parameters=' + encodeURIComponent(k)).join('');
    await kirim('/laboratory/register', badan);

    /* Sample paling baru = id terbesar; Fast Track mengurutkannya menurun. */
    const sampleId = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/lab-management', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const tr = doc.querySelector('table tbody tr[data-id]');
        return tr ? tr.getAttribute('data-id') : null;
    }, BASE);

    if (!sampleId) {
        console.log('  (tidak ada sample di Result Entry — bagian ini dilewati)');
    } else {
        /* Sample baru berstatus Registered, jadi ia belum masuk DAFTAR Result
           Entry -- tapi panel hasilnya tetap terbuka lewat ?selected=, dan
           itulah yang sedang diuji di sini. */
        await page.goto(BASE + '/laboratory/result-entry?selected=' + sampleId, { waitUntil: 'networkidle2' });
        for (const f of ['1150 LCS 20260820 071912_2_3 Decimal.csv',
                         '1151 LCS 20260820 071914_2_3 Decimal.csv']) {
            const input = await page.$('.re-imp input[type=file]');
            if (!input) break;
            await input.uploadFile(path.resolve(__dirname, 'contoh-gc', f));
            await Promise.all([
                page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
                page.click('.re-imp button.xl-apply'),
            ]);
            await new Promise(r => setTimeout(r, 500));
        }

        const tabel = await page.evaluate(() => {
            const kp = document.querySelector('.kp');
            if (!kp) return null;
            const kepala = [...kp.querySelectorAll('thead th')].map(th => th.textContent.trim().split('\n')[0].trim());
            /* Hanya kolom SENYAWA, sepadan satu-satu dengan .sel di bawah. */
            const kepalaSenyawa = [...kp.querySelectorAll('thead th')]
                .filter(th => !th.classList.contains('kp-pakai')
                           && !th.classList.contains('kp-baris')
                           && !th.classList.contains('kp-total'))
                .map(th => th.textContent.trim().split(String.fromCharCode(10))[0].trim());
            const baris = [...kp.querySelectorAll('tbody tr')].map(tr => ({
                kelas: tr.className,
                label: tr.querySelector('.kp-baris') ? tr.querySelector('.kp-baris').textContent.replace(/\s+/g, ' ').trim() : '',
                /* input[name^="v_"], BUKAN input pertama dan bukan name="value":
                   sejak Langkah 2 jadi SATU formulir, kotak nilai komposisi
                   bernama v_<testId> dan ikut form penyimpan yang sama dengan
                   tabel tegak. Membaca input pertama pernah menghasilkan id
                   sample yang sama di semua kolom -- terlihat persis seperti
                   nilai yang salah dihitung. */
                total: tr.querySelector('.kp-total') ? tr.querySelector('.kp-total').textContent.trim() : '',
                /* Sel senyawa = SEMUA td kecuali kolom Pakai, Baris, dan Total.
                   Dulu slice(1, -2) -- "buang satu di depan, dua di belakang" --
                   dan itu patah begitu kolom Pakai pindah ke depan. Menyaring
                   berdasarkan KELAS kolomnya tidak bergeser walau susunannya
                   berubah lagi. */
                sel: [...tr.querySelectorAll('td')]
                    .filter(td => !td.classList.contains('kp-pakai')
                                && !td.classList.contains('kp-baris')
                                && !td.classList.contains('kp-total'))
                    /* input APA PUN di dalam sel, bukan hanya name^="v_": sejak
                       nilai Running bisa dibetulkan, sel Running berisi kotak
                       bernama gcv_<runId>_<testId>. Membaca textContent-nya
                       menghasilkan kosong, dan itu terbaca persis seperti
                       "nilai mentahnya hilang". */
                    .map(td => { const i = td.querySelector('input'); return i ? i.value : td.textContent.trim(); }),
            }));
            return {
                kepala,
                kepalaSenyawa,
                baris,
                jumlahGrup: document.querySelectorAll('.kp').length,
                /* Parameter tunggal yang masih tampil di tabel tegak. */
                barisTegak: [...document.querySelectorAll('.xl-table tbody tr')]
                    .filter(tr => tr.querySelector('.re-kode'))
                    .map(tr => tr.querySelector('.re-kode').textContent.trim()),
            };
        });

        if (!tabel) {
            cek('tabel komposisi muncul', false, 'tidak ada .kp di halaman');
        } else {
            console.log('  kolom  : ' + tabel.kepala.join(' | '));
            console.log('  baris  : ' + tabel.baris.map(b => b.label.slice(0, 22)).join(' / '));
            cek('senyawa jadi kolom, bukan baris',
                tabel.kepala.includes('C1') && tabel.kepala.includes('N2') && tabel.kepala.includes('CO2'),
                tabel.kepala.join(','));
            /* Kolom kembar berarti satu besaran punya dua kotak nilai, dan hanya
               salah satunya yang diisi berkas alat. */
            const senyawa = tabel.kepala.slice(1, -2);
            const kembar = senyawa.filter((k, i) => senyawa.indexOf(k) !== i);
            cek('tidak ada kolom senyawa yang kembar',
                kembar.length === 0, kembar.join(', '));
            /* ^Running, bukan Running di mana saja: label baris rata-rata
               berbunyi "Rata-rata dari Running yang dicentang" dan ikut cocok. */
            const running = tabel.baris.filter(b => /^Running/.test(b.label));
            cek('ada baris Running 1 dan Running 2', running.length >= 2,
                running.length + ' baris Running');
            const rata = tabel.baris.find(b => /kp-rata/.test(b.kelas));
            cek('ada baris rata-rata', !!rata, rata ? rata.label : '-');
            cek('baris Running berisi nilai mentah berkasnya',
                running.length > 0 && running[0].sel.some(v => v && v !== '—'),
                running.length ? running[0].sel.slice(0, 5).join(',') : '-');
            cek('baris rata-rata berisi nilai yang tersimpan',
                !!rata && rata.sel.some(v => v && v !== ''),
                rata ? rata.sel.slice(0, 5).join(',') : '-');

            /* Angka rata-rata harus benar-benar rata-rata kedua Running. */
            if (running.length >= 2 && rata) {
                const i = tabel.kepala.indexOf('C1') - 1;
                const a = parseFloat(running[0].sel[i]), b = parseFloat(running[1].sel[i]);
                const r = parseFloat(rata.sel[i]);
                if (!isNaN(a) && !isNaN(b) && !isNaN(r)) {
                    cek('nilai rata-rata C1 = rata-rata kedua Running',
                        Math.abs(r - (a + b) / 2) < 0.01,
                        a + ' & ' + b + ' -> ' + r);
                }
            }

            /* HHV bukan senyawa: alat menaruhnya sebagai satu angka per injeksi,
               bukan sebagai baris Compound. Kalau kolomnya kosong di baris
               Running sementara baris rata-rata terisi, angkanya terbaca muncul
               entah dari mana. */
            /* Kepala kolom disaring dengan cara yang sama, jadi nomornya sepadan
               dengan .sel tanpa penyesuaian -1/-2 apa pun. */
            const iHhv = tabel.kepalaSenyawa.indexOf('HHV');
            if (iHhv >= 0 && running.length) {
                cek('kolom HHV terisi juga di tiap baris Running',
                    running.every(r => r.sel[iHhv] && r.sel[iHhv] !== '—'),
                    running.map(r => r.sel[iHhv]).join(' / '));
            }
            cek('kolom Total ada di tiap baris Running',
                running.every(r => r.total && r.total !== '—'),
                running.map(r => r.total).join(' / '));
            if (rata) {
                const tot = parseFloat(rata.total);
                cek('Total baris rata-rata mendekati 100', !isNaN(tot) && Math.abs(tot - 100) < 1,
                    rata.total);
            }

            /* Tanpa ini komposisi tidak akan pernah bisa dikirim ke Validation:
               kotak "Lanjut" per parameter cuma ada di tabel tegak, dan senyawa
               yang sudah masuk grup tidak lagi tampil di sana. */
            const lanjut = await page.evaluate(() => {
                const l = document.querySelector('.kp-lanjut input[type=checkbox]');
                if (!l) return { ada: false, sudah: !!document.querySelector('.kp-sudah') };
                l.click();
                return {
                    ada: true,
                    tercentang: [...document.querySelectorAll('.re-pick:checked')].length,
                    total: [...document.querySelectorAll('.re-pick')].length,
                };
            });
            if (lanjut.ada) {
                cek('satu kotak melanjutkan SELURUH senyawa grup ke Validation',
                    lanjut.tercentang > 1 && lanjut.tercentang === lanjut.total,
                    lanjut.tercentang + ' dari ' + lanjut.total);
            } else {
                cek('komposisi punya jalan ke Validation', lanjut.sudah,
                    'tidak ada kotak Lanjut dan tidak ada tanda sudah dilanjutkan');
            }

            console.log('\n[4] tidak tampil dua kali');
            const rangkap = tabel.barisTegak.filter(k => /^G-/.test(k));
            cek('senyawa yang sudah masuk grup tidak muncul lagi di tabel tegak',
                rangkap.length === 0, rangkap.join(', '));
        }
    }

    console.log('\n[5] kembalikan seperti semula');
    /* DIKEMBALIKAN ke induk aslinya, bukan dikosongkan. Yang tadinya kosong
       dikosongkan lagi; yang tadinya sudah punya induk sah (GAS-COMP) dipasang
       kembali ke sana.

       Yang lama mengirim `indukId=` kosong ke SEMUA senyawa, jadi sesudah satu
       kali menjalankan regresi, tabel komposisi gas lenyap dan Result Entry
       untuk sample gas kembali jadi 14 baris tegak. Uji yang merusak data yang
       bukan miliknya bukan uji yang bisa dipercaya.

       Baris master parameter TIDAK dihapus dari sini — layar admin memang
       sengaja tidak punya aksi hapus. */
    let pulih = 0;
    let dikembalikan = 0;
    for (const d of daftar) {
        if (!d.aksiInduk) continue;
        const h = await kirim(d.aksiInduk.replace(/^.*\/blims/, ''), 'indukId=' + (d.indukAsli || ''));
        if (!h.err) { pulih++; if (d.indukAsli) dikembalikan++; }
    }
    cek('setiap senyawa kembali ke induk semula', pulih === daftar.length,
        pulih + ' dari ' + daftar.length + ' (' + dikembalikan + ' punya induk sah sebelum uji)');

    /* Diperiksa dari layarnya, bukan dipercaya begitu saja: kalau pemulihannya
       gagal, yang rusak adalah data gas yang dipakai layar lain. */
    const sesudah = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/access/parameter?q=G-', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const h = {};
        for (const tr of doc.querySelectorAll('table tbody tr')) {
            const b = tr.querySelector('td b');
            const f = tr.querySelector('form[action*="/induk"]');
            const sel = f ? f.querySelector('option[selected]') : null;
            if (b && /^G-/.test(b.textContent.trim())) {
                h[b.textContent.trim()] = sel ? (sel.value || '') : '';
            }
        }
        return h;
    }, BASE);
    const meleset = daftar.filter(d => (sesudah[d.kode] || '') !== (d.indukAsli || ''))
        .map(d => d.kode);
    cek('keadaan induk senyawa persis seperti sebelum uji', meleset.length === 0,
        meleset.join(', ') || daftar.length + ' senyawa sama seperti semula');

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
