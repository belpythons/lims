/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.DetailArea;
import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.ShiftRoutine;
import com.badak.laboratory.model.Substance;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.DetailAreaRepository;
import com.badak.laboratory.repository.ParameterRepository;
import com.badak.laboratory.repository.ShiftRoutineRepository;
import com.badak.laboratory.repository.SubstanceRepository;
import com.badak.laboratory.repository.WorkerRepository;
import com.badak.laboratory.service.HrEmployeeService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value={"/api/lab"})
public class LabApiController {
    private final DetailAreaRepository detailAreaRepo;
    private final SubstanceRepository substanceRepo;
    private final ParameterRepository parameterRepo;
    private final HrEmployeeService hrEmployeeService;
    private final WorkerRepository workerRepo;
    private final ShiftRoutineRepository shiftRoutineRepo;

    public LabApiController(DetailAreaRepository detailAreaRepo, SubstanceRepository substanceRepo, ParameterRepository parameterRepo, HrEmployeeService hrEmployeeService, WorkerRepository workerRepo, ShiftRoutineRepository shiftRoutineRepo) {
        this.detailAreaRepo = detailAreaRepo;
        this.substanceRepo = substanceRepo;
        this.parameterRepo = parameterRepo;
        this.hrEmployeeService = hrEmployeeService;
        this.workerRepo = workerRepo;
        this.shiftRoutineRepo = shiftRoutineRepo;
    }

    @GetMapping(value={"/shift-routine"})
    public List<Map<String, Object>> shiftRoutine(@RequestParam Shift shift) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (ShiftRoutine sr : this.shiftRoutineRepo.findByShiftAndActiveTrueOrderBySubstanceNameAsc(shift)) {
            Substance s = sr.getSubstance();
            if (s == null) continue;
            LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", s.getId());
            m.put("name", s.getDetailArea().getArea().getName() + " / " + s.getDetailArea().getName() + " / " + s.getName());
            ArrayList<Long> pids = new ArrayList<Long>();
            for (Parameter p : sr.getParameters()) {
                pids.add(p.getId());
            }
            m.put("paramIds", pids);
            out.add(m);
        }
        return out;
    }

    @GetMapping(value={"/ldap-search"})
    public List<Map<String, String>> ldapSearch(@RequestParam(value="q") String q) {
        List<Map<String, String>> hr = this.hrEmployeeService.searchByName(q);
        if (!hr.isEmpty()) {
            return hr;
        }
        ArrayList<Map<String, String>> local = new ArrayList<Map<String, String>>();
        if (q != null && q.trim().length() >= 2) {
            for (Worker w : this.workerRepo.findTop20ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(q.trim())) {
                LinkedHashMap<String, String> m = new LinkedHashMap<String, String>();
                m.put("nik", w.getNopeg() == null ? "" : w.getNopeg());
                m.put("name", w.getName());
                m.put("dept", w.getDepartment() == null ? "" : w.getDepartment());
                m.put("section", w.getSection() == null ? "" : w.getSection());
                m.put("jabatan", w.getJabatan() == null ? "" : w.getJabatan());
                m.put("email", "");
                local.add(m);
            }
        }
        return local;
    }

    @GetMapping(value={"/detail-areas"})
    public List<Map<String, Object>> detailAreas(@RequestParam Long areaId) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (DetailArea d : this.detailAreaRepo.findByAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(areaId)) {
            out.add(this.idName(d.getId(), d.getName()));
        }
        return out;
    }

    @GetMapping(value={"/substances"})
    public List<Map<String, Object>> substances(@RequestParam Long detailAreaId) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Substance s : this.substanceRepo.findByDetailAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(detailAreaId)) {
            out.add(this.idName(s.getId(), s.getName()));
        }
        return out;
    }

    @GetMapping(value={"/parameters"})
    public List<Map<String, Object>> parameters(@RequestParam Long substanceId) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Parameter p : this.parameterRepo.findBySubstanceIdAndActiveTrueOrderBySortOrderAscNameAsc(substanceId)) {
            Map<String, Object> m = this.idName(p.getId(), p.getName());
            m.put("unit", p.getUnit());
            m.put("lower", p.getLowerLimit());
            m.put("upper", p.getUpperLimit());
            out.add(m);
        }
        return out;
    }

    // === Register Non-Routine Sample ===
    // Substance difilter berdasarkan Source Location (Area) yang dipilih lebih dulu.
    @GetMapping(value={"/substances-by-area"})
    public List<Map<String, Object>> substancesByArea(@RequestParam Long areaId) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Substance s : this.substanceRepo.findByDetailAreaAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(areaId)) {
            Map<String, Object> m = this.idName(s.getId(), s.getName());
            m.put("code", s.getCode());
            m.put("description", s.getDescription());
            out.add(m);
        }
        return out;
    }

    // Detail lengkap substance: auto-isi Plant/Unit/Sub Unit/Sample Type + daftar parameter,
    // dipakai untuk auto-fill form & popup notifikasi setelah substance dipilih.
    @GetMapping(value={"/substance-detail"})
    public Map<String, Object> substanceDetail(@RequestParam Long substanceId) {
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        Substance s = this.substanceRepo.findById(substanceId).orElse(null);
        if (s == null) {
            return out;
        }
        out.put("id", s.getId());
        out.put("name", s.getName());
        out.put("code", s.getCode());
        out.put("description", s.getDescription());
        out.put("sourceLocation", s.getDetailArea() != null && s.getDetailArea().getArea() != null
                ? this.idName(s.getDetailArea().getArea().getId(), s.getDetailArea().getArea().getName()) : null);
        out.put("plant", s.getDetailArea() != null
                ? this.idName(s.getDetailArea().getId(), s.getDetailArea().getName()) : null);
        out.put("unit", s.getUnit() != null ? this.idName(s.getUnit().getId(), s.getUnit().getName()) : null);
        out.put("subUnit", s.getSubUnit() != null ? this.idName(s.getSubUnit().getId(), s.getSubUnit().getName()) : null);
        out.put("sampleType", s.getSampleType() != null ? this.idName(s.getSampleType().getId(), s.getSampleType().getName()) : null);
        ArrayList<Map<String, Object>> params = new ArrayList<Map<String, Object>>();
        for (Parameter p : this.parameterRepo.findBySubstanceIdAndActiveTrueOrderBySortOrderAscNameAsc(substanceId)) {
            Map<String, Object> m = this.idName(p.getId(), p.getName());
            m.put("unit", p.getUnit());
            m.put("lower", p.getLowerLimit());
            m.put("upper", p.getUpperLimit());
            params.add(m);
        }
        out.put("parameters", params);
        return out;
    }

    private Map<String, Object> idName(Long id, String name) {
        LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", id);
        m.put("name", name);
        return m;
    }
}

