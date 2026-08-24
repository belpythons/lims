/*
 * Memeriksa kenapa Approval terasa "tidak bisa menyetujui".
 * HANYA MEMBACA — tidak menekan Setujui, tidak menekan Kembalikan.
 * Aman dijalankan di 8103.
 */
const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';

(async () => {
    const b = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const p = await b.newPage();
    await p.setViewport({ width: 1600, height: 1100 });

    await p.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await p.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await p.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        p.waitForNavigation({ waitUntil: 'networkidle2' }),
        p.click('button[type=submit], input[type=submit]'),
    ]);

    await p.goto(BASE + '/laboratory/approval', { waitUntil: 'networkidle2' });

    const hasil = await p.evaluate(() => {
        const tombol = [...document.querySelectorAll('button, a')]
            .map(e => e.textContent.replace(/\s+/g, ' ').trim())
            .filter(t => t && t.length < 40);
        const blok = document.querySelector('.ap-blok');
        const note = document.querySelector('.ap-note');
        const baris = [...document.querySelectorAll('table.xl-table tbody tr')]
            .map(tr => [...tr.querySelectorAll('td')].slice(0, 4)
                .map(td => td.textContent.replace(/\s+/g, ' ').trim()).join(' | '));
        return {
            jumlahBarisSample: baris.length,
            baris: baris.slice(0, 6),
            adaTombolLepas: !!document.querySelector('.ap-lepas'),
            pesanBlok: blok ? blok.textContent.replace(/\s+/g, ' ').trim() : null,
            catatanRoster: note ? note.textContent.replace(/\s+/g, ' ').trim().slice(0, 120) : null,
            tombolTerlihat: tombol.filter(t => /Setujui|Kembalikan|Report|Results|Reporting|progres/i.test(t)),
            selectedId: (document.querySelector('.xl-actions') || {}).dataset
                ? document.querySelector('.xl-actions').dataset.selected : null,
        };
    });

    console.log(JSON.stringify(hasil, null, 2));
    await b.close();
})().catch(e => { console.error('GAGAL:', e.message); process.exit(1); });
