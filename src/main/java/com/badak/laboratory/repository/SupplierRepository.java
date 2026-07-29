/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Supplier;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository
extends JpaRepository<Supplier, Long> {
    public List<Supplier> findAllByOrderBySupplierNameAsc();
}

