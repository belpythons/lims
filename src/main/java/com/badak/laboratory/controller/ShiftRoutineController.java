/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.ShiftRoutine;
import com.badak.laboratory.model.Substance;
import com.badak.laboratory.repository.AreaRepository;
import com.badak.laboratory.repository.ParameterRepository;
import com.badak.laboratory.repository.ShiftRoutineRepository;
import com.badak.laboratory.repository.SubstanceRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.NoSuchElementException;

@Controller
@RequestMapping(value={"/lab-data/shift-routine"})
public class ShiftRoutineController {
    private final ShiftRoutineRepository shiftRoutineRepo;
    private final SubstanceRepository substanceRepo;
    private final ParameterRepository parameterRepo;
    private final AreaRepository areaRepo;

    public ShiftRoutineController(ShiftRoutineRepository shiftRoutineRepo, SubstanceRepository substanceRepo, ParameterRepository parameterRepo, AreaRepository areaRepo) {
        this.shiftRoutineRepo = shiftRoutineRepo;
        this.substanceRepo = substanceRepo;
        this.parameterRepo = parameterRepo;
        this.areaRepo = areaRepo;
    }

    @ModelAttribute(value="labRole")
    public String labRole(Authentication auth) {
        HashSet a = new HashSet();
        if (auth != null) {
            auth.getAuthorities().forEach(g -> a.add(g.getAuthority()));
        }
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
        HashSet a = new HashSet();
        if (auth != null) {
            auth.getAuthorities().forEach(g -> a.add(g.getAuthority()));
        }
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

    @GetMapping
    public String page(@RequestParam(defaultValue="MORNING") Shift shift, Model model) {
        model.addAttribute("pageTitle", "Laboratory Data");
        model.addAttribute("active", "shift-routine");
        model.addAttribute("shifts", Shift.values());
        model.addAttribute("shift", (Object)shift);
        model.addAttribute("entries", this.shiftRoutineRepo.findByShiftOrderBySubstanceNameAsc(shift));
        model.addAttribute("areas", this.areaRepo.findByActiveTrueOrderBySortOrderAscNameAsc());
        return "labdata/shift_routine";
    }

    @PostMapping(value={"/add"})
    public String add(@RequestParam Shift shift, @RequestParam Long substanceId, @RequestParam(required=false) List<Long> paramIds, RedirectAttributes ra) {
        Substance sub = (Substance)this.substanceRepo.findById(substanceId).orElseThrow(NoSuchElementException::new);
        ShiftRoutine sr = this.shiftRoutineRepo.findFirstByShiftAndSubstanceId(shift, substanceId).orElseGet(() -> ShiftRoutine.builder().shift(shift).substance(sub).active(true).build());
        HashSet<Parameter> params = new HashSet<Parameter>();
        if (paramIds != null) {
            for (Long pid : paramIds) {
                this.parameterRepo.findById(pid).ifPresent(params::add);
            }
        }
        sr.setParameters(params);
        sr.setActive(true);
        this.shiftRoutineRepo.save(sr);
        ra.addFlashAttribute("success", "Sample routine " + shift.getLabel() + " tersimpan.");
        return "redirect:/lab-data/shift-routine?shift=" + String.valueOf((Object)shift);
    }

    @PostMapping(value={"/{id}/params"})
    public String updateParams(@PathVariable Long id, @RequestParam Shift shift, @RequestParam(required=false) List<Long> paramIds, RedirectAttributes ra) {
        this.shiftRoutineRepo.findById(id).ifPresent(sr -> {
            HashSet<Parameter> params = new HashSet<Parameter>();
            if (paramIds != null) {
                for (Long pid : paramIds) {
                    this.parameterRepo.findById(pid).ifPresent(params::add);
                }
            }
            sr.setParameters(params);
            this.shiftRoutineRepo.save(sr);
        });
        ra.addFlashAttribute("success", "Parameter diperbarui.");
        return "redirect:/lab-data/shift-routine?shift=" + String.valueOf((Object)shift);
    }

    @PostMapping(value={"/{id}/delete"})
    public String delete(@PathVariable Long id, @RequestParam Shift shift, RedirectAttributes ra) {
        try {
            this.shiftRoutineRepo.deleteById(id);
            ra.addFlashAttribute("success", "Dihapus.");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Tidak bisa dihapus.");
        }
        return "redirect:/lab-data/shift-routine?shift=" + String.valueOf((Object)shift);
    }
}

