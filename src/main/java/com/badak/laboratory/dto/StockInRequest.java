/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class StockInRequest {
    @NotBlank(message="Barcode wajib diisi")
    private @NotBlank(message="Barcode wajib diisi") String barcode;
    @Min(value=1L, message="Quantity minimal 1")
    private @Min(value=1L, message="Quantity minimal 1") int quantity;
    private String batchNumber;
    private String expiryDate;
    private String referenceNumber;
    private String notes;
    private Long supplierId;

    public String getBarcode() {
        return this.barcode;
    }

    public int getQuantity() {
        return this.quantity;
    }

    public String getBatchNumber() {
        return this.batchNumber;
    }

    public String getExpiryDate() {
        return this.expiryDate;
    }

    public String getReferenceNumber() {
        return this.referenceNumber;
    }

    public String getNotes() {
        return this.notes;
    }

    public Long getSupplierId() {
        return this.supplierId;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public StockInRequest() {
    }

    public StockInRequest(String barcode, int quantity, String batchNumber, String expiryDate, String referenceNumber, String notes, Long supplierId) {
        this.barcode = barcode;
        this.quantity = quantity;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.referenceNumber = referenceNumber;
        this.notes = notes;
        this.supplierId = supplierId;
    }
}

