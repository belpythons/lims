package com.badak.laboratory.service;

import com.badak.laboratory.model.Category;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.CategoryRepository;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.RackRepository;
import com.badak.laboratory.repository.SupplierRepository;
import com.badak.laboratory.service.BarcodeService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {
    private final ItemRepository itemRepository;
    private final CategoryRepository categoryRepository;
    private final RackRepository rackRepository;
    private final SupplierRepository supplierRepository;
    private final BarcodeService barcodeService;

    public ItemService(ItemRepository itemRepository, CategoryRepository categoryRepository, RackRepository rackRepository, SupplierRepository supplierRepository, BarcodeService barcodeService) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.rackRepository = rackRepository;
        this.supplierRepository = supplierRepository;
        this.barcodeService = barcodeService;
    }

    public List<Item> findAllActive() {
        return this.itemRepository.findByIsDeletedFalseAndIsActiveTrueOrderByItemNameAsc();
    }

    public List<Item> findAll() {
        return this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc();
    }

    public Optional<Item> findById(Long id) {
        return this.itemRepository.findById(id);
    }

    public Optional<Item> findByBarcode(String barcode) {
        return this.itemRepository.findByBarcode(barcode);
    }

    public Optional<Item> findByItemCode(String itemCode) {
        return this.itemRepository.findByItemCode(itemCode);
    }

    public List<Item> findLowStockItems() {
        return this.itemRepository.findLowStockItems();
    }

    public List<Item> findItemsByTab(String tab, Long userId, String keyword) {
        String t = tab == null || tab.trim().isEmpty() ? "all" : tab.toLowerCase();
        Long uid = userId == null ? -1L : userId;
        String kw = keyword == null ? "" : keyword;
        return this.itemRepository.findItemsByTab(t, uid, kw);
    }

    public List<Item> findLowStockItemsByTab(String tab, Long userId) {
        String t = tab == null || tab.trim().isEmpty() ? "all" : tab.toLowerCase();
        Long uid = userId == null ? -1L : userId;
        return this.itemRepository.findLowStockItemsByTab(t, uid);
    }

    public List<Item> searchItems(String keyword) {
        return this.itemRepository.searchItems(keyword);
    }

    public List<Item> findByCategory(Long categoryId) {
        return this.itemRepository.findByCategoryIdAndIsDeletedFalse(categoryId);
    }

    public List<Item> findByRack(Long rackId) {
        return this.itemRepository.findByRackIdAndIsDeletedFalse(rackId);
    }

    @Transactional
    public Item createItem(Item item, Long categoryId, Long rackId, Long supplierId, User createdBy) {
        if (item.getBarcode() == null || item.getBarcode().trim().isEmpty()) {
            item.setBarcode(this.barcodeService.generateUniqueBarcode("ITM"));
        }
        if (categoryId != null) {
            item.setCategory(this.categoryRepository.findById(categoryId).orElse(null));
        }
        if (rackId != null) {
            item.setRack(this.rackRepository.findById(rackId).orElse(null));
        }
        if (supplierId != null) {
            item.setSupplier(this.supplierRepository.findById(supplierId).orElse(null));
        }
        item.setCreatedBy(createdBy);
        item.setCreatedAt(LocalDateTime.now());
        return this.itemRepository.save(item);
    }

    @Transactional
    public Item createItem(Item item, Long categoryId, Long rackId, Long supplierId) {
        return this.createItem(item, categoryId, rackId, supplierId, null);
    }

    @Transactional
    public Item updateItem(Long id, Item updatedItem, Long categoryId, Long rackId, Long supplierId) {
        Item item = (Item)this.itemRepository.findById(id).orElseThrow(() -> new RuntimeException("Item tidak ditemukan"));
        item.setItemName(updatedItem.getItemName());
        item.setDescription(updatedItem.getDescription());
        item.setSpecification(updatedItem.getSpecification());
        item.setUnit(updatedItem.getUnit());
        item.setMinimumStock(updatedItem.getMinimumStock());
        item.setMaximumStock(updatedItem.getMaximumStock());
        item.setPricePerUnit(updatedItem.getPricePerUnit());
        item.setShelfNumber(updatedItem.getShelfNumber());
        item.setPositionNumber(updatedItem.getPositionNumber());
        item.setStorageCondition(updatedItem.getStorageCondition());
        item.setCertificateNumber(updatedItem.getCertificateNumber());
        item.setActive(updatedItem.isActive());
        if (categoryId != null) {
            item.setCategory(this.categoryRepository.findById(categoryId).orElse(null));
        }
        if (rackId != null) {
            item.setRack(this.rackRepository.findById(rackId).orElse(null));
        }
        if (supplierId != null) {
            item.setSupplier(this.supplierRepository.findById(supplierId).orElse(null));
        }
        return this.itemRepository.save(item);
    }

    @Transactional
    public void softDelete(Long id) {
        Item item = (Item)this.itemRepository.findById(id).orElseThrow(() -> new RuntimeException("Item tidak ditemukan"));
        item.setDeleted(true);
        item.setActive(false);
        this.itemRepository.save(item);
    }

    // updateStock(Long, int) DIHAPUS 23 Sep 2026. Metode itu menulis
    // items.current_stock langsung tanpa membuat StockTransaction, sehingga
    // stok pada master barang bisa menyimpang dari jumlah mutasinya. Tidak ada
    // satu pun pemanggilnya, dan seluruh perubahan stok harus lewat
    // StockService.stockIn/stockOut yang menulis keduanya dalam satu transaksi
    // sekaligus mengisi stock_before dan stock_after.

    public List<Category> findAllCategories() {
        return this.categoryRepository.findAllByOrderByNameAsc();
    }

    public List<Rack> findAllRacks() {
        return this.rackRepository.findAllByOrderByRackNameAsc();
    }

    public List<Supplier> findAllSuppliers() {
        return this.supplierRepository.findAllByOrderBySupplierNameAsc();
    }

    public Category saveCategory(Category category) {
        return this.categoryRepository.save(category);
    }

    public Rack saveRack(Rack rack) {
        return this.rackRepository.save(rack);
    }

    public Supplier saveSupplier(Supplier supplier) {
        return this.supplierRepository.save(supplier);
    }

    public Optional<Category> findCategoryById(Long id) {
        return this.categoryRepository.findById(id);
    }

    public Optional<Rack> findRackById(Long id) {
        return this.rackRepository.findById(id);
    }

    public Optional<Supplier> findSupplierById(Long id) {
        return this.supplierRepository.findById(id);
    }
}

