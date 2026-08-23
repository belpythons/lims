/* Memeriksa tampilan Result Entry + Preparation sesudah perombakan input hasil. */
const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const SAMPLE = process.argv[2] || process.env.BLIMS_SAMPLE || '66';

(async () => {
  const browser = await puppeteer.launch({
    executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-dev-shm-usage'],
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 1600, height: 1200 });

  await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
  await page.type('input[name="username"]', process.env.BLIMS_USER || 'admin');
  await page.type('input[name="password"]', process.env.BLIMS_PASS || 'admin123');
  await Promise.all([
    page.waitForNavigation({ waitUntil: 'networkidle2' }),
    page.click('button[type="submit"], input[type="submit"]'),
  ]);

  for (const [nama, url] of [
    ['result-entry', BASE + '/laboratory/result-entry?selected=' + SAMPLE],
    ['preparation', BASE + '/laboratory/preparation?selected=' + SAMPLE],
  ]) {
    await page.goto(url, { waitUntil: 'networkidle2' });
    const info = await page.evaluate(() => {
      const body = document.querySelector('.xl-body');
      const anak = body ? Array.from(body.children).map(
        (c) => (c.className || c.tagName) + '=' + Math.round(c.getBoundingClientRect().width)) : [];
      const th = Array.from(document.querySelectorAll('.xl-re thead th')).map((x) => x.textContent.trim());
      return {
        anakXlBody: anak,
        kolomTabelParameter: th,
        adaKotakUnggah: !!document.querySelector('input[name="files"]'),
        adaLencanaStatus: (document.querySelector('.xl-stage') || {}).textContent || null,
        sisaInitialResampling: document.body.innerHTML.match(/initial value|resampling/i) ? 'ADA' : 'tidak ada',
      };
    });
    console.log(nama, JSON.stringify(info, null, 2));
    await page.screenshot({ path: nama + '.png', fullPage: false });
  }

  // toast: picu lewat aksi nyata (simpan remark kosong tidak mengubah apa pun)
  await page.goto(BASE + '/laboratory/result-entry?selected=' + SAMPLE, { waitUntil: 'networkidle2' });
  await page.evaluate(() => xlToast('Contoh pesan berhasil dari server.', 'success'));
  await new Promise((r) => setTimeout(r, 500));
  await page.screenshot({ path: 'toast.png', clip: { x: 1100, y: 0, width: 500, height: 200 } });
  console.log('screenshot: result-entry.png, preparation.png, toast.png');

  await browser.close();
})().catch((e) => { console.error('GAGAL:', e.message); process.exit(1); });
