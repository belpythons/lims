/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.MaintenanceLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceLogRepository
extends JpaRepository<MaintenanceLog, Long> {
    public List<MaintenanceLog> findByEquipmentIdOrderByMaintenanceDateDesc(Long var1);

    public List<MaintenanceLog> findAllByOrderByMaintenanceDateDesc();

    public List<MaintenanceLog> findByStatus(MaintenanceLog.MaintenanceStatus var1);
}

