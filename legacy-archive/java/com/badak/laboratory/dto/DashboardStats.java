/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.dto;

import java.util.List;
import java.util.Map;

public class DashboardStats {
    private int totalItems;
    private int activeItems;
    private int lowStockItems;
    private int outOfStockItems;
    private int todayStockIn;
    private int todayStockOut;
    private int pendingLhuForms;
    private int approvedLhuForms;
    private int activeRlsRequests;
    private int rlsAwaitingApproval;
    private List<Map<String, Object>> dailyStockIn;
    private List<Map<String, Object>> dailyStockOut;
    private List<Map<String, Object>> lowStockItemList;
    private List<Map<String, Object>> recentTransactions;
    private List<Map<String, Object>> topUsers;

    public static DashboardStatsBuilder builder() {
        return new DashboardStatsBuilder();
    }

    public int getTotalItems() {
        return this.totalItems;
    }

    public int getActiveItems() {
        return this.activeItems;
    }

    public int getLowStockItems() {
        return this.lowStockItems;
    }

    public int getOutOfStockItems() {
        return this.outOfStockItems;
    }

    public int getTodayStockIn() {
        return this.todayStockIn;
    }

    public int getTodayStockOut() {
        return this.todayStockOut;
    }

    public int getPendingLhuForms() {
        return this.pendingLhuForms;
    }

    public int getApprovedLhuForms() {
        return this.approvedLhuForms;
    }

    public int getActiveRlsRequests() {
        return this.activeRlsRequests;
    }

    public int getRlsAwaitingApproval() {
        return this.rlsAwaitingApproval;
    }

    public List<Map<String, Object>> getDailyStockIn() {
        return this.dailyStockIn;
    }

    public List<Map<String, Object>> getDailyStockOut() {
        return this.dailyStockOut;
    }

    public List<Map<String, Object>> getLowStockItemList() {
        return this.lowStockItemList;
    }

    public List<Map<String, Object>> getRecentTransactions() {
        return this.recentTransactions;
    }

    public List<Map<String, Object>> getTopUsers() {
        return this.topUsers;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public void setActiveItems(int activeItems) {
        this.activeItems = activeItems;
    }

    public void setLowStockItems(int lowStockItems) {
        this.lowStockItems = lowStockItems;
    }

    public void setOutOfStockItems(int outOfStockItems) {
        this.outOfStockItems = outOfStockItems;
    }

    public void setTodayStockIn(int todayStockIn) {
        this.todayStockIn = todayStockIn;
    }

    public void setTodayStockOut(int todayStockOut) {
        this.todayStockOut = todayStockOut;
    }

    public void setPendingLhuForms(int pendingLhuForms) {
        this.pendingLhuForms = pendingLhuForms;
    }

    public void setApprovedLhuForms(int approvedLhuForms) {
        this.approvedLhuForms = approvedLhuForms;
    }

    public void setActiveRlsRequests(int activeRlsRequests) {
        this.activeRlsRequests = activeRlsRequests;
    }

    public void setRlsAwaitingApproval(int rlsAwaitingApproval) {
        this.rlsAwaitingApproval = rlsAwaitingApproval;
    }

    public void setDailyStockIn(List<Map<String, Object>> dailyStockIn) {
        this.dailyStockIn = dailyStockIn;
    }

    public void setDailyStockOut(List<Map<String, Object>> dailyStockOut) {
        this.dailyStockOut = dailyStockOut;
    }

    public void setLowStockItemList(List<Map<String, Object>> lowStockItemList) {
        this.lowStockItemList = lowStockItemList;
    }

    public void setRecentTransactions(List<Map<String, Object>> recentTransactions) {
        this.recentTransactions = recentTransactions;
    }

    public void setTopUsers(List<Map<String, Object>> topUsers) {
        this.topUsers = topUsers;
    }

    public DashboardStats() {
    }

    public DashboardStats(int totalItems, int activeItems, int lowStockItems, int outOfStockItems, int todayStockIn, int todayStockOut, int pendingLhuForms, int approvedLhuForms, int activeRlsRequests, int rlsAwaitingApproval, List<Map<String, Object>> dailyStockIn, List<Map<String, Object>> dailyStockOut, List<Map<String, Object>> lowStockItemList, List<Map<String, Object>> recentTransactions, List<Map<String, Object>> topUsers) {
        this.totalItems = totalItems;
        this.activeItems = activeItems;
        this.lowStockItems = lowStockItems;
        this.outOfStockItems = outOfStockItems;
        this.todayStockIn = todayStockIn;
        this.todayStockOut = todayStockOut;
        this.pendingLhuForms = pendingLhuForms;
        this.approvedLhuForms = approvedLhuForms;
        this.activeRlsRequests = activeRlsRequests;
        this.rlsAwaitingApproval = rlsAwaitingApproval;
        this.dailyStockIn = dailyStockIn;
        this.dailyStockOut = dailyStockOut;
        this.lowStockItemList = lowStockItemList;
        this.recentTransactions = recentTransactions;
        this.topUsers = topUsers;
    }

    public static class DashboardStatsBuilder {
        private int totalItems;
        private int activeItems;
        private int lowStockItems;
        private int outOfStockItems;
        private int todayStockIn;
        private int todayStockOut;
        private int pendingLhuForms;
        private int approvedLhuForms;
        private int activeRlsRequests;
        private int rlsAwaitingApproval;
        private List<Map<String, Object>> dailyStockIn;
        private List<Map<String, Object>> dailyStockOut;
        private List<Map<String, Object>> lowStockItemList;
        private List<Map<String, Object>> recentTransactions;
        private List<Map<String, Object>> topUsers;

        DashboardStatsBuilder() {
        }

        public DashboardStatsBuilder totalItems(int totalItems) {
            this.totalItems = totalItems;
            return this;
        }

        public DashboardStatsBuilder activeItems(int activeItems) {
            this.activeItems = activeItems;
            return this;
        }

        public DashboardStatsBuilder lowStockItems(int lowStockItems) {
            this.lowStockItems = lowStockItems;
            return this;
        }

        public DashboardStatsBuilder outOfStockItems(int outOfStockItems) {
            this.outOfStockItems = outOfStockItems;
            return this;
        }

        public DashboardStatsBuilder todayStockIn(int todayStockIn) {
            this.todayStockIn = todayStockIn;
            return this;
        }

        public DashboardStatsBuilder todayStockOut(int todayStockOut) {
            this.todayStockOut = todayStockOut;
            return this;
        }

        public DashboardStatsBuilder pendingLhuForms(int pendingLhuForms) {
            this.pendingLhuForms = pendingLhuForms;
            return this;
        }

        public DashboardStatsBuilder approvedLhuForms(int approvedLhuForms) {
            this.approvedLhuForms = approvedLhuForms;
            return this;
        }

        public DashboardStatsBuilder activeRlsRequests(int activeRlsRequests) {
            this.activeRlsRequests = activeRlsRequests;
            return this;
        }

        public DashboardStatsBuilder rlsAwaitingApproval(int rlsAwaitingApproval) {
            this.rlsAwaitingApproval = rlsAwaitingApproval;
            return this;
        }

        public DashboardStatsBuilder dailyStockIn(List<Map<String, Object>> dailyStockIn) {
            this.dailyStockIn = dailyStockIn;
            return this;
        }

        public DashboardStatsBuilder dailyStockOut(List<Map<String, Object>> dailyStockOut) {
            this.dailyStockOut = dailyStockOut;
            return this;
        }

        public DashboardStatsBuilder lowStockItemList(List<Map<String, Object>> lowStockItemList) {
            this.lowStockItemList = lowStockItemList;
            return this;
        }

        public DashboardStatsBuilder recentTransactions(List<Map<String, Object>> recentTransactions) {
            this.recentTransactions = recentTransactions;
            return this;
        }

        public DashboardStatsBuilder topUsers(List<Map<String, Object>> topUsers) {
            this.topUsers = topUsers;
            return this;
        }

        public DashboardStats build() {
            return new DashboardStats(this.totalItems, this.activeItems, this.lowStockItems, this.outOfStockItems, this.todayStockIn, this.todayStockOut, this.pendingLhuForms, this.approvedLhuForms, this.activeRlsRequests, this.rlsAwaitingApproval, this.dailyStockIn, this.dailyStockOut, this.lowStockItemList, this.recentTransactions, this.topUsers);
        }

        public String toString() {
            return "DashboardStats.DashboardStatsBuilder(totalItems=" + this.totalItems + ", activeItems=" + this.activeItems + ", lowStockItems=" + this.lowStockItems + ", outOfStockItems=" + this.outOfStockItems + ", todayStockIn=" + this.todayStockIn + ", todayStockOut=" + this.todayStockOut + ", pendingLhuForms=" + this.pendingLhuForms + ", approvedLhuForms=" + this.approvedLhuForms + ", activeRlsRequests=" + this.activeRlsRequests + ", rlsAwaitingApproval=" + this.rlsAwaitingApproval + ", dailyStockIn=" + String.valueOf(this.dailyStockIn) + ", dailyStockOut=" + String.valueOf(this.dailyStockOut) + ", lowStockItemList=" + String.valueOf(this.lowStockItemList) + ", recentTransactions=" + String.valueOf(this.recentTransactions) + ", topUsers=" + String.valueOf(this.topUsers) + ")";
        }
    }
}

