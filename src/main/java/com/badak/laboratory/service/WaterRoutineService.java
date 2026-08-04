/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.WaterRoutine;
import com.badak.laboratory.repository.WaterRoutineRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;

@Service
public class WaterRoutineService {
    public static final List<String> SHIFTS = Arrays.asList("PAGI", "SORE", "MALAM");
    public static final List<String> PLANTS = Arrays.asList("Train A", "Train B", "Train C", "Train D", "Train E", "Train F", "Train G", "Train H", "Utility", "Effluent");
    public static final List<String> COMMON_UNITS = Arrays.asList("Boiler", "Cooling Tower", "Demin Water", "Polished Water", "Condensate", "Process Water");
    public static final List<String> VALUE_UNITS = Arrays.asList("mg/L", "ppm", "ppb", "\u00b5S/cm", "pH", "\u00b0C", "%");
    private final WaterRoutineRepository repository;

    public WaterRoutineService(WaterRoutineRepository repository) {
        this.repository = repository;
    }

    public Page<WaterRoutine> search(LocalDate start, LocalDate end, String shift, String plant, String unit, String subUnit, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 5), 200));
        return this.repository.search(start, end, WaterRoutineService.emptyToNull(shift), WaterRoutineService.emptyToNull(plant), WaterRoutineService.emptyToNull(unit), WaterRoutineService.emptyToNull(subUnit), pageable);
    }

    public Optional<WaterRoutine> findById(Long id) {
        return this.repository.findById(id);
    }

    @Transactional
    public WaterRoutine save(WaterRoutine wr, String createdBy) {
        if (wr.getId() == null) {
            wr.setCreatedBy(createdBy);
            wr.setCreatedAt(LocalDateTime.now());
        }
        return this.repository.save(wr);
    }

    @Transactional
    public WaterRoutine update(Long id, WaterRoutine updated) {
        WaterRoutine w = (WaterRoutine)this.repository.findById(id).orElseThrow(() -> new RuntimeException("Water Routine record tidak ditemukan: id=" + id));
        w.setShiftDate(updated.getShiftDate());
        w.setShift(updated.getShift());
        w.setPlant(updated.getPlant());
        w.setUnit(updated.getUnit());
        w.setSubUnit(updated.getSubUnit());
        w.setAnalyzedItem(updated.getAnalyzedItem());
        w.setValueMin(updated.getValueMin());
        w.setValueMax(updated.getValueMax());
        w.setValueActual(updated.getValueActual());
        w.setValueUnit(updated.getValueUnit());
        w.setAnalyst(updated.getAnalyst());
        w.setNotes(updated.getNotes());
        return this.repository.save(w);
    }

    @Transactional
    public void delete(Long id) {
        this.repository.deleteById(id);
    }

    public long countLast30Days() {
        LocalDate end = LocalDate.now();
        return this.repository.countByShiftDateBetween(end.minusDays(30L), end);
    }

    private static String emptyToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s;
    }
}

