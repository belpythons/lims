/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.dto.SampleRegisterForm;
import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.Sample;
import com.badak.laboratory.model.SampleBatch;
import com.badak.laboratory.model.SampleTest;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.AreaRepository;
import com.badak.laboratory.repository.ParameterRepository;
import com.badak.laboratory.repository.SampleBatchRepository;
import com.badak.laboratory.repository.SampleRepository;
import com.badak.laboratory.repository.SampleTestRepository;
import com.badak.laboratory.repository.SampleTypeRepository;
import com.badak.laboratory.repository.SubstanceRepository;
import com.badak.laboratory.repository.UserRepository;
import com.badak.laboratory.repository.WorkerRepository;
import com.badak.laboratory.service.LabDataService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.NoSuchElementException;

@Controller
@RequestMapping(value={"/lab-data"})
public class LabDataController {
    private final LabDataService service;
    private final AreaRepository areaRepo;
    private final SampleTypeRepository sampleTypeRepo;
    private final WorkerRepository workerRepo;
    private final SampleRepository sampleRepo;
    private final SampleBatchRepository batchRepo;
    private final SampleTestRepository testRepo;
    private final ParameterRepository parameterRepo;
    private final SubstanceRepository substanceRepo;
    private final UserRepository userRepo;

    public LabDataController(LabDataService service, AreaRepository areaRepo, SampleTypeRepository sampleTypeRepo, WorkerRepository workerRepo, SampleRepository sampleRepo, SampleBatchRepository batchRepo, SampleTestRepository testRepo, ParameterRepository parameterRepo, SubstanceRepository substanceRepo, UserRepository userRepo) {
        this.service = service;
        this.areaRepo = areaRepo;
        this.sampleTypeRepo = sampleTypeRepo;
        this.workerRepo = workerRepo;
        this.sampleRepo = sampleRepo;
        this.batchRepo = batchRepo;
        this.testRepo = testRepo;
        this.parameterRepo = parameterRepo;
        this.substanceRepo = substanceRepo;
        this.userRepo = userRepo;
    }

    @ModelAttribute(value="labRole")
    public String labRole(Authentication auth) {
        Set<String> a = this.authorities(auth);
        if (a.contains("ROLE_ADMIN")) {
            return "ADMIN";
        }
        if (a.contains("ROLE_MANAGER") || a.contains("ROLE_SUPERVISOR") || a.contains("ROLE_REVIEWER")) {
            return "MANAGER";
        }
        if (a.contains("ROLE_ANALYST")) {
            return "ANALYST";
        }
        return "CUSTOMER";
    }

    @ModelAttribute(value="roleName")
    public String roleName(Authentication auth) {
        Set<String> a = this.authorities(auth);
        if (a.contains("ROLE_ADMIN")) {
            return "ADMIN";
        }
        if (a.contains("ROLE_SUPERVISOR")) {
            return "SUPERVISOR";
        }
        if (a.contains("ROLE_MANAGER")) {
            return "MANAGER";
        }
        if (a.contains("ROLE_REVIEWER")) {
            return "REVIEWER";
        }
        if (a.contains("ROLE_ANALYST")) {
            return "ANALYST";
        }
        return "CUSTOMER";
    }

    private Set<String> authorities(Authentication auth) {
        HashSet<String> a = new HashSet<String>();
        if (auth != null) {
            auth.getAuthorities().forEach(g -> a.add(g.getAuthority()));
        }
        return a;
    }

    @ModelAttribute(value="pageTitle")
    public String title() {
        return "Laboratory Data";
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("active", "dashboard");
        model.addAttribute("cReg", this.sampleRepo.countByStatus("REGISTERED"));
        model.addAttribute("cRec", this.sampleRepo.countByStatus("RECEIVED"));
        model.addAttribute("cAlloc", this.sampleRepo.countByStatus("ALLOCATED"));
        model.addAttribute("cEntry", this.sampleRepo.countByStatus("DATA_ENTRY"));
        model.addAttribute("cValid", this.sampleRepo.countByStatus("VALIDATED"));
        model.addAttribute("cApprove", this.sampleRepo.countByStatus("APPROVED"));
        model.addAttribute("cReport", this.sampleRepo.countByStatus("REPORTED"));
        model.addAttribute("recent", this.sampleRepo.findTop200ByOrderByCreatedAtDesc());
        return "labdata/dashboard";
    }

    @GetMapping(value={"/register"})
    public String registerForm(@RequestParam(required=false) Long batchId, Model model) {
        List<Sample> recent;
        model.addAttribute("active", "register");
        model.addAttribute("areas", this.areaRepo.findByActiveTrueOrderBySortOrderAscNameAsc());
        model.addAttribute("substances", this.substanceRepo.findAll());
        model.addAttribute("sampleTypes", this.sampleTypeRepo.findByActiveTrueOrderBySortOrderAscNameAsc());
        model.addAttribute("workers", this.workerRepo.findByActiveTrueOrderByNameAsc());
        model.addAttribute("shifts", Shift.values());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("recentBatches", this.batchRepo.findTop50ByOrderByCreatedAtDesc());
        if (batchId != null) {
            model.addAttribute("currentBatch", this.batchRepo.findById(batchId).orElse(null));
        }
        model.addAttribute("lastSample", (recent = this.sampleRepo.findTop200ByOrderByCreatedAtDesc()).isEmpty() ? null : recent.get(0));
        return "labdata/register";
    }

    @PostMapping(value={"/register/routine"})
    public String registerRoutine(@RequestParam(required=false) Long submitterId, @RequestParam(required=false) String submitterNik, @RequestParam(required=false) String submitterName, @RequestParam(required=false) String submitterDept, @RequestParam(required=false) String submitterSection, @RequestParam(required=false) String submitterJabatan, @RequestParam Shift shift, @RequestParam(required=false) String sampleDate, Authentication auth, RedirectAttributes ra) {
        Worker submitter;
        LocalDate date = sampleDate == null || sampleDate.trim().isEmpty() ? LocalDate.now() : LocalDate.parse(sampleDate);
        SampleBatch b = this.service.generateRoutineBatch(date, shift, (submitter = this.service.resolveSubmitter(submitterId, submitterNik, submitterName, submitterDept, submitterSection, submitterJabatan)) != null ? submitter.getId() : null, auth.getName());
        if (b.getSamples().isEmpty()) {
            ra.addFlashAttribute("error", "Tidak ada jadwal routine untuk " + String.valueOf(date.getDayOfWeek()) + " shift " + shift.getLabel() + ". Atur jadwal di CMS \u2192 Jadwal Routine.");
            return "redirect:/lab-data/register";
        }
        ra.addFlashAttribute("success", "Routine batch " + b.getBatchCode() + " dibuat (" + b.getSamples().size() + " sampel otomatis).");
        return "redirect:/lab-data/batch/" + b.getId();
    }

    @PostMapping(value={"/register/extra"})
    public String registerExtra(@ModelAttribute SampleRegisterForm form, @RequestParam(value="attachment", required=false) org.springframework.web.multipart.MultipartFile attachment, @RequestParam(defaultValue="false") boolean multiple, Authentication auth, RedirectAttributes ra) {
        try {
            if (attachment != null && !attachment.isEmpty()) {
                form.setAttachmentPath(this.saveAttachment(attachment));
            }
            Sample s = this.service.registerFromForm(form, auth.getName());
            Long batchId = s.getBatch().getId();
            String rls = s.getBatch().getRlsNumber();
            if (multiple) {
                ra.addFlashAttribute("success", "Sample " + s.getSampleCode() + " ditambahkan ke RLS " + (rls != null ? rls : "-") + ". Silakan isi sample berikutnya.");
                return "redirect:/lab-data/register?batchId=" + batchId;
            }
            ra.addFlashAttribute("success", "Register Non-Routine berhasil - Nomor RLS: " + (rls != null ? rls : "-") + " · Sample " + s.getSampleCode() + ".");
            return "redirect:/lab-data/batch/" + batchId;
        }
        catch (IllegalArgumentException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/lab-data/register";
        }
        catch (java.io.IOException ex) {
            ra.addFlashAttribute("error", "Gagal mengunggah lampiran: " + ex.getMessage());
            return "redirect:/lab-data/register";
        }
    }

    private static final java.util.Set<String> ALLOWED_ATTACH_EXT = new java.util.HashSet<>(Arrays.asList("pdf", "jpg", "jpeg", "png", "doc", "docx", "xls", "xlsx", "csv", "txt"));
    private static final long MAX_ATTACH_BYTES = 0x1900000L; // 25 MB
    private static final String LAB_UPLOAD_DIR = System.getProperty("user.home") + "/lims/uploads/rls-nr/";

    private String saveAttachment(org.springframework.web.multipart.MultipartFile file) throws java.io.IOException {
        if (file.getSize() > MAX_ATTACH_BYTES) {
            throw new IllegalArgumentException("Ukuran lampiran melebihi 25 MB.");
        }
        String orig = org.springframework.util.StringUtils.cleanPath(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        if (orig.contains("..")) {
            throw new IllegalArgumentException("Nama lampiran tidak valid.");
        }
        String ext = "";
        int dot = orig.lastIndexOf(46);
        if (dot >= 0) {
            ext = orig.substring(dot + 1).toLowerCase();
        }
        if (!ALLOWED_ATTACH_EXT.contains(ext)) {
            throw new IllegalArgumentException("Tipe lampiran tidak diizinkan (" + ext + "). Gunakan PDF, gambar, atau dokumen Office.");
        }
        String safe = orig.replaceAll("[^a-zA-Z0-9._-]", "_");
        java.nio.file.Files.createDirectories(java.nio.file.Paths.get(LAB_UPLOAD_DIR));
        String fileName = System.currentTimeMillis() + "_" + safe;
        file.transferTo(new java.io.File(LAB_UPLOAD_DIR + fileName));
        return "rls-nr/" + fileName;
    }

    @GetMapping(value={"/batch/{id}"})
    public String batchDetail(@PathVariable Long id, Model model) {
        model.addAttribute("active", "register");
        model.addAttribute("batch", this.batchRepo.findById(id).orElseThrow(NoSuchElementException::new));
        return "labdata/batch";
    }

    @GetMapping(value={"/reception"})
    public String reception(@RequestParam(required=false) String category, Model model) {
        model.addAttribute("active", "reception");
        model.addAttribute("registered", this.sampleRepo.findByStatusOrderByCreatedAtDesc("REGISTERED"));
        model.addAttribute("received", this.sampleRepo.findByStatusOrderByCreatedAtDesc("RECEIVED"));
        model.addAttribute("allocated", this.sampleRepo.findByStatusOrderByCreatedAtDesc("ALLOCATED"));
        model.addAttribute("analysts", this.userRepo.findAll());
        return "labdata/reception";
    }

    @PostMapping(value={"/reception/{id}/receive"})
    public String receive(@PathVariable Long id, RedirectAttributes ra) {
        this.service.setStatus(id, "RECEIVED");
        ra.addFlashAttribute("success", "Sample diterima.");
        return "redirect:/lab-data/reception";
    }

    @PostMapping(value={"/allocation/{id}"})
    public String allocate(@PathVariable Long id, @RequestParam(required=false) String instrument, @RequestParam(required=false) Long analystId, RedirectAttributes ra) {
        if (analystId != null) {
            this.sampleRepo.findById(id).ifPresent(s -> {
                s.setAnalyst(this.userRepo.findById(analystId).orElse(null));
                this.sampleRepo.save(s);
            });
        }
        this.service.allocate(id, instrument);
        ra.addFlashAttribute("success", "Sample dialokasikan.");
        return "redirect:/lab-data/reception";
    }

    @GetMapping(value={"/preparation"})
    public String preparation(Model model) {
        model.addAttribute("active", "preparation");
        ArrayList<Sample> list = new ArrayList<Sample>();
        list.addAll(this.sampleRepo.findByStatusOrderByCreatedAtDesc("RECEIVED"));
        list.addAll(this.sampleRepo.findByStatusOrderByCreatedAtDesc("ALLOCATED"));
        model.addAttribute("samples", list);
        return "labdata/preparation";
    }

    @PostMapping(value={"/preparation/{id}"})
    public String prepare(@PathVariable Long id, @RequestParam(defaultValue="true") boolean conditionOk, @RequestParam(required=false) String conditionNote, RedirectAttributes ra) {
        this.service.setCondition(id, conditionOk, conditionNote);
        ra.addFlashAttribute("success", "Kondisi sample dicatat.");
        return "redirect:/lab-data/preparation";
    }

    @GetMapping(value={"/data-entry"})
    public String dataEntryList(Model model) {
        model.addAttribute("active", "data-entry");
        ArrayList<Sample> list = new ArrayList<Sample>();
        for (String st : Arrays.asList("ALLOCATED", "PREPARED", "DATA_ENTRY")) {
            list.addAll(this.sampleRepo.findByStatusOrderByCreatedAtDesc(st));
        }
        model.addAttribute("samples", list);
        return "labdata/data_entry_list";
    }

    @GetMapping(value={"/data-entry/{id}"})
    public String dataEntry(@PathVariable Long id, Model model) {
        model.addAttribute("active", "data-entry");
        model.addAttribute("sample", this.sampleRepo.findById(id).orElseThrow(NoSuchElementException::new));
        return "labdata/data_entry";
    }

    @PostMapping(value={"/data-entry/test/{testId}"})
    public String enterResult(@PathVariable Long testId, @RequestParam(required=false) Double resultValue, @RequestParam(required=false) String resultText, @RequestParam(required=false) String rawData, @RequestParam Long sampleId, Authentication auth, RedirectAttributes ra) {
        this.service.enterResult(testId, resultValue, resultText, rawData, auth.getName());
        ra.addFlashAttribute("success", "Hasil tersimpan.");
        return "redirect:/lab-data/data-entry/" + sampleId;
    }

    @GetMapping(value={"/validate"})
    public String validateList(Model model) {
        model.addAttribute("active", "validate");
        model.addAttribute("tests", this.collectTests("DONE", "OFFSPEC"));
        return "labdata/validate";
    }

    @PostMapping(value={"/validate/test/{testId}"})
    public String validate(@PathVariable Long testId, @RequestParam(defaultValue="false") boolean retest, @RequestParam(required=false) String remark, Authentication auth, RedirectAttributes ra) {
        this.service.validateTest(testId, auth.getName(), retest, remark);
        ra.addFlashAttribute("success", retest ? "Diminta retest." : "Parameter divalidasi.");
        return "redirect:/lab-data/validate";
    }

    @GetMapping(value={"/approval"})
    public String approvalList(Model model) {
        model.addAttribute("active", "approval");
        model.addAttribute("tests", this.collectTests("VALIDATED"));
        return "labdata/approval";
    }

    @PostMapping(value={"/approval/test/{testId}"})
    public String approve(@PathVariable Long testId, @RequestParam(required=false) String remark, Authentication auth, RedirectAttributes ra) {
        this.service.approveTest(testId, auth.getName(), remark);
        ra.addFlashAttribute("success", "Parameter disetujui.");
        return "redirect:/lab-data/approval";
    }

    @GetMapping(value={"/report"})
    public String reportList(Model model) {
        model.addAttribute("active", "report");
        ArrayList<Sample> list = new ArrayList<Sample>();
        list.addAll(this.sampleRepo.findByStatusOrderByCreatedAtDesc("APPROVED"));
        list.addAll(this.sampleRepo.findByStatusOrderByCreatedAtDesc("REPORTED"));
        model.addAttribute("samples", list);
        return "labdata/report";
    }

    @GetMapping(value={"/report/{id}"})
    public String reportView(@PathVariable Long id, Model model) {
        model.addAttribute("active", "report");
        model.addAttribute("sample", this.sampleRepo.findById(id).orElseThrow(NoSuchElementException::new));
        return "labdata/report_view";
    }

    @PostMapping(value={"/report/{id}/send"})
    public String sendReport(@PathVariable Long id, RedirectAttributes ra) {
        this.service.markReported(id, true);
        ra.addFlashAttribute("success", "Report ditandai terkirim ke customer.");
        return "redirect:/lab-data/report";
    }

    @GetMapping(value={"/sample-management"})
    public String sampleManagement(Model model) {
        model.addAttribute("active", "sample-management");
        model.addAttribute("samples", this.sampleRepo.findTop200ByOrderByCreatedAtDesc());
        return "labdata/sample_management";
    }

    @GetMapping(value={"/trending"})
    public String trending(Model model) {
        model.addAttribute("active", "trending");
        List<Long> ids = this.testRepo.findDistinctParameterIds();
        ArrayList<Parameter> params = new ArrayList<Parameter>();
        for (Long id : ids) {
            this.parameterRepo.findById(id).ifPresent(params::add);
        }
        params.sort(Comparator.comparing(Parameter::getName));
        model.addAttribute("parameters", params);
        return "labdata/trending";
    }

    @GetMapping(value={"/trending/data"})
    @ResponseBody
    public Map<String, Object> trendData(@RequestParam Long paramId) {
        List<SampleTest> tests = this.testRepo.findByParameterForTrend(paramId);
        ArrayList<String> labels = new ArrayList<String>();
        ArrayList<Double> values = new ArrayList<Double>();
        for (SampleTest t : tests) {
            labels.add(t.getSample() != null ? t.getSample().getSampleCode() : "?");
            values.add(t.getResultValue());
        }
        Parameter p = this.parameterRepo.findById(paramId).orElse(null);
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("labels", labels);
        out.put("values", values);
        out.put("name", p != null ? p.getName() : "");
        out.put("unit", p != null ? p.getUnit() : "");
        out.put("lower", p != null ? p.getLowerLimit() : null);
        out.put("upper", p != null ? p.getUpperLimit() : null);
        double avg = values.stream().filter(Objects::nonNull).mapToDouble(Double::doubleValue).average().orElse(0.0);
        out.put("average", avg);
        return out;
    }

    private List<SampleTest> collectTests(String ... statuses) {
        HashSet<String> set = new HashSet<String>(Arrays.asList(statuses));
        ArrayList<SampleTest> out = new ArrayList<SampleTest>();
        for (SampleTest t2 : this.testRepo.findAll()) {
            if (!set.contains(t2.getStatus())) continue;
            out.add(t2);
        }
        out.sort(Comparator.comparing(t -> t.getSample() != null ? t.getSample().getId() : 0L));
        return out;
    }
}

