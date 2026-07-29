package com.badak.laboratory.service;

import com.badak.laboratory.model.NumberSequence;
import com.badak.laboratory.repository.NumberSequenceRepository;
import java.time.LocalDateTime;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menjamin baris {@link NumberSequence} untuk suatu (group, year, month) ada,
 * pada transaction TERPISAH (REQUIRES_NEW) sehingga insert baris pertama tidak
 * mengontaminasi transaction submit utama bila terjadi duplikasi karena race.
 *
 * Dipisah dari {@code RlsNumberService} agar anotasi REQUIRES_NEW benar-benar
 * lewat proxy Spring (bukan self-invocation). Plain Java (build -proc:none).
 */
@Service
public class NumberSequenceInitializer {
    private final NumberSequenceRepository repo;

    public NumberSequenceInitializer(NumberSequenceRepository repo) {
        this.repo = repo;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void ensureRow(String group, String prefix, int year, int month, int pad, String format) {
        if (this.repo.findBySequenceGroupAndPeriodYearAndPeriodMonth(group, year, month).isPresent()) {
            return;
        }
        try {
            NumberSequence s = new NumberSequence();
            s.setSequenceGroup(group);
            s.setPrefix(prefix);
            s.setPeriodYear(year);
            s.setPeriodMonth(month);
            s.setLastNumber(0L);
            s.setPadWidth(pad);
            s.setFormat(format);
            s.setUpdatedAt(LocalDateTime.now());
            this.repo.saveAndFlush(s);
        } catch (DataIntegrityViolationException dup) {
            // Baris sudah dibuat thread lain secara bersamaan; abaikan.
        }
    }
}
