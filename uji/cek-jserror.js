// Mengumpulkan error JavaScript di halaman-halaman alur sample.
const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const CHROME = process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const HAL = process.argv.slice(2).length ? process.argv.slice(2) : [
  '/laboratory/register', '/laboratory/sample-approval', '/laboratory/reception',
  '/laboratory/preparation', '/laboratory/result-entry', '/laboratory/validation',
  '/laboratory/approval', '/laboratory/reporting',
];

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

  for (const h of HAL) {
    const pesan = [];
    const onErr = e => pesan.push('pageerror: ' + e.message.split('\n')[0]);
    const onCon = m => { if (m.type() === 'error') pesan.push('console: ' + m.text().split('\n')[0]); };
    p.on('pageerror', onErr); p.on('console', onCon);
    await p.goto(BASE + h, { waitUntil: 'networkidle2' });
    await new Promise(r => setTimeout(r, 400));
    p.off('pageerror', onErr); p.off('console', onCon);
    console.log((pesan.length ? 'ERROR ' : 'bersih') + '  ' + h + (pesan.length ? '  ' + JSON.stringify(pesan) : ''));
  }
  await b.close();
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
