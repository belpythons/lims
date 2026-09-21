/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.service.StockService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping(value={"/inventory"})
public class InventoryDashboardController {
    private final ItemRepository itemRepository;
    private final StockService stockService;

    public InventoryDashboardController(ItemRepository itemRepository, StockService stockService) {
        this.itemRepository = itemRepository;
        this.stockService = stockService;
    }

    @GetMapping(value={"/dashboard"})
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        long totalBarang = this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc().size();
        long stokMinimum = this.itemRepository.findLowStockItems().size();
        long stokHabis = this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc().stream().filter(i -> i.getCurrentStock() != null && i.getCurrentStock() <= 0).count();
        List<StockTransaction> txIn = this.stockService.findByTab("all", -1L, "IN", today, today);
        List<StockTransaction> txOut = this.stockService.findByTab("all", -1L, "OUT", today, today);
        long stockInToday = txIn.size();
        long stockOutToday = txOut.size();
        int stockInQty = txIn.stream().mapToInt(t -> t.getQuantity() == null ? 0 : t.getQuantity()).sum();
        int stockOutQty = txOut.stream().mapToInt(t -> t.getQuantity() == null ? 0 : t.getQuantity()).sum();
        model.addAttribute("totalBarang", totalBarang);
        model.addAttribute("stokMinimum", stokMinimum);
        model.addAttribute("stokHabis", stokHabis);
        model.addAttribute("stockInToday", stockInToday);
        model.addAttribute("stockOutToday", stockOutToday);
        model.addAttribute("stockInQty", stockInQty);
        model.addAttribute("stockOutQty", stockOutQty);
        model.addAttribute("recentIn", txIn);
        model.addAttribute("recentOut", txOut);
        model.addAttribute("pageTitle", "Inventory Dashboard");
        return "inventory/dashboard";
    }
}

