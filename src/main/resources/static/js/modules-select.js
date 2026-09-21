/* Module Selection carousel
   Kartu aktif di tengah & membesar. Drag/tahan 1:1 mengikuti kursor, lempar (flick)
   berbasis kecepatan, dukungan wheel/trackpad, keyboard, dots, prev/next. */
(function () {
    'use strict';
    var track = document.getElementById('msTrack');
    var stage = document.getElementById('msStage');
    if (!track || !stage) return;

    var cards = [].slice.call(track.querySelectorAll('.ms-card'));
    if (!cards.length) return;
    var dotsWrap = document.getElementById('msDots');
    var cur = 0, baseX = 0;

    /* lebar satu kartu termasuk margin - dibaca dari layout aktual */
    function step(i) {
        var c = cards[i] || cards[0];
        var cs = getComputedStyle(c);
        return c.offsetWidth + (parseFloat(cs.marginLeft) || 0) + (parseFloat(cs.marginRight) || 0);
    }
    function offsetFor(i) {
        var c = cards[i];
        var cs = getComputedStyle(c);
        var ml = parseFloat(cs.marginLeft) || 0, mr = parseFloat(cs.marginRight) || 0;
        var cw = c.offsetWidth + ml + mr;
        return stage.offsetWidth / 2 - c.offsetWidth / 2 - (i * cw) - ml;
    }
    function draw(x) { track.style.transform = 'translateX(' + x + 'px)'; }
    function ease() { track.style.transition = 'transform .6s cubic-bezier(.22,.61,.25,1)'; }
    function nofx() { track.style.transition = 'none'; }

    var dots = cards.map(function (c, i) {
        var b = document.createElement('button');
        b.type = 'button';
        b.setAttribute('role', 'tab');
        b.setAttribute('aria-label', c.getAttribute('data-name') || ('Modul ' + (i + 1)));
        b.addEventListener('click', function () { go(i); });
        dotsWrap.appendChild(b);
        return b;
    });

    /* ingat kartu terakhir supaya saat kembali dari modul posisi tak ter-reset */
    var KEY = 'blimsModSelIdx';
    function store() { try { localStorage.setItem(KEY, String(cur)); } catch (_) {} }
    function restore() {
        try { var v = parseInt(localStorage.getItem(KEY), 10);
            return (v >= 0 && v < cards.length) ? v : 0; } catch (_) { return 0; }
    }

    function go(i, instant) {
        cur = Math.max(0, Math.min(cards.length - 1, i));
        cards.forEach(function (c, n) {
            var on = n === cur;
            c.classList.toggle('on', on);
            c.setAttribute('tabindex', on ? '0' : '-1');
            c.setAttribute('aria-hidden', on ? 'false' : 'true');
        });
        dots.forEach(function (d, n) {
            d.classList.toggle('on', n === cur);
            d.setAttribute('aria-selected', n === cur ? 'true' : 'false');
        });
        baseX = offsetFor(cur);
        if (instant) nofx(); else ease();
        draw(baseX);
        store();
    }

    document.getElementById('msPrev').addEventListener('click', function () { go(cur - 1); });
    document.getElementById('msNext').addEventListener('click', function () { go(cur + 1); });

    /* ---------- drag 1:1 (pointer: mouse + sentuh + pen) ----------
       Capture pointer HANYA setelah geser melewati ambang, supaya klik biasa
       tetap sampai ke <a> kartu (kalau di-capture sejak pointerdown, event click
       teralih ke stage sehingga modul tak pernah terbuka). */
    var THRESH = 5;
    var down = false, dragging = false, justDragged = false;
    var startX = 0, delta = 0, lastX = 0, lastT = 0, vel = 0, pid = null;

    function press(e) {
        if (e.pointerType === 'mouse' && e.button !== 0) return;
        justDragged = false;          /* gesture baru -> jangan warisi suppress dari drag lama */
        down = true; dragging = false; delta = 0; vel = 0;
        startX = lastX = e.clientX; lastT = e.timeStamp;
        pid = e.pointerId;
    }
    function drag(e) {
        if (!down) return;
        delta = e.clientX - startX;
        if (!dragging) {
            if (Math.abs(delta) < THRESH) return;   /* belum dianggap drag */
            dragging = true;
            stage.classList.add('drag');
            nofx();
            if (pid != null && stage.setPointerCapture) { try { stage.setPointerCapture(pid); } catch (_) {} }
        }
        var dt = e.timeStamp - lastT;
        if (dt > 0) vel = 0.8 * vel + 0.2 * ((e.clientX - lastX) / dt); /* px per ms */
        lastX = e.clientX; lastT = e.timeStamp;
        draw(baseX + delta);
    }
    function release() {
        if (!down) return;
        down = false;
        if (pid != null && stage.releasePointerCapture) { try { stage.releasePointerCapture(pid); } catch (_) {} }
        if (!dragging) { justDragged = false; return; }   /* klik biasa -> biarkan navigasi */
        stage.classList.remove('drag');
        dragging = false;
        justDragged = true;
        var s = step(cur) || 1;
        var projected = delta + vel * 140;            /* lemparan berdasar kecepatan */
        var move = Math.round(-projected / s);
        if (move === 0 && Math.abs(delta) > s * 0.26) move = delta < 0 ? 1 : -1;
        go(cur + move);
    }
    stage.addEventListener('pointerdown', press);
    stage.addEventListener('pointermove', drag);
    stage.addEventListener('pointerup', release);
    stage.addEventListener('pointercancel', release);
    /* matikan drag-native (gambar/tautan) supaya gesture geser tidak dibajak browser */
    stage.addEventListener('dragstart', function (e) { e.preventDefault(); });

    /* jangan buka tautan bila baru saja men-drag (sekali pakai) */
    cards.forEach(function (c) {
        c.addEventListener('click', function (e) {
            if (justDragged) { e.preventDefault(); e.stopPropagation(); justDragged = false; }
        }, true);
    });
    /* klik kartu non-aktif -> fokuskan; kartu aktif terkunci -> toast; aktif tersedia -> buka */
    cards.forEach(function (c, i) {
        c.addEventListener('click', function (e) {
            if (i !== cur) { e.preventDefault(); go(i); return; }
            if (c.getAttribute('data-available') !== 'true') { e.preventDefault(); toast(c.getAttribute('data-name')); }
        });
    });

    /* wheel / trackpad -> geser (throttle) */
    var wlock = false;
    stage.addEventListener('wheel', function (e) {
        var d = Math.abs(e.deltaX) > Math.abs(e.deltaY) ? e.deltaX : e.deltaY;
        if (Math.abs(d) < 4) return;
        e.preventDefault();
        if (wlock) return;
        wlock = true;
        go(cur + (d > 0 ? 1 : -1));
        setTimeout(function () { wlock = false; }, 420);
    }, { passive: false });

    /* keyboard navigasi panah kiri & kanan serta Enter untuk membuka modul */
    stage.setAttribute('tabindex', '0');
    window.addEventListener('keydown', function (e) {
        var tag = (e.target && e.target.tagName) ? e.target.tagName.toLowerCase() : '';
        if (tag === 'input' || tag === 'textarea' || tag === 'select' || (e.target && e.target.isContentEditable)) return;

        if (e.key === 'ArrowRight' || e.key === 'Right') {
            e.preventDefault();
            go(cur + 1);
        } else if (e.key === 'ArrowLeft' || e.key === 'Left') {
            e.preventDefault();
            go(cur - 1);
        } else if (e.key === 'Home') {
            e.preventDefault();
            go(0);
        } else if (e.key === 'End') {
            e.preventDefault();
            go(cards.length - 1);
        } else if (e.key === 'Enter' || e.keyCode === 13) {
            if (e.target && e.target.tagName && e.target.tagName.toLowerCase() === 'button') return;

            var activeCard = cards[cur];
            if (!activeCard) return;
            e.preventDefault();
            if (activeCard.getAttribute('data-available') === 'true') {
                var targetHref = activeCard.getAttribute('href');
                if (targetHref && !targetHref.startsWith('javascript:')) {
                    window.location.href = activeCard.href;
                } else {
                    activeCard.click();
                }
            } else {
                toast(activeCard.getAttribute('data-name'));
            }
        }
    });

    /* toast modul belum tersedia */
    var toastEl = document.getElementById('msToast');
    var toastTxt = document.getElementById('msToastTxt');
    var tt = null;
    function toast(name) {
        toastTxt.textContent = 'Modul "' + name + '" masih dalam tahap pengembangan dan belum dapat dibuka.';
        toastEl.classList.add('show');
        clearTimeout(tt);
        tt = setTimeout(function () { toastEl.classList.remove('show'); }, 3800);
    }

    /* ---------- sorotan mengikuti cursor (pola sama seperti kartu News landing page) ---------- */
    (function cardGlow() {
        var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        if (reduce) return;
        if (window.matchMedia && window.matchMedia('(hover: none)').matches) return;
        cards.forEach(function (c) {
            c.addEventListener('mousemove', function (e) {
                var r = c.getBoundingClientRect();
                var px = (e.clientX - r.left) / r.width;
                var py = (e.clientY - r.top) / r.height;
                c.style.setProperty('--mx', (px * 100) + '%');
                c.style.setProperty('--my', (py * 100) + '%');
                /* tilt sama seperti kartu News (--tx/--ty) -- hanya berdampak visual pada
                   kartu yang sedang aktif/besar (.on), lihat aturan .ms-card.on.hot di CSS */
                c.style.setProperty('--mtx', ((0.5 - py) * 6).toFixed(2) + 'deg');
                c.style.setProperty('--mty', ((px - 0.5) * 6).toFixed(2) + 'deg');
                c.classList.add('hot');
            });
            c.addEventListener('mouseleave', function () { c.classList.remove('hot'); });
        });
    })();

    var rt = null;
    window.addEventListener('resize', function () {
        clearTimeout(rt);
        rt = setTimeout(function () { baseX = offsetFor(cur); nofx(); draw(baseX); }, 120);
    });
    /* posisi ulang setelah gambar termuat agar center presisi */
    window.addEventListener('load', function () { baseX = offsetFor(cur); nofx(); draw(baseX); });

    go(restore(), true);   /* mulai dari kartu terakhir yang dipilih */
})();
