/*
 * Penjaga: uji yang MENGUBAH DATA hanya boleh menyentuh instance lokal.
 *
 * Instance 8103 berisi data client asli. Satu variabel lingkungan yang
 * tertinggal di shell — BLIMS_BASE dari sesi sebelumnya — sudah cukup untuk
 * mengarahkan uji yang menulis ke sana. Yang menahan itu tidak boleh ingatan
 * orang yang mengetik perintah; harus skripnya sendiri.
 *
 * Kenapa satu berkas, bukan disalin ke tiap skrip: sebelum ini penjaganya
 * ditulis ulang di beberapa tempat dengan kata-kata masing-masing, dan
 * sebagian skrip yang menulis TIDAK KEBAGIAN sama sekali — cek-gc,
 * cek-impor-rangkap, cek-jadwal, cek-peran, cek-tab-result-entry semuanya
 * memanggil jalur tulis tanpa satu pun pemeriksaan host. Salinan yang
 * tersebar persis begitu cara gagalnya: yang baru dibuat lupa ikut dijaga.
 *
 * Dipakai:
 *   const hanyaLokal = require('./hanya-lokal');
 *   hanyaLokal(BASE, 'uji ini mendaftarkan sample baru');
 *
 * Keluar dengan kode 2 (bukan 1) supaya "dihentikan penjaga" bisa dibedakan
 * dari "ujinya gagal" waktu dijalankan berurutan dari skrip lain.
 */
'use strict';

const POLA_LOKAL = /^https?:\/\/(localhost|127\.0\.0\.1)([:/]|$)/i;

/**
 * @param {string} base   nilai BLIMS_BASE yang dipakai skrip pemanggil
 * @param {string} sebab  kalimat singkat: uji ini mengubah APA
 */
module.exports = function hanyaLokal(base, sebab) {
    /* Dicocokkan ke AWAL URL, bukan sekadar "mengandung localhost". Host
       semacam http://10.10.1.187/?x=localhost akan lolos pemeriksaan
       "mengandung", dan penjaga yang bisa dikelabui alamat lebih buruk
       daripada tidak ada penjaga: ia menimbulkan rasa aman. */
    if (POLA_LOKAL.test(String(base || ''))) {
        return;
    }
    console.log('DIHENTIKAN: ' + sebab + ',');
    console.log('            jadi hanya boleh dijalankan terhadap instance lokal.');
    console.log('            BLIMS_BASE = ' + base);
    process.exit(2);
};

module.exports.lokal = (base) => POLA_LOKAL.test(String(base || ''));
