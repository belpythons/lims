/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Equipment;
import com.badak.laboratory.model.MaintenanceLog;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.EquipmentService;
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
@RequestMapping(value={"/equipment"})
public class EquipmentController {
    private final EquipmentService equipmentService;
    private final UserService userService;

    public EquipmentController(EquipmentService equipmentService, UserService userService) {
        this.equipmentService = equipmentService;
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("equipment", this.equipmentService.findAll());
        model.addAttribute("dueCalibration", this.equipmentService.findDueCalibration());
        model.addAttribute("pageTitle", "Equipment Maintenance");
        return "equipment/list";
    }

    @GetMapping(value={"/add"})
    public String addForm(Model model) {
        model.addAttribute("equipment", new Equipment());
        model.addAttribute("pageTitle", "Tambah Equipment");
        return "equipment/form";
    }

    @PostMapping(value={"/add"})
    public String save(@ModelAttribute Equipment equipment, RedirectAttributes ra) {
        this.equipmentService.save(equipment);
        ra.addFlashAttribute("success", "Equipment berhasil ditambahkan");
        return "redirect:/equipment";
    }

    @GetMapping(value={"/edit/{id}"})
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("equipment", this.equipmentService.findById(id).orElseThrow(() -> new RuntimeException("Equipment tidak ditemukan")));
        model.addAttribute("pageTitle", "Edit Equipment");
        return "equipment/form";
    }

    @PostMapping(value={"/edit/{id}"})
    public String update(@PathVariable Long id, @ModelAttribute Equipment eq, RedirectAttributes ra) {
        this.equipmentService.update(id, eq);
        ra.addFlashAttribute("success", "Equipment diupdate");
        return "redirect:/equipment";
    }

    @GetMapping(value={"/delete/{id}"})
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        this.equipmentService.delete(id);
        ra.addFlashAttribute("success", "Equipment dihapus");
        return "redirect:/equipment";
    }

    @GetMapping(value={"/maintenance"})
    public String maintenanceLogs(Model model) {
        model.addAttribute("logs", this.equipmentService.findAllLogs());
        model.addAttribute("pageTitle", "Maintenance Logs");
        return "equipment/maintenance";
    }

    @GetMapping(value={"/maintenance/add"})
    public String addLogForm(Model model) {
        model.addAttribute("log", new MaintenanceLog());
        model.addAttribute("equipmentList", this.equipmentService.findAll());
        model.addAttribute("pageTitle", "Tambah Maintenance Log");
        return "equipment/maintenance_form";
    }

    @PostMapping(value={"/maintenance/add"})
    public String saveLog(@ModelAttribute MaintenanceLog log, @RequestParam Long equipmentId, Principal principal, RedirectAttributes ra) {
        User user = this.userService.findByUsername(principal.getName());
        this.equipmentService.saveLog(log, equipmentId, user.getId());
        ra.addFlashAttribute("success", "Log maintenance berhasil ditambahkan");
        return "redirect:/equipment/maintenance";
    }
}

