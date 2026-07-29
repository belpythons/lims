/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.dto.DashboardStats;
import com.badak.laboratory.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping(value={"/dashboard"})
    public String dashboard(Model model) {
        DashboardStats stats = this.dashboardService.getDashboardStats();
        model.addAttribute("stats", stats);
        model.addAttribute("pageTitle", "Dashboard");
        return "dashboard";
    }
}

