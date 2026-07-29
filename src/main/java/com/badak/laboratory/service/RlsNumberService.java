package com.badak.laboratory.service;

import com.badak.laboratory.model.NumberSequence;
import com.badak.laboratory.repository.NumberSequenceRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Penghasil nomor RLS yang atomik, unik, dan dapat dikonfigurasi.
 *
 * <p>Non-Routine memakai grup {@code RLS_NON_ROUTINE}. Routine & Preventive
 * SENGAJA memakai grup terpisah bila nanti dibangun ("RLS No. Routine &
 * Preventive dibedakan dari Non-Routine"), namun TIDAK dibuat sekarang.</p>
 *
 * <p>Nomor dihasilkan di dalam transaction pemanggil (mis. saat submit Register
 * Non-Routine) dengan pessimistic row-lock pada baris sequence, sehingga tidak
 * mungkin duplikat walau submit bersamaan. Unique constraint pada kolom
 * {@code rls_number} adalah jaring pengaman terakhir.</p>
 */
@Service
public class RlsNumberService {
    public static final String GROUP_NON_ROUTINE = "RLS_NON_ROUTINE";
    private static final String NR_PREFIX = "RLS-NR";
    private static final int NR_PAD = 4;
    private static final String NR_FORMAT = "{prefix}/{year}/{seq}";

    private final NumberSequenceRepository repo;
    private final NumberSequenceInitializer initializer;
    private final ZoneId zone;

    public RlsNumberService(NumberSequenceRepository repo,
                            NumberSequenceInitializer initializer,
                            @Value("${app.timezone:Asia/Makassar}") String tz) {
        this.repo = repo;
        this.initializer = initializer;
        ZoneId z;
        try {
            z = ZoneId.of(tz);
        } catch (Exception e) {
            z = ZoneId.of("Asia/Makassar");
        }
        this.zone = z;
    }

    /**
     * Ambil nomor RLS Non-Routine berikutnya. HARUS dipanggil di dalam
     * transaction submit agar lock dipertahankan sampai commit.
     */
    @Transactional
    public String nextNonRoutine() {
        int year = LocalDate.now(this.zone).getYear();
        int month = 0; // seri tahunan; ubah bila client minta reset per bulan
        this.initializer.ensureRow(GROUP_NON_ROUTINE, NR_PREFIX, year, month, NR_PAD, NR_FORMAT);
        NumberSequence s = this.repo.lockByGroupPeriod(GROUP_NON_ROUTINE, year, month)
                .orElseThrow(() -> new IllegalStateException("Sequence RLS Non-Routine tidak tersedia."));
        long n = s.getLastNumber() + 1L;
        s.setLastNumber(n);
        s.setUpdatedAt(LocalDateTime.now(this.zone));
        this.repo.save(s);
        return s.render(n);
    }
}
