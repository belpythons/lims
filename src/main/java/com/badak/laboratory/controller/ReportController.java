package com.badak.laboratory.controller;

import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.service.ItemService;
import com.badak.laboratory.service.StockService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Laporan modul Laboratory Inventory.
 *
 * Catatan penyesuaian dari aplikasi referensi: endpoint "/reports/lhu-summary"
 * TIDAK dibawa ke B-LIMS karena modul LHU (Laporan Hasil Uji) tidak ada di
 * aplikasi ini. Dependensi DashboardService pada versi referensi juga dihapus
 * karena tidak pernah dipakai oleh satu pun metode di kelas ini.
 */
@Controller
@RequestMapping("/reports")
public class ReportController {

    private final StockService stockService;
    private final ItemService itemService;

    public ReportController(StockService stockService, ItemService itemService) {
        this.stockService = stockService;
        this.itemService = itemService;
    }

    @GetMapping
    public String reports(Model model) {
        model.addAttribute("pageTitle", "Laporan");
        return "reports/index";
    }

    @GetMapping("/stock-movement")
    public String stockMovement(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String type,
            Model model) {

        if (startDate == null) {
            startDate = LocalDate.now().minusDays(30L);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        List<StockTransaction> transactions;
        if (type != null && !type.trim().isEmpty()) {
            StockTransaction.TransactionType txType =
                    StockTransaction.TransactionType.valueOf(type.toUpperCase());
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

    @GetMapping("/low-stock")
    public String lowStockReport(Model model) {
        List<Item> lowStockItems = this.itemService.findLowStockItems();
        model.addAttribute("items", lowStockItems);
        model.addAttribute("pageTitle", "Laporan Stok Minimum");
        return "reports/low_stock";
    }
}
