// Mengukur kotak peringatan roster di halaman Approval: apakah gaya .ap-note
// benar-benar terpakai (kotak merah muda, ikon sebaris dengan teks).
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

  const r = await p.evaluate(() => {
    const n = document.querySelector('.ap-note');
    if (!n) return { ada: false };
    const cs = getComputedStyle(n);
    const box = n.getBoundingClientRect();
    const ik = n.querySelector('.material-icons');
    const tx = n.querySelector('div');
    return {
      ada: true,
      display: cs.display,
      background: cs.backgroundColor,
      borderLeft: cs.borderLeftWidth + ' ' + cs.borderLeftColor,
      kotak: { x: Math.round(box.x), y: Math.round(box.y), w: Math.round(box.width), h: Math.round(box.height) },
      ikon: ik ? (function () { const r = ik.getBoundingClientRect(); return { x: Math.round(r.x), y: Math.round(r.y), w: Math.round(r.width), h: Math.round(r.height) }; })() : null,
      teks: tx ? (function () { const r = tx.getBoundingClientRect(); return { x: Math.round(r.x), y: Math.round(r.y), w: Math.round(r.width) }; })() : null,
    };
  });
  console.log(JSON.stringify(r, null, 2));

  const el = await p.$('.ap-note');
  if (el) await el.screenshot({ path: 'apnote.png' });
  await b.close();
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
