/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.WaterRoutine;
import com.badak.laboratory.service.WaterRoutineService;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping(value={"/lab/water/routine"})
public class WaterRoutineController {
    private final WaterRoutineService service;

    public WaterRoutineController(WaterRoutineService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end, @RequestParam(required=false) String shift, @RequestParam(required=false) String plant, @RequestParam(required=false) String unit, @RequestParam(required=false) String subUnit, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size, Model model) {
        Page<WaterRoutine> results = this.service.search(start, end, shift, plant, unit, subUnit, page, size);
        model.addAttribute("results", results);
        model.addAttribute("filter_start", start);
        model.addAttribute("filter_end", end);
        model.addAttribute("filter_shift", shift);
        model.addAttribute("filter_plant", plant);
        model.addAttribute("filter_unit", unit);
        model.addAttribute("filter_subUnit", subUnit);
        model.addAttribute("shifts", WaterRoutineService.SHIFTS);
        model.addAttribute("plants", WaterRoutineService.PLANTS);
        model.addAttribute("commonUnits", WaterRoutineService.COMMON_UNITS);
        model.addAttribute("pageTitle", "Water Routine \u2014 Lab PODS");
        return "lab/water/routine_list";
    }

    @GetMapping(value={"/add"})
    public String addForm(Model model) {
        WaterRoutine wr = new WaterRoutine();
        wr.setShiftDate(LocalDate.now());
        model.addAttribute("wr", wr);
        this.addFormRefs(model);
        model.addAttribute("pageTitle", "Tambah Water Routine");
        return "lab/water/routine_form";
    }

    @PostMapping(value={"/add"})
    public String save(@ModelAttribute(value="wr") WaterRoutine wr, Principal principal, RedirectAttributes ra) {
        try {
            this.service.save(wr, principal != null ? principal.getName() : "system");
            ra.addFlashAttribute("success", "Water Routine record tersimpan");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal simpan: " + e.getMessage());
        }
        return "redirect:/lab/water/routine";
    }

    @GetMapping(value={"/edit/{id}"})
    public String editForm(@PathVariable Long id, Model model) {
        WaterRoutine wr = this.service.findById(id).orElseThrow(() -> new RuntimeException("Record tidak ditemukan: id=" + id));
        model.addAttribute("wr", wr);
        this.addFormRefs(model);
        model.addAttribute("pageTitle", "Edit Water Routine #" + id);
        return "lab/water/routine_form";
    }

    @PostMapping(value={"/edit/{id}"})
    public String update(@PathVariable Long id, @ModelAttribute(value="wr") WaterRoutine wr, RedirectAttributes ra) {
        try {
            this.service.update(id, wr);
            ra.addFlashAttribute("success", "Water Routine #" + id + " diupdate");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal update: " + e.getMessage());
        }
        return "redirect:/lab/water/routine";
    }

    @GetMapping(value={"/delete/{id}"})
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            this.service.delete(id);
            ra.addFlashAttribute("success", "Record #" + id + " dihapus");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal hapus: " + e.getMessage());
        }
        return "redirect:/lab/water/routine";
    }

    private void addFormRefs(Model model) {
        model.addAttribute("shifts", WaterRoutineService.SHIFTS);
        model.addAttribute("plants", WaterRoutineService.PLANTS);
        model.addAttribute("commonUnits", WaterRoutineService.COMMON_UNITS);
        model.addAttribute("valueUnits", WaterRoutineService.VALUE_UNITS);
    }
}

