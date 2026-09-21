/* BLIMS Landing - hero carousel, roda Kebijakan Mutu, reveal, nav.
   Tanpa library eksternal. Menghormati prefers-reduced-motion. */
(function () {
    'use strict';

    var motionQuery = window.matchMedia ? window.matchMedia('(prefers-reduced-motion: reduce)') : null;
    var reduce = motionQuery ? motionQuery.matches : false;

    /* ================= NAVBAR ================= */
    var nav = document.getElementById('lpNav');
    function onScroll() {
        if (nav) nav.classList.toggle('solid', window.scrollY > 60);
    }
    window.addEventListener('scroll', onScroll, { passive: true });
    onScroll();

    var burger = document.getElementById('lpBurger');
    var menu = document.getElementById('lpMenu');
    if (burger && menu) {
        burger.addEventListener('click', function () {
            var open = menu.classList.toggle('open');
            burger.setAttribute('aria-expanded', open ? 'true' : 'false');
        });
        menu.addEventListener('click', function (e) {
            if (e.target.tagName === 'A') { menu.classList.remove('open'); burger.setAttribute('aria-expanded', 'false'); }
        });
    }

    /* ================= HERO CAROUSEL ================= */
    (function hero() {
        var root = document.getElementById('lpHero');
        if (!root) return;
        var slides = [].slice.call(root.querySelectorAll('.lp-slide'));
        var texts = [].slice.call(root.querySelectorAll('.lp-htxt'));
        var dotsWrap = document.getElementById('lpDots');
        if (slides.length < 2) return;

        var DELAY = 8500;              /* durasi bar terisi = durasi 1 slide */
        var i = 0, paused = false, timer = null;

        dotsWrap.style.setProperty('--lp-dur', (DELAY / 1000) + 's');

        /* tiap slide punya bar; bar aktif terisi, penuh -> ganti gambar */
        var dots = slides.map(function (_, n) {
            var b = document.createElement('button');
            b.type = 'button';
            b.setAttribute('role', 'tab');
            b.setAttribute('aria-label', 'Slide ' + (n + 1) + ' dari ' + slides.length);
            b.appendChild(document.createElement('i'));
            b.addEventListener('click', function () { go(n, true); });
            dotsWrap.appendChild(b);
            return b;
        });

        function paint() {
            slides.forEach(function (s2, n) {
                s2.classList.toggle('active', n === i);
                s2.classList.toggle('prev', n !== i);
                s2.setAttribute('aria-hidden', n === i ? 'false' : 'true');
            });
            texts.forEach(function (t, n) {
                t.classList.toggle('on', n === i);
                t.setAttribute('aria-hidden', n === i ? 'false' : 'true');
            });
            dots.forEach(function (d, n) {
                d.classList.toggle('done', n < i);
                d.setAttribute('aria-current', n === i ? 'true' : 'false');
                if (n !== i) d.classList.remove('on');
            });
            /* restart animasi bar slide aktif */
            var act = dots[i];
            act.classList.remove('on');
            void act.offsetWidth;      /* paksa reflow supaya animasi mulai dari 0 */
            act.classList.add('on');
        }

        var lastSlideTime = Date.now();
        function go(n, user) {
            var now = Date.now();
            if (!user && (now - lastSlideTime < 1500)) return; /* cegah looping cepat / flickering */
            lastSlideTime = now;
            i = (n + slides.length) % slides.length;
            paint();
            if (user) restart();
        }
        function next(user) { go(i + 1, user); }
        function prev(user) { go(i - 1, user); }

        /* bar penuh -> otomatis ganti gambar (abaikan jika prefers-reduced-motion aktif) */
        dots.forEach(function (d) {
            d.querySelector('i').addEventListener('animationend', function () {
                if (!paused && !reduce) next(false);
            });
        });

        function restart() {
            clearInterval(timer);
            if (reduce) return;
            timer = setInterval(function () { if (!paused && !reduce) next(false); }, DELAY + 400);
        }

        if (motionQuery && motionQuery.addEventListener) {
            motionQuery.addEventListener('change', function (e) {
                reduce = e.matches;
                restart();
            });
        }

        function setPaused(v) {
            paused = v;
            dotsWrap.classList.toggle('paused', v);   /* bar ikut berhenti */
        }

        var pb = document.getElementById('lpPrev'), nb = document.getElementById('lpNext');
        if (pb) pb.addEventListener('click', function () { prev(true); });
        if (nb) nb.addEventListener('click', function () { next(true); });

        /* Diminta: bar & slide TERUS berjalan walaupun cursor berada di area hero/login.
           Hanya berhenti saat tab tidak terlihat (hemat sumber daya, tidak terasa user). */

        root.addEventListener('keydown', function (e) {
            if (e.key === 'ArrowRight') { next(true); }
            else if (e.key === 'ArrowLeft') { prev(true); }
        });

        var x0 = null, y0 = null;
        root.addEventListener('touchstart', function (e) {
            x0 = e.touches[0].clientX; y0 = e.touches[0].clientY;
        }, { passive: true });
        root.addEventListener('touchend', function (e) {
            if (x0 === null) return;
            var dx = e.changedTouches[0].clientX - x0;
            var dy = e.changedTouches[0].clientY - y0;
            if (Math.abs(dx) > 45 && Math.abs(dx) > Math.abs(dy)) { dx < 0 ? next(true) : prev(true); }
            x0 = y0 = null;
        }, { passive: true });

        document.addEventListener('visibilitychange', function () { setPaused(document.hidden); });

        paint();
        restart();
    })();

    /* ================= VISI & MISI: cahaya mengikuti cursor ================= */
    (function glow() {
        var cards = [].slice.call(document.querySelectorAll('.lp-vmcard.glow'));
        if (!cards.length || reduce) return;
        cards.forEach(function (c) {
            function move(x, y) {
                var r = c.getBoundingClientRect();
                c.style.setProperty('--mx', ((x - r.left) / r.width * 100) + '%');
                c.style.setProperty('--my', ((y - r.top) / r.height * 100) + '%');
            }
            c.addEventListener('mousemove', function (e) { move(e.clientX, e.clientY); });
            c.addEventListener('mouseleave', function () {
                c.style.setProperty('--mx', '50%');
                c.style.setProperty('--my', '50%');
            });
            /* perangkat sentuh: cahaya muncul di tengah saat disentuh */
            c.addEventListener('touchstart', function () {
                c.style.setProperty('--mx', '50%');
                c.style.setProperty('--my', '40%');
            }, { passive: true });
        });
    })();

    /* ================= KEBIJAKAN MUTU - roda 5 segmen ================= */
    (function quality() {
        var wheel = document.getElementById('lpWheel');
        var panel = document.getElementById('lpQcBody');
        if (!wheel || !panel || !window.LP_QC) return;

        var data = window.LP_QC;
        var n = data.length, cur = 0;
        /* warna khas tiap kebijakan mutu */
        var COLORS = ['#0e9384', '#2563eb', '#d97706', '#7c3aed', '#16a34a'];
        function colOf(k) { return COLORS[k % COLORS.length]; }
        var NS = 'http://www.w3.org/2000/svg';
        var fit = [];   /* penyesuai ukuran label, dijalankan setelah svg masuk DOM */
        var SIZE = 400, C = SIZE / 2, R_OUT = 190, R_IN = 86, GAP = 0.008;
        var POP = 17;   /* jarak sembul segmen aktif (satuan viewBox) */

        function pt(r, a) { return [C + r * Math.cos(a), C + r * Math.sin(a)]; }

        function arc(idx) {
            var step = (Math.PI * 2) / n;
            var a0 = -Math.PI / 2 + idx * step + GAP;
            var a1 = -Math.PI / 2 + (idx + 1) * step - GAP;
            var p0 = pt(R_OUT, a0), p1 = pt(R_OUT, a1), p2 = pt(R_IN, a1), p3 = pt(R_IN, a0);
            var large = (a1 - a0) > Math.PI ? 1 : 0;
            return 'M' + p0 + 'A' + R_OUT + ',' + R_OUT + ' 0 ' + large + ' 1 ' + p1 +
                'L' + p2 + 'A' + R_IN + ',' + R_IN + ' 0 ' + large + ' 0 ' + p3 + 'Z';
        }

        var svg = document.createElementNS(NS, 'svg');
        svg.setAttribute('viewBox', '0 0 ' + SIZE + ' ' + SIZE);
        svg.setAttribute('role', 'tablist');
        svg.setAttribute('aria-label', 'Pilih Kebijakan Mutu');

        var segs = data.map(function (d, idx) {
            var g = document.createElementNS(NS, 'g');
            g.setAttribute('class', 'lp-seg');
            g.setAttribute('role', 'tab');
            g.setAttribute('tabindex', '0');
            g.setAttribute('aria-label', 'Kebijakan Mutu ' + (idx + 1));

            var p = document.createElementNS(NS, 'path');
            p.setAttribute('d', arc(idx));
            p.setAttribute('fill', colOf(idx));
            g.appendChild(p);

            /* label melingkar mengikuti busur segmen (bukan angka) */
            var step = (Math.PI * 2) / n;
            var a0 = -Math.PI / 2 + idx * step + GAP * 1.5;
            var a1 = -Math.PI / 2 + (idx + 1) * step - GAP * 1.5;
            var rTxt = (R_OUT + R_IN) / 2;
            var mid = (a0 + a1) / 2;
            /* segmen di paruh bawah: balik arah busur supaya teks tidak terbalik */
            var deg = ((mid * 180 / Math.PI) % 360 + 360) % 360;
            var flip = deg > 0 && deg < 180;
            var s0 = flip ? a1 : a0, s1 = flip ? a0 : a1;
            var q0 = pt(rTxt, s0), q1 = pt(rTxt, s1);
            var pid = 'lpArc' + idx;
            var tp = document.createElementNS(NS, 'path');
            tp.setAttribute('id', pid);
            tp.setAttribute('fill', 'none');
            tp.setAttribute('d', 'M' + q0 + 'A' + rTxt + ',' + rTxt + ' 0 0 ' + (flip ? 0 : 1) + ' ' + q1);
            svg.appendChild(tp);

            var t = document.createElementNS(NS, 'text');
            t.setAttribute('dy', flip ? -4 : 4);
            var tpath = document.createElementNS(NS, 'textPath');
            tpath.setAttributeNS('http://www.w3.org/1999/xlink', 'href', '#' + pid);
            tpath.setAttribute('href', '#' + pid);
            tpath.setAttribute('startOffset', '50%');
            tpath.setAttribute('text-anchor', 'middle');
            tpath.textContent = d.short || d.title;
            t.appendChild(tpath);
            g.appendChild(t);

            /* Auto-fit: simpan label + panjang busur yang tersedia untuknya.
               Ukuran final dihitung sekali untuk SEMUA label (lihat runFit). */
            fit.push({ t: t, avail: Math.abs(s1 - s0) * rTxt * 0.88 });

            /* arah sembul segmen ini = sudut tengahnya */
            g.__dx = Math.cos(mid) * POP;
            g.__dy = Math.sin(mid) * POP;

            g.addEventListener('mousedown', function (e) { e.preventDefault(); });  /* cegah fokus dari klik mouse */
            g.addEventListener('click', function () { show(idx); });
            g.addEventListener('keydown', function (e) {
                if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); show(idx); }
                else if (e.key === 'ArrowRight') { e.preventDefault(); show((cur + 1) % n, true); }
                else if (e.key === 'ArrowLeft') { e.preventDefault(); show((cur - 1 + n) % n, true); }
            });
            svg.appendChild(g);
            return g;
        });
        wheel.insertBefore(svg, wheel.firstChild);
        runFit();
        if (document.fonts && document.fonts.ready) document.fonts.ready.then(runFit);  /* ulang setelah font siap */
        window.addEventListener('resize', runFit, { passive: true });

        var dotsW = document.getElementById('lpQcDots');
        var dots = data.map(function (_, idx) {
            var b = document.createElement('button');
            b.type = 'button';
            b.setAttribute('aria-label', 'Kebijakan Mutu ' + (idx + 1));
            b.addEventListener('click', function () { show(idx); });
            dotsW.appendChild(b);
            return b;
        });

        /* Cari ukuran teks TERBESAR yang masih muat di semua segmen, lalu pakai
           ukuran yang sama untuk kelimanya supaya rapi dan tidak ada yang keluar.
           Panjang teks berbanding lurus dengan font-size, jadi ukuran maksimum
           tiap label = BASE * (panjang busur / panjang teks pada BASE). */
        var BASE = 15;        /* target; hanya diturunkan bila ada label yang tidak muat */
        var MIN = 6;
        function runFit() {
            if (!fit.length) return;
            try {
                fit.forEach(function (o) { o.t.style.fontSize = BASE + 'px'; });
                var size = BASE;
                fit.forEach(function (o) {
                    var len = o.t.getComputedTextLength();
                    if (len > 0) size = Math.min(size, BASE * o.avail / len);
                });
                size = Math.max(MIN, Math.min(BASE, size * 0.97));   /* 3% margin aman */
                fit.forEach(function (o) { o.t.style.fontSize = size + 'px'; });
            } catch (e) { /* biarkan ukuran dari CSS */ }
        }

        function show(idx, focus) {
            cur = (idx + n) % n;
            segs.forEach(function (g, k) {
                var on = k === cur;
                g.classList.toggle('on', on);
                g.setAttribute('aria-selected', on ? 'true' : 'false');
                /* aktif: bergeser keluar sepanjang sudut tengahnya + sedikit membesar */
                g.style.transform = on
                    ? 'translate(' + g.__dx.toFixed(2) + 'px, ' + g.__dy.toFixed(2) + 'px) scale(1.05)'
                    : 'translate(0px, 0px) scale(1)';
            });
            dots.forEach(function (d, k) { d.classList.toggle('on', k === cur); });
            /* angka di hub sengaja TETAP 5 - hanya warna aksen yang mengikuti */
            var qc = colOf(cur);
            wheel.style.setProperty('--qc', qc);
            var panelWrap = document.querySelector('.lp-qcpanel');
            if (panelWrap) panelWrap.style.setProperty('--qc', qc);
            if (focus) segs[cur].focus();

            panel.classList.add('out');
            setTimeout(function () {
                panel.querySelector('.num').textContent = 'Kebijakan Mutu ' + (cur + 1);
                panel.querySelector('h3').textContent = data[cur].title;
                panel.querySelector('p').textContent = data[cur].body;
                panel.classList.remove('out');
            }, reduce ? 0 : 260);
        }

        var qp = document.getElementById('lpQcPrev'), qn = document.getElementById('lpQcNext');
        if (qp) qp.addEventListener('click', function () { show(cur - 1); });
        if (qn) qn.addEventListener('click', function () { show(cur + 1); });

        show(0);
    })();

    /* ================= REVEAL dua arah (masuk & keluar viewport) =================
       Elemen beranimasi masuk saat memasuki layar DAN beranimasi keluar saat
       meninggalkan layar, mengikuti arah scroll (atas/bawah). */
    (function reveal() {
        /* Selector yang otomatis ikut animasi - tidak perlu menandai satu-satu di HTML.
           Hero (#lpHero) sengaja dikecualikan: punya animasi carousel sendiri
           dan kartu login harus selalu terlihat. */
        var AUTO = [
            '.lp-head', '.lp-about > div', '.lp-figure', '.lp-pill',
            '.lp-vmcard', '.lp-wheel', '.lp-qcpanel', '.lp-lab',
            '.lp-ncard', '.lp-rcard', '.lp-repleft', '.lp-rstat', '.lp-nmore',
            '.lp-contact', '.lp-cintro', '.lp-citem', '.lp-cformwrap', '.lp-cinfo',
            '.lp-cta', '.lp-foot-grid > div', '.lp-repnote'
        ].join(',');

        [].slice.call(document.querySelectorAll(AUTO)).forEach(function (e) {
            if (e.closest('#lpHero')) return;          /* jangan sentuh area hero+login */
            e.classList.add('rv');
        });

        var els = [].slice.call(document.querySelectorAll('.rv'));
        if (!els.length) return;

        if (reduce || !('IntersectionObserver' in window)) {
            els.forEach(function (e) { e.classList.add('in'); });
            return;
        }

        /* jeda berurutan (stagger) untuk elemen sejenis yang bersebelahan */
        els.forEach(function (e) {
            if (/\bd[1-5]\b/.test(e.className)) return;       /* delay manual dari HTML dihormati */
            var sibs = e.parentNode ? [].slice.call(e.parentNode.children).filter(function (c) {
                return c.classList && c.classList.contains('rv');
            }) : [];
            var i = sibs.indexOf(e);
            if (i > 0) e.style.transitionDelay = Math.min(i, 6) * 80 + 'ms';
        });

        function mark(el) {
            /* posisi elemen relatif viewport menentukan arah animasi keluar */
            var r = el.getBoundingClientRect();
            var above = r.top + r.height / 2 < window.innerHeight / 2;
            el.classList.toggle('above', above);
        }

        /* threshold 0 (bukan sekian persen) supaya elemen tinggi - misalnya kartu
           Fasilitas Lab - tidak pernah tersangkut tak terlihat saat hanya sebagian
           masuk layar. rootMargin bawah menunda sedikit agar animasi tetap terasa. */
        var io = new IntersectionObserver(function (entries) {
            entries.forEach(function (en) {
                if (en.isIntersecting) {
                    en.target.classList.add('in');
                } else {
                    mark(en.target);                    /* set arah dulu, baru sembunyikan */
                    en.target.classList.remove('in');
                }
            });
        }, { threshold: 0, rootMargin: '0px 0px -12% 0px' });

        els.forEach(function (e) { mark(e); io.observe(e); });
    })();

    /* ================= SOROTAN & KEMIRINGAN MENGIKUTI CURSOR PADA KARTU ================= */
    (function cardSpotlight() {
        if (reduce) return;
        if (window.matchMedia && window.matchMedia('(hover: none)').matches) return;

        /* .lp-vmcard & .lp-lab sengaja dikecualikan: keduanya sudah punya
           penanganan cursor sendiri di blok Visi-Misi di atas. */
        var SEL = '.lp-ncard, .lp-rcard, .lp-citem, .lp-qcpanel,'
                + '.lp-cformwrap, .lp-figure, .lp-hero-stats > div, .lp-rstat';
        var raf = null, pending = [];

        function paint() {
            raf = null;
            pending.forEach(function (p) {
                p.el.style.setProperty('--mx', p.x + '%');
                p.el.style.setProperty('--my', p.y + '%');
                p.el.style.setProperty('--tx', p.tx.toFixed(2) + 'deg');
                p.el.style.setProperty('--ty', p.ty.toFixed(2) + 'deg');
            });
            pending = [];
        }

        document.addEventListener('mousemove', function (ev) {
            var el = ev.target.closest ? ev.target.closest(SEL) : null;
            if (!el) return;
            var r = el.getBoundingClientRect();
            var px = (ev.clientX - r.left) / r.width;
            var py = (ev.clientY - r.top) / r.height;
            pending = [{
                el: el, x: (px * 100).toFixed(1), y: (py * 100).toFixed(1),
                ty: (px - 0.5) * 6,        /* putar sumbu Y mengikuti posisi X */
                tx: (0.5 - py) * 6
            }];
            el.classList.add('hot');
            if (!raf) raf = requestAnimationFrame(paint);
        }, { passive: true });

        document.addEventListener('mouseout', function (ev) {
            var el = ev.target.closest ? ev.target.closest(SEL) : null;
            if (el && !el.contains(ev.relatedTarget)) {
                el.classList.remove('hot');
                el.style.setProperty('--tx', '0deg');
                el.style.setProperty('--ty', '0deg');
            }
        }, { passive: true });
    })();

    /* ================= BAR PROGRES SCROLL ================= */
    (function scrollProgress() {
        var bar = document.createElement('div');
        bar.className = 'lp-progress';
        bar.setAttribute('aria-hidden', 'true');
        document.body.appendChild(bar);
        var raf = null;
        function paint() {
            raf = null;
            var h = document.documentElement.scrollHeight - window.innerHeight;
            bar.style.transform = 'scaleX(' + (h > 0 ? Math.min(1, window.scrollY / h) : 0) + ')';
        }
        window.addEventListener('scroll', function () {
            if (!raf) raf = requestAnimationFrame(paint);
        }, { passive: true });
        paint();
    })();

    /* ================= CAHAYA MENGIKUTI CURSOR (selalu aktif) ================= */
    (function cursorGlow() {
        if (reduce) return;
        if (window.matchMedia && window.matchMedia('(hover: none)').matches) return;  /* layar sentuh: lewati */

        var el = document.createElement('div');
        el.className = 'lp-cursorglow';
        el.setAttribute('aria-hidden', 'true');
        document.body.appendChild(el);

        var x = 0, y = 0, raf = null;
        function paint() {
            raf = null;
            el.style.setProperty('--cx', x + 'px');
            el.style.setProperty('--cy', y + 'px');
        }
        document.addEventListener('mousemove', function (e) {
            x = e.clientX; y = e.clientY;
            if (!el.classList.contains('on')) el.classList.add('on');
            if (!raf) raf = requestAnimationFrame(paint);   /* halus, tidak membebani scroll */
        }, { passive: true });

        document.addEventListener('mouseleave', function () { el.classList.remove('on'); });
        document.addEventListener('mouseenter', function () { el.classList.add('on'); });
    })();

    /* ================= Annual Report: "Lihat Semua Laporan" ================= */
    (function reportsShowMore() {
        var wrap = document.getElementById('lpReports');
        var btn = document.getElementById('lpReportsMore');
        if (!wrap || !btn) return;
        var collapsedLabel = btn.textContent;
        btn.addEventListener('click', function () {
            var expanded = wrap.classList.toggle('expanded');
            btn.textContent = expanded ? 'Sembunyikan Laporan Lama' : collapsedLabel;
        });
    })();

    /* ================= toggle password ================= */
    var eye = document.getElementById('lpEye');
    if (eye) {
        eye.addEventListener('click', function () {
            var inp = document.getElementById('lpPass');
            var show = inp.type === 'password';
            inp.type = show ? 'text' : 'password';
            eye.setAttribute('aria-label', show ? 'Sembunyikan password' : 'Tampilkan password');
        });
    }
})();
