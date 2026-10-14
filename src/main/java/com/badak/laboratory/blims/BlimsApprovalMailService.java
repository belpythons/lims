package com.badak.laboratory.blims;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Menentukan atasan yang harus menyetujui sebuah sample, dan mengirim surel
 * pemberitahuan ke alamatnya.
 *
 * <p><b>Kegagalan surel tidak pernah menggagalkan submit.</b> Setiap kesalahan
 * ditangkap dan diubah jadi teks status yang disimpan di
 * {@code BlimsSample.approvalMailStatus} lalu ditampilkan di halaman Superior
 * Approval, sehingga jelas mana yang benar-benar terkirim dan mana yang tidak -
 * bukan gagal diam-diam.
 *
 * <p>Relay surel: {@code mail.badaklng.com:25}, diperiksa 2026-08-19 menjawab
 * {@code 220 utildom.badaklng.com Ready} dan EHLO-nya tidak menawarkan AUTH,
 * jadi tanpa kredensial. Host {@code 10.10.1.5} yang dipakai repo template
 * engineering TIDAK terjangkau dari 10.10.1.187 (connection refused).
 *
 * <p>Kalau {@code spring.mail.host} tidak diisi, Spring tidak membuat bean
 * JavaMailSender sama sekali - karena itu bean-nya diambil lewat ObjectProvider
 * dan ketiadaannya dianggap "fitur dimatikan", bukan error saat boot.
 */
@Service
public class BlimsApprovalMailService {

    private static final Logger log = LoggerFactory.getLogger(BlimsApprovalMailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${blims.approval.mail.enabled:true}")
    private boolean aktif;

    @Value("${blims.approval.mail.from:no-reply@badaklng.com}")
    private String pengirim;

    /** Alamat pangkal untuk tautan di dalam surel, mis. http://10.10.1.187:8103/blims */
    @Value("${blims.approval.base-url:http://10.10.1.187:8103/blims}")
    private String baseUrl;

    /**
     * Kalau diisi, SELURUH surel persetujuan dibelokkan ke alamat ini dan tidak
     * satu pun dikirim ke alamat atasan yang sebenarnya.
     *
     * <p>Ada supaya alur surel bisa diuji dengan data produksi sungguhan tanpa
     * risiko mengirim permintaan persetujuan ke supervisor asli. Alamat atasan
     * yang seharusnya dituju tetap dicatat di status supaya hasil ujinya bisa
     * diperiksa. Kosongkan kalau sudah siap dipakai sungguhan.
     */
    @Value("${blims.approval.mail.override-to:}")
    private String alihkanKe;

    public BlimsApprovalMailService(ObjectProvider<JavaMailSender> mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Mencari atasan submitter lalu menyalin identitasnya ke sample.
     * Tidak menyimpan; pemanggil yang melakukan save.
     *
     * <p>Sejak data Oracle HR dicabut (26 Agu 2026) tidak ada lagi sumber yang
     * mencatat hubungan atasan-bawahan, jadi method ini selalu mengosongkan
     * identitas atasan di sample. Dibiarkan hidup, bukan dihapus: pemanggilnya
     * mengandalkan pengosongan itu, dan begitu Lab memberi daftar atasan yang
     * resmi, yang perlu diganti cuma isi method ini.
     */
    public List<Map<String, String>> tetapkanAtasan(BlimsSample s) {
        /* Rantai atasan DICABUT 26 Agu 2026 bersama seluruh data Oracle HR
           ("data HR itu ga resmi, jangan sampai muncul di BLIMS"). POS_REPORT_TO
           -- satu-satunya tempat hubungan atasan-bawahan tercatat -- ada di view
           HR itu, jadi tanpa HR memang tidak ada yang bisa ditelusuri.

           Yang TIDAK dilakukan: menebak atasan dari peran, atau menulis nama
           siapa pun di kode. Keduanya menghasilkan permintaan persetujuan yang
           dikirim ke orang yang salah, dan itu lebih buruk daripada tidak ada
           surel sama sekali.

           Akibatnya, dan ini disengaja: setiap sample kini "tanpa atasan", dan
           BlimsController.bolehSetujuSample() sudah punya jalur untuk itu sejak
           awal -- haknya turun ke peran (ADMIN/MANAGER/SUPERVISOR) lewat layar
           Submit & Approval. Alur persetujuannya tetap jalan; yang hilang cuma
           surel otomatis ke alamat atasan tertentu. */
        List<Map<String, String>> atasan = java.util.Collections.emptyList();
        if (atasan.isEmpty()) {
            s.setSuperiorNik(null);
            s.setSuperiorName(null);
            s.setSuperiorEmail(null);
            s.setSuperiorPosition(null);
            s.setSuperiorNikList(null);
            return atasan;
        }
        Map<String, String> utama = atasan.get(0);
        s.setSuperiorNik(kosongJadiNull(utama.get("nik")));
        s.setSuperiorName(kosongJadiNull(utama.get("name")));
        s.setSuperiorEmail(kosongJadiNull(utama.get("email")));
        s.setSuperiorPosition(kosongJadiNull(utama.get("jabatan")));

        /* superiorNikList sebelumnya TIDAK PERNAH diisi siapa pun -- satu-satunya
           setter-nya tidak dipanggil dari mana pun. Akibatnya, kalau satu jabatan
           atasan dipegang lebih dari satu orang (terjadi di data HR, mis. SUPERVISOR
           SHIFT A dipegang dua orang), semuanya dikirimi surel tapi hanya yang
           pertama secara alfabet yang benar-benar bisa menekan Approve -- yang lain
           ditolak "Anda bukan atasan penyetuju". Diisi di sini dengan pola yang sama
           persis seperti tetapkanPenyetujuAkhir di bawah. */
        StringBuilder daftar = new StringBuilder();
        for (Map<String, String> a : atasan) {
            String nik = a.get("nik");
            if (nik == null || nik.trim().isEmpty()) {
                continue;
            }
            if (daftar.length() > 0) {
                daftar.append(',');
            }
            daftar.append(nik.trim());
        }
        s.setSuperiorNikList(daftar.length() == 0 ? null : daftar.toString());
        return atasan;
    }

    /**
     * Mengirim permintaan persetujuan. Mengembalikan teks status yang layak
     * ditampilkan ke pengguna - tidak pernah melempar exception.
     */
    public String kirimPermintaanPersetujuan(BlimsSample s, List<Map<String, String>> atasan) {
        if (!this.aktif) {
            return "MATI (blims.approval.mail.enabled=false)";
        }
        JavaMailSender sender = this.mailSender.getIfAvailable();
        if (sender == null) {
            return "MATI (spring.mail.host belum diisi)";
        }
        boolean dialihkan = this.alihkanKe != null && this.alihkanKe.contains("@");

        /* Dulu dua pemeriksaan di bawah langsung "return" tanpa mengirim apa pun.
           Selama masih mode uji (override-to terisi) itu menyesatkan: submit
           dengan submitter yang atasannya tidak tercatat di Oracle HR jadi tidak
           menghasilkan surel ke mana pun, termasuk ke alamat uji -- sehingga dari
           sisi pengembang sample itu seolah tidak pernah di-submit.

           Sekarang: kalau surel sedang DIALIHKAN, surelnya tetap dikirim ke alamat
           pengalihan lengkap dengan keterangan kenapa tujuan aslinya kosong.
           Kalau override-to kosong (mode produksi), perilakunya persis seperti
           dulu -- tidak ada surel yang dilepas ke alamat yang tidak jelas. */
        String sebabKosong = null;
        java.util.List<String> tujuan = new java.util.ArrayList<>();
        if (atasan == null || atasan.isEmpty()) {
            sebabKosong = "TANPA ATASAN (rantai atasan dicabut bersama data HR)";
        } else {
            for (Map<String, String> a : atasan) {
                String em = a.get("email");
                if (em != null && em.contains("@") && !tujuan.contains(em.trim())) {
                    tujuan.add(em.trim());
                }
            }
            if (tujuan.isEmpty()) {
                sebabKosong = "TANPA ALAMAT (atasan ketemu tapi emailnya kosong)";
            }
        }
        if (sebabKosong != null && !dialihkan) {
            return sebabKosong;
        }

        String seharusnya = sebabKosong != null ? sebabKosong : String.join(", ", tujuan);
        if (dialihkan) {
            tujuan = new java.util.ArrayList<>();
            tujuan.add(this.alihkanKe.trim());
            log.info("Surel persetujuan {} DIALIHKAN ke {} (seharusnya {})",
                    kodeUntukSurel(s), this.alihkanKe.trim(), seharusnya);
        }
        try {
            /* MimeMessage, bukan SimpleMailMessage: surel dikirim dalam dua versi
               sekaligus (teks polos + HTML). Klien surel memilih sendiri, jadi
               yang membuka lewat aplikasi jadul tetap terbaca rapi. */
            javax.mail.internet.MimeMessage mm = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper h =
                    new org.springframework.mail.javamail.MimeMessageHelper(mm, true, "UTF-8");
            h.setFrom(this.pengirim);
            h.setTo(tujuan.toArray(new String[0]));
            h.setSubject((dialihkan ? "[UJI] " : "") + "[B-LIMS] Permintaan persetujuan sample "
                    + nz(kodeUntukSurel(s)) + " - " + nz(s.getSubmitterCode()));
            h.setText(susunTeks(s, dialihkan ? seharusnya : null),
                      susunHtml(s, dialihkan ? seharusnya : null));
            sender.send(mm);
            log.info("Surel persetujuan {} terkirim ke {}", kodeUntukSurel(s), tujuan);
            return dialihkan
                    ? "UJI, dialihkan ke " + this.alihkanKe.trim()
                            + (sebabKosong != null ? " -- " + sebabKosong
                                                   : " (seharusnya " + seharusnya + ")")
                    : "TERKIRIM ke " + seharusnya;
        }
        catch (Exception e) {
            log.warn("Surel persetujuan {} GAGAL: {}", kodeUntukSurel(s), e.toString());
            String sebab = e.getMessage() == null ? e.toString() : e.getMessage();
            if (sebab.length() > 180) {
                sebab = sebab.substring(0, 180);
            }
            return "GAGAL: " + sebab;
        }
    }


    /* ==================================================================
       APPROVAL AKHIR - pelepasan hasil uji oleh manajer laboratorium.

       Beda dari persetujuan atasan di awal alur, dan bedanya disengaja:

       - Persetujuan atasan = izin agar sample boleh diterima lab. Yang berwenang
         atasan LANGSUNG pendaftar (satu langkah POS_REPORT_TO).
       - Approval akhir = pelepasan ANGKA HASIL UJI ke pihak yang memintanya.
         Yang berwenang manajer di atas rantai itu, dan isinya harus memuat
         hasilnya sendiri supaya yang menyetujui melihat apa yang dilepas --
         bukan sekadar menyetujui nama sample.
       ================================================================== */

    @Value("${blims.approval.final.jabatan:MANAGER}")
    private String jabatanPenyetujuAkhir;

    @Value("${blims.approval.final.maks-langkah:5}")
    private int maksLangkahAtasan;

    /**
     * Mencari manajer yang berwenang melepas hasil, lalu menyalin identitasnya
     * ke sample. Tidak menyimpan; pemanggil yang melakukan save.
     *
     * <p>Penelusuran POS_REPORT_TO ikut tercabut bersama data HR, jadi sekarang
     * selalu kosong. Tidak ada satu nama pun yang ditulis di kode sebagai
     * gantinya: jabatan dan orangnya berubah, dan menuliskannya berarti approval
     * menggantung pada orang yang mungkin sudah pindah.
     */
    public List<Map<String, String>> tetapkanPenyetujuAkhir(BlimsSample s, List<String> jejak) {
        /* Sama seperti tetapkanAtasan: penelusuran POS_REPORT_TO ikut tercabut
           bersama data HR. Approval akhir tetap bisa dilakukan manajer lewat
           layar Approval -- yang hilang penetapan otomatis siapa orangnya. */
        List<Map<String, String>> manajer = java.util.Collections.emptyList();
        if (jejak != null) {
            jejak.add("Rantai atasan tidak ditelusuri: data Oracle HR dicabut dari BLIMS"
                    + " atas permintaan client (26 Agu 2026).");
        }
        if (manajer.isEmpty()) {
            s.setFinalApproverNik(null);
            s.setFinalApproverName(null);
            s.setFinalApproverEmail(null);
            s.setFinalApproverPosition(null);
            s.setFinalApproverNikList(null);
            return manajer;
        }
        Map<String, String> utama = manajer.get(0);
        s.setFinalApproverNik(kosongJadiNull(utama.get("nik")));
        s.setFinalApproverName(kosongJadiNull(utama.get("name")));
        s.setFinalApproverEmail(kosongJadiNull(utama.get("email")));
        s.setFinalApproverPosition(kosongJadiNull(utama.get("jabatan")));

        StringBuilder daftar = new StringBuilder();
        for (Map<String, String> m : manajer) {
            String nik = m.get("nik");
            if (nik == null || nik.trim().isEmpty()) {
                continue;
            }
            if (daftar.length() > 0) {
                daftar.append(',');
            }
            daftar.append(nik.trim());
        }
        s.setFinalApproverNikList(daftar.length() == 0 ? null : daftar.toString());
        return manajer;
    }

    /**
     * Mengirim permintaan approval akhir beserta RINGKASAN HASILNYA.
     * Tidak pernah melempar exception.
     *
     * @param hasil baris {kode, deskripsi, nilai, satuan, spec} untuk ditampilkan
     */
    public String kirimPermintaanApprovalAkhir(BlimsSample s, List<Map<String, String>> manajer,
                                               List<Map<String, String>> hasil) {
        if (!this.aktif) {
            return "MATI (blims.approval.mail.enabled=false)";
        }
        JavaMailSender sender = this.mailSender.getIfAvailable();
        if (sender == null) {
            return "MATI (spring.mail.host belum diisi)";
        }
        boolean dialihkan = this.alihkanKe != null && this.alihkanKe.contains("@");

        /* Alasan sama dengan kirimPermintaanPersetujuan di atas: selama mode uji,
           manajer yang tidak ketemu di HR tidak boleh membuat surelnya hilang
           sama sekali. Di mode produksi (override-to kosong) tetap berhenti. */
        String sebabKosong = null;
        List<String> tujuan = new java.util.ArrayList<>();
        if (manajer == null || manajer.isEmpty()) {
            sebabKosong = "TANPA MANAJER (rantai atasan tidak sampai ke jabatan "
                    + this.jabatanPenyetujuAkhir + ")";
        } else {
            for (Map<String, String> m : manajer) {
                String em = m.get("email");
                if (em != null && em.contains("@") && !tujuan.contains(em.trim())) {
                    tujuan.add(em.trim());
                }
            }
            if (tujuan.isEmpty()) {
                sebabKosong = "TANPA ALAMAT (manajer ketemu tapi email kosong di HR)";
            }
        }
        if (sebabKosong != null && !dialihkan) {
            return sebabKosong;
        }

        String seharusnya = sebabKosong != null ? sebabKosong : String.join(", ", tujuan);
        if (dialihkan) {
            tujuan = new java.util.ArrayList<>();
            tujuan.add(this.alihkanKe.trim());
            log.info("Surel approval akhir {} DIALIHKAN ke {} (seharusnya {})",
                    kodeUntukSurel(s), this.alihkanKe.trim(), seharusnya);
        }
        try {
            javax.mail.internet.MimeMessage mm = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper h =
                    new org.springframework.mail.javamail.MimeMessageHelper(mm, true, "UTF-8");
            h.setFrom(this.pengirim);
            h.setTo(tujuan.toArray(new String[0]));
            h.setSubject((dialihkan ? "[UJI] " : "") + "[B-LIMS] APPROVAL AKHIR - pelepasan hasil sample "
                    + nz(kodeUntukSurel(s)));
            h.setText(teksApprovalAkhir(s, hasil, dialihkan ? seharusnya : null),
                      htmlApprovalAkhir(s, hasil, dialihkan ? seharusnya : null));
            sender.send(mm);
            log.info("Surel approval akhir {} terkirim ke {}", kodeUntukSurel(s), tujuan);
            return dialihkan
                    ? "UJI, dialihkan ke " + this.alihkanKe.trim()
                            + (sebabKosong != null ? " -- " + sebabKosong
                                                   : " (seharusnya " + seharusnya + ")")
                    : "TERKIRIM ke " + seharusnya;
        }
        catch (Exception e) {
            log.warn("Surel approval akhir {} GAGAL: {}", kodeUntukSurel(s), e.toString());
            String sebab = e.getMessage() == null ? e.toString() : e.getMessage();
            if (sebab.length() > 180) {
                sebab = sebab.substring(0, 180);
            }
            return "GAGAL: " + sebab;
        }
    }

    /** Memberitahu pendaftar bahwa hasilnya sudah dilepas atau dikembalikan. */
    public String kirimHasilKePendaftar(BlimsSample s, boolean disetujui, String alasan, String alamat) {
        if (!this.aktif) {
            return "MATI";
        }
        JavaMailSender sender = this.mailSender.getIfAvailable();
        if (sender == null) {
            return "MATI (spring.mail.host belum diisi)";
        }
        /* dialihkan ditentukan dari ADA-TIDAKNYA override-to, bukan dari
           perbandingan alamat. Dulu memakai !tujuan.equalsIgnoreCase(alamat):
           kalau alamat pendaftar kebetulan sama dengan alamat uji, surelnya
           terkirim tanpa penanda [UJI] sama sekali. */
        boolean dialihkan = this.alihkanKe != null && this.alihkanKe.contains("@");
        boolean adaAlamatAsli = alamat != null && alamat.contains("@");
        if (!adaAlamatAsli && !dialihkan) {
            return "TANPA ALAMAT";
        }
        String tujuan = dialihkan ? this.alihkanKe.trim() : alamat.trim();
        String alamatAsli = adaAlamatAsli ? alamat.trim()
                : "TANPA ALAMAT (email pendaftar tidak ketemu)";
        try {
            javax.mail.internet.MimeMessage mm = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper h =
                    new org.springframework.mail.javamail.MimeMessageHelper(mm, true, "UTF-8");
            h.setFrom(this.pengirim);
            h.setTo(tujuan);
            h.setSubject((dialihkan ? "[UJI] " : "") + "[B-LIMS] Sample " + nz(kodeUntukSurel(s))
                    + (disetujui ? " - hasil sudah disetujui" : " - dikembalikan untuk ditinjau"));
            StringBuilder b = new StringBuilder();
            if (dialihkan) {
                b.append("*** SUREL UJI COBA *** aslinya akan dikirim ke: ").append(alamatAsli).append("\n\n");
            }
            b.append(disetujui
                    ? "Hasil uji sample berikut telah DISETUJUI manajer laboratorium dan siap dilaporkan.\n\n"
                    : "Hasil uji sample berikut DIKEMBALIKAN oleh manajer laboratorium untuk ditinjau ulang.\n\n");
            b.append("  Sample Code : ").append(isiAtau(kodeUntukSurel(s))).append('\n');
            b.append("  Substance   : ").append(isiAtau(s.getSubstanceCode())).append('\n');
            b.append("  Diproses    : ").append(isiAtau(s.getApprovedBy())).append('\n');
            if (!disetujui) {
                b.append("  Alasan      : ").append(isiAtau(alasan)).append('\n');
            }
            b.append('\n').append(this.baseUrl).append("/laboratory/approval\n");
            b.append("\n-- \nSurel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.\n");
            h.setText(b.toString());
            sender.send(mm);
            log.info("Surel pemberitahuan pendaftar {} terkirim ke {}{}", kodeUntukSurel(s), tujuan,
                    dialihkan ? " (seharusnya " + alamatAsli + ")" : "");
            return (dialihkan ? "UJI, dialihkan ke " : "TERKIRIM ke ") + tujuan
                    + (dialihkan && !adaAlamatAsli ? " -- email pendaftar tidak ketemu" : "");
        }
        catch (Exception e) {
            log.warn("Surel pemberitahuan pendaftar {} GAGAL: {}", kodeUntukSurel(s), e.toString());
            return "GAGAL";
        }
    }

    /**
     * Memberitahu pendaftar bahwa Lab MENOLAK sample-nya (R-25).
     *
     * <p>Terpisah dari {@link #kirimHasilKePendaftar}: yang itu bicara soal hasil
     * uji yang sudah ada, yang ini soal pekerjaan yang tidak jadi dikerjakan sama
     * sekali. Dua kabar yang berbeda, dan menumpangkannya pada surel "dikembalikan
     * untuk ditinjau" membuat pemohon mengira hasilnya sudah ada.
     */
    public String kirimPenolakanLab(BlimsSample s, String alasan, String oleh, String alamat) {
        if (!this.aktif) {
            return "MATI";
        }
        JavaMailSender sender = this.mailSender.getIfAvailable();
        if (sender == null) {
            return "MATI (spring.mail.host belum diisi)";
        }
        boolean dialihkan = this.alihkanKe != null && this.alihkanKe.contains("@");
        boolean adaAlamatAsli = alamat != null && alamat.contains("@");
        if (!adaAlamatAsli && !dialihkan) {
            return "TANPA ALAMAT";
        }
        String tujuan = dialihkan ? this.alihkanKe.trim() : alamat.trim();
        String alamatAsli = adaAlamatAsli ? alamat.trim()
                : "TANPA ALAMAT (email pendaftar tidak ketemu)";
        try {
            javax.mail.internet.MimeMessage mm = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper h =
                    new org.springframework.mail.javamail.MimeMessageHelper(mm, true, "UTF-8");
            h.setFrom(this.pengirim);
            h.setTo(tujuan);
            h.setSubject((dialihkan ? "[UJI] " : "") + "[B-LIMS] Sample " + nz(kodeUntukSurel(s))
                    + " - ditolak laboratorium");
            StringBuilder b = new StringBuilder();
            if (dialihkan) {
                b.append("*** SUREL UJI COBA *** aslinya akan dikirim ke: ").append(alamatAsli).append("\n\n");
            }
            b.append("Laboratorium TIDAK dapat mengerjakan permintaan uji berikut.\n\n");
            b.append("  Sample Code : ").append(isiAtau(kodeUntukSurel(s))).append('\n');
            b.append("  No. RLS     : ").append(isiAtau(s.getBatchCode())).append('\n');
            b.append("  Substance   : ").append(isiAtau(s.getSubstanceCode())).append('\n');
            b.append("  Ditolak oleh: ").append(isiAtau(oleh)).append('\n');
            b.append("  Alasan      : ").append(isiAtau(alasan)).append('\n');
            b.append("\nSilakan hubungi laboratorium bila perlu mendaftarkan ulang dengan"
                    + " sample atau keterangan yang sesuai.\n");
            b.append('\n').append(this.baseUrl).append("/laboratory/my-dashboard\n");
            b.append("\n-- \nSurel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.\n");
            h.setText(b.toString());
            sender.send(mm);
            log.info("Surel penolakan lab {} terkirim ke {}{}", kodeUntukSurel(s), tujuan,
                    dialihkan ? " (seharusnya " + alamatAsli + ")" : "");
            return (dialihkan ? "UJI, dialihkan ke " : "TERKIRIM ke ") + tujuan;
        }
        catch (Exception e) {
            log.warn("Surel penolakan lab {} GAGAL: {}", kodeUntukSurel(s), e.toString());
            return "GAGAL";
        }
    }

    private String tautanApproval(BlimsSample s) {
        return this.baseUrl + "/laboratory/approval?sampleCode=" + nz(kodeUntukSurel(s));
    }

    private String teksApprovalAkhir(BlimsSample s, List<Map<String, String>> hasil, String seharusnya) {
        StringBuilder b = new StringBuilder();
        if (seharusnya != null) {
            b.append("*** SUREL UJI COBA ***\n");
            b.append("Aslinya akan dikirim ke: ").append(seharusnya).append('\n');
            b.append("Tidak perlu ditindaklanjuti.\n\n");
        }
        b.append("APPROVAL AKHIR - PELEPASAN HASIL UJI\n\n");
        b.append("Sample berikut sudah selesai divalidasi dan menunggu persetujuan Anda\n");
        b.append("sebelum hasilnya dilepas.\n\n");
        String[][] r = rincian(s);
        for (int i = 0; i < r.length; i++) {
            b.append("  ").append(padKanan(r[i][0], 18)).append(": ").append(r[i][1]).append('\n');
        }
        b.append("\nHasil uji:\n");
        if (hasil == null || hasil.isEmpty()) {
            b.append("  (tidak ada parameter)\n");
        } else {
            for (Map<String, String> h : hasil) {
                b.append("  ").append(padKanan(isiAtau(h.get("kode")), 14))
                 .append(padKanan(isiAtau(h.get("nilai")) + " " + isiAtau(h.get("satuan")), 18))
                 .append("spec: ").append(isiAtau(h.get("spec"))).append('\n');
            }
        }
        b.append("\nSetujui di B-LIMS, menu Sample Workflow > Approval:\n");
        b.append("  ").append(tautanApproval(s)).append('\n');
        b.append("\n-- \nSurel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.\n");
        return b.toString();
    }

    private String htmlApprovalAkhir(BlimsSample s, List<Map<String, String>> hasil, String seharusnya) {
        StringBuilder b = new StringBuilder();
        b.append("<div style=\"margin:0;padding:22px 12px;background:#eef2f1;")
         .append("font-family:Segoe UI,Roboto,Helvetica,Arial,sans-serif\">");
        b.append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" ")
         .append("style=\"max-width:660px;margin:0 auto;width:100%;background:#ffffff;")
         .append("border-radius:10px;overflow:hidden;box-shadow:0 2px 10px rgba(16,32,44,.10)\">");

        if (seharusnya != null) {
            b.append("<tr><td style=\"background:#8a6100;color:#fff;padding:9px 22px;font-size:12.5px\">")
             .append("<b>SUREL UJI COBA</b> - aslinya akan dikirim ke ").append(html(seharusnya))
             .append(". Tidak perlu ditindaklanjuti.</td></tr>");
        }

        /* Warna kepala sengaja BEDA dari surel persetujuan atasan (hijau tua):
           ini tahap terakhir dan tidak bisa ditarik kembali begitu hasilnya
           dilepas, jadi tidak boleh terlihat sebagai surel rutin yang sama. */
        b.append("<tr><td style=\"background:#7a1f1a;color:#ffffff;padding:18px 22px\">")
         .append("<div style=\"font-size:12px;letter-spacing:1.4px;opacity:.85\">PT BADAK NGL &middot; B-LIMS</div>")
         .append("<div style=\"font-size:19px;font-weight:700;margin-top:3px\">Approval Akhir - Pelepasan Hasil Uji</div>")
         .append("</td></tr>");

        b.append("<tr><td style=\"padding:18px 22px 4px;font-size:13.5px;color:#33424d;line-height:1.6\">")
         .append("Sample ini <b>sudah selesai divalidasi</b> dan menunggu persetujuan Anda sebagai ")
         .append("manajer laboratorium sebelum hasilnya dilepas.</td></tr>");

        b.append("<tr><td style=\"padding:6px 22px 0\">")
         .append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
         .append("style=\"font-size:13.2px;color:#22303a\">");
        String[][] r = rincian(s);
        for (int i = 0; i < r.length; i++) {
            String garis = i == 0 ? "" : "border-top:1px solid #eef2f4;";
            b.append("<tr><td style=\"").append(garis)
             .append("padding:7px 10px 7px 0;color:#6b7a86;white-space:nowrap;vertical-align:top;width:36%\">")
             .append(html(r[i][0])).append("</td><td style=\"").append(garis)
             .append("padding:7px 0;font-weight:600;vertical-align:top\">")
             .append(html(r[i][1])).append("</td></tr>");
        }
        b.append("</table></td></tr>");

        b.append("<tr><td style=\"padding:18px 22px 0;font-size:13px;font-weight:700;color:#22303a\">")
         .append("Hasil Uji</td></tr>");
        b.append("<tr><td style=\"padding:8px 22px 0\">")
         .append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
         .append("style=\"font-size:12.8px;color:#22303a;border-collapse:collapse\">")
         .append("<tr style=\"background:#f6f9f8\">")
         .append("<th align=\"left\" style=\"padding:7px 8px;font-size:11px;letter-spacing:.6px;color:#6b7a86\">PARAMETER</th>")
         .append("<th align=\"left\" style=\"padding:7px 8px;font-size:11px;letter-spacing:.6px;color:#6b7a86\">HASIL</th>")
         .append("<th align=\"left\" style=\"padding:7px 8px;font-size:11px;letter-spacing:.6px;color:#6b7a86\">SPEC</th></tr>");
        if (hasil == null || hasil.isEmpty()) {
            b.append("<tr><td colspan=\"3\" style=\"padding:10px 8px;color:#8a97a1\">Tidak ada parameter.</td></tr>");
        } else {
            for (Map<String, String> h : hasil) {
                b.append("<tr><td style=\"padding:7px 8px;border-top:1px solid #eef2f4\">")
                 .append("<b>").append(html(isiAtau(h.get("kode")))).append("</b>")
                 .append("<div style=\"color:#6b7a86;font-size:11.5px\">")
                 .append(html(isiAtau(h.get("deskripsi")))).append("</div></td>")
                 .append("<td style=\"padding:7px 8px;border-top:1px solid #eef2f4;font-weight:700\">")
                 .append(html(isiAtau(h.get("nilai")))).append(' ')
                 .append(html(isiAtau(h.get("satuan")))).append("</td>")
                 .append("<td style=\"padding:7px 8px;border-top:1px solid #eef2f4;color:#6b7a86\">")
                 .append(html(isiAtau(h.get("spec")))).append("</td></tr>");
            }
        }
        b.append("</table></td></tr>");

        b.append("<tr><td style=\"padding:20px 22px 6px\">")
         .append("<a href=\"").append(html(tautanApproval(s))).append("\" ")
         .append("style=\"display:inline-block;background:#7a1f1a;color:#ffffff;text-decoration:none;")
         .append("padding:11px 22px;border-radius:6px;font-size:14px;font-weight:700\">")
         .append("Buka Halaman Approval</a></td></tr>");

        b.append("<tr><td style=\"padding:8px 22px 18px;font-size:12.2px;color:#6b7a86;line-height:1.6\">")
         .append("Setelah disetujui, hasil ini dianggap resmi dan masuk ke tahap pelaporan. ")
         .append("Kalau ada yang perlu ditinjau ulang, kembalikan dengan menuliskan alasannya.</td></tr>");

        b.append("<tr><td style=\"background:#f6f9f8;padding:12px 22px;font-size:11.5px;color:#8a97a1;")
         .append("border-top:1px solid #e6ecea\">Surel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.")
         .append("</td></tr>");
        b.append("</table></div>");
        return b.toString();
    }

    /* ==================================================================
       Penyusun isi surel.

       Dua cacat yang baru kelihatan setelah surelnya benar-benar dibaca di
       kotak masuk, bukan dari membaca kode:

       1. "Plant / Unit" dirakit sebagai plant + " / " + unit tanpa memeriksa
          isinya, jadi ketika keduanya kosong yang tercetak adalah garis miring
          sendirian: "Plant / Unit      :  /".
       2. "Target Completion" memakai String.valueOf(tanggal) yang menghasilkan
          teks "null" untuk tanggal kosong; nz() lalu mengubahnya jadi string
          hampa, sehingga barisnya tercetak kosong melompong.

       Sekarang semua nilai lewat isiAtau(), dan Plant/Unit dirakit hanya dari
       bagian yang benar-benar ada.
       ================================================================== */

    private static final String KOSONG = "-";

    /** Nilai apa adanya, atau tanda hubung kalau tidak ada isinya. */
    private static String isiAtau(Object v) {
        if (v == null) {
            return KOSONG;
        }
        String t = String.valueOf(v).trim();
        return t.isEmpty() || "null".equals(t) ? KOSONG : t;
    }

    /** Menggabungkan dua bagian dengan pemisah, melewati yang kosong. */
    private static String gabung(Object a, Object b, String pemisah) {
        String x = isiAtau(a);
        String y = isiAtau(b);
        if (KOSONG.equals(x) && KOSONG.equals(y)) {
            return KOSONG;
        }
        if (KOSONG.equals(x)) {
            return y;
        }
        if (KOSONG.equals(y)) {
            return x;
        }
        return x + pemisah + y;
    }

    /** Alamat halaman persetujuan untuk sample ini. */
    private String tautan(BlimsSample s) {
        return this.baseUrl + "/laboratory/sample-approval?sampleCode=" + nz(kodeUntukSurel(s));
    }

    /** Isian yang sama dipakai versi teks maupun versi HTML. */
    private String[][] rincian(BlimsSample s) {
        String submitter = isiAtau(s.getSubmitterCode());
        if (s.getSubmitterNik() != null && !s.getSubmitterNik().trim().isEmpty()) {
            submitter = submitter + " (" + s.getSubmitterNik().trim() + ")";
        }
        return new String[][] {
            { "RLS Number",        isiAtau(s.getBatchCode()) },
            { "Sample Code",       isiAtau(kodeUntukSurel(s)) },
            { "Substance",         isiAtau(s.getSubstanceCode()) },
            { "Plant / Unit",      gabung(s.getPlant(), s.getUnitName(), " / ") },
            { "Submitter",         submitter },
            { "Priority",          isiAtau(s.getPriority()) },
            { "Sampling",          gabung(s.getDateOfSampling(), s.getTimeSampled(), " ") },
            { "Target Completion", gabung(s.getTargetCompletionDate(), s.getTargetCompletionTime(), " ") },
            { "Description",       isiAtau(s.getDescription()) },
        };
    }

    /** Versi teks polos, untuk klien surel yang tidak menampilkan HTML. */
    private String susunTeks(BlimsSample s, String seharusnya) {
        StringBuilder b = new StringBuilder();
        if (seharusnya != null) {
            b.append("*** SUREL UJI COBA ***\n");
            b.append("Aslinya akan dikirim ke: ").append(seharusnya).append('\n');
            b.append("Tidak perlu ditindaklanjuti.\n\n");
        }
        b.append("Permintaan persetujuan sample dari Laboratorium PT Badak NGL.\n\n");
        String[][] r = rincian(s);
        for (int i = 0; i < r.length; i++) {
            b.append("  ").append(padKanan(r[i][0], 18)).append(": ").append(r[i][1]).append('\n');
        }
        b.append("\nPersetujuan dilakukan di B-LIMS, menu Sample Workflow > Submit & Approval:\n");
        b.append("  ").append(tautan(s)).append('\n');
        b.append("\nSelama belum disetujui, sample ini tidak muncul di Reception and Allocation\n");
        b.append("sehingga laboratorium belum bisa menerimanya.\n");
        b.append("\n-- \nSurel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.\n");
        return b.toString();
    }

    private static String padKanan(String t, int n) {
        StringBuilder b = new StringBuilder(t);
        while (b.length() < n) {
            b.append(' ');
        }
        return b.toString();
    }

    /**
     * Versi HTML.
     *
     * <p>Sengaja memakai tabel dan gaya inline, bukan CSS di kepala berkas:
     * banyak klien surel (Outlook desktop terutama) membuang blok style dan
     * tidak mengenal flexbox/grid. Tidak ada gambar dari luar supaya tidak
     * diblokir sebagai pelacak dan tidak bocor kalau surelnya diteruskan.
     */
    private String susunHtml(BlimsSample s, String seharusnya) {
        StringBuilder b = new StringBuilder();
        b.append("<div style=\"margin:0;padding:22px 12px;background:#eef2f1;")
         .append("font-family:Segoe UI,Roboto,Helvetica,Arial,sans-serif\">");
        b.append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" ")
         .append("style=\"max-width:620px;margin:0 auto;width:100%;background:#ffffff;")
         .append("border-radius:10px;overflow:hidden;box-shadow:0 2px 10px rgba(16,32,44,.10)\">");

        if (seharusnya != null) {
            b.append("<tr><td style=\"background:#8a6100;color:#fff;padding:9px 22px;")
             .append("font-size:12.5px;line-height:1.5\"><b>SUREL UJI COBA</b> - aslinya akan ")
             .append("dikirim ke ").append(html(seharusnya)).append(". Tidak perlu ditindaklanjuti.</td></tr>");
        }

        b.append("<tr><td style=\"background:#0d5c4a;color:#ffffff;padding:18px 22px\">")
         .append("<div style=\"font-size:12px;letter-spacing:1.4px;opacity:.85\">PT BADAK NGL &middot; B-LIMS</div>")
         .append("<div style=\"font-size:19px;font-weight:700;margin-top:3px\">Permintaan Persetujuan Sample</div>")
         .append("</td></tr>");

        b.append("<tr><td style=\"padding:20px 22px 6px;font-size:13.5px;color:#33424d;line-height:1.6\">")
         .append("Sample berikut telah di-submit dan menunggu persetujuan Anda sebagai atasan submitter.")
         .append("</td></tr>");

        b.append("<tr><td style=\"padding:6px 22px 0\">")
         .append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
         .append("style=\"font-size:13.2px;color:#22303a\">");
        String[][] r = rincian(s);
        for (int i = 0; i < r.length; i++) {
            String garis = i == 0 ? "" : "border-top:1px solid #eef2f4;";
            b.append("<tr><td style=\"").append(garis)
             .append("padding:8px 10px 8px 0;color:#6b7a86;white-space:nowrap;vertical-align:top;width:38%\">")
             .append(html(r[i][0])).append("</td>")
             .append("<td style=\"").append(garis)
             .append("padding:8px 0;font-weight:600;vertical-align:top\">")
             .append(html(r[i][1])).append("</td></tr>");
        }
        b.append("</table></td></tr>");

        b.append("<tr><td style=\"padding:20px 22px 6px\">")
         .append("<a href=\"").append(html(tautan(s))).append("\" ")
         .append("style=\"display:inline-block;background:#0d5c4a;color:#ffffff;text-decoration:none;")
         .append("padding:11px 22px;border-radius:6px;font-size:14px;font-weight:700\">")
         .append("Buka Halaman Persetujuan</a></td></tr>");

        b.append("<tr><td style=\"padding:8px 22px 18px;font-size:12.2px;color:#6b7a86;line-height:1.6\">")
         .append("Selama belum disetujui, sample ini tidak muncul di <b>Reception and Allocation</b> ")
         .append("sehingga laboratorium belum bisa menerimanya.</td></tr>");

        b.append("<tr><td style=\"background:#f6f9f8;padding:12px 22px;font-size:11.5px;color:#8a97a1;")
         .append("border-top:1px solid #e6ecea\">Surel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.")
         .append("</td></tr>");

        b.append("</table></div>");
        return b.toString();
    }

    /** Meloloskan teks apa adanya ke dalam HTML, tanpa jadi markup. */
    private static String html(String t) {
        if (t == null) {
            return "";
        }
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String nz(String s) {
        return s == null || "null".equals(s) ? "" : s;
    }

    private static String kosongJadiNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    /** Sample code untuk surel; selama belum diterima lab (kode sementara) dipakai nomor RLS. */
    static String kodeUntukSurel(BlimsSample s) {
        if (s == null) return "";
        return s.isKodeSementara() ? "RLS " + (s.getBatchCode() == null ? "" : s.getBatchCode()) : s.getSampleCode();
    }
}
