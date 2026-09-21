/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.model.User;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="stock_transactions")
public class StockTransaction {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="stock_transactions_seq")
    @SequenceGenerator(name="stock_transactions_seq", sequenceName="SEQ_STOCK_TRANSACTIONS", allocationSize=1)
    private Long id;
    @Column(name="transaction_code", unique=true, nullable=false, length=50)
    private String transactionCode;
    @Enumerated(value=EnumType.STRING)
    @Column(name="transaction_type", nullable=false, length=10)
    private TransactionType transactionType;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="item_id", nullable=false)
    private Item item;
    @Column(nullable=false)
    private Integer quantity;
    @Column(name="stock_before")
    private Integer stockBefore;
    @Column(name="stock_after")
    private Integer stockAfter;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="user_id", nullable=false)
    private User user;
    @Column(name="reference_number", length=50)
    private String referenceNumber;
    @Column(length=500)
    private String notes;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="supplier_id")
    private Supplier supplier;
    @Column(name="batch_number", length=50)
    private String batchNumber;
    @Column(name="expiry_date")
    private LocalDate expiryDate;
    @Column(name="lhu_form_id")
    private Long lhuFormId;
    @Column(name="transaction_date", nullable=false)
    private LocalDateTime transactionDate;

    private static LocalDateTime $default$transactionDate() {
        return LocalDateTime.now();
    }

    public static StockTransactionBuilder builder() {
        return new StockTransactionBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getTransactionCode() {
        return this.transactionCode;
    }

    public TransactionType getTransactionType() {
        return this.transactionType;
    }

    public Item getItem() {
        return this.item;
    }

    public Integer getQuantity() {
        return this.quantity;
    }

    public Integer getStockBefore() {
        return this.stockBefore;
    }

    public Integer getStockAfter() {
        return this.stockAfter;
    }

    public User getUser() {
        return this.user;
    }

    public String getReferenceNumber() {
        return this.referenceNumber;
    }

    public String getNotes() {
        return this.notes;
    }

    public Supplier getSupplier() {
        return this.supplier;
    }

    public String getBatchNumber() {
        return this.batchNumber;
    }

    public LocalDate getExpiryDate() {
        return this.expiryDate;
    }

    public Long getLhuFormId() {
        return this.lhuFormId;
    }

    public LocalDateTime getTransactionDate() {
        return this.transactionDate;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTransactionCode(String transactionCode) {
        this.transactionCode = transactionCode;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public void setStockBefore(Integer stockBefore) {
        this.stockBefore = stockBefore;
    }

    public void setStockAfter(Integer stockAfter) {
        this.stockAfter = stockAfter;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public void setLhuFormId(Long lhuFormId) {
        this.lhuFormId = lhuFormId;
    }

    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }

    public StockTransaction() {
        this.transactionDate = StockTransaction.$default$transactionDate();
    }

    public StockTransaction(Long id, String transactionCode, TransactionType transactionType, Item item, Integer quantity, Integer stockBefore, Integer stockAfter, User user, String referenceNumber, String notes, Supplier supplier, String batchNumber, LocalDate expiryDate, Long lhuFormId, LocalDateTime transactionDate) {
        this.id = id;
        this.transactionCode = transactionCode;
        this.transactionType = transactionType;
        this.item = item;
        this.quantity = quantity;
        this.stockBefore = stockBefore;
        this.stockAfter = stockAfter;
        this.user = user;
        this.referenceNumber = referenceNumber;
        this.notes = notes;
        this.supplier = supplier;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.lhuFormId = lhuFormId;
        this.transactionDate = transactionDate;
    }

    public static class StockTransactionBuilder {
        private Long id;
        private String transactionCode;
        private TransactionType transactionType;
        private Item item;
        private Integer quantity;
        private Integer stockBefore;
        private Integer stockAfter;
        private User user;
        private String referenceNumber;
        private String notes;
        private Supplier supplier;
        private String batchNumber;
        private LocalDate expiryDate;
        private Long lhuFormId;
        private boolean transactionDate$set;
        private LocalDateTime transactionDate$value;

        StockTransactionBuilder() {
        }

        public StockTransactionBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public StockTransactionBuilder transactionCode(String transactionCode) {
            this.transactionCode = transactionCode;
            return this;
        }

        public StockTransactionBuilder transactionType(TransactionType transactionType) {
            this.transactionType = transactionType;
            return this;
        }

        public StockTransactionBuilder item(Item item) {
            this.item = item;
            return this;
        }

        public StockTransactionBuilder quantity(Integer quantity) {
            this.quantity = quantity;
            return this;
        }

        public StockTransactionBuilder stockBefore(Integer stockBefore) {
            this.stockBefore = stockBefore;
            return this;
        }

        public StockTransactionBuilder stockAfter(Integer stockAfter) {
            this.stockAfter = stockAfter;
            return this;
        }

        public StockTransactionBuilder user(User user) {
            this.user = user;
            return this;
        }

        public StockTransactionBuilder referenceNumber(String referenceNumber) {
            this.referenceNumber = referenceNumber;
            return this;
        }

        public StockTransactionBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public StockTransactionBuilder supplier(Supplier supplier) {
            this.supplier = supplier;
            return this;
        }

        public StockTransactionBuilder batchNumber(String batchNumber) {
            this.batchNumber = batchNumber;
            return this;
        }

        public StockTransactionBuilder expiryDate(LocalDate expiryDate) {
            this.expiryDate = expiryDate;
            return this;
        }

        public StockTransactionBuilder lhuFormId(Long lhuFormId) {
            this.lhuFormId = lhuFormId;
            return this;
        }

        public StockTransactionBuilder transactionDate(LocalDateTime transactionDate) {
            this.transactionDate$value = transactionDate;
            this.transactionDate$set = true;
            return this;
        }

        public StockTransaction build() {
            LocalDateTime transactionDate$value = this.transactionDate$value;
            if (!this.transactionDate$set) {
                transactionDate$value = StockTransaction.$default$transactionDate();
            }
            return new StockTransaction(this.id, this.transactionCode, this.transactionType, this.item, this.quantity, this.stockBefore, this.stockAfter, this.user, this.referenceNumber, this.notes, this.supplier, this.batchNumber, this.expiryDate, this.lhuFormId, transactionDate$value);
        }

        public String toString() {
            return "StockTransaction.StockTransactionBuilder(id=" + this.id + ", transactionCode=" + this.transactionCode + ", transactionType=" + String.valueOf((Object)this.transactionType) + ", item=" + String.valueOf(this.item) + ", quantity=" + this.quantity + ", stockBefore=" + this.stockBefore + ", stockAfter=" + this.stockAfter + ", user=" + String.valueOf(this.user) + ", referenceNumber=" + this.referenceNumber + ", notes=" + this.notes + ", supplier=" + String.valueOf(this.supplier) + ", batchNumber=" + this.batchNumber + ", expiryDate=" + String.valueOf(this.expiryDate) + ", lhuFormId=" + this.lhuFormId + ", transactionDate$value=" + String.valueOf(this.transactionDate$value) + ")";
        }
    }

    public static enum TransactionType {
        IN,
        OUT,
        ADJUSTMENT,
        EXPIRED,
        RETURN;

    }
}

