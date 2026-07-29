/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.dto.StockInRequest;
import com.badak.laboratory.dto.StockOutRequest;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.ItemService;
import com.badak.laboratory.service.StockService;
import com.badak.laboratory.service.UserService;
import java.security.Principal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(value={"/stock"})
public class StockController {
    private final StockService stockService;
    private final ItemService itemService;
    private final UserService userService;

    public StockController(StockService stockService, ItemService itemService, UserService userService) {
        this.stockService = stockService;
        this.itemService = itemService;
        this.userService = userService;
    }

    @GetMapping(value={"/in"})
    public String stockInForm(Model model, @RequestParam(value="tab", defaultValue="all") String tab, Principal principal) {
        model.addAttribute("request", new StockInRequest());
        model.addAttribute("suppliers", this.itemService.findAllSuppliers());
        this.addTabContext(model, tab, principal, "IN");
        model.addAttribute("pageTitle", "Stock In (Barcode)");
        return "stock/in";
    }

    @PostMapping(value={"/in"})
    public String processStockIn(@ModelAttribute StockInRequest request, Principal principal, RedirectAttributes ra) {
        try {
            User user = this.userService.findByUsername(principal.getName());
            StockTransaction tx = this.stockService.stockIn(request, user);
            ra.addFlashAttribute("success", String.format("Stock IN berhasil! %s x%d ditambahkan. Stok: %d \u2192 %d", tx.getItem().getItemName(), tx.getQuantity(), tx.getStockBefore(), tx.getStockAfter()));
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/stock/in";
    }

    @GetMapping(value={"/out"})
    public String stockOutForm(Model model, @RequestParam(value="tab", defaultValue="all") String tab, Principal principal) {
        model.addAttribute("request", new StockOutRequest());
        this.addTabContext(model, tab, principal, "OUT");
        model.addAttribute("pageTitle", "Stock Out (Barcode)");
        return "stock/out";
    }

    @PostMapping(value={"/out"})
    public String processStockOut(@ModelAttribute StockOutRequest request, Principal principal, RedirectAttributes ra) {
        try {
            User user = this.userService.findByUsername(principal.getName());
            StockTransaction tx = this.stockService.stockOut(request, user);
            ra.addFlashAttribute("success", String.format("Stock OUT berhasil! %s x%d diambil oleh %s. Stok: %d \u2192 %d", tx.getItem().getItemName(), tx.getQuantity(), user.getFullName(), tx.getStockBefore(), tx.getStockAfter()));
            if (tx.getStockAfter() <= tx.getItem().getMinimumStock()) {
                ra.addFlashAttribute("warning", String.format("PERINGATAN: Stok %s sekarang di bawah minimum (%d %s tersisa)!", tx.getItem().getItemName(), tx.getStockAfter(), tx.getItem().getUnit()));
            }
        }
        catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/stock/out";
    }

    @GetMapping(value={"/history"})
    public String history(Model model, @RequestParam(defaultValue="0") int page, @RequestParam(value="tab", defaultValue="all") String tab, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate, Principal principal) {
        if (startDate == null) {
            startDate = LocalDate.now().minusDays(7L);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }
        Long uid = principal != null ? this.userService.findByUsername(principal.getName()).getId() : null;
        List<StockTransaction> transactions = this.stockService.findByTab(tab, uid, "ALL", startDate, endDate);
        LinkedHashMap<String, Long> tabCounts = new LinkedHashMap<String, Long>();
        tabCounts.put("all", this.stockService.countByTab("all", uid, "ALL", startDate, endDate));
        tabCounts.put("yours", this.stockService.countByTab("yours", uid, "ALL", startDate, endDate));
        tabCounts.put("partners", this.stockService.countByTab("partners", uid, "ALL", startDate, endDate));
        tabCounts.put("others", this.stockService.countByTab("others", uid, "ALL", startDate, endDate));
        model.addAttribute("transactions", transactions);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("tab", tab);
        model.addAttribute("tabCounts", tabCounts);
        model.addAttribute("pageTitle", "Riwayat Transaksi");
        return "stock/history";
    }

    private void addTabContext(Model model, String tab, Principal principal, String txType) {
        LocalDate start = LocalDate.now().minusDays(30L);
        LocalDate end = LocalDate.now();
        Long uid = principal != null ? this.userService.findByUsername(principal.getName()).getId() : null;
        List<StockTransaction> recent = this.stockService.findByTab(tab, uid, txType, start, end);
        LinkedHashMap<String, Long> tabCounts = new LinkedHashMap<String, Long>();
        tabCounts.put("all", this.stockService.countByTab("all", uid, txType, start, end));
        tabCounts.put("yours", this.stockService.countByTab("yours", uid, txType, start, end));
        tabCounts.put("partners", this.stockService.countByTab("partners", uid, txType, start, end));
        tabCounts.put("others", this.stockService.countByTab("others", uid, txType, start, end));
        model.addAttribute("tab", tab);
        model.addAttribute("tabCounts", tabCounts);
        model.addAttribute("recentTransactions", recent);
    }

    @GetMapping(value={"/history/{itemId}"})
    public String itemHistory(@PathVariable Long itemId, Model model) {
        List<StockTransaction> transactions = this.stockService.getItemHistory(itemId);
        Item item = this.itemService.findById(itemId).orElse(null);
        model.addAttribute("transactions", transactions);
        model.addAttribute("item", item);
        model.addAttribute("pageTitle", item != null ? "Riwayat: " + item.getItemName() : "Riwayat Item");
        return "stock/history";
    }

    @GetMapping(value={"/api/item-by-barcode"})
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getItemByBarcode(@RequestParam String barcode) {
        Optional<Item> itemOpt = this.itemService.findByBarcode(barcode);
        if (itemOpt.isPresent()) {
            Item item = itemOpt.get();
            LinkedHashMap<String, Object> result = new LinkedHashMap<String, Object>();
            result.put("found", true);
            result.put("itemName", item.getItemName());
            result.put("itemCode", item.getItemCode());
            result.put("currentStock", item.getCurrentStock());
            result.put("unit", item.getUnit());
            result.put("minimumStock", item.getMinimumStock());
            if (item.getRack() != null) {
                result.put("rackName", item.getRack().getRackName());
                result.put("rackCode", item.getRack().getRackCode());
            }
            result.put("shelfNumber", item.getShelfNumber());
            result.put("positionNumber", item.getPositionNumber());
            return ResponseEntity.ok(result);
        }
        LinkedHashMap<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("found", false);
        result.put("message", "Barang dengan barcode tersebut tidak ditemukan");
        return ResponseEntity.ok(result);
    }
}

