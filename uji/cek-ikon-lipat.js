// Memastikan ikon tombol lipat benar-benar tergambar dan ikut berbalik arah,
// sekaligus mengecek dua ikon yang tadinya jatuh ke fallback (arrow_forward, gpp_maybe).
// Path Chrome memakai garis miring biasa — backslash Windows rusak lewat shell.
const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const CHROME = process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';

(async () => {
  const b = await puppeteer.launch({ executablePath: CHROME, headless: 'new', args: ['--no-sandbox'] });
  const p = await b.newPage();
  await p.setViewport({ width: 1600, height: 1200 });

  await p.goto(BASE + '/login', { waitUntil: 'networkidle2' });
  await p.type('input[name="username"]', process.env.BLIMS_USER || 'admin');
  await p.type('input[name="password"]', process.env.BLIMS_PASS || 'admin123');
  await Promise.all([
    p.waitForNavigation({ waitUntil: 'networkidle2' }),
    p.click('button[type="submit"], input[type="submit"]'),
  ]);

  await p.goto(BASE + '/laboratory/approval', { waitUntil: 'networkidle2' });
  await new Promise(r => setTimeout(r, 400));

  const cek = () => p.evaluate(() => {
    const svgAwal = e => { const s = e && e.querySelector('svg'); return s ? s.innerHTML.slice(0, 34) : null; };
    const byName = n => [...document.querySelectorAll('.material-icons')].find(e => e.dataset.xi === n);
    const t = document.querySelector('.xl-filter-toggle');
    const ik = t && t.querySelector('.material-icons');
    // fallback = lingkaran r=9 dengan garis mendatar
    const fallback = e => { const s = svgAwal(e); return s ? s.indexOf('r="9"') >= 0 : null; };
    return {
      toggleNama: ik ? ik.dataset.xi : null,
      toggleAdaSvg: !!(ik && ik.querySelector('svg')),
      toggleSvg: svgAwal(ik),
      arrowForwardFallback: fallback(byName('arrow_forward')),
      gppMaybeFallback: fallback(byName('gpp_maybe')),
      terlipat: document.querySelector('.xl-filter').classList.contains('collapsed'),
    };
  });

  console.log('SEBELUM ', JSON.stringify(await cek()));
  await p.click('.xl-filter-toggle'); await new Promise(r => setTimeout(r, 300));
  console.log('SESUDAH ', JSON.stringify(await cek()));
  await p.screenshot({ path: 'filter-terlipat.png' });
  await p.click('.xl-filter-toggle'); await new Promise(r => setTimeout(r, 300));
  console.log('DIBUKA  ', JSON.stringify(await cek()));
  await p.screenshot({ path: 'filter-terbuka.png' });

  await b.close();
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
