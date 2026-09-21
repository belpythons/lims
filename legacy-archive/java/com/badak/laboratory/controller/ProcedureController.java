/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Procedure;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.ProcedureService;
import com.badak.laboratory.service.UserService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(value={"/procedures"})
public class ProcedureController {
    private final ProcedureService procedureService;
    private final UserService userService;

    public ProcedureController(ProcedureService procedureService, UserService userService) {
        this.procedureService = procedureService;
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model, @RequestParam(required=false) String type) {
        if (type != null && !type.trim().isEmpty()) {
            model.addAttribute("procedures", this.procedureService.findByType(Procedure.DocType.valueOf(type)));
        } else {
            model.addAttribute("procedures", this.procedureService.findAllActive());
        }
        model.addAttribute("docTypes", Procedure.DocType.values());
        model.addAttribute("selectedType", type);
        model.addAttribute("pageTitle", "Prosedur & Dokumen ISO 17025");
        return "procedures/list";
    }

    @GetMapping(value={"/add"})
    public String addForm(Model model) {
        model.addAttribute("procedure", new Procedure());
        model.addAttribute("docTypes", Procedure.DocType.values());
        model.addAttribute("pageTitle", "Tambah Prosedur");
        return "procedures/form";
    }

    @PostMapping(value={"/add"})
    public String save(@ModelAttribute Procedure procedure, Principal principal, RedirectAttributes ra) {
        User user = this.userService.findByUsername(principal.getName());
        this.procedureService.save(procedure, user.getId());
        ra.addFlashAttribute("success", "Prosedur berhasil ditambahkan");
        return "redirect:/procedures";
    }

    @GetMapping(value={"/edit/{id}"})
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("procedure", this.procedureService.findById(id).orElseThrow(() -> new RuntimeException("Prosedur tidak ditemukan")));
        model.addAttribute("docTypes", Procedure.DocType.values());
        model.addAttribute("pageTitle", "Edit Prosedur");
        return "procedures/form";
    }

    @PostMapping(value={"/edit/{id}"})
    public String update(@PathVariable Long id, @ModelAttribute Procedure p, RedirectAttributes ra) {
        this.procedureService.update(id, p);
        ra.addFlashAttribute("success", "Prosedur diupdate");
        return "redirect:/procedures";
    }

    @GetMapping(value={"/delete/{id}"})
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        this.procedureService.delete(id);
        ra.addFlashAttribute("success", "Prosedur dihapus");
        return "redirect:/procedures";
    }
}

