// Uji end-to-end panel filter yang bisa dilipat (U2, 21 Agu 2026).
// Dijalankan terhadap instance LOKAL di :8090, bukan produksi 8103.
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';

(async () => {
  const browser = await puppeteer.launch({
    executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-dev-shm-usage'],
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 1600, height: 1400 });

  // ---- login ----
  await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
  await page.type('input[name="username"]', process.env.BLIMS_USER || 'admin');
  await page.type('input[name="password"]', process.env.BLIMS_PASS || 'admin123');
  await Promise.all([
    page.waitForNavigation({ waitUntil: 'networkidle2' }),
    page.click('button[type="submit"], input[type="submit"]'),
  ]);

  const halaman = ['/laboratory/approval', '/laboratory/reception', '/laboratory/validation'];
  const hasil = [];

  for (const h of halaman) {
    await page.goto(BASE + h, { waitUntil: 'networkidle2' });

    const sebelum = await page.evaluate(() => {
      const p = document.querySelector('.xl-filter');
      const g = document.querySelector('.xl-grid') || document.querySelector('.xl-body > *:nth-child(2)');
      return {
        adaPanel: !!p,
        adaTombol: !!document.querySelector('.xl-filter-toggle'),
        lebarPanel: p ? Math.round(p.getBoundingClientRect().width) : -1,
        lebarKonten: g ? Math.round(g.getBoundingClientRect().width) : -1,
        // tombol harus type=button, kalau submit maka klik = kirim form filter
        tipeTombol: (document.querySelector('.xl-filter-toggle') || {}).type,
      };
    });

    if (!sebelum.adaTombol) { hasil.push({ h, gagal: 'tombol lipat tidak muncul' }); continue; }

    await page.click('.xl-filter-toggle');
    await new Promise(r => setTimeout(r, 250));

    const sesudah = await page.evaluate(() => {
      const p = document.querySelector('.xl-filter');
      const g = document.querySelector('.xl-grid') || document.querySelector('.xl-body > *:nth-child(2)');
      const label = document.querySelector('.xl-filter-vlabel');
      return {
        url: location.href,
        terlipat: p.classList.contains('collapsed'),
        lebarPanel: Math.round(p.getBoundingClientRect().width),
        lebarKonten: g ? Math.round(g.getBoundingClientRect().width) : -1,
        labelTerlihat: label ? getComputedStyle(label).display !== 'none' : false,
        isiTersembunyi: (function () {
          const h3 = p.querySelector('h3');
          return h3 ? getComputedStyle(h3).display === 'none' : null;
        })(),
      };
    });

    // muat ulang halaman: pilihan lipat harus bertahan (localStorage)
    await page.reload({ waitUntil: 'networkidle2' });
    await new Promise(r => setTimeout(r, 250));
    const setelahMuatUlang = await page.evaluate(() =>
      document.querySelector('.xl-filter').classList.contains('collapsed'));

    // buka lagi supaya tidak meninggalkan keadaan terlipat untuk pengujian lain
    await page.click('.xl-filter-toggle');
    await new Promise(r => setTimeout(r, 200));
    const setelahDibukaLagi = await page.evaluate(() =>
      document.querySelector('.xl-filter').classList.contains('collapsed'));

    hasil.push({ h, sebelum, sesudah, setelahMuatUlang, setelahDibukaLagi });
  }

  console.log(JSON.stringify(hasil, null, 2));

  // tangkapan layar keadaan terlipat di halaman Approval
  await page.goto(BASE + '/laboratory/approval', { waitUntil: 'networkidle2' });
  await page.click('.xl-filter-toggle');
  await new Promise(r => setTimeout(r, 300));
  await page.screenshot({ path: 'filter-terlipat.png' });
  await page.click('.xl-filter-toggle');
  await new Promise(r => setTimeout(r, 300));
  await page.screenshot({ path: 'filter-terbuka.png' });

  await browser.close();
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
