/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.dto.StockInRequest;
import com.badak.laboratory.dto.StockOutRequest;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.StockTransactionRepository;
import com.badak.laboratory.repository.SupplierRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {
    private final ItemRepository itemRepository;
    private final StockTransactionRepository transactionRepository;
    private final SupplierRepository supplierRepository;

    public StockService(ItemRepository itemRepository, StockTransactionRepository transactionRepository, SupplierRepository supplierRepository) {
        this.itemRepository = itemRepository;
        this.transactionRepository = transactionRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public StockTransaction stockIn(StockInRequest request, User user) {
        Item item = this.itemRepository.findByBarcode(request.getBarcode()).orElseThrow(() -> new RuntimeException("Barang dengan barcode '" + request.getBarcode() + "' tidak ditemukan. Silakan daftarkan barang terlebih dahulu."));
        int stockBefore = item.getCurrentStock();
        int stockAfter = stockBefore + request.getQuantity();
        item.setCurrentStock(stockAfter);
        if (request.getBatchNumber() != null && !request.getBatchNumber().trim().isEmpty()) {
            item.setBatchNumber(request.getBatchNumber());
        }
        if (request.getExpiryDate() != null && !request.getExpiryDate().trim().isEmpty()) {
            item.setExpiryDate(LocalDate.parse(request.getExpiryDate()));
        }
        this.itemRepository.save(item);
        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = this.supplierRepository.findById(request.getSupplierId()).orElse(null);
        }
        StockTransaction transaction = StockTransaction.builder().transactionCode(this.generateTransactionCode("IN")).transactionType(StockTransaction.TransactionType.IN).item(item).quantity(request.getQuantity()).stockBefore(stockBefore).stockAfter(stockAfter).user(user).referenceNumber(request.getReferenceNumber()).notes(request.getNotes()).supplier(supplier).batchNumber(request.getBatchNumber()).expiryDate(request.getExpiryDate() != null && !request.getExpiryDate().trim().isEmpty() ? LocalDate.parse(request.getExpiryDate()) : null).transactionDate(LocalDateTime.now()).build();
        return this.transactionRepository.save(transaction);
    }

    @Transactional
    public StockTransaction stockOut(StockOutRequest request, User user) {
        Item item = this.itemRepository.findByBarcode(request.getBarcode()).orElseThrow(() -> new RuntimeException("Barang dengan barcode '" + request.getBarcode() + "' tidak ditemukan."));
        int stockBefore = item.getCurrentStock();
        if (stockBefore < request.getQuantity()) {
            throw new RuntimeException(String.format("Stok tidak mencukupi! Stok saat ini: %d %s, diminta: %d %s", stockBefore, item.getUnit(), request.getQuantity(), item.getUnit()));
        }
        int stockAfter = stockBefore - request.getQuantity();
        item.setCurrentStock(stockAfter);
        this.itemRepository.save(item);
        StockTransaction transaction = StockTransaction.builder().transactionCode(this.generateTransactionCode("OUT")).transactionType(StockTransaction.TransactionType.OUT).item(item).quantity(request.getQuantity()).stockBefore(stockBefore).stockAfter(stockAfter).user(user).referenceNumber(request.getReferenceNumber()).notes(request.getNotes()).lhuFormId(request.getLhuFormId()).transactionDate(LocalDateTime.now()).build();
        return this.transactionRepository.save(transaction);
    }

    public Page<StockTransaction> findAll(Pageable pageable) {
        return this.transactionRepository.findAllByOrderByTransactionDateDesc(pageable);
    }

    public List<StockTransaction> findByTab(String tab, Long userId, String type, LocalDate start, LocalDate end) {
        String t = tab == null || tab.trim().isEmpty() ? "all" : tab.toLowerCase();
        Long uid = userId == null ? -1L : userId;
        String typeStr = type == null || type.trim().isEmpty() || "ALL".equalsIgnoreCase(type) ? "ALL" : type.toUpperCase();
        StockTransaction.TransactionType typeEnum = "ALL".equals(typeStr) ? null : StockTransaction.TransactionType.valueOf(typeStr);
        return this.transactionRepository.findByTabAndType(t, uid, typeStr, typeEnum, start.atStartOfDay(), end.atTime(LocalTime.MAX));
    }

    public long countByTab(String tab, Long userId, String type, LocalDate start, LocalDate end) {
        String t = tab == null || tab.trim().isEmpty() ? "all" : tab.toLowerCase();
        Long uid = userId == null ? -1L : userId;
        String typeStr = type == null || type.trim().isEmpty() || "ALL".equalsIgnoreCase(type) ? "ALL" : type.toUpperCase();
        StockTransaction.TransactionType typeEnum = "ALL".equals(typeStr) ? null : StockTransaction.TransactionType.valueOf(typeStr);
        return this.transactionRepository.countByTabAndType(t, uid, typeStr, typeEnum, start.atStartOfDay(), end.atTime(LocalTime.MAX));
    }

    public List<StockTransaction> findByDateRange(LocalDate start, LocalDate end) {
        LocalDateTime startDateTime = start.atStartOfDay();
        LocalDateTime endDateTime = end.atTime(LocalTime.MAX);
        return this.transactionRepository.findByDateRange(startDateTime, endDateTime);
    }

    public List<StockTransaction> findByTypeAndDateRange(StockTransaction.TransactionType type, LocalDate start, LocalDate end) {
        LocalDateTime startDateTime = start.atStartOfDay();
        LocalDateTime endDateTime = end.atTime(LocalTime.MAX);
        return this.transactionRepository.findByTypeAndDateRange(type, startDateTime, endDateTime);
    }

    public List<StockTransaction> getItemHistory(Long itemId) {
        return this.transactionRepository.findByItemIdOrderByTransactionDateDesc(itemId);
    }

    public Map<String, Object> getDailySummary(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);
        LinkedHashMap<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("date", date.toString());
        List<StockTransaction> inTransactions = this.transactionRepository.findByTypeAndDateRange(StockTransaction.TransactionType.IN, start, end);
        List<StockTransaction> outTransactions = this.transactionRepository.findByTypeAndDateRange(StockTransaction.TransactionType.OUT, start, end);
        int totalIn = inTransactions.stream().mapToInt(StockTransaction::getQuantity).sum();
        int totalOut = outTransactions.stream().mapToInt(StockTransaction::getQuantity).sum();
        summary.put("totalIn", totalIn);
        summary.put("totalOut", totalOut);
        summary.put("inCount", inTransactions.size());
        summary.put("outCount", outTransactions.size());
        return summary;
    }

    private String generateTransactionCode(String prefix) {
        long timestamp = System.currentTimeMillis();
        int random = (int)(Math.random() * 900.0) + 100;
        return "TRX-" + prefix + "-" + timestamp + "-" + random;
    }
}

