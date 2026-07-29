/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.Equipment;
import com.badak.laboratory.model.MaintenanceLog;
import com.badak.laboratory.repository.EquipmentRepository;
import com.badak.laboratory.repository.MaintenanceLogRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipmentService {
    private final EquipmentRepository equipmentRepository;
    private final MaintenanceLogRepository maintenanceLogRepository;

    public EquipmentService(EquipmentRepository equipmentRepository, MaintenanceLogRepository maintenanceLogRepository) {
        this.equipmentRepository = equipmentRepository;
        this.maintenanceLogRepository = maintenanceLogRepository;
    }

    public List<Equipment> findAll() {
        return this.equipmentRepository.findAllByOrderByEquipmentNameAsc();
    }

    public Optional<Equipment> findById(Long id) {
        return this.equipmentRepository.findById(id);
    }

    public List<Equipment> findByStatus(Equipment.EquipmentStatus status) {
        return this.equipmentRepository.findByStatus(status);
    }

    public List<Equipment> findDueCalibration() {
        return this.equipmentRepository.findByNextCalibrationDateBefore(LocalDate.now().plusDays(30L));
    }

    @Transactional
    public Equipment save(Equipment equipment) {
        return this.equipmentRepository.save(equipment);
    }

    @Transactional
    public Equipment update(Long id, Equipment updated) {
        Equipment e = (Equipment)this.equipmentRepository.findById(id).orElseThrow(() -> new RuntimeException("Equipment tidak ditemukan"));
        e.setEquipmentName(updated.getEquipmentName());
        e.setBrand(updated.getBrand());
        e.setModel(updated.getModel());
        e.setSerialNumber(updated.getSerialNumber());
        e.setAssetNumber(updated.getAssetNumber());
        e.setLocation(updated.getLocation());
        e.setStatus(updated.getStatus());
        e.setCalibrationDate(updated.getCalibrationDate());
        e.setNextCalibrationDate(updated.getNextCalibrationDate());
        e.setCalibrationCertificate(updated.getCalibrationCertificate());
        return this.equipmentRepository.save(e);
    }

    @Transactional
    public void delete(Long id) {
        this.equipmentRepository.deleteById(id);
    }

    public List<MaintenanceLog> findAllLogs() {
        return this.maintenanceLogRepository.findAllByOrderByMaintenanceDateDesc();
    }

    public List<MaintenanceLog> findLogsByEquipment(Long equipmentId) {
        return this.maintenanceLogRepository.findByEquipmentIdOrderByMaintenanceDateDesc(equipmentId);
    }

    @Transactional
    public MaintenanceLog saveLog(MaintenanceLog log, Long equipmentId, Long userId) {
        log.setEquipment((Equipment)this.equipmentRepository.findById(equipmentId).orElseThrow(() -> new RuntimeException("Equipment tidak ditemukan")));
        return this.maintenanceLogRepository.save(log);
    }

    @Transactional
    public MaintenanceLog updateLogStatus(Long logId, MaintenanceLog.MaintenanceStatus status) {
        MaintenanceLog log = (MaintenanceLog)this.maintenanceLogRepository.findById(logId).orElseThrow(() -> new RuntimeException("Log tidak ditemukan"));
        log.setStatus(status);
        return this.maintenanceLogRepository.save(log);
    }
}

