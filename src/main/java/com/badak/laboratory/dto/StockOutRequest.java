/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class StockOutRequest {
    @NotBlank(message="Barcode wajib diisi")
    private @NotBlank(message="Barcode wajib diisi") String barcode;
    @Min(value=1L, message="Quantity minimal 1")
    private @Min(value=1L, message="Quantity minimal 1") int quantity;
    private String referenceNumber;
    private String notes;
    private Long lhuFormId;

    public String getBarcode() {
        return this.barcode;
    }

    public int getQuantity() {
        return this.quantity;
    }

    public String getReferenceNumber() {
        return this.referenceNumber;
    }

    public String getNotes() {
        return this.notes;
    }

    public Long getLhuFormId() {
        return this.lhuFormId;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setLhuFormId(Long lhuFormId) {
        this.lhuFormId = lhuFormId;
    }

    public StockOutRequest() {
    }

    public StockOutRequest(String barcode, int quantity, String referenceNumber, String notes, Long lhuFormId) {
        this.barcode = barcode;
        this.quantity = quantity;
        this.referenceNumber = referenceNumber;
        this.notes = notes;
        this.lhuFormId = lhuFormId;
    }
}

