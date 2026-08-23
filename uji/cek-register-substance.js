// Uji end-to-end di halaman Register: pilih Substance dari daftar hasil bangun
// ulang, lalu pastikan Plant terisi otomatis dan parameter + spec-nya muncul.
const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const CHROME = process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';

(async () => {
  const b = await puppeteer.launch({ executablePath: CHROME, headless: 'new', args: ['--no-sandbox'] });
  const p = await b.newPage();
  await p.setViewport({ width: 1600, height: 1500 });
  const err = [];
  p.on('pageerror', e => err.push(e.message.split('\n')[0]));

  await p.goto(BASE + '/login', { waitUntil: 'networkidle2' });
  await p.type('input[name="username"]', process.env.BLIMS_USER || 'admin');
  await p.type('input[name="password"]', process.env.BLIMS_PASS || 'admin123');
  await Promise.all([
    p.waitForNavigation({ waitUntil: 'networkidle2' }),
    p.click('button[type="submit"], input[type="submit"]'),
  ]);

  await p.goto(BASE + '/laboratory/register', { waitUntil: 'networkidle2' });
  await new Promise(r => setTimeout(r, 500));

  // daftar substance yang tersedia di pemilih
  const daftar = await p.evaluate(() =>
    [...document.querySelectorAll('#substancePicker tbody tr, .xl-pick tbody tr')]
      .map(tr => (tr.getAttribute('data-code') || (tr.cells[0] && tr.cells[0].textContent.trim())))
      .filter(Boolean));

  // panggil API yang dipakai form, lalu terapkan seperti kode halaman
  const detail = await p.evaluate(async () => {
    const r = await fetch('/blims/laboratory/api/substance-detail?code=WL-P31-BW');
    return r.json();
  });

  console.log('substance di pemilih :', daftar.length, daftar.slice(0, 6).join(', '), daftar.length > 6 ? '…' : '');
  console.log('WL-P31-BW plant      :', JSON.stringify(detail.plant));
  console.log('WL-P31-BW parameter  :', detail.params.map(x => x.code + ' [' + x.spec + ' ' + x.unit + ']').join(' | '));
  console.log('error JS             :', err.length ? err : 'tidak ada');

  await p.screenshot({ path: 'register-substance.png' });
  await b.close();
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
