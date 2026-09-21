/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name="suppliers")
public class Supplier {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="suppliers_seq")
    @SequenceGenerator(name="suppliers_seq", sequenceName="SEQ_SUPPLIERS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="supplier_code", unique=true, nullable=false, length=30)
    private String supplierCode;
    @NotBlank
    @Column(name="supplier_name", nullable=false, length=150)
    private String supplierName;
    @Column(name="contact_person", length=100)
    private String contactPerson;
    @Column(length=20)
    private String phone;
    @Column(length=100)
    private String email;
    @Column(length=255)
    private String address;
    @Column(name="created_at")
    private LocalDateTime createdAt;

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static SupplierBuilder builder() {
        return new SupplierBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getSupplierCode() {
        return this.supplierCode;
    }

    public String getSupplierName() {
        return this.supplierName;
    }

    public String getContactPerson() {
        return this.contactPerson;
    }

    public String getPhone() {
        return this.phone;
    }

    public String getEmail() {
        return this.email;
    }

    public String getAddress() {
        return this.address;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSupplierCode(String supplierCode) {
        this.supplierCode = supplierCode;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Supplier() {
        this.createdAt = Supplier.$default$createdAt();
    }

    public Supplier(Long id, String supplierCode, String supplierName, String contactPerson, String phone, String email, String address, LocalDateTime createdAt) {
        this.id = id;
        this.supplierCode = supplierCode;
        this.supplierName = supplierName;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.createdAt = createdAt;
    }

    public static class SupplierBuilder {
        private Long id;
        private String supplierCode;
        private String supplierName;
        private String contactPerson;
        private String phone;
        private String email;
        private String address;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        SupplierBuilder() {
        }

        public SupplierBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public SupplierBuilder supplierCode(String supplierCode) {
            this.supplierCode = supplierCode;
            return this;
        }

        public SupplierBuilder supplierName(String supplierName) {
            this.supplierName = supplierName;
            return this;
        }

        public SupplierBuilder contactPerson(String contactPerson) {
            this.contactPerson = contactPerson;
            return this;
        }

        public SupplierBuilder phone(String phone) {
            this.phone = phone;
            return this;
        }

        public SupplierBuilder email(String email) {
            this.email = email;
            return this;
        }

        public SupplierBuilder address(String address) {
            this.address = address;
            return this;
        }

        public SupplierBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public Supplier build() {
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Supplier.$default$createdAt();
            }
            return new Supplier(this.id, this.supplierCode, this.supplierName, this.contactPerson, this.phone, this.email, this.address, createdAt$value);
        }

        public String toString() {
            return "Supplier.SupplierBuilder(id=" + this.id + ", supplierCode=" + this.supplierCode + ", supplierName=" + this.supplierName + ", contactPerson=" + this.contactPerson + ", phone=" + this.phone + ", email=" + this.email + ", address=" + this.address + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

