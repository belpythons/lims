/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.RlsParameter;
import com.badak.laboratory.model.RlsRequest;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.RlsService;
import com.badak.laboratory.service.UserService;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.attribute.FileAttribute;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(value={"/rls"})
public class RlsController {
    private final RlsService rlsService;
    private final UserService userService;
    private static final String UPLOAD_DIR = System.getProperty("user.home") + "/lims/uploads/";

    public RlsController(RlsService rlsService, UserService userService) {
        this.rlsService = rlsService;
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model, @RequestParam(required=false) String code, @RequestParam(required=false) String status, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fromDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate toDate, @RequestParam(required=false) String source, @RequestParam(required=false) String keyword, @RequestParam(defaultValue="issuedDate") String sortBy, @RequestParam(defaultValue="desc") String sortDir, @RequestParam(defaultValue="0") int page) {
        RlsRequest.RlsStatus statusEnum = null;
        if (status != null && !status.isBlank()) {
            statusEnum = RlsRequest.RlsStatus.valueOf(status);
        }
        String sortField = switch (sortBy == null ? "" : sortBy) {
            case "code" -> "requestCode";
            default -> "requestDate";
        };
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(dir, sortField).and(Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<RlsRequest> requests = this.rlsService.searchRls(code, statusEnum, fromDate, toDate, source, keyword, PageRequest.of(page, 20, sort));
        LinkedHashMap<String, Long> statusCounts = new LinkedHashMap<String, Long>();
        for (RlsRequest.RlsStatus s : RlsRequest.RlsStatus.values()) {
            long cnt = this.rlsService.searchRls(code, s, fromDate, toDate, source, keyword, PageRequest.of(0, 1)).getTotalElements();
            statusCounts.put(s.name(), cnt);
        }
        model.addAttribute("requests", requests);
        model.addAttribute("code", code);
        model.addAttribute("status", status);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        model.addAttribute("source", source);
        model.addAttribute("keyword", keyword);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("allStatuses", RlsRequest.RlsStatus.values());
        model.addAttribute("pageTitle", "RLS List");
        return "rls/list";
    }

    @GetMapping(value={"/create"})
    public String createForm(Model model) {
        model.addAttribute("request", new RlsRequest());
        model.addAttribute("pageTitle", "New RLS Request");
        return "rls/form";
    }

    @PostMapping(value={"/create"})
    public String save(@ModelAttribute RlsRequest request, @RequestParam(required=false) MultipartFile attachment, @RequestParam(name="action", defaultValue="save") String action, Principal principal, RedirectAttributes ra) {
        try {
            if (attachment != null && !attachment.isEmpty()) {
                String fileName = this.saveAttachment(attachment);
                request.setAttachmentPath(fileName);
            }
            request.setRequestDate(LocalDate.now());
            RlsRequest saved = this.rlsService.createRequest(request, null);
            if ("submit".equalsIgnoreCase(action)) {
                this.rlsService.submitToManager(saved.getId());
                ra.addFlashAttribute("success", "RLS Request " + saved.getRequestCode() + " disubmit ke Manager Section");
            } else {
                ra.addFlashAttribute("success", "RLS Request " + saved.getRequestCode() + " disimpan sebagai draft");
            }
            return "redirect:/rls/" + saved.getId();
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/rls/create";
        }
    }

    @GetMapping(value={"/{id}"})
    public String view(@PathVariable Long id, Model model) {
        RlsRequest r = this.rlsService.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        model.addAttribute("r", r);
        model.addAttribute("allStatuses", RlsRequest.RlsStatus.values());
        model.addAttribute("users", this.userService.findAll());
        model.addAttribute("pageTitle", "RLS: " + r.getRequestCode());
        return "rls/view";
    }

    @GetMapping(value={"/{id}/edit"})
    public String editForm(@PathVariable Long id, Model model) {
        RlsRequest r = this.rlsService.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        if (r.getStatus() != RlsRequest.RlsStatus.NEW && r.getStatus() != RlsRequest.RlsStatus.REJECTED) {
            throw new RuntimeException("Hanya request NEW/REJECTED yang bisa diedit");
        }
        model.addAttribute("request", r);
        model.addAttribute("pageTitle", "Edit RLS: " + r.getRequestCode());
        return "rls/form";
    }

    @PostMapping(value={"/{id}/edit"})
    public String update(@PathVariable Long id, @ModelAttribute RlsRequest request, RedirectAttributes ra) {
        try {
            this.rlsService.updateRequest(id, request);
            ra.addFlashAttribute("success", "RLS Request berhasil diupdate");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/submit-manager"})
    public String submitToManager(@PathVariable Long id, RedirectAttributes ra) {
        try {
            RlsRequest r = this.rlsService.submitToManager(id);
            ra.addFlashAttribute("success", "Request " + r.getRequestCode() + " telah disubmit ke Manager Section");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/approve-manager"})
    public String approveManager(@PathVariable Long id, @RequestParam boolean approved, @RequestParam(required=false) String notes, Principal principal, RedirectAttributes ra) {
        try {
            User approver = this.userService.findByUsername(principal.getName());
            RlsRequest r = this.rlsService.approveByManager(id, approver.getId(), approved, notes);
            ra.addFlashAttribute("success", approved ? "Request telah disetujui oleh Manager Section" : "Request ditolak");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/approve-lab"})
    public String approveLab(@PathVariable Long id, @RequestParam boolean approved, @RequestParam(required=false) String notes, Principal principal, RedirectAttributes ra) {
        try {
            User approver = this.userService.findByUsername(principal.getName());
            RlsRequest r = this.rlsService.approveByLab(id, approver.getId(), approved, notes);
            ra.addFlashAttribute("success", approved ? "Request telah disetujui oleh Laboratorium" : "Request ditolak");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/deliver-sample"})
    public String deliverSample(@PathVariable Long id, RedirectAttributes ra) {
        try {
            RlsRequest r = this.rlsService.deliverSample(id);
            ra.addFlashAttribute("success", "Sampel sedang dikirim");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/receive-sample"})
    public String receiveSample(@PathVariable Long id, RedirectAttributes ra) {
        try {
            RlsRequest r = this.rlsService.receiveSample(id);
            ra.addFlashAttribute("success", "Sampel telah diterima di laboratorium");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/start-analysis"})
    public String startAnalysis(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        try {
            User analyst = this.userService.findByUsername(principal.getName());
            RlsRequest r = this.rlsService.startAnalysis(id, analyst.getId());
            ra.addFlashAttribute("success", "Analisis dimulai oleh " + analyst.getFullName());
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/submit-validation"})
    public String submitValidation(@PathVariable Long id, @RequestParam(required=false) String notes, RedirectAttributes ra) {
        try {
            RlsRequest r = this.rlsService.submitValidation(id, notes);
            ra.addFlashAttribute("success", "Hasil analisis disubmit untuk validasi");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/validate"})
    public String validate(@PathVariable Long id, @RequestParam boolean valid, @RequestParam(required=false) String notes, Principal principal, RedirectAttributes ra) {
        try {
            User validator = this.userService.findByUsername(principal.getName());
            RlsRequest r = this.rlsService.validate(id, validator.getId(), valid, notes);
            ra.addFlashAttribute("success", valid ? "Validasi berhasil" : "Dikembalikan ke analisis");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @PostMapping(value={"/{id}/verify"})
    public String verify(@PathVariable Long id, @RequestParam boolean verified, @RequestParam(required=false) String notes, Principal principal, RedirectAttributes ra) {
        try {
            User verifier = this.userService.findByUsername(principal.getName());
            RlsRequest r = this.rlsService.verify(id, verifier.getId(), verified, notes);
            ra.addFlashAttribute("success", verified ? "Verifikasi berhasil - COMPLETED!" : "Dikembalikan ke analisis");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @GetMapping(value={"/{id}/parameters"})
    public String parametersForm(@PathVariable Long id, Model model) {
        RlsRequest r = this.rlsService.findById(id).orElseThrow(() -> new RuntimeException("RLS Request tidak ditemukan"));
        model.addAttribute("r", r);
        model.addAttribute("pageTitle", "Parameters: " + r.getRequestCode());
        return "rls/parameters";
    }

    @PostMapping(value={"/{id}/parameters"})
    public String saveParameters(@PathVariable Long id, @RequestParam List<String> parameterCode, @RequestParam List<String> parameterName, @RequestParam(required=false) List<String> testResult, @RequestParam(required=false) List<String> unit, @RequestParam(required=false) List<String> standardValue, @RequestParam(required=false) List<String> minValue, @RequestParam(required=false) List<String> maxValue, RedirectAttributes ra) {
        try {
            ArrayList<RlsParameter> params = new ArrayList<RlsParameter>();
            for (int i = 0; i < parameterCode.size(); ++i) {
                RlsParameter p = RlsParameter.builder().parameterCode(this.getSafe(parameterCode, i)).parameterName(this.getSafe(parameterName, i)).testResult(this.getSafe(testResult, i)).unit(this.getSafe(unit, i)).standardValue(this.getSafe(standardValue, i)).minValue(this.parseBigDecimal(this.getSafe(minValue, i))).maxValue(this.parseBigDecimal(this.getSafe(maxValue, i))).sortOrder(i + 1).build();
                params.add(p);
            }
            this.rlsService.saveParameters(id, params);
            ra.addFlashAttribute("success", "Parameter berhasil disimpan");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls/" + id;
    }

    @GetMapping(value={"/delete/{id}"})
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            this.rlsService.deleteRequest(id);
            ra.addFlashAttribute("success", "RLS Request dihapus");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rls";
    }

    private String saveAttachment(MultipartFile file) throws IOException {
        Files.createDirectories(Paths.get(UPLOAD_DIR, new String[0]), new FileAttribute[0]);
        String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        file.transferTo(new File(UPLOAD_DIR + fileName));
        return fileName;
    }

    private String getSafe(List<String> list, int index) {
        if (list == null || index >= list.size()) {
            return null;
        }
        String val = list.get(index);
        return val != null && !val.isBlank() ? val : null;
    }

    private BigDecimal parseBigDecimal(String val) {
        if (val == null || val.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(val);
        }
        catch (NumberFormatException e) {
            return null;
        }
    }
}

