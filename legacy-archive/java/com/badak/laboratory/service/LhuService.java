/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.LhuDetail;
import com.badak.laboratory.model.LhuForm;
import com.badak.laboratory.repository.LhuDetailRepository;
import com.badak.laboratory.repository.LhuFormRepository;
import com.badak.laboratory.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LhuService {
    private final LhuFormRepository lhuFormRepository;
    private final LhuDetailRepository lhuDetailRepository;
    private final UserRepository userRepository;

    public LhuService(LhuFormRepository lhuFormRepository, LhuDetailRepository lhuDetailRepository, UserRepository userRepository) {
        this.lhuFormRepository = lhuFormRepository;
        this.lhuDetailRepository = lhuDetailRepository;
        this.userRepository = userRepository;
    }

    public Page<LhuForm> findAll(Pageable pageable) {
        return this.lhuFormRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public Optional<LhuForm> findById(Long id) {
        return this.lhuFormRepository.findById(id);
    }

    public List<LhuForm> findByStatus(LhuForm.FormStatus status) {
        return this.lhuFormRepository.findByStatus(status);
    }

    public List<LhuForm> findByDateRange(LocalDate start, LocalDate end) {
        return this.lhuFormRepository.findByDateRange(start, end);
    }

    @Transactional
    public LhuForm createForm(LhuForm form, Long analystId) {
        form.setFormNumber(this.generateFormNumber());
        form.setStatus(LhuForm.FormStatus.DRAFT);
        if (analystId != null) {
            form.setAnalyst(this.userRepository.findById(analystId).orElse(null));
        }
        if (form.getDetails() != null) {
            for (LhuDetail detail : form.getDetails()) {
                detail.setLhuForm(form);
            }
        }
        return this.lhuFormRepository.save(form);
    }

    @Transactional
    public LhuForm updateForm(Long id, LhuForm updatedForm) {
        LhuForm form = (LhuForm)this.lhuFormRepository.findById(id).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        form.setSampleCode(updatedForm.getSampleCode());
        form.setSampleName(updatedForm.getSampleName());
        form.setSampleType(updatedForm.getSampleType());
        form.setSampleSource(updatedForm.getSampleSource());
        form.setSamplingDate(updatedForm.getSamplingDate());
        form.setSamplingPoint(updatedForm.getSamplingPoint());
        form.setSampledBy(updatedForm.getSampledBy());
        form.setReceivedDate(updatedForm.getReceivedDate());
        form.setAnalysisStartDate(updatedForm.getAnalysisStartDate());
        form.setAnalysisEndDate(updatedForm.getAnalysisEndDate());
        form.setTestMethod(updatedForm.getTestMethod());
        form.setTestStandard(updatedForm.getTestStandard());
        form.setEquipmentUsed(updatedForm.getEquipmentUsed());
        form.setEnvironmentalCondition(updatedForm.getEnvironmentalCondition());
        form.setConclusion(updatedForm.getConclusion());
        form.setNotes(updatedForm.getNotes());
        return this.lhuFormRepository.save(form);
    }

    @Transactional
    public LhuForm updateDetails(Long formId, List<LhuDetail> details) {
        LhuForm form = (LhuForm)this.lhuFormRepository.findById(formId).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        this.lhuDetailRepository.deleteByLhuFormId(formId);
        form.getDetails().clear();
        for (int i = 0; i < details.size(); ++i) {
            LhuDetail detail = details.get(i);
            detail.setLhuForm(form);
            detail.setSortOrder(i + 1);
            if (detail.getTestResult() != null && detail.getMinValue() != null && detail.getMaxValue() != null) {
                try {
                    double result = Double.parseDouble(detail.getTestResult());
                    if (result >= detail.getMinValue().doubleValue() && result <= detail.getMaxValue().doubleValue()) {
                        detail.setResultStatus(LhuDetail.ResultStatus.PASS);
                    } else {
                        detail.setResultStatus(LhuDetail.ResultStatus.FAIL);
                    }
                }
                catch (NumberFormatException e) {
                    detail.setResultStatus(LhuDetail.ResultStatus.NOT_TESTED);
                }
            }
            form.getDetails().add(detail);
        }
        return this.lhuFormRepository.save(form);
    }

    @Transactional
    public LhuForm submitForReview(Long formId) {
        LhuForm form = (LhuForm)this.lhuFormRepository.findById(formId).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        if (form.getDetails().isEmpty()) {
            throw new RuntimeException("Form harus memiliki minimal 1 parameter pengujian");
        }
        form.setStatus(LhuForm.FormStatus.REVIEW);
        form.setAnalystSignDate(LocalDateTime.now());
        return this.lhuFormRepository.save(form);
    }

    @Transactional
    public LhuForm reviewForm(Long formId, Long reviewerId, boolean approved, String notes) {
        LhuForm form = (LhuForm)this.lhuFormRepository.findById(formId).orElseThrow(() -> new RuntimeException("Form LHU tidak ditemukan"));
        if (form.getStatus() != LhuForm.FormStatus.REVIEW) {
            throw new RuntimeException("Form harus dalam status REVIEW untuk direview");
        }
        form.setReviewer(this.userRepository.findById(reviewerId).orElse(null));
        form.setReviewerSignDate(LocalDateTime.now());
        if (approved) {
            form.setStatus(LhuForm.FormStatus.APPROVED);
            form.setApproverSignDate(LocalDateTime.now());
        } else {
            form.setStatus(LhuForm.FormStatus.REVISED);
            form.setNotes((String)(form.getNotes() != null ? form.getNotes() + "; " : "") + "Review note: " + notes);
        }
        return this.lhuFormRepository.save(form);
    }

    @Transactional
    public void deleteForm(Long id) {
        this.lhuFormRepository.deleteById(id);
    }

    public List<Map<String, Object>> getFormStatusSummary(LocalDate start, LocalDate end) {
        List<Object[]> results = this.lhuFormRepository.getFormStatusSummary(start, end);
        ArrayList<Map<String, Object>> summary = new ArrayList<Map<String, Object>>();
        for (Object[] row : results) {
            LinkedHashMap<String, Object> entry = new LinkedHashMap<String, Object>();
            entry.put("count", row[0]);
            entry.put("status", row[1]);
            summary.add(entry);
        }
        return summary;
    }

    private String generateFormNumber() {
        String datePart = LocalDate.now().toString().replace("-", "");
        int count = (int)(this.lhuFormRepository.count() + 1L);
        return String.format("LHU/%s/%04d", datePart, count);
    }
}

