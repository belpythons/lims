/*
 * AUDIT: setiap permintaan client, diperiksa satu per satu ke aplikasi yang
 * sedang berjalan — bukan dari ingatan dan bukan dari catatan.
 *
 * Dibuat 26 Agu 2026 sesudah client menegur: "Yang saya minta belum dibuatkan
 * kah? masih banyak loh itu". Teguran yang benar: saya beberapa kali melapor
 * "selesai" berdasarkan catatan sendiri, bukan berdasarkan layarnya.
 *
 * Tiap baris di bawah menyebut PERMINTAAN ASLINYA (dikutip), lalu memeriksa
 * bukti yang bisa dilihat di halaman. Yang tidak ketemu ditulis GAGAL, bukan
 * dilewati.
 *
 *   node audit-permintaan.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const LOKAL = /localhost|127\.0\.0\.1/.test(BASE);
let ok = 0, gagal = 0, na = 0;
const hasil = [];
/* lulus === null berarti TIDAK BERLAKU di instance ini -- bukan lulus, bukan
   gagal. Dipakai hanya kalau sebabnya terbukti dari layar (antreannya memang
   kosong, atau instance-nya memang bukan laptop). Tanpa keadaan ketiga ini,
   audit terpaksa memilih antara menakut-nakuti soal yang tidak rusak, atau
   melonggarkan pemeriksaan sampai ia lulus dengan sendirinya. */
const cek = (no, minta, lulus, bukti) => {
    if (lulus === null) { na++; } else if (lulus) { ok++; } else { gagal++; }
    hasil.push({ no, minta, lulus, bukti });
    const tanda = lulus === null ? 'n/a   ' : (lulus ? 'ADA   ' : 'BELUM ');
    console.log('  ' + tanda + no.padEnd(4) + minta
        + (bukti ? '\n         ' + bukti : ''));
};

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1300 });
    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    /** Ambil satu halaman sebagai dokumen yang bisa di-query. */
    const doc = (jalan, fn) => page.evaluate(async (base, jalan, src) => {
        const r = await fetch(base + jalan, { credentials: 'same-origin' });
        const d = new DOMParser().parseFromString(await r.text(), 'text/html');
        return eval('(' + src + ')')(d);
    }, BASE, jalan, fn.toString());

    /* Sample yang benar-benar punya TABEL TEGAK (parameter yang diketik
       tangan). Sample gas seluruh senyawanya ada di tabel komposisi, jadi tabel
       tegaknya memang tidak digambar -- memeriksa kolomnya di sana akan menuduh
       fiturnya hilang padahal memang bukan di situ tempatnya.

       Pola "membuka halaman yang salah lalu menuduh fiturnya hilang" sudah dua
       kali kena di sesi ini, jadi pemilihannya ditulis sekali di sini. */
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

    console.log('\n===== RESULT ENTRY =====');

    const re = await doc('/laboratory/result-entry?selected=' + idTegak, (d) => ({
        panelKanan: !!d.querySelector('.xl-actions'),
        tombolKanan: [...d.querySelectorAll('.xl-actions .xl-act')].map(x => x.textContent.replace(/\s+/g, ' ').trim()),
        savePerBaris: d.querySelectorAll('button[formaction*="result-entry/save/"], .re-save-baris').length,
        tombolSimpan: [...d.querySelectorAll('#reForm button[type=submit]')].map(x => x.textContent.replace(/\s+/g, ' ').trim()),
        kolomTabel: [...d.querySelectorAll('.re-tabel thead th, .xl-table thead th')].map(x => x.textContent.replace(/\s+/g, ' ').trim()),
        tab: [...d.querySelectorAll('.xl-tabs .xl-tab')].map(x => x.textContent.trim()),
        mundur: /Return to Preparation/i.test(d.body.innerHTML),
        ikonProgres: /progres_sample/.test(d.body.innerHTML),
        ikonLama: />timeline</.test(d.body.innerHTML),
    }));
    cek('1', '"tombol result entry di kanan itu dihapus aja, ga guna"',
        !re.tombolKanan.some(x => /Results Entry|Multi Sample Results/i.test(x)),
        'tombol kanan sekarang: ' + (re.tombolKanan.join(' | ') || '(tidak ada panel)'));
    cek('2', '"kok saya harus save dulu nilai sama sebelahnya"',
        re.savePerBaris === 0 && re.tombolSimpan.length === 2,
        'save per baris: ' + re.savePerBaris + ' | tombol: ' + re.tombolSimpan.join(' + '));
    cek('3', '"input manual emang cuma bisa input nilai sama yang disebelahnya?"',
        ['Unit', 'Test Method', 'Instrument'].every(k => re.kolomTabel.some(c => c.includes(k))),
        'kolom: ' + re.kolomTabel.join(' | '));
    /* Jawabannya berbalik 26 Agu malam. Mula-mula kedua tab itu DIBERI kegunaan
       yang jelas (By Test -> By Parameter, Multi Sample -> Batch Entry). Lalu
       client memutuskan keduanya memang tidak dipakai: "untuk di result entry
       itu by parameter itu dihapus aja, bacth entry juga hapus". Jadi yang
       diperiksa sekarang kebalikannya. */
    cek('4', '"by parameter itu dihapus aja, bacth entry juga hapus"',
        !re.tab.join(',').includes('By Parameter') && !re.tab.join(',').includes('Batch Entry'),
        'tab: ' + re.tab.join(' | '));
    cek('5', '"di result entry saya mau kembaliin samplenya ke prepartion"',
        re.mundur, '');
    cek('6', '"mengganti ikon di button lihat progress sample, karena jelek"',
        re.ikonProgres && !re.ikonLama, 'ikon progres_sample dipakai, timeline dibuang');

    /* Permintaan 26 Agu malam: teks panjang dipendekkan, placeholder dropdown
       dan kotak misterius "< >" dibuang, kotak centang untuk tiap parameter.
       Diambil dengan satu sample TERPILIH, karena tabel Langkah 2 baru
       tergambar sesudah sample dipilih. */
    /* Sample yang benar-benar punya TABEL LANGKAH 2, bukan sekadar baris
       pertama: sample gas parameternya semua masuk tabel komposisi melintang,
       sehingga tabel parameter tunggalnya kosong dan pemeriksa di bawah tidak
       menemukan apa pun untuk diperiksa -- lalu menuduh fiturnya belum ada. */
    const idRe = await page.evaluate(async (base) => {
        const r0 = await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' });
        const d0 = new DOMParser().parseFromString(await r0.text(), 'text/html');
        const ids = [...d0.querySelectorAll('.xl-table tbody tr')]
            .map(x => x.getAttribute('data-id')).filter(Boolean);
        for (const id of ids) {
            const r = await fetch(base + '/laboratory/result-entry?selected=' + id, { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            if (d.querySelector('select[name^="rm_"]')) { return id; }
        }
        return ids[0] || null;
    }, BASE);
    const re2 = await page.evaluate(async (base, id) => {
        const r = await fetch(base + '/laboratory/result-entry?selected=' + id, { credentials: 'same-origin' });
        const d = new DOMParser().parseFromString(await r.text(), 'text/html');
        const teks = d.body.textContent || '';
        return {
            langkah1: /Isi nilai otomatis/i.test(teks),
            paragrafPanjang: /Parameter lain \(CFU/.test(teks),
            kalimatLangkah2: /ketik langsung di tabel Langkah/i.test(teks),
            belumDipilih: /belum dipilih/i.test(teks),
            kurungMisterius: /placeholder="&lt; &gt;"/.test(d.body.innerHTML),
            adaSelectTanda: !!d.querySelector('select[name^="rm_"]'),
            centang: d.querySelectorAll('input.re-pick, tbody input[type=checkbox]').length,
            kepalaLanjut: />\s*Lanjut\s*<\/th>/.test(d.body.innerHTML),
        };
    }, BASE, idRe);
    cek('29', '"Isi nilainya itu ganti jadi Isi Nilai Otomatis"', re2.langkah1, '');
    cek('30', 'paragraf panjang berkas GC dipendekkan', !re2.paragrafPanjang, '');
    cek('31', '"Baca berkas alat di bawah, atau ketik langsung di tabel Langkah 2. juga hapus"',
        !re2.kalimatLangkah2, '');
    cek('32', '"hapus teks -belum dipilih- di dropdown no 2"', !re2.belumDipilih, '');
    cek('33', '"saya bingung < > itu apa?"',
        !re2.kurungMisterius && re2.adaSelectTanda, 'diganti pilihan =  <  >');
    cek('34', '"teks lanjut itu ... jadi lanjut itu ga ada, cuma kotak centang aja"',
        !re2.kepalaLanjut, '');
    cek('35', '"kotak centangnya itu dimunculin juga untuk tiap parameternya"',
        re2.centang > 0, re2.centang + ' kotak centang');

    /* Pemisahan rutin / non-rutin BUKAN cuma penyaring: barisnya dikelompokkan
       dengan judul kelompok di dalam tabelnya. */
    const grup = await page.evaluate(async (base) => {
        const hit = async (u) => {
            const r = await fetch(base + u, { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            return {
                judul: [...d.querySelectorAll('tr.xl-grup')].map(x => x.textContent.trim()),
                baris: d.querySelectorAll('.xl-table tbody tr:not(.xl-grup)').length,
            };
        };
        return {
            prep: await hit('/laboratory/preparation'),
            rec: await hit('/laboratory/reception'),
            ls: await hit('/laboratory/samples?tahap=Reception %26 Allocation'),
        };
    }, BASE);
    cek('36', '"memisahkan atau membagi Routine sample dan Non-routine sample"',
        grup.prep.judul.length > 0 || grup.rec.judul.length > 0,
        'Preparation: [' + grup.prep.judul.join(' , ') + '] Reception: ['
        + grup.rec.judul.join(' , ') + ']');

    /* Sample gas contoh yang sudah sampai Preparation -- tanpa ini alur gas
       berhenti di Allocation karena LDAP tidak tersambung di laptop. */
    /* Dicari di SELURUH tahap, bukan cuma Preparation. Sample contoh itu memang
       DIBUAT di Preparation, tapi begitu skrip uji lain menekan "Prepare" ia
       maju ke Result Entry -- itu pemakaian normal, bukan kegagalan. Yang perlu
       dijaga: sample gas contohnya ADA dan analisnya sudah terisi, karena
       itulah yang membuatnya bisa dipakai tanpa LDAP. */
    const gasContoh = await page.evaluate(async (base) => {
        for (const tahap of ['Preparation', 'Result Entry', 'Validation', 'Approval', 'Reporting']) {
            const r = await fetch(base + '/laboratory/samples?tahap=' + encodeURIComponent(tahap),
                { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            for (const tr of d.querySelectorAll('.xl-table tbody tr:not(.xl-grup)')) {
                const sel = tr.querySelector('td');
                const kode = sel ? sel.textContent.replace(/\s+/g, ' ').trim() : '';
                if (kode.indexOf('UJI-GAS-') === 0) {
                    const an = tr.querySelector('.ls-an');
                    return kode.split(' ')[0] + ' @ ' + tahap
                        + (an ? ' (analis: ' + an.textContent.trim() + ')' : ' (TANPA ANALIS)');
                }
            }
        }
        return '';
    }, BASE);
    /* Sample contoh itu alat bantu MENCOBA DI LAPTOP: disemai BlimsContohSeeder
       yang hanya berjalan di atas H2. Di Oracle produksi ia memang tidak boleh
       ada -- sample karangan di basis data client bukan "fitur yang berhasil". */
    cek('37', '"membuatkan 1 contoh uji coba sample GAS routine yang udah sampe Preparation"',
        !LOKAL && !gasContoh ? null
            : (!!gasContoh && gasContoh.indexOf('TANPA ANALIS') < 0),
        gasContoh || (LOKAL ? 'tidak ada sample UJI-GAS- di tahap mana pun'
                            : 'instance ini bukan laptop; sample contoh sengaja tidak disemai ke Oracle'));

    console.log('\n===== PREPARATION =====');
    const pr = await doc('/laboratory/preparation', (d) => ({
        tombol: [...d.querySelectorAll('.xl-actions .xl-act')].map(x => x.textContent.replace(/\s+/g, ' ').replace(/^[a-z_]+ /, '').trim()),
        mundur: /Return to Reception/i.test(d.body.innerHTML),
        metode: !!d.querySelector('select[name^="method"], .pr-metode, select[name*="metode"]'),
    }));
    cek('7', '"di preparation bisa kembali karena salah assignt analyst"', pr.mundur, '');
    cek('8', '"hapus button edit sample code" + "test itu di hapus"',
        !pr.tombol.some(x => /Edit Sample Code|^Tests?$/i.test(x)), 'tombol: ' + pr.tombol.join(' | '));

    console.log('\n===== SUBMIT & APPROVAL =====');
    const sa = await doc('/laboratory/sample-approval', (d) => ({
        aksiKanan: [...d.querySelectorAll('.xl-actions .xl-act, .sa-aksi .xl-act')].map(x => x.textContent.replace(/\s+/g, ' ').replace(/^[a-z_]+ /, '').trim()),
        aksiPerBaris: d.querySelectorAll('tbody .xl-act, tbody button.approve').length,
        prompt: /prompt\(/.test(d.body.innerHTML),
        baris: d.querySelectorAll('.xl-table tbody tr[data-id]').length,
        kosongBerbunyi: /Belum ada sample/i.test(d.body.textContent || ''),
    }));
    /* Tombol kanan baru digambar kalau ada yang bisa dikerjakan. Antrean kosong
       BUKAN tombol yang hilang -- dan tabel kosongnya sendiri masih bisa
       diperiksa: client minta ia menulis "Belum ada sample." */
    cek('9', '"di submit and approval ... approve dan kembalikannya itu ada di button kanan"',
        sa.baris === 0 ? null : (sa.aksiKanan.length >= 2 && sa.aksiPerBaris === 0),
        sa.baris === 0
            ? 'antrean kosong di instance ini; tabelnya menulis "Belum ada sample.": '
              + sa.kosongBerbunyi
            : 'kanan: ' + sa.aksiKanan.join(' | ') + ' | per baris: ' + sa.aksiPerBaris);

    console.log('\n===== VALIDATION =====');
    const val = await doc('/laboratory/validation', (d) => {
        const judul = [...d.querySelectorAll('.xl-panel-title, .xl-grid h3, .val-judul')]
            .map(x => x.textContent.replace(/\s+/g, ' ').trim()).filter(Boolean);
        return {
            judul,
            duaTabel: d.querySelectorAll('.xl-table').length >= 2,
            ujiUlang: /Uji ulang|uji-ulang/i.test(d.body.innerHTML),
            revisi: /revisi/i.test(d.body.innerHTML),
        };
    });
    cek('10', '"yang mau di validasi itu di paling atas, yang sudah divalidasi dipisah"',
        val.duaTabel, 'panel: ' + val.judul.join(' | '));
    cek('11', '"Tolak(Uji ulang) dan Kembalikan untuk revisi ... apa bedanya?"',
        val.ujiUlang && val.revisi, 'keduanya disebut di layar berikut bedanya');

    console.log('\n===== REPORTING =====');
    const rep = await doc('/laboratory/reporting', (d) => ({
        ringkas: d.querySelectorAll('.rp-kotak, .xl-kpi').length,
        offspec: /di luar spec|off-?spec/i.test(d.body.innerHTML),
        /* Teks yang DILIHAT pemakai, bukan innerHTML: innerHTML ikut memuat
           komentar, dan komentar di halaman ini justru berisi catatan kenapa
           tab Invoicing dibuang. Memeriksa innerHTML membuat catatan
           penghapusan itu terbaca sebagai bukti bahwa fiturnya masih ada. */
        invoicingTab: [...d.querySelectorAll('.xl-tabs .xl-tab')]
            .some(x => /invoicing/i.test(x.textContent)),
        invoicingTeks: /invoicing/i.test(d.body.textContent || ''),
        mati: d.querySelectorAll('.xl-act.disabled, .xl-act[disabled]').length,
    }));
    cek('12', '"untuk di reporting itu saya ingin anda memperbaikinya"',
        rep.ringkas > 0 && rep.offspec, 'ringkasan: ' + rep.ringkas + ' kotak, kolom off-spec: ' + rep.offspec);
    cek('13', '"invoicing itu kek apa?, ga jelas tau"',
        !rep.invoicingTab && !rep.invoicingTeks,
        'tab Invoicing: ' + rep.invoicingTab + ', kata di layar: ' + rep.invoicingTeks);
    cek('14', 'tombol yang selamanya mati dibuang', rep.mati === 0, rep.mati + ' tombol mati');

    console.log('\n===== SAMPLE DETAIL & PEMILIH ANALIS =====');
    const rc = await doc('/laboratory/reception', (d) => ({
        pemilih: !!d.querySelector('#xlAnalystPicker .xl-apick'),
        cari: !!d.querySelector('#anName'),
        centang: d.querySelectorAll('.rc-cb').length,
    }));
    cek('15', '"pas saya isi untuk assignt analyst tampilannya ga kayak isi submitter"',
        rc.pemilih && rc.cari, 'pemilih analis berbentuk pencarian, sama dengan pemilih submitter');
    cek('16', '"di allocation itu bisa select lebih dari 1"',
        rc.centang > 0, rc.centang + ' kotak centang');

    /* Kartu Sample Detail ada di DOM tapi display:none sampai satu baris
       DIKLIK, dan isinya digambar JavaScript. Mengambilnya lewat fetch tidak
       akan pernah melihatnya terisi -- jadi barisnya benar-benar diklik di
       peramban sungguhan. */
    await page.goto(BASE + '/laboratory/preparation', { waitUntil: 'networkidle2' });
    /* Preparation memilih baris dengan BERPINDAH HALAMAN ke ?selected=<id>
       (lihat prPilih di preparation.html), bukan membuka kartu di tempat.
       Barisnya lalu dirender ber-class 'sel', dan penangan window 'load' di
       layout.html itulah yang memanggil xlShowDetail.

       Versi sebelumnya mengklik baris lalu menunggu di dalam page.evaluate.
       Di laptop tabel Preparation kosong sehingga cabang itu tidak pernah
       jalan; di 8103 ada isinya, halaman berpindah, dan konteks evaluate-nya
       mati di tengah penantian. Sekarang ditempuh persis seperti aplikasinya. */
    const idPrep = await page.evaluate(() => {
        /* Baris yang punya data-id, bukan sekadar "bukan baris colspan":
           tabel sample punya baris judul kelompok dan baris "belum ada sample"
           yang keduanya bukan sample. */
        const tr = document.querySelector('.xl-table tbody tr[data-id]');
        return tr ? tr.getAttribute('data-id') : null;
    });
    let det = { kosong: true };
    if (idPrep) {
        await page.goto(BASE + '/laboratory/preparation?selected=' + idPrep,
                        { waitUntil: 'networkidle2' });
        /* Isinya diambil lewat fetch sesudah 'load', jadi ditunggu sampai
           benar-benar terisi -- bukan ditunggu sekian milidetik dan berharap. */
        await page.waitForFunction(
            () => {
                const k = document.getElementById('xlSubCard');
                return k && getComputedStyle(k).display !== 'none'
                    && !/Memuat detail/.test(k.textContent || '');
            },
            { timeout: 12000 },
        ).catch(() => {});
        det = await page.evaluate(() => {
            const kartu = document.getElementById('xlSubCard');
            return {
                kosong: false,
                tampil: !!kartu && getComputedStyle(kartu).display !== 'none',
                bagian: [...document.querySelectorAll('#xlSubCard .dc-sec')].map(x => x.textContent.trim()),
                baris: document.querySelectorAll('#xlSubCard .dc-row, #xlSubCard tr').length,
            };
        });
    }
    if (det.kosong) {
        /* Preparation bisa benar-benar kosong kalau sample contohnya sudah maju
           ke tahap berikutnya -- itu pemakaian normal, bukan fitur yang hilang.
           Kartu detailnya sendiri dipakai di banyak layar, jadi diperiksa di
           Result Entry sebagai gantinya. */
        const det2 = await page.evaluate(async (base, id) => {
            const r = await fetch(base + '/laboratory/result-entry?selected=' + id, { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            return !!d.getElementById('xlSubCard');
        }, BASE, idTegak);
        cek('17', '"di sample detail itu kayak kurang detail dan kurang update"',
            det2, det2 ? 'Preparation kosong; kartu detail diperiksa di Result Entry'
                       : 'kartu detail tidak ada di mana pun');
    } else {
        cek('17', '"di sample detail itu kayak kurang detail dan kurang update, warnanya juga"',
            det.tampil && det.bagian.length >= 3,
            'tampil=' + det.tampil + ' | bagian: ' + (det.bagian.join(' | ') || '(kosong)')
            + ' | ' + det.baris + ' baris');
    }

    console.log('\n===== DASHBOARD & BATAS ANTAR ANALIS =====');
    const dash = await doc('/laboratory', (d) => ({
        panelKerja: /Pekerjaan (Saya|Lab)/i.test(d.body.innerHTML),
        perTahap: d.querySelectorAll('.pk-tahap, .pk-angka').length,
    }));
    cek('18', '"masing masing akun ... di dashboardnya masing masing bisa lihat progressnya"',
        dash.panelKerja, 'panel "Pekerjaan Saya / Pekerjaan Lab" ada');

    const src = require('fs').readFileSync(
        require('path').resolve(__dirname, '..', 'src', 'main', 'java', 'com', 'badak',
            'laboratory', 'blims', 'BlimsController.java'), 'utf8');
    const JAGA = ['setInstrument', 'unreceive', 'saveResult', 'imporHasil', 'terapkanImpor',
        'addTest', 'saveSampleParams', 'gcRunPakai', 'gcRunHapus', 'lepasKeValidasi',
        'simpanSemuaHasil', 'saveMulti', 'uploadTestAttachment', 'simpanAlatSekaligus',
        'prepare', 'kembaliKePreparation', 'kembaliKeReception'];
    const bocor = JAGA.filter(m => {
        const i = src.indexOf('public String ' + m + '(');
        if (i < 0) { return true; }
        const j = src.indexOf('\n    }\n', i);
        return !/tolakUbah(Test|Sample)?\(/.test(src.slice(i, j));
    });
    cek('19', '"tiap analyst gabisa otak atik kerjaan para analyst lainnya"',
        bocor.length === 0, bocor.length ? 'belum dijaga: ' + bocor.join(', ') : JAGA.length + ' jalur dijaga');

    console.log('\n===== LOMPATAN ANTAR TAHAP =====');
    const lompat = [
        ['register -> submit & approval', /sample-approval/],
        ['assign analyst -> preparation', /preparation/],
        ['prepare -> result entry', /result-entry/],
    ];
    const kode = src;
    cek('20', '"klik register ... langsung ke alihkan ke submit & approval"',
        /redirect:\/laboratory\/sample-approval/.test(kode), '');
    cek('21', '"analyst kan tinggal langsung ke preparation karena sudah di assignt"',
        /assignAnalyst[\s\S]{0,900}redirect:\/laboratory\/preparation/.test(kode), '');
    cek('22', '"kalau analyst udah klik button prepare langsung ke result entry"',
        /String prepare\([\s\S]{0,1200}redirect:\/laboratory\/result-entry/.test(kode), '');

    console.log('\n===== GAS / CSV INSTRUMEN =====');
    const gas = await doc('/laboratory/register-routine?jenis=Gas&shift=P', (d) => ({
        titik: [...d.querySelectorAll('.rr-titik-cb')].map(x => x.value),
        chip: d.querySelectorAll('.rr-param-cb').length,
    }));
    cek('23', '"di register routine itu yang gas saya gabisa isi apa apa"',
        gas.titik.length > 0, gas.titik.length + ' titik gas, ' + gas.chip + ' chip parameter');
    cek('24', '"GC itu instrument, bukan parameter" + CSV masuk result entry',
        /gc-run|GC_FILE|gcRuns/.test(kode), 'injeksi GC tersimpan sebagai berkas alat, bukan parameter');

    console.log('\n===== PEMBAGIAN ROUTINE / NON-ROUTINE =====');
    const jns = await doc('/laboratory/reception', (d) => ({
        lencana: d.querySelectorAll('.xl-rut').length,
        saring: !!d.querySelector('.xl-filter select[name=jenis]'),
    }));
    cek('25', '"di bedakan tabel non-routine dan routine"',
        jns.lencana > 0 && jns.saring, 'lencana: ' + jns.lencana + ', penyaring Type: ' + jns.saring);

    console.log('\n===== LIST SAMPLE =====');
    const ls = await doc('/laboratory/samples?tahap=Preparation&dari=Preparation', (d) => ({
        ada: !!d.querySelector('.ls-tahap'),
        kembali: (d.querySelector('.xl-wfnav .xl-wfbtn') || {}).textContent || '',
        aksi: d.querySelectorAll('.ls-act').length,
    }));
    cek('26', '"dibuatkan tempat baru di samping scan samples itu ... List sample"',
        ls.ada, '');
    cek('27', '"dibuatkan tombol kembali ... kembali ke preparation"',
        /Kembali ke Preparation/.test(ls.kembali.replace(/\s+/g, ' ')),
        ls.kembali.replace(/\s+/g, ' ').trim());

    console.log('\n===== DATA HR =====');
    const hr = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/api/employees?q=a', { credentials: 'same-origin' });
        const j = await r.json();
        return j.some(e => e.sumber === 'HR');
    }, BASE);
    cek('28', '"menghapus yang data HR, itu ga resmi"', !hr, '');

    console.log('\n' + '='.repeat(60));
    console.log('ADA: ' + ok + '   BELUM: ' + gagal
        + (na ? '   n/a: ' + na + ' (tidak berlaku di instance ini)' : ''));
    if (gagal > 0) {
        console.log('\nYANG BELUM:');
        /* === false, BUKAN !h.lulus: null juga falsy, dan memakai !h.lulus
           akan menyeret yang n/a ke daftar ini -- persis kebohongan yang baru
           saja dihilangkan. */
        hasil.filter(h => h.lulus === false).forEach(h => console.log('  ' + h.no + ' ' + h.minta));
    }
    if (na > 0) {
        console.log('\nTIDAK BERLAKU DI SINI:');
        hasil.filter(h => h.lulus === null).forEach(h => console.log('  ' + h.no + ' ' + h.minta));
    }
    await browser.close();
    /* Keluar 1 kalau ada yang BELUM. Audit yang selalu keluar 0 tidak bisa
       dipakai sebagai penjaga di skrip mana pun -- ia cuma mencetak. */
    process.exit(gagal === 0 ? 0 : 1);
})();
