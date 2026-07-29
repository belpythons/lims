/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Procedure;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcedureRepository
extends JpaRepository<Procedure, Long> {
    public List<Procedure> findByIsActiveTrueOrderByTitleAsc();

    public List<Procedure> findByDocType(Procedure.DocType var1);

    public List<Procedure> findByTitleContainingIgnoreCase(String var1);
}

