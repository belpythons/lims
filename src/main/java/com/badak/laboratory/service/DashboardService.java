/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.dto.DashboardStats;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.LhuForm;
import com.badak.laboratory.model.RlsRequest;
import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.LhuFormRepository;
import com.badak.laboratory.repository.RlsRequestRepository;
import com.badak.laboratory.repository.StockTransactionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final ItemRepository itemRepository;
    private final StockTransactionRepository transactionRepository;
    private final LhuFormRepository lhuFormRepository;
    private final RlsRequestRepository rlsRequestRepository;

    public DashboardService(ItemRepository itemRepository, StockTransactionRepository transactionRepository, LhuFormRepository lhuFormRepository, RlsRequestRepository rlsRequestRepository) {
        this.itemRepository = itemRepository;
        this.transactionRepository = transactionRepository;
        this.lhuFormRepository = lhuFormRepository;
        this.rlsRequestRepository = rlsRequestRepository;
    }

    @Transactional(readOnly=true)
    public DashboardStats getDashboardStats() {
        LocalDate today = LocalDate.now();
        LocalDate thirtyDaysAgo = today.minusDays(30L);
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime endOfToday = today.atTime(LocalTime.MAX);
        List<Item> allItems = this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc();
        List<Item> lowStockItems = this.itemRepository.findLowStockItems();
        int totalItems = allItems.size();
        int activeItems = (int)allItems.stream().filter(Item::isActive).count();
        int lowStockCount = lowStockItems.size();
        int outOfStockCount = (int)allItems.stream().filter(i -> i.getCurrentStock() == 0).count();
        List<StockTransaction> todayIn = this.transactionRepository.findByTypeAndDateRange(StockTransaction.TransactionType.IN, startOfToday, endOfToday);
        List<StockTransaction> todayOut = this.transactionRepository.findByTypeAndDateRange(StockTransaction.TransactionType.OUT, startOfToday, endOfToday);
        int todayStockInQty = todayIn.stream().mapToInt(StockTransaction::getQuantity).sum();
        int todayStockOutQty = todayOut.stream().mapToInt(StockTransaction::getQuantity).sum();
        List<LhuForm> pendingForms = this.lhuFormRepository.findByStatus(LhuForm.FormStatus.DRAFT);
        List<LhuForm> approvedForms = this.lhuFormRepository.findByStatus(LhuForm.FormStatus.APPROVED);
        ArrayList<Map<String, Object>> dailyStockIn = new ArrayList<Map<String, Object>>();
        ArrayList<Map<String, Object>> dailyStockOut = new ArrayList<Map<String, Object>>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");
        for (int i2 = 30; i2 >= 0; --i2) {
            LocalDate date = today.minusDays(i2);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = date.atTime(LocalTime.MAX);
            List<StockTransaction> dayIn = this.transactionRepository.findByTypeAndDateRange(StockTransaction.TransactionType.IN, dayStart, dayEnd);
            List<StockTransaction> dayOut = this.transactionRepository.findByTypeAndDateRange(StockTransaction.TransactionType.OUT, dayStart, dayEnd);
            LinkedHashMap<String, Object> inEntry = new LinkedHashMap<String, Object>();
            inEntry.put("date", date.format(fmt));
            inEntry.put("count", dayIn.stream().mapToInt(StockTransaction::getQuantity).sum());
            dailyStockIn.add(inEntry);
            LinkedHashMap<String, Object> outEntry = new LinkedHashMap<String, Object>();
            outEntry.put("date", date.format(fmt));
            outEntry.put("count", dayOut.stream().mapToInt(StockTransaction::getQuantity).sum());
            dailyStockOut.add(outEntry);
        }
        List<Map<String, Object>> lowStockItemList = lowStockItems.stream().map(item -> {
            LinkedHashMap<String, Object> entry = new LinkedHashMap<String, Object>();
            entry.put("id", item.getId());
            entry.put("itemName", item.getItemName());
            entry.put("itemCode", item.getItemCode());
            entry.put("currentStock", item.getCurrentStock());
            entry.put("minimumStock", item.getMinimumStock());
            entry.put("unit", item.getUnit());
            entry.put("rackName", item.getRack() != null ? item.getRack().getRackName() : "-");
            return entry;
        }).collect(Collectors.toList());
        List<StockTransaction> recentAll = this.transactionRepository.findByDateRange(startOfToday, endOfToday);
        List<Map<String, Object>> recentTransactions = recentAll.stream().sorted((a, b) -> b.getTransactionDate().compareTo(a.getTransactionDate())).limit(10L).map(tx -> {
            LinkedHashMap<String, Object> entry = new LinkedHashMap<String, Object>();
            entry.put("code", tx.getTransactionCode());
            entry.put("type", tx.getTransactionType().name());
            entry.put("itemName", tx.getItem().getItemName());
            entry.put("quantity", tx.getQuantity());
            entry.put("userName", tx.getUser().getFullName());
            entry.put("date", tx.getTransactionDate().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")));
            return entry;
        }).collect(Collectors.toList());
        LocalDateTime thirtyDaysStart = thirtyDaysAgo.atStartOfDay();
        LocalDateTime thirtyDaysEnd = today.atTime(LocalTime.MAX);
        List<Object[]> topUsersData = this.transactionRepository.getTopUsersByStockOut(thirtyDaysStart, thirtyDaysEnd);
        List<Map<String, Object>> topUsers = topUsersData.stream().limit(5L).map(row -> {
            LinkedHashMap<String, Object> entry = new LinkedHashMap<String, Object>();
            entry.put("fullName", row[1]);
            entry.put("transactionCount", row[2]);
            entry.put("totalQuantity", row[3]);
            return entry;
        }).collect(Collectors.toList());
        long activeRls = this.rlsRequestRepository.findAll().stream().filter(r -> r.getStatus() != null && r.getStatus() != RlsRequest.RlsStatus.COMPLETED && r.getStatus() != RlsRequest.RlsStatus.REJECTED).count();
        long awaitingApproval = this.rlsRequestRepository.findAll().stream().filter(r -> r.getStatus() == RlsRequest.RlsStatus.TO_BE_APPROVED_MANAGER || r.getStatus() == RlsRequest.RlsStatus.TO_BE_APPROVED_LAB).count();
        return DashboardStats.builder().totalItems(totalItems).activeItems(activeItems).lowStockItems(lowStockCount).outOfStockItems(outOfStockCount).todayStockIn(todayStockInQty).todayStockOut(todayStockOutQty).pendingLhuForms(pendingForms.size()).approvedLhuForms(approvedForms.size()).activeRlsRequests((int)activeRls).rlsAwaitingApproval((int)awaitingApproval).dailyStockIn(dailyStockIn).dailyStockOut(dailyStockOut).lowStockItemList(lowStockItemList).recentTransactions(recentTransactions).topUsers(topUsers).build();
    }
}

