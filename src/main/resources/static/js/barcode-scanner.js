// Barcode Scanner using QuaggaJS
let scannerActive = false;

function startScanner() {
    if (scannerActive) return;

    const container = document.getElementById('scannerContainer');
    container.style.display = 'block';
    document.getElementById('scanner').innerHTML = '';

    // Pustaka QuaggaJS tidak dibundel dalam aplikasi ini (B-LIMS dijalankan
    // tanpa akses CDN). Tanpa penjagaan ini tombol scan hanya melempar
    // "Quagga is not defined" di console tanpa umpan balik ke pengguna.
    if (typeof Quagga === 'undefined') {
        document.getElementById('scanner').innerHTML =
            '<div class="alert alert-warning mb-0">' +
            '<i class="bi bi-camera-video-off"></i> ' +
            'Pemindaian kamera belum tersedia: pustaka QuaggaJS belum dipasang. ' +
            'Silakan ketik barcode secara manual pada kolom di atas.' +
            '</div>';
        return;
    }

    Quagga.init({
        inputStream: {
            name: "Live",
            type: "LiveStream",
            target: document.querySelector('#scanner'),
            constraints: {
                facingMode: "environment",
                width: { ideal: 640 },
                height: { ideal: 480 }
            }
        },
        decoder: {
            readers: [
                "code_128_reader",
                "ean_reader",
                "ean_8_reader",
                "code_39_reader",
                "code_39_vin_reader",
                "codabar_reader",
                "upc_reader",
                "upc_e_reader",
                "i2of5_reader"
            ]
        },
        locate: true,
        numOfWorkers: navigator.hardwareConcurrency || 4
    }, function(err) {
        if (err) {
            console.error("Quagga init error:", err);
            document.getElementById('scanner').innerHTML =
                '<div class="alert alert-warning">Kamera tidak tersedia. Silakan ketik barcode manual.</div>';
            return;
        }
        Quagga.start();
        scannerActive = true;
    });

    Quagga.onDetected(function(result) {
        if (result && result.codeResult && result.codeResult.code) {
            const barcode = result.codeResult.code;
            document.getElementById('barcodeInput').value = barcode;
            document.getElementById('barcodeInput').dispatchEvent(new Event('input'));

            // Play beep sound
            const audioCtx = new (window.AudioContext || window.webkitAudioContext)();
            const oscillator = audioCtx.createOscillator();
            const gainNode = audioCtx.createGain();
            oscillator.connect(gainNode);
            gainNode.connect(audioCtx.destination);
            oscillator.frequency.value = 800;
            oscillator.type = 'square';
            gainNode.gain.value = 0.1;
            oscillator.start();
            setTimeout(function() { oscillator.stop(); }, 150);

            // Stop scanner after successful scan
            stopScanner();
        }
    });
}

function stopScanner() {
    if (scannerActive) {
        Quagga.stop();
        scannerActive = false;
    }
    document.getElementById('scannerContainer').style.display = 'none';
    document.getElementById('scanner').innerHTML = '';
}
