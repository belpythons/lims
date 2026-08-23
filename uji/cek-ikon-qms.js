const puppeteer = require('puppeteer-core');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
(async () => {
    const b = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox']
    });
    const p = await b.newPage();
    await p.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await p.type('input[name="username"]', process.env.BLIMS_USER || 'admin');
    await p.type('input[name="password"]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([p.waitForNavigation({ waitUntil: 'networkidle2' }), p.click('button[type="submit"]')]);
    await p.goto(BASE + '/qms', { waitUntil: 'networkidle2' });
    await new Promise(r => setTimeout(r, 1200));
    console.log(JSON.stringify(await p.evaluate(() =>
        [...document.querySelectorAll('.material-icons')].filter(e => !e.querySelector('svg')).map(e => ({
            nama: e.textContent.trim(),
            punyaDataXi: e.hasAttribute('data-xi'),
            induk: e.parentElement ? e.parentElement.className : '',
            terlihat: !!e.offsetParent
        }))), null, 1));
    await b.close();
})();
