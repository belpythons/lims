/*
 * Gelombang I — keluhan client 26 Agu (pesan kedua & ketiga).
 *
 *  1. Tabel rutin vs non-rutin bisa dibedakan sekilas.
 *  2. Allocation bisa mencentang lebih dari satu sample.
 *  3. Preparation: Edit Sample Code, Tests, dan Un-Receive sudah tidak ada.
 *  4. List Sample ada, memuat seluruh sample per tahap, dan punya penyaring
 *     Routine / Non-Routine yang benar-benar menyaring.
 *  5. Data Oracle HR tidak muncul di mana pun.
 *  6. Tab dan tombol layar kerja berbahasa Inggris, tidak campur.
 *
 *   node cek-daftar-sample.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-daftar-sample.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

/* Kata yang menandai label Indonesia yang tersisa di layar kerja. Sengaja
   kata utuh (\b) supaya "Validation" tidak tertangkap gara-gara memuat "ali". */
const INDO = /\b(Isi|Simpan|Batal|Kembalikan|Tolak|Pilih|Semua|Analis|Bukti|Nilai|Metode|Alat|Putaran|Pegawai|Tetapkan|Terima)\b/;

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1300 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] rutin vs non-rutin terbaca di daftar');
    const lencana = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/reception', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const b = [...doc.querySelectorAll('.xl-table tbody .xl-rut')];
        return { total: b.length, teks: [...new Set(b.map(x => x.textContent.trim()))] };
    }, BASE);
    cek('tiap baris sample punya lencana ROUTINE / NON-ROUTINE',
        lencana.total > 0 && lencana.teks.every(x => x === 'ROUTINE' || x === 'NON-ROUTINE'),
        lencana.total + ' baris: ' + lencana.teks.join(', '));

    console.log('\n[2] Allocation bisa centang banyak sample');
    const cbox = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/reception', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        const f = doc.querySelector('#xlAnalystForm');
        return {
            baris: doc.querySelectorAll('.xl-table tbody .rc-cb').length,
            semua: !!doc.querySelector('#rcAll'),
            wadahIds: !!doc.querySelector('#anIds'),
            multi: /assign-analyst-multi/.test(doc.body.innerHTML),
        };
    }, BASE);
    cek('ada kotak centang per baris + "pilih semua"',
        cbox.baris > 0 && cbox.semua, cbox.baris + ' kotak');
    cek('pemilih analis mengirim daftar id ke rute multi',
        cbox.wadahIds && cbox.multi, '');

    console.log('\n[3] Preparation: tombol yang tidak berguna sudah dibuang');
    const prep = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/preparation', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        return [...doc.querySelectorAll('.xl-actions .xl-act')]
            .map(x => x.textContent.replace(/\s+/g, ' ').replace(/^[a-z_]+ /, '').trim());
    }, BASE);
    console.log('  tombol: ' + prep.join(' | '));
    cek('"Edit Sample Code" tidak ada lagi', !prep.some(x => /Edit Sample Code/i.test(x)), '');
    cek('"Tests" tidak ada lagi', !prep.some(x => /^Tests?$/i.test(x)), '');
    /* Un-Receive dan Return to Reception memindahkan status yang sama persis
       (Received -> Approved by Superior). Yang lebih lengkap yang disisakan. */
    cek('"Un-Receive" dibuang, "Return to Reception" tetap ada',
        !prep.some(x => /Un-?Receive/i.test(x)) && prep.some(x => /Return to Reception/i.test(x)), '');

    console.log('\n[4] List Sample');
    for (const th of ['Preparation', 'Result Entry', 'Validation']) {
        const ls = await page.evaluate(async (base, th) => {
            const r = await fetch(base + '/laboratory/samples?tahap=' + encodeURIComponent(th),
                { credentials: 'same-origin' });
            const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
            return {
                judul: ((doc.querySelector('.xl-panel-title span') || {}).textContent || '').trim(),
                tombolTahap: [...doc.querySelectorAll('.ls-tahap .xl-tab')].map(x => x.textContent.replace(/\s+/g, ' ').trim()),
                baris: doc.querySelectorAll('.xl-table tbody tr').length,
                saring: !!doc.querySelector('select[name=jenis]'),
                aksi: doc.querySelectorAll('.ls-act').length,
            };
        }, BASE, th);
        cek('tahap "' + th + '" tampil', ls.judul === th,
            'judul: ' + ls.judul + ' | ' + ls.baris + ' baris | ' + ls.aksi + ' tombol aksi');
        if (th === 'Preparation') {
            console.log('  tahap: ' + ls.tombolTahap.join(' | '));
            cek('ada penyaring Routine / Non-Routine', ls.saring, '');
            cek('semua tahap alur punya tombolnya', ls.tombolTahap.length >= 8,
                ls.tombolTahap.length + ' tahap');
        }
    }

    /* Penyaringnya harus benar-benar MENYARING, bukan sekadar ada. Tahapnya
       dipilih otomatis: yang paling banyak isinya, supaya uji ini tidak jadi
       "lolos karena kosong" di basis data mana pun. */
    const saringan = await page.evaluate(async (base) => {
        const hit = async (tahap, j) => {
            const r = await fetch(base + '/laboratory/samples?tahap=' + encodeURIComponent(tahap)
                + '&jenis=' + j, { credentials: 'same-origin' });
            const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
            return [...doc.querySelectorAll('.xl-table tbody .xl-rut')].map(x => x.textContent.trim());
        };
        const r0 = await fetch(base + '/laboratory/samples', { credentials: 'same-origin' });
        const d0 = new DOMParser().parseFromString(await r0.text(), 'text/html');
        let tahap = 'Preparation', n = -1;
        for (const b of d0.querySelectorAll('.ls-tahap .xl-tab')) {
            const jml = parseInt((b.querySelector('b') || {}).textContent || '0', 10);
            const nama = (b.childNodes[1] || b).textContent.trim().split('\n')[0].trim();
            if (jml > n) { n = jml; tahap = nama; }
        }
        return {
            tahap, semua: await hit(tahap, 'semua'),
            rutin: await hit(tahap, 'rutin'), non: await hit(tahap, 'non'),
        };
    }, BASE);
    console.log('  tahap terbanyak "' + saringan.tahap + '" — semua ' + saringan.semua.length
        + ', rutin ' + saringan.rutin.length + ', non-rutin ' + saringan.non.length);
    cek('penyaring jenis benar-benar menyaring',
        saringan.semua.length > 0
        && saringan.rutin.every(x => x === 'ROUTINE')
        && saringan.non.every(x => x === 'NON-ROUTINE')
        && saringan.rutin.length + saringan.non.length === saringan.semua.length,
        'rutin=[' + [...new Set(saringan.rutin)].join(',') + '] non=['
        + [...new Set(saringan.non)].join(',') + ']');

    /* Client: "misalkan saya buka di preparation, yahh kembali ke preparation
       gitu. jangan malah pindah ke section lain." Tanpa ini satu-satunya jalan
       keluar dari List Sample adalah menu di kiri, yang membuang orang ke tempat
       yang bukan tempatnya bekerja tadi. */
    console.log('\n[4b] tombol kembali ke layar asal');
    for (const [asal, jalan] of [['Preparation', '/laboratory/preparation'],
                                 ['Result Entry', '/laboratory/result-entry'],
                                 ['Reception & Allocation', '/laboratory/reception']]) {
        const dari = await page.evaluate(async (base, jalan) => {
            /* Ditelusuri DARI layar kerjanya, bukan dengan menyusun URL sendiri:
               yang diuji justru apakah tab-nya membawa asalnya. */
            const r0 = await fetch(base + jalan, { credentials: 'same-origin' });
            const d0 = new DOMParser().parseFromString(await r0.text(), 'text/html');
            const tab = [...d0.querySelectorAll('.xl-tabs .xl-tab')]
                .find(a => /List Sample/i.test(a.textContent));
            if (!tab) { return { tab: false }; }
            const url = new URL(tab.getAttribute('href'), base + '/');
            const r = await fetch(url.toString(), { credentials: 'same-origin' });
            const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
            const back = doc.querySelector('.xl-wfnav .xl-wfbtn');
            /* Tombol tahap harus ikut membawa asalnya; kalau tidak, asalnya
               hilang begitu tahap lain ditekan. */
            const tahapBawaAsal = [...doc.querySelectorAll('.ls-tahap .xl-tab')]
                .every(a => /dari=/.test(a.getAttribute('href') || ''));
            return {
                tab: true,
                href: tab.getAttribute('href'),
                teks: back ? back.textContent.replace(/\s+/g, ' ').trim() : '',
                tujuan: back ? back.getAttribute('href') : '',
                tahapBawaAsal,
                saringBawaAsal: !!doc.querySelector('.xl-filter input[name=dari]'),
            };
        }, BASE, jalan);
        cek('tab List Sample di ' + asal + ' membawa asalnya',
            dari.tab && /dari=/.test(dari.href || ''), dari.href || 'tab tidak ada');
        cek('ada tombol kembali ke ' + asal,
            (dari.teks || '').indexOf('Kembali ke ' + asal) >= 0,
            dari.teks || '(tidak ada tombol kembali)');
        cek('tujuannya layar ' + asal + ', bukan section lain',
            (dari.tujuan || '').indexOf(jalan) >= 0, dari.tujuan || '-');
        cek('asalnya ikut terbawa ke tombol tahap & penyaring',
            dari.tahapBawaAsal === true && dari.saringBawaAsal === true,
            'tahap=' + dari.tahapBawaAsal + ' saring=' + dari.saringBawaAsal);
    }

    /* Dibuka LANGSUNG dari menu Laboratory: memang tidak ada tempat untuk
       kembali, dan tombolnya harus absen -- bukan mengarah ke tebakan. */
    const tanpaAsal = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/samples', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        return !!doc.querySelector('.xl-wfnav .xl-wfbtn');
    }, BASE);
    cek('dibuka dari menu: tidak ada tombol kembali yang mengarah ke tebakan',
        tanpaAsal === false, tanpaAsal ? 'ada tombol padahal tidak ada asal' : 'tidak ada, benar');

    console.log('\n[4c] tampilannya ikut tema B-LIMS, bukan biru sendiri');
    const warna = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/samples?tahap=Preparation', { credentials: 'same-origin' });
        const html = await r.text();
        /* Tema B-LIMS itu teal (--xl-blue: #0e9384) walau namanya "blue".
           Yang dicari: kode warna biru yang ditulis sendiri di halaman ini. */
        return {
            biru: (html.match(/#1f6fb2/g) || []).length,
            pakaiTab: /class="xl-tabs ls-tahap"/.test(html),
        };
    }, BASE);
    cek('tidak ada warna biru yang ditulis sendiri di List Sample',
        warna.biru === 0, warna.biru + ' kemunculan #1f6fb2');
    cek('tombol tahap memakai .xl-tab bersama, bukan gaya sendiri',
        warna.pakaiTab, '');

    /* Tombol tahap yang AKTIF sempat jadi putih kosong: aturan .ls-tahap .xl-tab
       ditulis belakangan dan sama kuatnya dengan .xl-tab.active, jadi latar
       putihnya menang sementara color:#fff tetap berlaku -- tulisan putih di
       atas latar putih. Diperiksa dari warna yang BENAR-BENAR dihitung peramban,
       bukan dari ada-tidaknya kelas: kelasnya memang ada, justru itu masalahnya. */
    await page.goto(BASE + '/laboratory/samples?tahap=Preparation', { waitUntil: 'networkidle2' });
    const aktif = await page.evaluate(() => {
        const el = document.querySelector('.ls-tahap .xl-tab.active');
        if (!el) { return null; }
        const g = getComputedStyle(el);
        return { latar: g.backgroundColor, teks: g.color, isi: el.textContent.replace(/\s+/g, ' ').trim() };
    });
    cek('tombol tahap yang aktif terbaca, bukan putih di atas putih',
        aktif !== null && aktif.latar !== aktif.teks
        && !/rgba?\(0, 0, 0, 0\)|rgb\(255, 255, 255\)/.test(aktif.latar),
        aktif ? ('"' + aktif.isi + '" latar ' + aktif.latar + ' teks ' + aktif.teks)
              : 'tidak ada tombol tahap yang aktif');

    console.log('\n[5] data Oracle HR tidak muncul di mana pun');
    const halaman = ['/laboratory/reception', '/laboratory/register', '/media',
                     '/library/about', '/library/stats', '/mps/manpower'];
    const jejakHr = [];
    for (const h of halaman) {
        const ada = await page.evaluate(async (base, h) => {
            const r = await fetch(base + h, { credentials: 'same-origin' });
            const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
            /* script & style dibuang dulu: di dokumen hasil DOMParser (tanpa
               layout) innerText jatuh ke textContent, sehingga KOMENTAR di
               dalam <script> ikut terbaca. Yang diperiksa di sini teks yang
               benar-benar dilihat pemakai, bukan komentar kode. */
            doc.querySelectorAll('script, style').forEach(x => x.remove());
            return /Oracle HR|Data Karyawan|PS_EMPL_ACTV|POS_REPORT_TO/i.test(doc.body.textContent || '');
        }, BASE, h);
        if (ada) jejakHr.push(h);
    }
    cek('tidak ada halaman yang menyebut Oracle HR', jejakHr.length === 0,
        jejakHr.join(', ') || halaman.length + ' halaman bersih');
    const pencarian = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/api/employees?q=a', { credentials: 'same-origin' });
        const j = await r.json();
        return { jumlah: j.length, adaSumberHr: j.some(e => e.sumber === 'HR') };
    }, BASE);
    cek('pencarian orang tidak lagi mengembalikan baris bersumber HR',
        !pencarian.adaSumberHr, pencarian.jumlah + ' hasil dari akun B-LIMS/LDAP');
    const hrPage = await page.evaluate(async (base) => {
        const r = await fetch(base + '/media/hr', { credentials: 'same-origin', redirect: 'follow' });
        return { status: r.status, url: r.url };
    }, BASE);
    cek('halaman Data Karyawan (HR) sudah tidak ada',
        !/\/media\/hr$/.test(hrPage.url), 'status ' + hrPage.status + ' -> ' + hrPage.url);

    console.log('\n[6] label layar tidak campur bahasa');
    const tab = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' });
        const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
        return [...doc.querySelectorAll('.xl-tabs .xl-tab')].map(x => x.textContent.trim());
    }, BASE);
    console.log('  tab Result Entry: ' + tab.join(' | '));
    cek('tab Result Entry seluruhnya Inggris', !tab.some(x => INDO.test(x)),
        tab.filter(x => INDO.test(x)).join(', ') || 'bersih');

    for (const [nama, jalan] of [['Result Entry', '/laboratory/result-entry'],
                                 ['Preparation', '/laboratory/preparation'],
                                 ['Allocation', '/laboratory/reception']]) {
        const tombol = await page.evaluate(async (base, jalan) => {
            const r = await fetch(base + jalan, { credentials: 'same-origin' });
            const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
            return [...doc.querySelectorAll('.xl-act, .xl-apick-btn')]
                .map(x => x.textContent.replace(/\s+/g, ' ').replace(/^[a-z_]+ /, '').trim())
                .filter(Boolean);
        }, BASE, jalan);
        const campur = tombol.filter(x => INDO.test(x));
        cek('tombol ' + nama + ' seluruhnya Inggris', campur.length === 0,
            campur.join(' | ') || tombol.length + ' tombol bersih');
    }

    /* Client: "masih banyak permintaan saya sebelumnya yang belum anda kerjakan
       kayak pembagian antara sample routine dan non-routine". Lencana per baris
       menjawab "baris ini yang mana"; yang diminta juga "tunjukkan yang rutin
       saja". Delapan layar kerja harus punya penyaringnya, dengan nama parameter
       yang SAMA -- satu layar yang memakai nama lain akan tampil normal dan
       diam-diam tidak menyaring apa pun. */
    console.log('\n[7] penyaring Routine / Non-Routine di semua layar kerja');
    const LAYAR = [
        ['Reception',        '/laboratory/reception'],
        ['Preparation',      '/laboratory/preparation'],
        ['Result Entry',     '/laboratory/result-entry'],
        ['Validation',       '/laboratory/validation'],
        ['Approval',         '/laboratory/approval'],
        ['Reporting',        '/laboratory/reporting'],
        ['Submit & Approval','/laboratory/sample-approval'],
        ['Fast Track',       '/laboratory/lab-management'],
        ['List Sample',      '/laboratory/samples'],
    ];
    let adaData = 0;
    for (const [nama, jalan] of LAYAR) {
        const h = await page.evaluate(async (base, jalan) => {
            const amb = async (q) => {
                const r = await fetch(base + jalan + q, { credentials: 'same-origin' });
                const doc = new DOMParser().parseFromString(await r.text(), 'text/html');
                return {
                    doc,
                    /* Lencana, bukan jumlah <tr>: baris "tidak ada data" juga
                       satu <tr>, dan menghitungnya membuat daftar kosong
                       terlihat seperti daftar berisi satu. */
                    rut: [...doc.querySelectorAll('.xl-table tbody .xl-rut')]
                        .map(x => x.textContent.trim()),
                };
            };
            const pisah = jalan.indexOf('?') >= 0 ? '&' : '?';
            const a = await amb('');
            const sel = a.doc.querySelector('.xl-filter select[name=jenis]');
            const opsi = sel ? [...sel.options].map(o => o.value) : [];
            const r = await amb(pisah + 'jenis=rutin');
            const n = await amb(pisah + 'jenis=non');
            /* Nilai yang dipilih harus BERTAHAN sesudah Apply Filters, kalau
               tidak penyaringnya bekerja sekali lalu tampak kembali ke "All". */
            const selR = r.doc.querySelector('.xl-filter select[name=jenis]');
            const terpilih = selR ? (selR.querySelector('option[selected]') || {}).value : null;
            return {
                ada: !!sel, opsi, terpilih,
                semua: a.rut.length, rutin: r.rut, non: n.rut,
            };
        }, BASE, jalan);

        cek(nama + ': ada penyaring Type dengan tiga pilihan',
            h.ada && h.opsi.join(',') === 'semua,rutin,non',
            h.ada ? h.opsi.join(',') : 'tidak ada select[name=jenis]');
        cek(nama + ': pilihannya bertahan sesudah disaring',
            h.terpilih === 'rutin', 'terpilih=' + h.terpilih);

        if (h.semua === 0) {
            console.log('       (' + nama + ' kosong di basis data ini — penyaringan isinya tidak diuji)');
            continue;
        }
        adaData++;
        cek(nama + ': "Routine" hanya memuat baris ROUTINE',
            h.rutin.every(x => x === 'ROUTINE'),
            h.rutin.length + ' baris: ' + [...new Set(h.rutin)].join(','));
        cek(nama + ': "Non-Routine" hanya memuat baris NON-ROUTINE',
            h.non.every(x => x === 'NON-ROUTINE'),
            h.non.length + ' baris: ' + [...new Set(h.non)].join(','));
        /* Tidak ada baris yang hilang dari kedua penyaring: itu yang membuat
           orang mengira sample-nya lenyap. */
        cek(nama + ': rutin + non-rutin = seluruh daftar',
            h.rutin.length + h.non.length === h.semua,
            h.rutin.length + ' + ' + h.non.length + ' vs ' + h.semua);
    }
    /* Kalau SELURUH layar kebetulan kosong, uji ini cuma memeriksa bentuk
       kontrolnya. Dikatakan apa adanya, bukan dilaporkan sebagai lolos penuh. */
    cek('setidaknya satu layar punya data untuk menguji penyaringannya',
        adaData > 0, adaData + ' layar berisi data');

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
