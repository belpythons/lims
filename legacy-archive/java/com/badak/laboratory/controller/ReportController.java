/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.LhuForm;
import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.service.DashboardService;
import com.badak.laboratory.service.ItemService;
import com.badak.laboratory.service.LhuService;
import com.badak.laboratory.service.StockService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping(value={"/reports"})
public class ReportController {
    private final StockService stockService;
    private final ItemService itemService;
    private final DashboardService dashboardService;
    private final LhuService lhuService;

    public ReportController(StockService stockService, ItemService itemService, DashboardService dashboardService, LhuService lhuService) {
        this.stockService = stockService;
        this.itemService = itemService;
        this.dashboardService = dashboardService;
        this.lhuService = lhuService;
    }

    @GetMapping
    public String reports(Model model) {
        model.addAttribute("pageTitle", "Laporan");
        return "reports/index";
    }

    @GetMapping(value={"/stock-movement"})
    public String stockMovement(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate, @RequestParam(required=false) String type, Model model) {
        List<StockTransaction> transactions;
        if (startDate == null) {
            startDate = LocalDate.now().minusDays(30L);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }
        if (type != null && !type.trim().isEmpty()) {
            StockTransaction.TransactionType txType = StockTransaction.TransactionType.valueOf(type.toUpperCase());
            transactions = this.stockService.findByTypeAndDateRange(txType, startDate, endDate);
        } else {
            transactions = this.stockService.findByDateRange(startDate, endDate);
        }
        model.addAttribute("transactions", transactions);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("type", type);
        model.addAttribute("pageTitle", "Laporan Pergerakan Stok");
        return "reports/stock_movement";
    }

    @GetMapping(value={"/low-stock"})
    public String lowStockReport(Model model) {
        List<Item> lowStockItems = this.itemService.findLowStockItems();
        model.addAttribute("items", lowStockItems);
        model.addAttribute("pageTitle", "Laporan Stok Minimum");
        return "reports/low_stock";
    }

    @GetMapping(value={"/lhu-summary"})
    public String lhuSummary(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate, Model model) {
        if (startDate == null) {
            startDate = LocalDate.now().minusMonths(1L);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }
        List<LhuForm> forms = this.lhuService.findByDateRange(startDate, endDate);
        List<Map<String, Object>> statusSummary = this.lhuService.getFormStatusSummary(startDate, endDate);
        model.addAttribute("forms", forms);
        model.addAttribute("statusSummary", statusSummary);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("pageTitle", "Laporan LHU");
        return "reports/lhu_summary";
    }
}

