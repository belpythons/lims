/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Substance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubstanceRepository
extends JpaRepository<Substance, Long> {
    public List<Substance> findByDetailAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(Long var1);

    public List<Substance> findByDetailAreaIdOrderBySortOrderAscNameAsc(Long var1);

    // Register Non-Routine: substance difilter berdasarkan Source Location (Area),
    // bukan Plant - sesuai alur baru (pilih Source Location -> Substance terfilter).
    public List<Substance> findByDetailAreaAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(Long areaId);
}
