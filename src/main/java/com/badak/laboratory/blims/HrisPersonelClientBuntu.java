package com.badak.laboratory.blims;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Implementasi buntu {@link HrisPersonelClient}: dipakai selama sambungan HRIS
 * belum disepakati.
 *
 * <p>Ia tidak pernah menghubungi apa pun dan selalu melaporkan bahwa HRIS belum
 * tersedia, sehingga tombol "Update from HRIS" memberi pesan yang jelas alih-alih
 * menggantung atau melempar galat. Begitu klien sungguhan dibuat, kelas ini
 * tinggal dilewati -- ia mundur sendiri kalau ada bean {@code @Primary} lain.
 *
 * <p>Properti pengatur (isi nilainya di {@code config/secrets.properties}):
 * <pre>
 *   app.hris.enabled=false
 *   app.hris.base-url=
 *   app.hris.api-key=
 * </pre>
 */
@Component
public class HrisPersonelClientBuntu implements HrisPersonelClient {

    private final boolean enabled;
    private final String baseUrl;

    public HrisPersonelClientBuntu(
            @Value("${app.hris.enabled:false}") boolean enabled,
            @Value("${app.hris.base-url:}") String baseUrl) {
        this.enabled = enabled;
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
    }

    @Override
    public boolean tersedia() {
        /* Sengaja selalu false: walau propertinya dinyalakan, kelas ini memang
           belum tahu cara berbicara dengan HRIS. Menyalakan app.hris.enabled
           tanpa klien sungguhan tidak boleh membuat layar mengira datanya
           tertarik padahal tidak. */
        return false;
    }

    @Override
    public String keterangan() {
        if (this.enabled && !this.baseUrl.isEmpty()) {
            return "Sambungan HRIS sudah dikonfigurasi (" + this.baseUrl + ") tetapi kliennya "
                    + "belum dibuat. Isi DRHS secara manual dulu; datanya tidak akan hilang "
                    + "saat penarikan HRIS dinyalakan.";
        }
        return "Sambungan HRIS belum tersedia -- bentuk integrasinya masih menunggu "
                + "konfirmasi. Isi DRHS secara manual dulu; strukturnya sudah siap "
                + "disambungkan dan datanya tidak akan hilang.";
    }

    @Override
    public Personel ambil(String employeeNo) {
        return null;
    }
}
