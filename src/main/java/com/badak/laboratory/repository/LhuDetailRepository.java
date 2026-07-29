/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.LhuDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LhuDetailRepository
extends JpaRepository<LhuDetail, Long> {
    public List<LhuDetail> findByLhuFormIdOrderBySortOrderAsc(Long var1);

    public void deleteByLhuFormId(Long var1);
}

