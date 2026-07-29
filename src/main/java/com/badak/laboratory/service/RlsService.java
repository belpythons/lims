/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.RlsParameter;
import com.badak.laboratory.model.RlsRequest;
import com.badak.laboratory.repository.RlsParameterRepository;
import com.badak.laboratory.repository.RlsRequestRepository;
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
public class RlsService {
    private final RlsRequestRepository rlsRequestRepository;
    private final RlsParameterRepository rlsParameterRepository;
    private final UserRepository userRepository;

    public RlsService(RlsRequestRepository rlsRequestRepository, RlsParameterRepository rlsParameterRepository, UserRepository userRepository) {
        this.rlsRequestRepository = rlsRequestRepository;
        this.rlsParameterRepository = rlsParameterRepository;
        this.userRepository = userRepository;
    }

    public Page<RlsRequest> findAll(Pageable pageable) {
        return this.rlsRequestRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public Optional<RlsRequest> findById(Long id) {
        return this.rlsRequestRepository.findById(id);
    }

    public List<RlsRequest> findByStatus(RlsRequest.RlsStatus status) {
        return this.rlsRequestRepository.findByStatus(status);
    }

    public List<RlsRequest> findByDateRange(LocalDate start, LocalDate end) {
        return this.rlsRequestRepository.findByDateRange(start, end);
    }

    public Page<RlsRequest> searchRls(String code, RlsRequest.RlsStatus status, LocalDate fromDate, LocalDate toDate, String source, String keyword, Pageable pageable) {
        return this.rlsRequestRepository.searchRls(code, status, fromDate, toDate, source, keyword, pageable);
    }

    @Transactional
    public RlsRequest createRequest(RlsRequest request, Long requesterId) {
        request.setRequestCode(this.generateRequestCode());
        request.setStatus(RlsRequest.RlsStatus.NEW);
        request.setRequestDate(LocalDate.now());
        return this.rlsRequestRepository.save(request);
    }

    @Transactional
    public RlsRequest updateRequest(Long id, RlsRequest updated) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        r.setTypeOfSample(updated.getTypeOfSample());
        r.setAmountOfSample(updated.getAmountOfSample());
        r.setSampleSourceType(updated.getSampleSourceType());
        r.setSampleSourceDetail(updated.getSampleSourceDetail());
        r.setTakenBy(updated.getTakenBy());
        r.setSamplingDateTime(updated.getSamplingDateTime());
        r.setParameter(updated.getParameter());
        r.setPriority(updated.getPriority());
        r.setContactPerson(updated.getContactPerson());
        r.setContactPhoneEmail(updated.getContactPhoneEmail());
        r.setAttachmentPath(updated.getAttachmentPath());
        r.setFileDescription(updated.getFileDescription());
        r.setConclusion(updated.getConclusion());
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest submitToManager(Long id) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.NEW) {
            throw new RuntimeException("Hanya request dengan status NEW yang bisa disubmit");
        }
        r.setStatus(RlsRequest.RlsStatus.TO_BE_APPROVED_MANAGER);
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest approveByManager(Long id, Long approverId, boolean approved, String notes) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.TO_BE_APPROVED_MANAGER) {
            throw new RuntimeException("Request harus dalam status TO_BE_APPROVED_MANAGER");
        }
        r.setManagerApprover(this.userRepository.findById(approverId).orElse(null));
        r.setManagerApproveDate(LocalDateTime.now());
        r.setManagerNotes(notes);
        if (approved) {
            r.setStatus(RlsRequest.RlsStatus.TO_BE_APPROVED_LAB);
        } else {
            r.setStatus(RlsRequest.RlsStatus.REJECTED);
        }
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest approveByLab(Long id, Long approverId, boolean approved, String notes) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.TO_BE_APPROVED_LAB) {
            throw new RuntimeException("Request harus dalam status TO_BE_APPROVED_LAB");
        }
        r.setLabApprover(this.userRepository.findById(approverId).orElse(null));
        r.setLabApproveDate(LocalDateTime.now());
        r.setLabNotes(notes);
        if (approved) {
            r.setStatus(RlsRequest.RlsStatus.APPROVED);
        } else {
            r.setStatus(RlsRequest.RlsStatus.REJECTED);
        }
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest deliverSample(Long id) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.APPROVED) {
            throw new RuntimeException("Request harus sudah APPROVED");
        }
        r.setStatus(RlsRequest.RlsStatus.DELIVER_SAMPLE);
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest receiveSample(Long id) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.DELIVER_SAMPLE) {
            throw new RuntimeException("Sampel harus dalam status DELIVER_SAMPLE");
        }
        r.setStatus(RlsRequest.RlsStatus.SAMPLE_RECEIVE);
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest startAnalysis(Long id, Long analystId) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.SAMPLE_RECEIVE) {
            throw new RuntimeException("Sampel harus dalam status SAMPLE_RECEIVE");
        }
        r.setStatus(RlsRequest.RlsStatus.IN_PROGRESS_ANALYSIS);
        r.setAnalyst(this.userRepository.findById(analystId).orElse(null));
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest submitValidation(Long id, String notes) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.IN_PROGRESS_ANALYSIS) {
            throw new RuntimeException("Analisis harus dalam status IN_PROGRESS_ANALYSIS");
        }
        r.setStatus(RlsRequest.RlsStatus.VALIDATION_PROCESS);
        r.setAnalystNotes(notes);
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest validate(Long id, Long validatorId, boolean valid, String notes) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.VALIDATION_PROCESS) {
            throw new RuntimeException("Request harus dalam status VALIDATION_PROCESS");
        }
        r.setValidator(this.userRepository.findById(validatorId).orElse(null));
        r.setValidationDate(LocalDateTime.now());
        r.setValidationNotes(notes);
        if (valid) {
            r.setStatus(RlsRequest.RlsStatus.VERIFICATION);
        } else {
            r.setStatus(RlsRequest.RlsStatus.IN_PROGRESS_ANALYSIS);
        }
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest verify(Long id, Long verifierId, boolean verified, String notes) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.VERIFICATION) {
            throw new RuntimeException("Request harus dalam status VERIFICATION");
        }
        r.setVerifier(this.userRepository.findById(verifierId).orElse(null));
        r.setVerificationDate(LocalDateTime.now());
        r.setVerificationNotes(notes);
        if (verified) {
            r.setStatus(RlsRequest.RlsStatus.COMPLETED);
            r.setCompletedDate(LocalDateTime.now());
        } else {
            r.setStatus(RlsRequest.RlsStatus.IN_PROGRESS_ANALYSIS);
        }
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public RlsRequest saveParameters(Long requestId, List<RlsParameter> params) {
        RlsRequest r = (RlsRequest)this.rlsRequestRepository.findById(requestId).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        this.rlsParameterRepository.deleteByRlsRequestId(requestId);
        r.getParameters().clear();
        for (int i = 0; i < params.size(); ++i) {
            RlsParameter p = params.get(i);
            p.setRlsRequest(r);
            p.setSortOrder(i + 1);
            if (p.getTestResult() != null && p.getMinValue() != null && p.getMaxValue() != null) {
                try {
                    double result = Double.parseDouble(p.getTestResult());
                    if (result >= p.getMinValue().doubleValue() && result <= p.getMaxValue().doubleValue()) {
                        p.setResultStatus(RlsParameter.ResultStatus.PASS);
                    } else {
                        p.setResultStatus(RlsParameter.ResultStatus.FAIL);
                    }
                }
                catch (NumberFormatException e) {
                    p.setResultStatus(RlsParameter.ResultStatus.NOT_TESTED);
                }
            }
            r.getParameters().add(p);
        }
        return this.rlsRequestRepository.save(r);
    }

    @Transactional
    public void deleteRequest(Long id) {
        this.rlsRequestRepository.deleteById(id);
    }

    public List<Map<String, Object>> getStatusSummary(LocalDate start, LocalDate end) {
        List<Object[]> results = this.rlsRequestRepository.getStatusSummary(start, end);
        ArrayList<Map<String, Object>> summary = new ArrayList<Map<String, Object>>();
        for (Object[] row : results) {
            LinkedHashMap<String, Object> entry = new LinkedHashMap<String, Object>();
            entry.put("count", row[0]);
            entry.put("status", row[1]);
            summary.add(entry);
        }
        return summary;
    }

    private String generateRequestCode() {
        String datePart = LocalDate.now().toString().replace("-", "");
        long count = this.rlsRequestRepository.count() + 1L;
        return String.format("RLS/%s/%04d", datePart, count);
    }
}

