package com.badak.laboratory.blims;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;

/**
 * Satu INJEKSI GC yang sudah diunggah untuk sebuah sample.
 *
 * <p><b>Kenapa harus disimpan.</b> Satu hasil uji gas lahir dari beberapa
 * injeksi yang dirata-ratakan. Sebelum ini injeksinya cuma hidup sebagai
 * pratinjau sesaat: begitu tombol Terapkan ditekan, yang tersimpan hanya
 * angka rata-ratanya dan injeksi aslinya lenyap. Akibatnya dua hal yang
 * dikeluhkan analis:
 * <ul>
 *   <li>mengunggah berkas kedua MENIMPA hasil yang pertama, bukan menambah
 *       "Running 2" — padahal itulah yang diharapkan; dan</li>
 *   <li>tidak ada cara melihat lagi injeksi mana saja yang membentuk sebuah
 *       angka, atau mengeluarkan satu injeksi yang ternyata meleset.</li>
 * </ul>
 *
 * <p>Sekarang tiap injeksi jadi baris di sini, dan nilai hasil ujinya
 * dihitung ulang dari seluruh injeksi yang {@code dipakai}. Mengunggah lagi
 * menambah baris, bukan menimpa.
 *
 * <p><b>Nilai senyawanya disimpan sebagai satu teks</b> berbentuk
 * {@code "Methane=93.205;Ethane=3.455;..."}, bukan tabel anak tersendiri.
 * Susunan senyawa keluaran GC ditentukan metodenya dan berubah-ubah antar
 * metode; membuat kolom per senyawa berarti mengubah skema setiap kali lab
 * memakai metode baru. Isinya tidak pernah dicari lewat SQL — selalu dibaca
 * utuh untuk satu sample — jadi bentuk teks tidak menghilangkan apa pun.
 */
@Entity
@Table(name="blims_gc_run")
public class BlimsGcRun {

    /** Pemisah antar senyawa di dalam {@link #nilai}. */
    private static final char PISAH_PASANGAN = ';';
    /** Pemisah antara nama senyawa dan nilainya. */
    private static final char PISAH_NILAI = '=';

    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="blims_gc_run_seq")
    @SequenceGenerator(name="blims_gc_run_seq", sequenceName="SEQ_BLIMS_GC_RUN", allocationSize=1)
    private Long id;

    /** Sample pemilik injeksi ini. Sengaja id lepas, bukan {@code @ManyToOne}:
     *  injeksi selalu diambil per sample dan tidak pernah ikut dimuat bersama
     *  sample, jadi relasi penuh cuma menambah muatan tanpa dipakai. */
    @Column(nullable=false)
    private Long sampleId;

    /** Running ke berapa untuk sample ini, mulai dari 1. */
    @Column(nullable=false)
    private Integer urutan;

    /** Ikut dirata-ratakan atau tidak. Injeksi yang dikeluarkan TIDAK dihapus —
     *  ia tetap terlihat beserta alasannya bisa dikembalikan kapan saja. */
    @Column(nullable=false)
    private boolean dipakai = true;

    @Column(length=300)
    private String berkas;
    @Column(length=120)
    private String namaSample;
    @Column(length=120)
    private String metode;
    @Column(length=60)
    private String instrumen;
    @Column(length=60)
    private String tanggalInjeksi;
    @Column(length=60)
    private String kalibrasiTerakhir;

    /** Berkas alat menandai injeksi yang datanya sempat diubah tangan. */
    private boolean manualMod;

    @Column(length=60)
    private String evaluasi;
    @Column(length=300)
    private String evaluasiCatatan;
    @Column(length=40)
    private String totalNorm;
    @Column(length=40)
    private String totalHhv;
    /** HHV hasil hitung ulang alat, kalau baris Evaluation menyebutkannya. */
    @Column(length=40)
    private String hhvHitungUlang;

    /** {@code "Methane=93.205;Ethane=3.455;..."} — lihat javadoc kelas. */
    @Column(length=2000)
    private String nilai;

    @Column(length=60)
    private String diunggahOleh;
    private LocalDateTime diunggahPada;

    // ------------------------------------------------------------ nilai senyawa

    /** Nilai senyawa sebagai peta, urutannya sesuai berkas aslinya. */
    public Map<String, String> nilaiSebagaiPeta() {
        Map<String, String> hasil = new LinkedHashMap<String, String>();
        if (this.nilai == null || this.nilai.isEmpty()) {
            return hasil;
        }
        for (String bagian : this.nilai.split(String.valueOf(PISAH_PASANGAN))) {
            int p = bagian.indexOf(PISAH_NILAI);
            if (p > 0) {
                hasil.put(bagian.substring(0, p), bagian.substring(p + 1));
            }
        }
        return hasil;
    }

    /**
     * Menyimpan nilai senyawa.
     *
     * <p>Nama senyawa yang memuat pemisah dilewati dengan sengaja, bukan
     * di-escape: senyawa GC tidak pernah bernama begitu, dan diam-diam
     * merusak satu baris teks jauh lebih buruk daripada kehilangan satu
     * senyawa yang tercatat sebagai dilewati.
     */
    public void setNilaiDariPeta(Map<String, String> peta) {
        if (peta == null || peta.isEmpty()) {
            this.nilai = null;
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : peta.entrySet()) {
            String k = e.getKey();
            String v = e.getValue();
            if (k == null || v == null
                    || k.indexOf(PISAH_PASANGAN) >= 0 || k.indexOf(PISAH_NILAI) >= 0
                    || v.indexOf(PISAH_PASANGAN) >= 0) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(PISAH_PASANGAN);
            }
            sb.append(k).append(PISAH_NILAI).append(v);
        }
        this.nilai = sb.length() == 0 ? null : sb.toString();
    }

    // ---------------------------------------------------------------- accessor

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public Long getSampleId() { return this.sampleId; }
    public void setSampleId(Long sampleId) { this.sampleId = sampleId; }

    public Integer getUrutan() { return this.urutan; }
    public void setUrutan(Integer urutan) { this.urutan = urutan; }

    public boolean isDipakai() { return this.dipakai; }
    public void setDipakai(boolean dipakai) { this.dipakai = dipakai; }

    public String getBerkas() { return this.berkas; }
    public void setBerkas(String berkas) { this.berkas = berkas; }

    public String getNamaSample() { return this.namaSample; }
    public void setNamaSample(String namaSample) { this.namaSample = namaSample; }

    public String getMetode() { return this.metode; }
    public void setMetode(String metode) { this.metode = metode; }

    public String getInstrumen() { return this.instrumen; }
    public void setInstrumen(String instrumen) { this.instrumen = instrumen; }

    public String getTanggalInjeksi() { return this.tanggalInjeksi; }
    public void setTanggalInjeksi(String tanggalInjeksi) { this.tanggalInjeksi = tanggalInjeksi; }

    public String getKalibrasiTerakhir() { return this.kalibrasiTerakhir; }
    public void setKalibrasiTerakhir(String kalibrasiTerakhir) { this.kalibrasiTerakhir = kalibrasiTerakhir; }

    public boolean isManualMod() { return this.manualMod; }
    public void setManualMod(boolean manualMod) { this.manualMod = manualMod; }

    public String getEvaluasi() { return this.evaluasi; }
    public void setEvaluasi(String evaluasi) { this.evaluasi = evaluasi; }

    public String getEvaluasiCatatan() { return this.evaluasiCatatan; }
    public void setEvaluasiCatatan(String evaluasiCatatan) { this.evaluasiCatatan = evaluasiCatatan; }

    public String getTotalNorm() { return this.totalNorm; }
    public void setTotalNorm(String totalNorm) { this.totalNorm = totalNorm; }

    public String getTotalHhv() { return this.totalHhv; }
    public void setTotalHhv(String totalHhv) { this.totalHhv = totalHhv; }

    public String getHhvHitungUlang() { return this.hhvHitungUlang; }
    public void setHhvHitungUlang(String hhvHitungUlang) { this.hhvHitungUlang = hhvHitungUlang; }

    public String getNilai() { return this.nilai; }
    public void setNilai(String nilai) { this.nilai = nilai; }

    public String getDiunggahOleh() { return this.diunggahOleh; }
    public void setDiunggahOleh(String diunggahOleh) { this.diunggahOleh = diunggahOleh; }

    public LocalDateTime getDiunggahPada() { return this.diunggahPada; }
    public void setDiunggahPada(LocalDateTime diunggahPada) { this.diunggahPada = diunggahPada; }
}
