/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.SampleType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SampleTypeRepository
extends JpaRepository<SampleType, Long> {
    public List<SampleType> findByActiveTrueOrderBySortOrderAscNameAsc();

    public List<SampleType> findAllByOrderBySortOrderAscNameAsc();
}

