/* Memeriksa halaman Submit & Approval dari sisi browser sungguhan:
   apakah tabelnya benar-benar punya lebar, dan apakah tombol Approve
   berada di dalam viewport. Dijalankan dari folder ini (punya node_modules). */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';

(async () => {
  const browser = await puppeteer.launch({
    executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-dev-shm-usage'],
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 1366, height: 900 });

  await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
  await page.type('input[name="username"]', process.env.BLIMS_USER || 'admin');
  await page.type('input[name="password"]', process.env.BLIMS_PASS || 'admin123');
  await Promise.all([
    page.waitForNavigation({ waitUntil: 'networkidle2' }),
    page.click('button[type="submit"], input[type="submit"]'),
  ]);

  await page.goto(BASE + '/laboratory/sample-approval', { waitUntil: 'networkidle2' });

  const hasil = await page.evaluate(() => {
    const lebar = (sel) => {
      const el = document.querySelector(sel);
      return el ? Math.round(el.getBoundingClientRect().width) : null;
    };
    const body = document.querySelector('.xl-body');
    const anak = body ? Array.from(body.children).map(
      (c) => c.className + '=' + Math.round(c.getBoundingClientRect().width) + 'px') : [];

    const baris = document.querySelectorAll('.sa-table tbody tr').length;
    const tombol = Array.from(document.querySelectorAll('button.sa-appr'));
    const vw = document.documentElement.clientWidth;
    const tombolInfo = tombol.map((b) => {
      const r = b.getBoundingClientRect();
      return {
        kanan: Math.round(r.right),
        terlihat: r.right <= vw && r.left >= 0 && r.width > 0,
      };
    });
    return {
      viewport: vw,
      anakXlBody: anak,
      lebarGrid: lebar('.xl-grid'),
      lebarTabelwrap: lebar('.xl-tablewrap'),
      lebarNote: lebar('.sa-note'),
      jumlahBaris: baris,
      jumlahTombolApprove: tombol.length,
      tombol: tombolInfo,
      adaTombolRegisterDiRail: !!Array.from(document.querySelectorAll('.xl-actions a'))
        .find((a) => /Register Sample/i.test(a.textContent)),
    };
  });

  console.log(JSON.stringify(hasil, null, 2));

  await page.screenshot({ path: 'approval-1366.png' });
  console.log('screenshot: approval-1366.png');

  await browser.close();
})().catch((e) => { console.error('GAGAL:', e.message); process.exit(1); });
