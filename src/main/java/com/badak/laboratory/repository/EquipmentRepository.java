/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Equipment;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentRepository
extends JpaRepository<Equipment, Long> {
    public Optional<Equipment> findByEquipmentCode(String var1);

    public List<Equipment> findAllByOrderByEquipmentNameAsc();

    public List<Equipment> findByStatus(Equipment.EquipmentStatus var1);

    public List<Equipment> findByNextCalibrationDateBefore(LocalDate var1);
}

