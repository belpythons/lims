/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Category;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.model.User;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PreUpdate;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="items")
public class Item {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="items_seq")
    @SequenceGenerator(name="items_seq", sequenceName="SEQ_ITEMS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="item_code", unique=true, nullable=false, length=50)
    private String itemCode;
    @NotBlank
    @Column(name="barcode", unique=true, nullable=false, length=100)
    private String barcode;
    @NotBlank
    @Column(name="item_name", nullable=false, length=200)
    private String itemName;
    @Column(length=500)
    private String description;
    @Column(length=100)
    private String specification;
    @NotBlank
    @Column(name="unit", nullable=false, length=20)
    private String unit;
    @Min(value=0L)
    @Column(name="current_stock", nullable=false)
    private @Min(value=0L) Integer currentStock;
    @Min(value=0L)
    @Column(name="minimum_stock", nullable=false)
    private @Min(value=0L) Integer minimumStock;
    @Min(value=0L)
    @Column(name="maximum_stock")
    private @Min(value=0L) Integer maximumStock;
    @Column(name="price_per_unit")
    private Double pricePerUnit;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="category_id")
    private Category category;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="rack_id")
    private Rack rack;
    @Column(name="shelf_number", length=10)
    private String shelfNumber;
    @Column(name="position_number", length=10)
    private String positionNumber;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="supplier_id")
    private Supplier supplier;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="created_by_user_id")
    private User createdBy;
    @Column(name="batch_number", length=50)
    private String batchNumber;
    @Column(name="expiry_date")
    private LocalDate expiryDate;
    @Column(name="certificate_number", length=100)
    private String certificateNumber;
    @Column(name="storage_condition", length=100)
    private String storageCondition;
    @Column(name="is_active")
    private boolean isActive;
    @Column(name="is_deleted")
    private boolean isDeleted;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @Column(name="updated_at")
    private LocalDateTime updatedAt;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    private static Integer $default$currentStock() {
        return 0;
    }

    private static Integer $default$minimumStock() {
        return 5;
    }

    private static Integer $default$maximumStock() {
        return 100;
    }

    private static boolean $default$isActive() {
        return true;
    }

    private static boolean $default$isDeleted() {
        return false;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static ItemBuilder builder() {
        return new ItemBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getItemCode() {
        return this.itemCode;
    }

    public String getBarcode() {
        return this.barcode;
    }

    public String getItemName() {
        return this.itemName;
    }

    public String getDescription() {
        return this.description;
    }

    public String getSpecification() {
        return this.specification;
    }

    public String getUnit() {
        return this.unit;
    }

    public Integer getCurrentStock() {
        return this.currentStock;
    }

    public Integer getMinimumStock() {
        return this.minimumStock;
    }

    public Integer getMaximumStock() {
        return this.maximumStock;
    }

    public Double getPricePerUnit() {
        return this.pricePerUnit;
    }

    public Category getCategory() {
        return this.category;
    }

    public Rack getRack() {
        return this.rack;
    }

    public String getShelfNumber() {
        return this.shelfNumber;
    }

    public String getPositionNumber() {
        return this.positionNumber;
    }

    public Supplier getSupplier() {
        return this.supplier;
    }

    public User getCreatedBy() {
        return this.createdBy;
    }

    public String getBatchNumber() {
        return this.batchNumber;
    }

    public LocalDate getExpiryDate() {
        return this.expiryDate;
    }

    public String getCertificateNumber() {
        return this.certificateNumber;
    }

    public String getStorageCondition() {
        return this.storageCondition;
    }

    public boolean isActive() {
        return this.isActive;
    }

    public boolean isDeleted() {
        return this.isDeleted;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return this.updatedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setSpecification(String specification) {
        this.specification = specification;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setCurrentStock(Integer currentStock) {
        this.currentStock = currentStock;
    }

    public void setMinimumStock(Integer minimumStock) {
        this.minimumStock = minimumStock;
    }

    public void setMaximumStock(Integer maximumStock) {
        this.maximumStock = maximumStock;
    }

    public void setPricePerUnit(Double pricePerUnit) {
        this.pricePerUnit = pricePerUnit;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public void setRack(Rack rack) {
        this.rack = rack;
    }

    public void setShelfNumber(String shelfNumber) {
        this.shelfNumber = shelfNumber;
    }

    public void setPositionNumber(String positionNumber) {
        this.positionNumber = positionNumber;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public void setCertificateNumber(String certificateNumber) {
        this.certificateNumber = certificateNumber;
    }

    public void setStorageCondition(String storageCondition) {
        this.storageCondition = storageCondition;
    }

    public void setActive(boolean isActive) {
        this.isActive = isActive;
    }

    public void setDeleted(boolean isDeleted) {
        this.isDeleted = isDeleted;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Item() {
        this.currentStock = Item.$default$currentStock();
        this.minimumStock = Item.$default$minimumStock();
        this.maximumStock = Item.$default$maximumStock();
        this.isActive = Item.$default$isActive();
        this.isDeleted = Item.$default$isDeleted();
        this.createdAt = Item.$default$createdAt();
    }

    public Item(Long id, String itemCode, String barcode, String itemName, String description, String specification, String unit, Integer currentStock, Integer minimumStock, Integer maximumStock, Double pricePerUnit, Category category, Rack rack, String shelfNumber, String positionNumber, Supplier supplier, User createdBy, String batchNumber, LocalDate expiryDate, String certificateNumber, String storageCondition, boolean isActive, boolean isDeleted, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.itemCode = itemCode;
        this.barcode = barcode;
        this.itemName = itemName;
        this.description = description;
        this.specification = specification;
        this.unit = unit;
        this.currentStock = currentStock;
        this.minimumStock = minimumStock;
        this.maximumStock = maximumStock;
        this.pricePerUnit = pricePerUnit;
        this.category = category;
        this.rack = rack;
        this.shelfNumber = shelfNumber;
        this.positionNumber = positionNumber;
        this.supplier = supplier;
        this.createdBy = createdBy;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.certificateNumber = certificateNumber;
        this.storageCondition = storageCondition;
        this.isActive = isActive;
        this.isDeleted = isDeleted;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static class ItemBuilder {
        private Long id;
        private String itemCode;
        private String barcode;
        private String itemName;
        private String description;
        private String specification;
        private String unit;
        private boolean currentStock$set;
        private Integer currentStock$value;
        private boolean minimumStock$set;
        private Integer minimumStock$value;
        private boolean maximumStock$set;
        private Integer maximumStock$value;
        private Double pricePerUnit;
        private Category category;
        private Rack rack;
        private String shelfNumber;
        private String positionNumber;
        private Supplier supplier;
        private User createdBy;
        private String batchNumber;
        private LocalDate expiryDate;
        private String certificateNumber;
        private String storageCondition;
        private boolean isActive$set;
        private boolean isActive$value;
        private boolean isDeleted$set;
        private boolean isDeleted$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private LocalDateTime updatedAt;

        ItemBuilder() {
        }

        public ItemBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public ItemBuilder itemCode(String itemCode) {
            this.itemCode = itemCode;
            return this;
        }

        public ItemBuilder barcode(String barcode) {
            this.barcode = barcode;
            return this;
        }

        public ItemBuilder itemName(String itemName) {
            this.itemName = itemName;
            return this;
        }

        public ItemBuilder description(String description) {
            this.description = description;
            return this;
        }

        public ItemBuilder specification(String specification) {
            this.specification = specification;
            return this;
        }

        public ItemBuilder unit(String unit) {
            this.unit = unit;
            return this;
        }

        public ItemBuilder currentStock(Integer currentStock) {
            this.currentStock$value = currentStock;
            this.currentStock$set = true;
            return this;
        }

        public ItemBuilder minimumStock(Integer minimumStock) {
            this.minimumStock$value = minimumStock;
            this.minimumStock$set = true;
            return this;
        }

        public ItemBuilder maximumStock(Integer maximumStock) {
            this.maximumStock$value = maximumStock;
            this.maximumStock$set = true;
            return this;
        }

        public ItemBuilder pricePerUnit(Double pricePerUnit) {
            this.pricePerUnit = pricePerUnit;
            return this;
        }

        public ItemBuilder category(Category category) {
            this.category = category;
            return this;
        }

        public ItemBuilder rack(Rack rack) {
            this.rack = rack;
            return this;
        }

        public ItemBuilder shelfNumber(String shelfNumber) {
            this.shelfNumber = shelfNumber;
            return this;
        }

        public ItemBuilder positionNumber(String positionNumber) {
            this.positionNumber = positionNumber;
            return this;
        }

        public ItemBuilder supplier(Supplier supplier) {
            this.supplier = supplier;
            return this;
        }

        public ItemBuilder createdBy(User createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public ItemBuilder batchNumber(String batchNumber) {
            this.batchNumber = batchNumber;
            return this;
        }

        public ItemBuilder expiryDate(LocalDate expiryDate) {
            this.expiryDate = expiryDate;
            return this;
        }

        public ItemBuilder certificateNumber(String certificateNumber) {
            this.certificateNumber = certificateNumber;
            return this;
        }

        public ItemBuilder storageCondition(String storageCondition) {
            this.storageCondition = storageCondition;
            return this;
        }

        public ItemBuilder isActive(boolean isActive) {
            this.isActive$value = isActive;
            this.isActive$set = true;
            return this;
        }

        public ItemBuilder isDeleted(boolean isDeleted) {
            this.isDeleted$value = isDeleted;
            this.isDeleted$set = true;
            return this;
        }

        public ItemBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public ItemBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Item build() {
            Integer currentStock$value = this.currentStock$value;
            if (!this.currentStock$set) {
                currentStock$value = Item.$default$currentStock();
            }
            Integer minimumStock$value = this.minimumStock$value;
            if (!this.minimumStock$set) {
                minimumStock$value = Item.$default$minimumStock();
            }
            Integer maximumStock$value = this.maximumStock$value;
            if (!this.maximumStock$set) {
                maximumStock$value = Item.$default$maximumStock();
            }
            boolean isActive$value = this.isActive$value;
            if (!this.isActive$set) {
                isActive$value = Item.$default$isActive();
            }
            boolean isDeleted$value = this.isDeleted$value;
            if (!this.isDeleted$set) {
                isDeleted$value = Item.$default$isDeleted();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Item.$default$createdAt();
            }
            return new Item(this.id, this.itemCode, this.barcode, this.itemName, this.description, this.specification, this.unit, currentStock$value, minimumStock$value, maximumStock$value, this.pricePerUnit, this.category, this.rack, this.shelfNumber, this.positionNumber, this.supplier, this.createdBy, this.batchNumber, this.expiryDate, this.certificateNumber, this.storageCondition, isActive$value, isDeleted$value, createdAt$value, this.updatedAt);
        }

        public String toString() {
            return "Item.ItemBuilder(id=" + this.id + ", itemCode=" + this.itemCode + ", barcode=" + this.barcode + ", itemName=" + this.itemName + ", description=" + this.description + ", specification=" + this.specification + ", unit=" + this.unit + ", currentStock$value=" + this.currentStock$value + ", minimumStock$value=" + this.minimumStock$value + ", maximumStock$value=" + this.maximumStock$value + ", pricePerUnit=" + this.pricePerUnit + ", category=" + String.valueOf(this.category) + ", rack=" + String.valueOf(this.rack) + ", shelfNumber=" + this.shelfNumber + ", positionNumber=" + this.positionNumber + ", supplier=" + String.valueOf(this.supplier) + ", createdBy=" + String.valueOf(this.createdBy) + ", batchNumber=" + this.batchNumber + ", expiryDate=" + String.valueOf(this.expiryDate) + ", certificateNumber=" + this.certificateNumber + ", storageCondition=" + this.storageCondition + ", isActive$value=" + this.isActive$value + ", isDeleted$value=" + this.isDeleted$value + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", updatedAt=" + String.valueOf(this.updatedAt) + ")";
        }
    }
}

