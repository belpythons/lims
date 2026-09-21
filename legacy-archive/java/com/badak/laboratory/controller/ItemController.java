/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Category;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.BarcodeService;
import com.badak.laboratory.service.ItemService;
import com.badak.laboratory.service.UserService;
import javax.validation.Valid;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping(value={"/items"})
public class ItemController {
    private final ItemService itemService;
    private final BarcodeService barcodeService;
    private final UserService userService;

    public ItemController(ItemService itemService, BarcodeService barcodeService, UserService userService) {
        this.itemService = itemService;
        this.barcodeService = barcodeService;
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model, @RequestParam(value="search", required=false) String search, @RequestParam(value="tab", defaultValue="all") String tab, Principal principal) {
        Long currentUserId = principal != null ? this.userService.findByUsername(principal.getName()).getId() : null;
        List<Item> items = this.itemService.findItemsByTab(tab, currentUserId, search);
        LinkedHashMap<String, Long> tabCounts = new LinkedHashMap<String, Long>();
        tabCounts.put("all", Long.valueOf(this.itemService.findItemsByTab("all", currentUserId, search).size()));
        tabCounts.put("yours", Long.valueOf(this.itemService.findItemsByTab("yours", currentUserId, search).size()));
        tabCounts.put("partners", Long.valueOf(this.itemService.findItemsByTab("partners", currentUserId, search).size()));
        tabCounts.put("others", Long.valueOf(this.itemService.findItemsByTab("others", currentUserId, search).size()));
        if (search != null && !search.trim().isEmpty()) {
            model.addAttribute("search", search);
        }
        model.addAttribute("items", items);
        model.addAttribute("tab", tab);
        model.addAttribute("tabCounts", tabCounts);
        model.addAttribute("pageTitle", "Manajemen Barang");
        return "items/list";
    }

    @GetMapping(value={"/add"})
    public String addForm(Model model) {
        model.addAttribute("item", new Item());
        model.addAttribute("categories", this.itemService.findAllCategories());
        model.addAttribute("racks", this.itemService.findAllRacks());
        model.addAttribute("suppliers", this.itemService.findAllSuppliers());
        model.addAttribute("pageTitle", "Tambah Barang Baru");
        return "items/form";
    }

    @PostMapping(value={"/add"})
    public String save(@Valid @ModelAttribute Item item, BindingResult result, @RequestParam(required=false) Long categoryId, @RequestParam(required=false) Long rackId, @RequestParam(required=false) Long supplierId, Principal principal, Model model, RedirectAttributes ra) {
        if (this.itemService.findByItemCode(item.getItemCode()).isPresent()) {
            result.rejectValue("itemCode", "duplicate", "Kode barang sudah digunakan");
        }
        if (result.hasErrors()) {
            model.addAttribute("categories", this.itemService.findAllCategories());
            model.addAttribute("racks", this.itemService.findAllRacks());
            model.addAttribute("suppliers", this.itemService.findAllSuppliers());
            model.addAttribute("pageTitle", "Tambah Barang Baru");
            return "items/form";
        }
        User creator = principal != null ? this.userService.findByUsername(principal.getName()) : null;
        this.itemService.createItem(item, categoryId, rackId, supplierId, creator);
        ra.addFlashAttribute("success", "Barang berhasil ditambahkan");
        return "redirect:/items";
    }

    @GetMapping(value={"/edit/{id}"})
    public String editForm(@PathVariable Long id, Model model) {
        Item item = this.itemService.findById(id).orElseThrow(() -> new RuntimeException("Item tidak ditemukan"));
        model.addAttribute("item", item);
        model.addAttribute("categories", this.itemService.findAllCategories());
        model.addAttribute("racks", this.itemService.findAllRacks());
        model.addAttribute("suppliers", this.itemService.findAllSuppliers());
        model.addAttribute("pageTitle", "Edit Barang");
        return "items/form";
    }

    @PostMapping(value={"/edit/{id}"})
    public String update(@PathVariable Long id, @Valid @ModelAttribute Item item, BindingResult result, @RequestParam(required=false) Long categoryId, @RequestParam(required=false) Long rackId, @RequestParam(required=false) Long supplierId, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("categories", this.itemService.findAllCategories());
            model.addAttribute("racks", this.itemService.findAllRacks());
            model.addAttribute("suppliers", this.itemService.findAllSuppliers());
            model.addAttribute("pageTitle", "Edit Barang");
            return "items/form";
        }
        this.itemService.updateItem(id, item, categoryId, rackId, supplierId);
        ra.addFlashAttribute("success", "Barang berhasil diupdate");
        return "redirect:/items";
    }

    @PostMapping(value={"/delete/{id}"})
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        this.itemService.softDelete(id);
        ra.addFlashAttribute("success", "Barang berhasil dihapus");
        return "redirect:/items";
    }

    @GetMapping(value={"/view/{id}"})
    public String view(@PathVariable Long id, Model model) {
        Item item = this.itemService.findById(id).orElseThrow(() -> new RuntimeException("Item tidak ditemukan"));
        model.addAttribute("item", item);
        model.addAttribute("barcodeImage", this.barcodeService.generateBarcodeBase64(item.getBarcode()));
        model.addAttribute("pageTitle", "Detail Barang: " + item.getItemName());
        return "items/view";
    }

    @GetMapping(value={"/low-stock"})
    public String lowStock(Model model, @RequestParam(value="tab", defaultValue="all") String tab, Principal principal) {
        Long currentUserId = principal != null ? this.userService.findByUsername(principal.getName()).getId() : null;
        List<Item> items = this.itemService.findLowStockItemsByTab(tab, currentUserId);
        LinkedHashMap<String, Long> tabCounts = new LinkedHashMap<String, Long>();
        tabCounts.put("all", Long.valueOf(this.itemService.findLowStockItemsByTab("all", currentUserId).size()));
        tabCounts.put("yours", Long.valueOf(this.itemService.findLowStockItemsByTab("yours", currentUserId).size()));
        tabCounts.put("partners", Long.valueOf(this.itemService.findLowStockItemsByTab("partners", currentUserId).size()));
        tabCounts.put("others", Long.valueOf(this.itemService.findLowStockItemsByTab("others", currentUserId).size()));
        model.addAttribute("items", items);
        model.addAttribute("tab", tab);
        model.addAttribute("tabCounts", tabCounts);
        model.addAttribute("pageTitle", "Stok Minimum");
        return "items/low_stock";
    }

    @GetMapping(value={"/categories"})
    public String categories(Model model) {
        model.addAttribute("categories", this.itemService.findAllCategories());
        model.addAttribute("pageTitle", "Kategori");
        return "items/categories";
    }

    @PostMapping(value={"/categories/add"})
    public String addCategory(@ModelAttribute Category category, RedirectAttributes ra) {
        this.itemService.saveCategory(category);
        ra.addFlashAttribute("success", "Kategori berhasil ditambahkan");
        return "redirect:/items/categories";
    }

    @GetMapping(value={"/racks"})
    public String racks(Model model) {
        model.addAttribute("racks", this.itemService.findAllRacks());
        model.addAttribute("pageTitle", "Rak & Lokasi");
        return "items/racks";
    }

    @PostMapping(value={"/racks/add"})
    public String addRack(@ModelAttribute Rack rack, RedirectAttributes ra) {
        this.itemService.saveRack(rack);
        ra.addFlashAttribute("success", "Rak berhasil ditambahkan");
        return "redirect:/items/racks";
    }

    @GetMapping(value={"/suppliers"})
    public String suppliers(Model model) {
        model.addAttribute("suppliers", this.itemService.findAllSuppliers());
        model.addAttribute("pageTitle", "Supplier");
        return "items/suppliers";
    }

    @PostMapping(value={"/suppliers/add"})
    public String addSupplier(@ModelAttribute Supplier supplier, RedirectAttributes ra) {
        this.itemService.saveSupplier(supplier);
        ra.addFlashAttribute("success", "Supplier berhasil ditambahkan");
        return "redirect:/items/suppliers";
    }
}

