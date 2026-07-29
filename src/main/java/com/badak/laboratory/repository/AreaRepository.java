/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Area;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AreaRepository
extends JpaRepository<Area, Long> {
    public List<Area> findByActiveTrueOrderBySortOrderAscNameAsc();

    public List<Area> findAllByOrderBySortOrderAscNameAsc();
}

