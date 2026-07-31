/* MODULE SELECTION -- latar "Neural Noise" WebGL (gaya OpenBackgrounds), palet
   disesuaikan tema halaman (hijau gelap/teal/cyan lembut). Permintaan client
   31 Jul 2026: harus halus, tidak terlalu terang, tidak mengganggu keterbacaan
   judul/card, responsif, dan RINGAN (tidak boleh lag/patah-patah).

   Strategi ringan:
   - noise fbm 3 oktaf saja (bukan 5+), domain-warp sederhana.
   - buffer gambar di-render pada resolusi internal DIKECILKAN (~0.6x), lalu
     dibesarkan lewat CSS -- shader per-piksel jadi jauh lebih murah, dan hasil
     yang sedikit lembut justru cocok untuk noise (tidak terlihat pecah).
   - devicePixelRatio DIBATASI supaya layar HiDPI tidak melipatgandakan beban.
   - dijeda total saat tab disembunyikan (visibilitychange) & saat WebGL
     context loss -- tidak menghabiskan GPU/baterai di background.
   - prefers-reduced-motion & WebGL tidak tersedia => fallback statis (CSS
     gradient, kelas .fallback pada canvas -- tanpa render loop sama sekali). */
(function () {
    var canvas = document.getElementById('msNoiseCanvas');
    if (!canvas) return;

    var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduce) { canvas.classList.add('fallback'); return; }

    var gl = canvas.getContext('webgl', { antialias: false, alpha: true, depth: false, stencil: false, powerPreference: 'low-power' })
        || canvas.getContext('experimental-webgl', { antialias: false, alpha: true, depth: false, stencil: false });
    if (!gl) { canvas.classList.add('fallback'); return; }

    var VS = 'attribute vec2 a_pos;\n' +
        'void main() { gl_Position = vec4(a_pos, 0.0, 1.0); }';

    /* noise simplex 2D (Ashima/Stefan Gustavson, ringkas & baku dipakai luas) +
       fbm 3 oktaf + domain warp tipis + palet hijau gelap -> teal -> cyan lembut. */
    var FS = [
        'precision mediump float;',
        'uniform vec2 u_res;',
        'uniform float u_time;',
        '',
        'vec3 mod289(vec3 x){return x-floor(x*(1.0/289.0))*289.0;}',
        'vec2 mod289(vec2 x){return x-floor(x*(1.0/289.0))*289.0;}',
        'vec3 permute(vec3 x){return mod289(((x*34.0)+1.0)*x);}',
        'float snoise(vec2 v){',
        '  const vec4 C=vec4(0.211324865405187,0.366025403784439,-0.577350269189626,0.024390243902439);',
        '  vec2 i=floor(v+dot(v,C.yy));',
        '  vec2 x0=v-i+dot(i,C.xx);',
        '  vec2 i1=(x0.x>x0.y)?vec2(1.0,0.0):vec2(0.0,1.0);',
        '  vec4 x12=x0.xyxy+C.xxzz; x12.xy-=i1;',
        '  i=mod289(i);',
        '  vec3 p=permute(permute(i.y+vec3(0.0,i1.y,1.0))+i.x+vec3(0.0,i1.x,1.0));',
        '  vec3 m=max(0.5-vec3(dot(x0,x0),dot(x12.xy,x12.xy),dot(x12.zw,x12.zw)),0.0);',
        '  m=m*m; m=m*m;',
        '  vec3 x=2.0*fract(p*C.www)-1.0;',
        '  vec3 h=abs(x)-0.5;',
        '  vec3 ox=floor(x+0.5);',
        '  vec3 a0=x-ox;',
        '  m*=1.79284291400159-0.85373472095314*(a0*a0+h*h);',
        '  vec3 g; g.x=a0.x*x0.x+h.x*x0.y; g.yz=a0.yz*x12.xz+h.yz*x12.yw;',
        '  return 130.0*dot(m,g);',
        '}',
        'float fbm(vec2 p){',
        '  float v=0.0, a=0.5;',
        '  for(int i=0;i<3;i++){ v+=a*snoise(p); p*=2.02; a*=0.55; }',
        '  return v;',
        '}',
        'void main(){',
        '  vec2 uv=gl_FragCoord.xy/u_res;',
        '  float asp=u_res.x/u_res.y;',
        '  vec2 p=vec2((uv.x-0.5)*asp, uv.y-0.5)*1.5;',
        '  float t=u_time;',
        /* domain warp lebih dalam -- alur mengalir besar & anggun ala sutra/marmer,
           bukan noise kecil-kecil yang ramai (kesan lebih "mewah") */
        '  vec2 warp=vec2(fbm(p+vec2(0.0,t*0.6)), fbm(p+vec2(5.2,t*0.5)))*0.75;',
        '  float n=fbm(p*1.0+warp+vec2(t*0.12,-t*0.09));',
        '  n=n*0.5+0.5;',
        /* palet lebih kontras/dalam: hijau nyaris hitam -> hijau -> teal jenuh ->
           cyan -> kilau cyan-putih tipis di puncak noise saja (efek "sheen" mewah,
           bukan wash rata) */
        '  vec3 cDark=vec3(0.010,0.032,0.027);',
        '  vec3 cGreen=vec3(0.035,0.110,0.093);',
        '  vec3 cTeal=vec3(0.047,0.322,0.290);',
        '  vec3 cCyan=vec3(0.145,0.560,0.505);',
        '  vec3 cGlow=vec3(0.56,0.95,0.88);',
        '  vec3 col=mix(cDark,cGreen,smoothstep(0.12,0.50,n));',
        '  col=mix(col,cTeal,smoothstep(0.42,0.72,n));',
        '  col=mix(col,cCyan,smoothstep(0.68,0.90,n));',
        '  float hot=smoothstep(0.87,0.99,n);',
        '  col=mix(col,cGlow,hot*0.8);',
        /* kilau halus (fine sparkle) -- hanya muncul di zona terang, bukan di seluruh
           kanvas, supaya area gelap tetap bersih */
        '  float sparkle=snoise(p*7.0+t*0.35)*0.05*hot;',
        '  col+=sparkle*vec3(0.4,0.95,0.85);',
        /* vignette -- pusat/atas (area judul & card) lebih gelap supaya kontras teks terjaga */
        '  float vig=smoothstep(1.05,0.25,length((uv-vec2(0.5,0.38))*vec2(asp,1.0)));',
        '  col*=mix(0.72,1.0,vig);',
        '  gl_FragColor=vec4(col,1.0);',
        '}'
    ].join('\n');

    function compile(type, src) {
        var s = gl.createShader(type);
        gl.shaderSource(s, src);
        gl.compileShader(s);
        if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) { gl.deleteShader(s); return null; }
        return s;
    }
    var vs = compile(gl.VERTEX_SHADER, VS);
    var fs = compile(gl.FRAGMENT_SHADER, FS);
    if (!vs || !fs) { canvas.classList.add('fallback'); return; }

    var prog = gl.createProgram();
    gl.attachShader(prog, vs);
    gl.attachShader(prog, fs);
    gl.linkProgram(prog);
    if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) { canvas.classList.add('fallback'); return; }
    gl.useProgram(prog);

    var buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    var posLoc = gl.getAttribLocation(prog, 'a_pos');
    gl.enableVertexAttribArray(posLoc);
    gl.vertexAttribPointer(posLoc, 2, gl.FLOAT, false, 0, 0);

    var resLoc = gl.getUniformLocation(prog, 'u_res');
    var timeLoc = gl.getUniformLocation(prog, 'u_time');

    var RENDER_SCALE = 0.6; /* resolusi internal ~60% dari ukuran tampil -- inti dari "ringan" */
    var dpr = Math.min(window.devicePixelRatio || 1, 1.5);

    function resize() {
        var w = Math.max(1, Math.round(canvas.clientWidth * dpr * RENDER_SCALE));
        var h = Math.max(1, Math.round(canvas.clientHeight * dpr * RENDER_SCALE));
        if (canvas.width !== w || canvas.height !== h) {
            canvas.width = w; canvas.height = h;
            gl.viewport(0, 0, w, h);
        }
    }
    var resizeTimer = null;
    window.addEventListener('resize', function () {
        clearTimeout(resizeTimer);
        resizeTimer = setTimeout(resize, 200);
    });
    resize();

    var start = null, running = true, rafId = null;

    function frame(ts) {
        if (!running) { rafId = null; return; }
        if (!start) start = ts;
        var t = (ts - start) / 1000;
        gl.uniform2f(resLoc, canvas.width, canvas.height);
        gl.uniform1f(timeLoc, t * 0.09); /* evolusi lambat -- "halus", tidak mengalihkan perhatian */
        gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
        rafId = requestAnimationFrame(frame);
    }
    rafId = requestAnimationFrame(frame);

    document.addEventListener('visibilitychange', function () {
        running = !document.hidden;
        if (running && !rafId) rafId = requestAnimationFrame(frame);
    });

    canvas.addEventListener('webglcontextlost', function (e) {
        e.preventDefault();
        running = false;
        canvas.classList.add('fallback');
    }, false);
})();
