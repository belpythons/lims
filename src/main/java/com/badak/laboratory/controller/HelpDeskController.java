/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.HelpDeskTicket;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.HelpDeskService;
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
@RequestMapping(value={"/helpdesk"})
public class HelpDeskController {
    private final HelpDeskService helpDeskService;
    private final UserService userService;

    public HelpDeskController(HelpDeskService helpDeskService, UserService userService) {
        this.helpDeskService = helpDeskService;
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("tickets", this.helpDeskService.findAll());
        model.addAttribute("pageTitle", "Help Desk");
        return "helpdesk/list";
    }

    @GetMapping(value={"/add"})
    public String addForm(Model model) {
        model.addAttribute("ticket", new HelpDeskTicket());
        model.addAttribute("pageTitle", "Buat Ticket");
        return "helpdesk/form";
    }

    @PostMapping(value={"/add"})
    public String save(@ModelAttribute HelpDeskTicket ticket, Principal principal, RedirectAttributes ra) {
        User user = this.userService.findByUsername(principal.getName());
        this.helpDeskService.createTicket(ticket, user.getId());
        ra.addFlashAttribute("success", "Ticket berhasil dibuat");
        return "redirect:/helpdesk";
    }

    @GetMapping(value={"/{id}"})
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("ticket", this.helpDeskService.findById(id).orElseThrow(() -> new RuntimeException("Ticket tidak ditemukan")));
        model.addAttribute("users", this.userService.findAll());
        model.addAttribute("pageTitle", "Detail Ticket");
        return "helpdesk/view";
    }

    @PostMapping(value={"/{id}/assign"})
    public String assign(@PathVariable Long id, @RequestParam Long assigneeId, RedirectAttributes ra) {
        this.helpDeskService.assignTicket(id, assigneeId);
        ra.addFlashAttribute("success", "Ticket telah di-assign");
        return "redirect:/helpdesk/" + id;
    }

    @PostMapping(value={"/{id}/resolve"})
    public String resolve(@PathVariable Long id, @RequestParam String resolution, RedirectAttributes ra) {
        this.helpDeskService.resolveTicket(id, resolution);
        ra.addFlashAttribute("success", "Ticket telah di-resolve");
        return "redirect:/helpdesk/" + id;
    }

    @PostMapping(value={"/{id}/close"})
    public String close(@PathVariable Long id, RedirectAttributes ra) {
        this.helpDeskService.closeTicket(id);
        ra.addFlashAttribute("success", "Ticket telah ditutup");
        return "redirect:/helpdesk/" + id;
    }
}

