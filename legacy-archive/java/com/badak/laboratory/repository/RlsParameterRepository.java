/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.RlsParameter;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RlsParameterRepository
extends JpaRepository<RlsParameter, Long> {
    public List<RlsParameter> findByRlsRequestIdOrderBySortOrderAsc(Long var1);

    public void deleteByRlsRequestId(Long var1);
}

