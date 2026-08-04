/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.service.ActivityLogService;
import java.time.LocalDate;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping(value={"/admin/logs"})
public class LogController {
    private final ActivityLogService logService;

    public LogController(ActivityLogService logService) {
        this.logService = logService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue="0") int page, @RequestParam(required=false) String username, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate, Model model) {
        boolean hasFilter;
        boolean bl = hasFilter = username != null && !username.trim().isEmpty() || startDate != null && endDate != null;
        if (hasFilter) {
            if (username != null && !username.trim().isEmpty() && startDate != null && endDate != null) {
                model.addAttribute("logs", this.logService.findByUserAndDateRange(username, startDate, endDate));
            } else if (startDate != null && endDate != null) {
                model.addAttribute("logs", this.logService.findByDateRange(startDate, endDate));
            } else {
                model.addAttribute("logs", this.logService.findByUser(username));
            }
        } else {
            model.addAttribute("logs", this.logService.findAll(PageRequest.of(page, 50)));
        }
        model.addAttribute("isPage", !hasFilter);
        model.addAttribute("username", username);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("pageTitle", "Log Aktivitas");
        return "admin/logs";
    }
}

