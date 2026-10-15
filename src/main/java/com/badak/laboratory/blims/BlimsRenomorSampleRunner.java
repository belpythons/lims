package com.badak.laboratory.blims;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Penomoran ulang sekali jalan (15 Okt 2026): sample uji coba Lab yang terdaftar
 * SEBELUM format B{yy}-{kode}-{nnnn} berlaku masih memakai kode lama
 * (mis. WL-P36-PU36V7-ID-2026-0001).
 *
 * <p>Hanya menyentuh sample yang TAMPIL (findSamples menyaring
 * blims.sample.tampil-sejak) dan kodenya bukan format baru maupun kode
 * sementara. Sudah diterima lab -> nomor resmi baru; belum diterima -> kode
 * sementara (nomor resmi dibuat saat Receive). Hasil uji tertaut lewat id
 * sample, jadi tidak ikut berubah. Menyala hanya bila
 * {@code blims.sample.renomor-format-baru=true}; aman diulang.
 */
@Component
@Profile("!test")
public class BlimsRenomorSampleRunner implements ApplicationRunner {

    static final Pattern FORMAT_BARU = Pattern.compile("^B\\d{2}-[0-9A-Za-z]+-\\d{4,}$");
    static final List<String> BELUM_DITERIMA = Arrays.asList("Registered", "Submitted", "Approved by Superior");

    private final BlimsService svc;

    @Value("${blims.sample.renomor-format-baru:false}")
    private boolean aktif;

    public BlimsRenomorSampleRunner(BlimsService svc) {
        this.svc = svc;
    }

    static boolean perluDiganti(BlimsSample s) {
        String k = s.getSampleCode() == null ? "" : s.getSampleCode().trim();
        if (k.isEmpty() || s.isKodeSementara()) return false;
        if (!FORMAT_BARU.matcher(k).matches()) return true;
        // format baru tapi deret salah: rutin harus 5001+, non-rutin 0001-5000
        int nomor = Integer.parseInt(k.substring(k.lastIndexOf('-') + 1));
        return s.isRutin() != (nomor > BlimsService.BATAS_RUTIN);
    }

    /** Koreksi kode satu-satu, "LAMA:BARU,LAMA2:BARU2" (blims.sample.ganti-kode). Baru tidak boleh sudah dipakai. */
    @Value("${blims.sample.ganti-kode:}")
    private String gantiKode;

    @Override
    public void run(ApplicationArguments args) {
        if (gantiKode != null && !gantiKode.trim().isEmpty()) {
            for (String pasang : gantiKode.split(",")) {
                String[] p = pasang.trim().split(":");
                if (p.length != 2) continue;
                BlimsSample s = this.svc.sampleByCode(p[0].trim());
                if (s == null || this.svc.sampleByCode(p[1].trim()) != null) {
                    System.out.println("[renomor] lewati " + pasang + " (lama tidak ada / baru sudah dipakai)");
                    continue;
                }
                s.setSampleCode(p[1].trim());
                this.svc.save(s);
                System.out.println("[renomor] " + p[0].trim() + " -> " + p[1].trim() + " (koreksi)");
            }
        }
        if (!aktif) return;
        if (this.svc.sejak() == null) {
            System.out.println("[renomor] blims.sample.tampil-sejak kosong - dilewati demi keamanan (semua sample akan tersentuh)");
            return;
        }
        int n = 0;
        List<BlimsSample> daftar = new java.util.ArrayList<>(this.svc.findSamples(null, null, null, null, null, null, null, null));
        daftar.sort(java.util.Comparator.comparing(BlimsSample::getId));   // nomor mengikuti urutan daftar
        for (BlimsSample s : daftar) {
            if (!perluDiganti(s)) continue;
            String lama = s.getSampleCode();
            String baru = BELUM_DITERIMA.contains(s.getStatus())
                    ? BlimsSample.kodeSementara()
                    : this.svc.nextSampleCode(s.getSubstanceCode(), s.isRutin());
            s.setSampleCode(baru);
            this.svc.save(s);
            n++;
            System.out.println("[renomor] " + lama + " -> " + baru + " (" + s.getStatus() + ")");
        }
        System.out.println("[renomor] selesai: " + n + " sample diberi kode format baru");
    }
}
