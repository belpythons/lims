/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.dto.SampleRegisterForm;
import com.badak.laboratory.model.Area;
import com.badak.laboratory.model.DetailArea;
import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.RoutineSchedule;
import com.badak.laboratory.model.Sample;
import com.badak.laboratory.model.SampleBatch;
import com.badak.laboratory.model.SampleTest;
import com.badak.laboratory.model.SampleType;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.SubUnit;
import com.badak.laboratory.model.Substance;
import com.badak.laboratory.model.Unit;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.AreaRepository;
import com.badak.laboratory.repository.DetailAreaRepository;
import com.badak.laboratory.repository.ParameterRepository;
import com.badak.laboratory.repository.RoutineScheduleRepository;
import com.badak.laboratory.repository.SampleBatchRepository;
import com.badak.laboratory.repository.SampleRepository;
import com.badak.laboratory.repository.SampleTestRepository;
import com.badak.laboratory.repository.SampleTypeRepository;
import com.badak.laboratory.repository.SubUnitRepository;
import com.badak.laboratory.repository.SubstanceRepository;
import com.badak.laboratory.repository.UnitRepository;
import com.badak.laboratory.repository.WorkerRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LabDataService {
    private final SampleBatchRepository batchRepo;
    private final SampleRepository sampleRepo;
    private final SampleTestRepository testRepo;
    private final RoutineScheduleRepository scheduleRepo;
    private final SubstanceRepository substanceRepo;
    private final ParameterRepository parameterRepo;
    private final SampleTypeRepository sampleTypeRepo;
    private final WorkerRepository workerRepo;
    private final RlsNumberService rlsNumberService;
    private final AreaRepository areaRepo;
    private final DetailAreaRepository detailAreaRepo;
    private final UnitRepository unitRepo;
    private final SubUnitRepository subUnitRepo;
    private static final ZoneId WITA = ZoneId.of("Asia/Makassar");

    public LabDataService(SampleBatchRepository batchRepo, SampleRepository sampleRepo, SampleTestRepository testRepo, RoutineScheduleRepository scheduleRepo, SubstanceRepository substanceRepo, ParameterRepository parameterRepo, SampleTypeRepository sampleTypeRepo, WorkerRepository workerRepo, RlsNumberService rlsNumberService, AreaRepository areaRepo, DetailAreaRepository detailAreaRepo, UnitRepository unitRepo, SubUnitRepository subUnitRepo) {
        this.batchRepo = batchRepo;
        this.sampleRepo = sampleRepo;
        this.testRepo = testRepo;
        this.scheduleRepo = scheduleRepo;
        this.substanceRepo = substanceRepo;
        this.parameterRepo = parameterRepo;
        this.sampleTypeRepo = sampleTypeRepo;
        this.workerRepo = workerRepo;
        this.rlsNumberService = rlsNumberService;
        this.areaRepo = areaRepo;
        this.detailAreaRepo = detailAreaRepo;
        this.unitRepo = unitRepo;
        this.subUnitRepo = subUnitRepo;
    }

    @Transactional
    public SampleBatch generateRoutineBatch(LocalDate date, Shift shift, Long submitterId, String createdBy) {
        List<RoutineSchedule> schedules = this.scheduleRepo.findByDayOfWeekAndShiftAndActiveTrue(date.getDayOfWeek(), shift);
        SampleBatch batch = SampleBatch.builder().category("ROUTINE").shift(shift).sampleDate(date).submitter(submitterId != null ? (Worker)this.workerRepo.findById(submitterId).orElse(null) : null).createdBy(createdBy).createdAt(LocalDateTime.now()).build();
        batch = this.batchRepo.save(batch);
        batch.setBatchCode("RTN-" + date.toString().replace("-", "") + "-" + batch.getId());
        this.batchRepo.save(batch);
        LocalDateTime target = LocalDateTime.of(shift.isTargetNextDay() ? date.plusDays(1L) : date, shift.getTargetTime());
        for (RoutineSchedule sch : schedules) {
            Sample s = Sample.builder().batch(batch).substance(sch.getSubstance()).urgency("NORMAL").dateOfSampling(date).timeOfSampling(shift.getSamplingTime()).targetCompletion(target).status("REGISTERED").build();
            s = this.sampleRepo.save(s);
            s.setSampleCode("SMP-" + s.getId());
            for (Parameter p : sch.getParameters()) {
                s.getTests().add(SampleTest.builder().sample(s).parameter(p).status("PENDING").build());
            }
            s = this.sampleRepo.save(s);
            batch.getSamples().add(s);
        }
        return batch;
    }

    @Transactional
    public Sample registerExtraSample(Long submitterId, LocalDate date, Shift shift, Long substanceId, Long sampleTypeId, String urgency, List<Long> parameterIds, String description, String createdBy) {
        SampleBatch batch = SampleBatch.builder().category("EXTRA").shift(shift).sampleDate(date).submitter(submitterId != null ? (Worker)this.workerRepo.findById(submitterId).orElse(null) : null).createdBy(createdBy).createdAt(LocalDateTime.now()).build();
        batch = this.batchRepo.save(batch);
        batch.setBatchCode("EXT-" + date.toString().replace("-", "") + "-" + batch.getId());
        this.batchRepo.save(batch);
        LocalDateTime target = shift != null ? LocalDateTime.of(shift.isTargetNextDay() ? date.plusDays(1L) : date, shift.getTargetTime()) : date.atTime(17, 0);
        Sample s = Sample.builder().batch(batch).substance(substanceId != null ? (Substance)this.substanceRepo.findById(substanceId).orElse(null) : null).sampleType(sampleTypeId != null ? (SampleType)this.sampleTypeRepo.findById(sampleTypeId).orElse(null) : null).urgency(urgency != null ? urgency : "NORMAL").dateOfSampling(date).timeOfSampling(shift != null ? shift.getSamplingTime() : null).targetCompletion(target).description(description).status("REGISTERED").build();
        s = this.sampleRepo.save(s);
        s.setSampleCode("SMP-" + s.getId());
        Sample saved = s;
        if (parameterIds != null) {
            for (Long pid : parameterIds) {
                this.parameterRepo.findById(pid).ifPresent(p -> saved.getTests().add(SampleTest.builder().sample(saved).parameter((Parameter)p).status("PENDING").build()));
            }
        }
        return this.sampleRepo.save(saved);
    }

    @Transactional
    public Sample registerFromForm(SampleRegisterForm f, String createdBy) {
        // --- Waktu: utamakan field baru (datetime), fallback ke field lama ---
        LocalDateTime samplingDT = this.parseDateTime(f.getSamplingDateTime());
        LocalDateTime targetDT = this.parseDateTime(f.getTargetCompletionDateTime());
        LocalDate date = samplingDT != null ? samplingDT.toLocalDate() : this.parseDate(f.getDateOfSampling(), LocalDate.now(WITA));
        LocalTime samplingTime = samplingDT != null ? samplingDT.toLocalTime() : this.parseTime(f.getTimeSampled());
        // Validasi server-side: Target Completion minimal 5 jam setelah Sampling (juga dicek di FE).
        if (samplingDT != null && targetDT != null && targetDT.isBefore(samplingDT.plusHours(5L))) {
            throw new IllegalArgumentException("Target Completion Date minimal 5 jam setelah Sampling Date & Time.");
        }
        Shift shift = this.parseShift(f.getShift());
        SampleBatch batch = f.getBatchId() != null ? (SampleBatch)this.batchRepo.findById(f.getBatchId()).orElse(null) : null;
        if (batch == null) {
            batch = SampleBatch.builder().category("EXTRA").sampleDate(date).shift(shift).submitter(this.resolveSubmitter(f.getSubmitterId(), f.getSubmitterNik(), f.getSubmitterName(), f.getSubmitterDept(), f.getSubmitterSection(), f.getSubmitterJabatan())).createdBy(createdBy).createdAt(LocalDateTime.now()).build();
            batch = this.batchRepo.save(batch);
            batch.setBatchCode("EXT-" + date.toString().replace("-", "") + "-" + batch.getId());
            // Register Non-Routine Sample: nomor RLS atomik + metadata header.
            batch.setRequestType("NON_ROUTINE");
            batch.setIssueDate(LocalDate.now(WITA));
            batch.setRlsNumber(this.rlsNumberService.nextNonRoutine());
            this.batchRepo.save(batch);
        }
        Substance sub = f.getSubstanceId() != null ? (Substance)this.substanceRepo.findById(f.getSubstanceId()).orElse(null) : null;
        SampleType sampleType = f.getSampleTypeId() != null ? (SampleType)this.sampleTypeRepo.findById(f.getSampleTypeId()).orElse(null) : (sub != null ? sub.getSampleType() : null);
        LocalDate legacyTarget = this.parseDate(f.getTargetCompletionDate(), null);
        LocalDateTime targetCompletion = targetDT != null ? targetDT : (legacyTarget != null ? legacyTarget.atTime(17, 0) : (shift != null ? LocalDateTime.of(shift.isTargetNextDay() ? date.plusDays(1L) : date, shift.getTargetTime()) : null));
        Sample s = Sample.builder().batch(batch).substance(sub).sampleType(sampleType).urgency(f.isHighPriority() ? "HIGH" : "NORMAL").dateOfSampling(date).timeOfSampling(samplingTime != null ? samplingTime : (shift != null ? shift.getSamplingTime() : null)).targetCompletion(targetCompletion).dueDate(this.parseDate(f.getDueDate(), null)).availableDate(this.parseDate(f.getAvailableDate(), null)).description(f.getDescription()).sampleSize(f.getSampleSize()).sampleUnit(f.getSampleUnit()).containerType(f.getContainerType()).storageLocation(f.getStorageLocation()).site(f.getSite()).courier(f.getCourier()).lotNumber(f.getLotNumber()).autoReceive(f.isAutoReceive()).autoPrepare(f.isAutoPrepare()).status("REGISTERED").build();
        // --- Field baru (setter — tidak ada di builder Lombok) ---
        // Sumber kebenaran hierarki = master Substance; fallback ke id eksplisit dari form.
        if (sub != null && sub.getDetailArea() != null) {
            s.setPlant(sub.getDetailArea());
            if (sub.getDetailArea().getArea() != null) {
                s.setSourceLocation(sub.getDetailArea().getArea());
            }
        }
        if (sub != null && sub.getUnit() != null) {
            s.setUnit(sub.getUnit());
        }
        if (sub != null && sub.getSubUnit() != null) {
            s.setSubUnit(sub.getSubUnit());
        }
        if (s.getSourceLocation() == null && f.getSourceLocationId() != null) {
            s.setSourceLocation((Area)this.areaRepo.findById(f.getSourceLocationId()).orElse(null));
        }
        if (s.getPlant() == null && f.getPlantId() != null) {
            s.setPlant((DetailArea)this.detailAreaRepo.findById(f.getPlantId()).orElse(null));
        }
        if (s.getUnit() == null && f.getUnitId() != null) {
            s.setUnit((Unit)this.unitRepo.findById(f.getUnitId()).orElse(null));
        }
        if (s.getSubUnit() == null && f.getSubUnitId() != null) {
            s.setSubUnit((SubUnit)this.subUnitRepo.findById(f.getSubUnitId()).orElse(null));
        }
        s.setAmountOfSample(f.getAmountOfSample());
        if (f.getAttachmentPath() != null && !f.getAttachmentPath().trim().isEmpty()) {
            s.setAttachmentPath(f.getAttachmentPath());
        }
        if (f.isAutoPrepare()) {
            s.setStatus("PREPARED");
        } else if (f.isAutoReceive()) {
            s.setStatus("RECEIVED");
        }
        s = this.sampleRepo.save(s);
        s.setSampleCode("SMP-" + s.getId());
        Sample saved = s;
        if (f.getParameterIds() != null) {
            for (Long pid : f.getParameterIds()) {
                this.parameterRepo.findById(pid).ifPresent(p -> saved.getTests().add(SampleTest.builder().sample(saved).parameter((Parameter)p).status("PENDING").build()));
            }
        }
        return this.sampleRepo.save(saved);
    }

    private LocalDateTime parseDateTime(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        String v = s.trim().replace(' ', 'T');
        try {
            return LocalDateTime.parse(v);
        }
        catch (Exception e) {
            try {
                return LocalDate.parse(v).atStartOfDay();
            }
            catch (Exception e2) {
                return null;
            }
        }
    }

    @Transactional
    public Worker resolveSubmitter(Long fallbackId, String nik, String name, String dept, String section, String jabatan) {
        if (name != null && !name.trim().isEmpty()) {
            Worker w = nik != null && !nik.trim().isEmpty() ? this.workerRepo.findFirstByNopeg(nik).orElseGet(Worker::new) : new Worker();
            w.setName(name);
            if (nik != null && !nik.trim().isEmpty()) {
                w.setNopeg(nik);
            }
            if (dept != null && !dept.trim().isEmpty()) {
                w.setDepartment(dept);
            }
            if (section != null && !section.trim().isEmpty()) {
                w.setSection(section);
            }
            if (jabatan != null && !jabatan.trim().isEmpty()) {
                w.setJabatan(jabatan);
            }
            w.setActive(true);
            return this.workerRepo.save(w);
        }
        return fallbackId != null ? (Worker)this.workerRepo.findById(fallbackId).orElse(null) : null;
    }

    private LocalDate parseDate(String s, LocalDate dflt) {
        if (s == null || s.trim().isEmpty()) {
            return dflt;
        }
        try {
            return LocalDate.parse(s);
        }
        catch (Exception e) {
            return dflt;
        }
    }

    private LocalTime parseTime(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalTime.parse(s);
        }
        catch (Exception e) {
            return null;
        }
    }

    private Shift parseShift(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        try {
            return Shift.valueOf(s);
        }
        catch (Exception e) {
            return null;
        }
    }

    @Transactional
    public void setStatus(Long sampleId, String status) {
        this.sampleRepo.findById(sampleId).ifPresent(s -> {
            s.setStatus(status);
            this.sampleRepo.save(s);
        });
    }

    @Transactional
    public void setCondition(Long sampleId, boolean ok, String note) {
        this.sampleRepo.findById(sampleId).ifPresent(s -> {
            s.setConditionOk(ok);
            s.setConditionNote(note);
            s.setStatus("PREPARED");
            this.sampleRepo.save(s);
        });
    }

    @Transactional
    public void allocate(Long sampleId, String instrument) {
        this.sampleRepo.findById(sampleId).ifPresent(s -> {
            if (instrument != null && !instrument.trim().isEmpty()) {
                s.setInstrument(instrument);
            }
            s.setStatus("ALLOCATED");
            this.sampleRepo.save(s);
        });
    }

    @Transactional
    public void enterResult(Long testId, Double value, String text, String rawData, String enteredBy) {
        this.testRepo.findById(testId).ifPresent(t -> {
            if (t.getResultValue() != null || t.getResultText() != null) {
                String prev = "[" + String.valueOf(t.getEnteredAt() != null ? t.getEnteredAt() : "") + "] " + String.valueOf(t.getResultValue() != null ? t.getResultValue() : t.getResultText());
                t.setRawDataHistory((String)(t.getRawDataHistory() == null ? "" : t.getRawDataHistory() + "\n") + prev);
            }
            t.setResultValue(value);
            t.setResultText(text);
            t.setRawData(rawData);
            t.setEnteredBy(enteredBy);
            t.setEnteredAt(LocalDateTime.now());
            t.setStatus(t.isWithinSpec() ? "DONE" : "OFFSPEC");
            this.testRepo.save(t);
            this.advanceSampleByTests(t.getSample());
        });
    }

    @Transactional
    public void validateTest(Long testId, String by, boolean retest, String remark) {
        this.testRepo.findById(testId).ifPresent(t -> {
            if (retest) {
                t.setStatus("RETEST");
                t.setRemark(remark);
            } else {
                t.setStatus("VALIDATED");
                t.setValidatedBy(by);
                t.setValidatedAt(LocalDateTime.now());
                if (remark != null) {
                    t.setRemark(remark);
                }
            }
            this.testRepo.save(t);
            this.advanceSampleByTests(t.getSample());
        });
    }

    @Transactional
    public void approveTest(Long testId, String by, String remark) {
        this.testRepo.findById(testId).ifPresent(t -> {
            t.setStatus("APPROVED");
            t.setApprovedBy(by);
            t.setApprovedAt(LocalDateTime.now());
            if (remark != null) {
                t.setRemark(remark);
            }
            this.testRepo.save(t);
            this.advanceSampleByTests(t.getSample());
        });
    }

    @Transactional
    public void markReported(Long sampleId, boolean sent) {
        this.sampleRepo.findById(sampleId).ifPresent(s -> {
            s.setStatus("REPORTED");
            s.setReportSent(sent);
            s.setReportedAt(LocalDateTime.now());
            this.sampleRepo.save(s);
        });
    }

    private void advanceSampleByTests(Sample s) {
        List<SampleTest> tests = s.getTests();
        if (tests.isEmpty()) {
            return;
        }
        boolean allApproved = tests.stream().allMatch(t -> "APPROVED".equals(t.getStatus()));
        boolean allValidatedOrBetter = tests.stream().allMatch(t -> "VALIDATED".equals(t.getStatus()) || "APPROVED".equals(t.getStatus()));
        boolean anyEntered = tests.stream().anyMatch(t -> t.getResultValue() != null || t.getResultText() != null);
        if (allApproved) {
            s.setStatus("APPROVED");
        } else if (allValidatedOrBetter) {
            s.setStatus("VALIDATED");
        } else if (anyEntered && !"REPORTED".equals(s.getStatus())) {
            s.setStatus("DATA_ENTRY");
        }
        this.sampleRepo.save(s);
    }
}

