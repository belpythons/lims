/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.LabModuleRecord;
import com.badak.laboratory.repository.LabModuleRecordRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;
import java.util.NoSuchElementException;

@Service
public class LabModuleService {
    public static final List<String> SHIFTS = Arrays.asList("PAGI", "SORE", "MALAM");
    public static final List<String> TRAINS = Arrays.asList("Train A", "Train B", "Train C", "Train D", "Train E", "Train F", "Train G", "Train H");
    public static final List<String> VALUE_UNITS = Arrays.asList("mg/L", "ppm", "ppb", "\u00b5S/cm", "pH", "\u00b0C", "%", "mol%", "wt%", "mg/Nm\u00b3", "cSt", "kg/m\u00b3", "BTU/SCF", "MJ/m\u00b3", "psi", "psig", "ppmv", "ppbv", "\u00b5g/Nm\u00b3", "mg KOH/g", "lb/MMSCF", "count", "rating", "code");
    private static final DateTimeFormatter SAMPLE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final LabModuleRecordRepository repository;

    public LabModuleService(LabModuleRecordRepository repository) {
        this.repository = repository;
    }

    public Page<LabModuleRecord> search(String slug, LocalDate start, LocalDate end, String shift, LabModuleRecord.Status status, String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 5), 200));
        return this.repository.search(slug, start, end, LabModuleService.emptyToNull(shift), status, LabModuleService.emptyToNull(keyword), pageable);
    }

    public Optional<LabModuleRecord> findById(Long id) {
        return this.repository.findById(id);
    }

    public long countBySlug(String slug) {
        return this.repository.countByModuleSlug(slug);
    }

    public long countByStatus(String slug, LabModuleRecord.Status status) {
        return this.repository.countByModuleSlugAndStatus(slug, status);
    }

    public String generateSampleCode(String slug, LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }
        String abbrev = LabModuleService.abbreviate(slug);
        String dateStr = SAMPLE_DATE.format(date);
        String prefix = abbrev + "-" + dateStr + "-";
        long count = this.repository.countByModuleSlugAndSampleCodeStartingWith(slug, prefix);
        return String.format("%s%03d", prefix, count + 1L);
    }

    private static String abbreviate(String slug) {
        String[] parts = slug.toUpperCase().split("-");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && i < 2; ++i) {
            sb.append(parts[i].substring(0, Math.min(3, parts[i].length())));
            if (i >= parts.length - 1 || i >= 1) continue;
            sb.append('-');
        }
        return sb.toString();
    }

    @Transactional
    public LabModuleRecord save(LabModuleRecord r, String createdBy) {
        if (r.getId() == null) {
            r.setCreatedBy(createdBy);
            r.setCreatedAt(LocalDateTime.now());
            if (r.getSampleCode() == null || r.getSampleCode().trim().isEmpty()) {
                r.setSampleCode(this.generateSampleCode(r.getModuleSlug(), r.getShiftDate()));
            }
            if (r.getStatus() == null) {
                r.setStatus(LabModuleRecord.Status.DRAFT);
            }
        }
        return this.repository.save(r);
    }

    @Transactional
    public LabModuleRecord update(Long id, LabModuleRecord updated) {
        LabModuleRecord r = (LabModuleRecord)this.repository.findById(id).orElseThrow(() -> new RuntimeException("Record tidak ditemukan: id=" + id));
        if (updated.getSampleCode() != null && !updated.getSampleCode().trim().isEmpty()) {
            r.setSampleCode(updated.getSampleCode());
        }
        r.setSampleSource(updated.getSampleSource());
        r.setSampledAt(updated.getSampledAt());
        r.setSampledBy(updated.getSampledBy());
        r.setReceivedAt(updated.getReceivedAt());
        r.setShiftDate(updated.getShiftDate());
        r.setShift(updated.getShift());
        r.setPlant(updated.getPlant());
        r.setTrain(updated.getTrain());
        r.setSubUnit(updated.getSubUnit());
        r.setTestMethod(updated.getTestMethod());
        r.setMethodReference(updated.getMethodReference());
        r.setParameterName(updated.getParameterName());
        r.setValueMin(updated.getValueMin());
        r.setValueMax(updated.getValueMax());
        r.setValueActual(updated.getValueActual());
        r.setValueUnit(updated.getValueUnit());
        r.setMeasurementUncertainty(updated.getMeasurementUncertainty());
        r.setNotes(updated.getNotes());
        r.setAnalyst(updated.getAnalyst());
        if (r.getAnalyst() != null && !r.getAnalyst().trim().isEmpty() && r.getAnalyzedAt() == null) {
            r.setAnalyzedAt(LocalDateTime.now());
            if (r.getStatus() == LabModuleRecord.Status.DRAFT) {
                r.setStatus(LabModuleRecord.Status.ANALYZED);
            }
        }
        return this.repository.save(r);
    }

    @Transactional
    public LabModuleRecord submitForReview(Long id) {
        LabModuleRecord r = (LabModuleRecord)this.repository.findById(id).orElseThrow(NoSuchElementException::new);
        if (r.getStatus() != LabModuleRecord.Status.DRAFT && r.getStatus() != LabModuleRecord.Status.ANALYZED) {
            throw new IllegalStateException("Hanya record DRAFT/ANALYZED yang bisa di-submit untuk review");
        }
        if (r.getValueActual() == null && r.getParameterName() == null) {
            throw new IllegalStateException("Result kosong \u2014 tidak bisa di-submit");
        }
        r.setStatus(LabModuleRecord.Status.REVIEWED);
        return this.repository.save(r);
    }

    @Transactional
    public LabModuleRecord approve(Long id, String approver) {
        LabModuleRecord r = (LabModuleRecord)this.repository.findById(id).orElseThrow(NoSuchElementException::new);
        if (r.getStatus() != LabModuleRecord.Status.REVIEWED) {
            throw new IllegalStateException("Hanya record REVIEWED yang bisa di-approve");
        }
        r.setApprovedBy(approver);
        r.setApprovedAt(LocalDateTime.now());
        r.setStatus(LabModuleRecord.Status.APPROVED);
        return this.repository.save(r);
    }

    @Transactional
    public LabModuleRecord reject(Long id, String reviewer, String reason) {
        LabModuleRecord r = (LabModuleRecord)this.repository.findById(id).orElseThrow(NoSuchElementException::new);
        if (r.getStatus() != LabModuleRecord.Status.REVIEWED && r.getStatus() != LabModuleRecord.Status.ANALYZED) {
            throw new IllegalStateException("Hanya record ANALYZED/REVIEWED yang bisa di-reject");
        }
        r.setReviewer(reviewer);
        r.setReviewedAt(LocalDateTime.now());
        r.setRejectionReason(reason);
        r.setStatus(LabModuleRecord.Status.REJECTED);
        return this.repository.save(r);
    }

    @Transactional
    public LabModuleRecord markReported(Long id) {
        LabModuleRecord r = (LabModuleRecord)this.repository.findById(id).orElseThrow(NoSuchElementException::new);
        if (r.getStatus() != LabModuleRecord.Status.APPROVED) {
            throw new IllegalStateException("Hanya record APPROVED yang bisa di-mark REPORTED");
        }
        r.setStatus(LabModuleRecord.Status.REPORTED);
        return this.repository.save(r);
    }

    @Transactional
    public void delete(Long id) {
        this.repository.deleteById(id);
    }

    private static String emptyToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s;
    }
}

