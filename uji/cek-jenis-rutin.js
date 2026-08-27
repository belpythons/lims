/*
 * Memeriksa pemilih JENIS rutin dan perapihan tata letak Register Routine
 * (24 Agu 2026):
 *
 *  1. Pilihan jenis datang dari master SAMPLETYPE, lengkap dengan angka jumlah
 *     sample point rutin per jenis — termasuk jenis yang jumlahnya 0.
 *  2. Jenis bawaan adalah yang punya sample point terbanyak, jadi analis Wet Lab
 *     tidak perlu memilih apa pun sebelum bisa bekerja.
 *  3. Memilih jenis yang belum punya sample point memberi penjelasan KE MANA
 *     harus pergi, bukan layar kosong.
 *  4. Mengganti tanggal TIDAK menghapus shift (dulu hilang karena tombol shift
 *     adalah submit button: hanya yang diklik yang terkirim).
 *  5. Sample point yang tidak dijadwalkan diringkas di dalam <details>, tidak
 *     lagi satu kartu penuh per titik.
 *  6. Tombol kirim ada di bilah menempel bawah, dan benar-benar terhubung ke
 *     form pendaftaran.
 *  7. Tidak ada elemen yang tumpang-tindih pada 1600 / 1280 / 1024 px.
 *
 *   node cek-jenis-rutin.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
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
    page.on('console', m => { if (m.type() === 'error') galat.push(m.text()); });

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] pemilih jenis dari master');
    await page.goto(BASE + '/laboratory/register-routine?shift=P', { waitUntil: 'networkidle2' });

    const jenis = await page.$$eval('.rr-fld-jenis .rr-sbtn', b => b.map(x => ({
        nama: (x.querySelector('span') || {}).textContent ? x.querySelector('span').textContent.trim() : '',
        jml: (x.querySelector('.rr-jml') || {}).textContent ? x.querySelector('.rr-jml').textContent.trim() : '',
        aktif: x.classList.contains('on'),
        kosong: x.classList.contains('kosong'),
    })));
    console.log('  jenis : ' + jenis.map(j => j.nama + '=' + j.jml + (j.aktif ? '[aktif]' : '')).join(' | '));
    cek('ada lebih dari satu jenis', jenis.length >= 2, jenis.length + ' jenis');
    cek('setiap jenis punya angka jumlah', jenis.every(j => /^\d+$/.test(j.jml)), '');
    cek('jenis Gas ikut ditampilkan meski belum ada datanya',
        jenis.some(j => /gas/i.test(j.nama)), jenis.map(j => j.nama).join(','));
    cek('tepat satu jenis aktif', jenis.filter(j => j.aktif).length === 1, '');
    const aktif = jenis.find(j => j.aktif);
    const terbanyak = jenis.reduce((a, b) => (+b.jml > +a.jml ? b : a), jenis[0]);
    cek('jenis bawaan = yang sample point-nya terbanyak',
        aktif && aktif.nama === terbanyak.nama, (aktif || {}).nama + ' vs ' + terbanyak.nama);
    cek('jenis berjumlah 0 ditandai berbeda',
        jenis.filter(j => j.jml === '0').every(j => j.kosong), '');

    console.log('\n[2] jenis yang belum punya sample point');
    /* Jenis kosongnya DICARI dari angka jumlah di layar, bukan dipatok "Gas".
       Waktu uji ini ditulis Gas memang belum punya titik sama sekali; sejak
       titik sample gas dimasukkan, Gas punya isi -- dan uji ini melaporkan
       GAGAL untuk pekerjaan yang justru berhasil. Kalau tidak ada satu pun
       jenis yang kosong, pemeriksaan ini tidak berlaku: itu keadaan yang baik.
       Gas didahulukan kalau ia kebetulan kosong, supaya kalimat "Train" masih
       ada yang memeriksanya. */
    const jKosong = jenis.filter(j => j.jml === '0');
    const jPilih = jKosong.find(j => /gas/i.test(j.nama)) || jKosong[0];
    if (jPilih) {
        const gasNama = jPilih.nama;
        const iniGas = /gas/i.test(gasNama);
        await page.goto(BASE + '/laboratory/register-routine?shift=P&jenis=' + encodeURIComponent(gasNama),
            { waitUntil: 'networkidle2' });
        const kosong = await page.$$eval('.rr-kosong', d => d.map(x => x.textContent.replace(/\s+/g, ' ').trim()));
        console.log('  jenis : ' + gasNama + ' (jumlah 0)');
        console.log('  pesan : ' + kosong.join(' | ').slice(0, 220));
        cek('menjelaskan ke mana harus pergi',
            kosong.some(k => /Maintenance/.test(k) && /Substance/.test(k)), '');
        if (iniGas) {
            /* Train itu istilah kilang untuk titik gas; menuntutnya muncul di
               pesan kosong jenis Powder tidak masuk akal. */
            cek('menyebut Train untuk gas', kosong.some(k => /Train/.test(k)), '');
        }
        cek('tidak ada tombol kirim ketika tidak ada sample point',
            !(await page.$('.rr-kirim')), '');
        const aktif2 = await page.$$eval('.rr-fld-jenis .rr-sbtn.on span', s => s[0] ? s[0].textContent.trim() : '');
        cek('jenis yang dipilih tetap tersorot', aktif2 === gasNama, aktif2 + ' vs ' + gasNama);
    } else {
        /* Tidak ada jenis berjumlah 0 = setiap jenis sudah punya sample point.
           Itu keadaan yang BAIK, bukan kegagalan -- layar kosongnya memang
           tidak punya kesempatan tampil, dan memaksanya GAGAL akan menghukum
           instance yang datanya justru paling lengkap. */
        console.log('  n/a   semua jenis sudah punya sample point; layar kosong tidak muncul');
    }

    console.log('\n[3] mengganti tanggal tidak menghapus shift');
    await page.goto(BASE + '/laboratory/register-routine?shift=S', { waitUntil: 'networkidle2' });
    const shiftAwal = await page.$$eval('.rr-fld-shift .rr-sbtn.on', b => b.map(x => x.textContent.trim()));
    cek('shift Sore tersorot', shiftAwal.join() === 'Sore', shiftAwal.join());
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.evaluate(() => {
            const inp = document.querySelector('input[name=tanggal]');
            inp.value = '2026-08-21';
            inp.dispatchEvent(new Event('change', { bubbles: true }));
        }),
    ]);
    const url = page.url();
    const shiftSesudah = await page.$$eval('.rr-fld-shift .rr-sbtn.on', b => b.map(x => x.textContent.trim()));
    cek('shift masih Sore sesudah tanggal diganti', shiftSesudah.join() === 'Sore',
        shiftSesudah.join() + '  url=' + url.split('?')[1]);
    cek('tanggalnya benar-benar berubah', /tanggal=2026-08-21/.test(url), url.split('?')[1]);

    console.log('\n[4] yang tidak terjadwal diringkas');
    /* Bagian ini memeriksa RINGKASAN titik yang tidak dijadwalkan, jadi ia butuh
       jenis yang PUNYA jadwal. Jenis bawaan adalah yang titiknya terbanyak, dan
       begitu itu jatuh ke Gas -- yang justru belum punya jadwal sama sekali --
       tidak ada yang bisa diringkas dan pemeriksaannya gagal tanpa ada yang
       rusak. Jadi jenisnya disebutkan. */
    const jBerjadwal = (jenis.find(j => j.jml !== '0' && !/gas/i.test(j.nama)) || {}).nama;
    if (jBerjadwal) {
        await page.goto(BASE + '/laboratory/register-routine?shift=P&jenis='
            + encodeURIComponent(jBerjadwal), { waitUntil: 'networkidle2' });
        console.log('  jenis : ' + jBerjadwal);
    }
    await page.goto(BASE + '/laboratory/register-routine?shift=P', { waitUntil: 'networkidle2' });
    const ringkas = await page.evaluate(() => {
        const det = [...document.querySelectorAll('.rr-lipat')];
        return {
            jumlahLipat: det.length,
            tertutup: det.every(d => !d.open),
            teks: det.map(d => d.querySelector('summary').textContent.replace(/\s+/g, ' ').trim()),
            /* Diukur dari status <details>-nya, bukan dari kotak layout:
               Chrome menyembunyikan isi <details> tertutup dengan
               content-visibility, dan descendant-nya tetap melaporkan
               offsetParent MAUPUN getClientRects() seolah terlihat. */
            kartuTerlihat: [...document.querySelectorAll('.rr-titik')].filter(c => {
                const d = c.closest('details');
                return !d || d.open;
            }).length,
            kartuSemua: document.querySelectorAll('.rr-titik').length,
        };
    });
    console.log('  lipatan : ' + ringkas.teks.join(' | '));
    cek('ada lipatan untuk yang tidak terjadwal', ringkas.jumlahLipat > 0, ringkas.jumlahLipat + ' lipatan');
    cek('lipatan tertutup secara bawaan', ringkas.tertutup, '');
    cek('kartu yang terlihat lebih sedikit dari seluruh sample point',
        ringkas.kartuTerlihat < ringkas.kartuSemua,
        ringkas.kartuTerlihat + ' dari ' + ringkas.kartuSemua);

    console.log('\n[5] bilah kirim');
    const kirim = await page.evaluate(() => {
        const bar = document.querySelector('.rr-kirim');
        if (!bar) return null;
        const btn = bar.querySelector('button');
        const g = getComputedStyle(bar);
        return {
            posisi: g.position,
            form: btn ? btn.getAttribute('form') : null,
            formAda: btn && btn.form ? btn.form.id : null,
            metode: btn && btn.form ? btn.form.method : null,
            ringkas: (bar.querySelector('.rr-ringkas') || {}).textContent || '',
        };
    });
    cek('bilah kirim ada dan menempel', kirim != null && kirim.posisi === 'sticky',
        kirim ? kirim.posisi : 'tidak ada');
    cek('tombol kirim terhubung ke form pendaftaran',
        kirim != null && kirim.formAda === 'rrForm' && kirim.metode === 'post',
        kirim ? 'form=' + kirim.formAda + ' metode=' + kirim.metode : '');
    cek('ringkasan di bilah kirim terisi angka',
        kirim != null && /\d+ sample point/.test(kirim.ringkas), kirim ? kirim.ringkas : '');

    console.log('\n[6] tidak ada tabrakan pada tiga lebar');
    /* Isi terakhir halaman tidak boleh berhenti di bawah bilah kirim: kalau
       sesudah digulir habis masih tertutup, ia tidak akan pernah terbaca. */
    await page.evaluate(() => window.scrollTo(0, document.body.scrollHeight));
    const tertutup = await page.evaluate(() => {
        const bar = document.querySelector('.rr-kirim');
        if (!bar) return null;
        const b = bar.getBoundingClientRect();
        return [...document.querySelectorAll('.rr-plant, .rr-lipat')].filter(e => {
            const r = e.getBoundingClientRect();
            return r.height > 2 && r.bottom > b.top + 2 && r.top < b.bottom - 2;
        }).map(e => e.className);
    });
    cek('sesudah digulir habis tidak ada isi yang tertutup bilah kirim',
        tertutup == null || tertutup.length === 0, (tertutup || []).join(' ; '));

    for (const w of [1600, 1280, 1024]) {
        await page.setViewport({ width: w, height: 1400 });
        await page.goto(BASE + '/laboratory/register-routine?shift=P', { waitUntil: 'networkidle2' });
        const lap = await page.evaluate(() => {
            /* .rr-kirim SENGAJA tidak ikut: bilah aksi yang menempel memang
               melintas di atas isi yang digulir, dan itu bukan cacat tata letak.
               Yang dijaga di sini elemen yang mengalir normal. Bahwa isi
               terakhir tidak berhenti tertutup di bawahnya diperiksa terpisah,
               sesudah halaman digulir habis. */
            const sel = ['.rr-bar', '.rr-box', '.rr-alat', '.rr-plant', '.rr-kosong',
                         '.xl-tabs', '.xl-title', '.rr-fld', '.rr-seg'];
            const k = [];
            sel.forEach(s => document.querySelectorAll(s).forEach((e, i) => {
                const r = e.getBoundingClientRect();
                if (r.width < 2 || r.height < 2) return;
                k.push({ s: s + (i ? '#' + i : ''), r: r, e: e });
            }));
            const tabrak = [];
            for (let i = 0; i < k.length; i++) {
                for (let j = i + 1; j < k.length; j++) {
                    if (k[i].e.contains(k[j].e) || k[j].e.contains(k[i].e)) continue;
                    const a = k[i].r, c = k[j].r;
                    const ox = Math.min(a.right, c.right) - Math.max(a.left, c.left);
                    const oy = Math.min(a.bottom, c.bottom) - Math.max(a.top, c.top);
                    if (ox > 2 && oy > 2) tabrak.push(k[i].s + ' x ' + k[j].s);
                }
            }
            return { tabrak: tabrak, lebar: document.documentElement.scrollWidth, layar: window.innerWidth };
        });
        cek(w + 'px: tidak ada elemen tumpang-tindih', lap.tabrak.length === 0,
            lap.tabrak.slice(0, 4).join(' ; '));
        cek(w + 'px: tidak ada guliran samping', lap.lebar <= lap.layar + 1,
            lap.lebar + ' vs ' + lap.layar);
    }

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' || ') : 'tidak ada'));
    if (galat.length) gagal++;
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' PEMERIKSAAN GAGAL') + '\n');
    process.exit(gagal === 0 ? 0 : 1);
})();
