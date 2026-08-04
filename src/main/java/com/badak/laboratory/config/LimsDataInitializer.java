/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import com.badak.laboratory.model.Area;
import com.badak.laboratory.model.DetailArea;
import com.badak.laboratory.model.NewsItem;
import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.Role;
import com.badak.laboratory.model.RoutineSchedule;
import com.badak.laboratory.model.SampleType;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.ShiftRoutine;
import com.badak.laboratory.model.Substance;
import com.badak.laboratory.model.User;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.AreaRepository;
import com.badak.laboratory.repository.DetailAreaRepository;
import com.badak.laboratory.repository.NewsItemRepository;
import com.badak.laboratory.repository.ParameterRepository;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.repository.RoutineScheduleRepository;
import com.badak.laboratory.repository.SampleTypeRepository;
import com.badak.laboratory.repository.ShiftRoutineRepository;
import com.badak.laboratory.repository.SubstanceRepository;
import com.badak.laboratory.repository.UserRepository;
import com.badak.laboratory.repository.WorkerRepository;
import java.time.DayOfWeek;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;

@Component
@Order(value=20)
public class LimsDataInitializer {
    private final AreaRepository areaRepo;
    private final DetailAreaRepository detailAreaRepo;
    private final SubstanceRepository substanceRepo;
    private final ParameterRepository parameterRepo;
    private final SampleTypeRepository sampleTypeRepo;
    private final WorkerRepository workerRepo;
    private final RoutineScheduleRepository scheduleRepo;
    private final ShiftRoutineRepository shiftRoutineRepo;
    private final NewsItemRepository newsRepo;
    private final RoleRepository roleRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final Map<String, double[]> LIMITS = LimsDataInitializer.limits();

    public LimsDataInitializer(AreaRepository areaRepo, DetailAreaRepository detailAreaRepo, SubstanceRepository substanceRepo, ParameterRepository parameterRepo, SampleTypeRepository sampleTypeRepo, WorkerRepository workerRepo, RoutineScheduleRepository scheduleRepo, ShiftRoutineRepository shiftRoutineRepo, NewsItemRepository newsRepo, RoleRepository roleRepo, UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.areaRepo = areaRepo;
        this.detailAreaRepo = detailAreaRepo;
        this.substanceRepo = substanceRepo;
        this.parameterRepo = parameterRepo;
        this.sampleTypeRepo = sampleTypeRepo;
        this.workerRepo = workerRepo;
        this.scheduleRepo = scheduleRepo;
        this.shiftRoutineRepo = shiftRoutineRepo;
        this.newsRepo = newsRepo;
        this.roleRepo = roleRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(value={ApplicationReadyEvent.class})
    @Transactional
    public void seed() {
        this.ensureCustomerRoleAndUser();
        if (this.sampleTypeRepo.count() == 0L) {
            this.seedSampleTypes();
        }
        if (this.workerRepo.count() == 0L) {
            this.seedWorkers();
        }
        if (this.newsRepo.count() == 0L) {
            this.seedNews();
        }
        if (this.areaRepo.count() == 0L) {
            this.seedHierarchy();
            this.seedSchedules();
        }
        if (this.shiftRoutineRepo.count() == 0L) {
            this.seedShiftRoutines();
        }
    }

    private void seedShiftRoutines() {
        LinkedHashMap<String, ShiftRoutine> byKey = new LinkedHashMap<String, ShiftRoutine>();
        for (RoutineSchedule rs : this.scheduleRepo.findAll()) {
            if (rs.getSubstance() == null) continue;
            String key = String.valueOf((Object)rs.getShift()) + "#" + rs.getSubstance().getId();
            ShiftRoutine sr = byKey.computeIfAbsent(key, k -> ShiftRoutine.builder().shift(rs.getShift()).substance(rs.getSubstance()).parameters(new HashSet<Parameter>()).active(true).build());
            sr.getParameters().addAll(rs.getParameters());
        }
        this.shiftRoutineRepo.saveAll((Iterable)byKey.values());
    }

    private void ensureCustomerRoleAndUser() {
        Role customer = this.roleRepo.findByName("CUSTOMER").orElseGet(() -> this.roleRepo.save(Role.builder().name("CUSTOMER").description("Customer/Submitter, request layanan & lihat hasil").build()));
        if (!this.userRepo.findByUsername("customer1").isPresent()) {
            this.userRepo.save(User.builder().username("customer1").password(this.passwordEncoder.encode("customer123")).fullName("Operator Plant 48").email("operator48@badakngl.co.id").employeeId("EMP-101").department("Operation").enabled(true).roles(new HashSet<Role>(Arrays.asList(customer))).build());
        }
        Role supervisor = this.roleRepo.findByName("SUPERVISOR").orElseGet(() -> this.roleRepo.save(Role.builder().name("SUPERVISOR").description("Supervisor lab, validasi & approval (menu sama dgn Manager)").build()));
        if (!this.userRepo.findByUsername("supervisor1").isPresent()) {
            this.userRepo.save(User.builder().username("supervisor1").password(this.passwordEncoder.encode("supervisor123")).fullName("Supervisor Lab PTB").email("supervisor@badakngl.co.id").employeeId("EMP-102").department("Laboratory Operations").enabled(true).roles(new HashSet<Role>(Arrays.asList(supervisor))).build());
        }
    }

    private void seedSampleTypes() {
        String[] types = new String[]{"Air Limbah Industri", "Air Limbah Domestik", "Air Hygiene", "Amine", "LPG", "LNG", "Natural Gas"};
        int i = 0;
        for (String t : types) {
            this.sampleTypeRepo.save(SampleType.builder().name(t).sortOrder(i++).active(true).build());
        }
    }

    private void seedWorkers() {
        this.workerRepo.save(this.worker("Agus Salim", "EMP-201", "Utilities", "Operation", "Operator"));
        this.workerRepo.save(this.worker("Rina Marlina", "EMP-202", "Process Train", "Operation", "Senior Operator"));
        this.workerRepo.save(this.worker("Dedi Kurniawan", "EMP-203", "Utilities", "Operation", "Shift Supervisor"));
        this.workerRepo.save(this.worker("Yusuf Hidayat", "EMP-204", "Storage & Marine", "Operation", "Operator"));
    }

    private Worker worker(String name, String nopeg, String section, String dept, String jabatan) {
        return Worker.builder().name(name).nopeg(nopeg).section(section).department(dept).jabatan(jabatan).active(true).build();
    }

    private void seedNews() {
        this.newsRepo.save(NewsItem.builder().title("Laboratorium PTB Raih Reakreditasi ISO/IEC 17025:2017").summary("Laboratorium Badak LNG kembali memperoleh akreditasi KAN untuk lingkup pengujian air, amine, dan gas.").category("Akreditasi").imageUrl("https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?w=900").body("Tim laboratorium berhasil mempertahankan akreditasi ISO/IEC 17025:2017 setelah surveilans tahunan oleh Komite Akreditasi Nasional.").sortOrder(0).active(true).build());
        this.newsRepo.save(NewsItem.builder().title("Implementasi B-LIMS untuk Digitalisasi Sample Management").summary("Sistem informasi laboratorium baru mempercepat alur dari registrasi sampel hingga penerbitan laporan.").category("Sistem").imageUrl("https://images.unsplash.com/photo-1576091160550-2173dba999ef?w=900").body("B-LIMS mengintegrasikan registrasi, reception, allocation, data entry, validasi, approval dan reporting dalam satu platform.").sortOrder(1).active(true).build());
        this.newsRepo.save(NewsItem.builder().title("Program Preventive Maintenance & Kalibrasi Instrumen 2026").summary("Jadwal kalibrasi tahunan instrumen analitik telah diterbitkan untuk menjaga ketertelusuran pengukuran.").category("Pemeliharaan").imageUrl("https://images.unsplash.com/photo-1532187863486-abf9dbad1b69?w=900").body("Seluruh instrumen kritikal dijadwalkan kalibrasi berkala dengan standar tertelusur ke SI.").sortOrder(2).active(true).build());
        this.newsRepo.save(NewsItem.builder().title("Pelatihan Kompetensi Analis & Jaminan Mutu Hasil Uji").summary("Peningkatan kompetensi analis melalui uji profisiensi dan pelatihan internal sepanjang 2026.").category("SDM").imageUrl("https://images.unsplash.com/photo-1581093588401-fbb62a02f120?w=900").body("Laboratorium PTB rutin mengikuti uji profisiensi antar-laboratorium untuk menjaga validitas hasil pengujian.").sortOrder(3).active(true).build());
    }

    private void seedHierarchy() {
        Area processTrain = this.areaRepo.save(this.area("Process Train", 0));
        DetailArea plant1 = this.detailArea("Plant 1", processTrain, 0);
        String[] amineParams = new String[]{"CO2 Content", "Total Strength Amine", "Total Amine", "Total Piperazine", "Metal", "Foaming Height", "Foaming Breaktime", "Heat Stable Amine Salt", "Total Organic Acid"};
        Substance richAmine = this.substance("Rich Amine", plant1, 0);
        Substance leanAmine = this.substance("Lean Amine", plant1, 1);
        this.addParams(richAmine, amineParams);
        this.addParams(leanAmine, amineParams);
        this.detailArea("Plant 2", processTrain, 1);
        this.detailArea("Plant 3", processTrain, 2);
        this.detailArea("Plant 4", processTrain, 3);
        this.detailArea("Plant 5", processTrain, 4);
        Area utilities = this.areaRepo.save(this.area("Utilities", 1));
        DetailArea p48 = this.detailArea("Plant 48", utilities, 0);
        this.addParams(this.substance("Filter Outlet", p48, 0), "pH", "Iron");
        this.addParams(this.substance("Supply Line", p48, 1), "Iron", "Free Cl2");
        DetailArea p49 = this.detailArea("Plant 49", utilities, 1);
        this.addParams(this.substance("Filter Inlet", p49, 0), "pH");
        this.addParams(this.substance("Filter Outlet", p49, 1), "pH", "Iron");
        this.addParams(this.substance("Supply Line", p49, 2), "pH", "Iron", "Free Cl2");
        DetailArea p36 = this.detailArea("Plant 36", utilities, 2);
        this.addParams(this.substance("Aerator", p36, 0), "pH", "Bicarbonat");
        this.addParams(this.substance("Filter Outlet", p36, 1), "pH", "Iron");
        this.addParams(this.substance("Filter Tank", p36, 2), "pH", "Iron");
        this.addParams(this.substance("Potable Tank", p36, 3), "pH");
        DetailArea p31 = this.detailArea("Plant 31", utilities, 3);
        this.addParams(this.substance("Condensate Tank", p31, 0), "pH", "Conduct", "Sodium", "Silica");
        this.addParams(this.substance("Turbin Generator", p31, 1), "pH", "Conduct");
        this.addParams(this.substance("Boiler Feed Water", p31, 2), "pH", "Conduct", "Silica", "Disolve Oxygen", "Iron", "Copper");
        this.addParams(this.substance("Boiler Water", p31, 3), "pH", "Conduct", "Silica", "Phospate", "Chloride", "Iron", "Sodium");
        this.addParams(this.substance("Cooling Water (4E-15)", p31, 4), "Free Cl2");
        this.addParams(this.substance("Cooling Water (1E-03)", p31, 5), "pH");
        this.addParams(this.substance("Demineralizer Cation", p31, 6), "pH");
        this.addParams(this.substance("Demineralizer Anion", p31, 7), "pH", "Conduct", "Sodium", "Silica");
        this.addParams(this.substance("Polisher Inlet", p31, 8), "pH", "Conduct", "Sodium", "Ammonia");
        this.addParams(this.substance("Polisher Outlet", p31, 9), "pH", "Conduct", "Sodium", "Ammonia", "Iron", "Copper");
        this.areaRepo.save(this.area("Storage Loading & Marine", 2));
    }

    private static Map<String, double[]> limits() {
        HashMap<String, double[]> m = new HashMap<String, double[]>();
        m.put("pH", new double[]{6.5, 8.5});
        m.put("Iron", new double[]{0.0, 0.3});
        m.put("Free Cl2", new double[]{0.2, 1.0});
        m.put("Conduct", new double[]{0.0, 0.2});
        m.put("Silica", new double[]{0.0, 0.02});
        m.put("Sodium", new double[]{0.0, 0.01});
        return m;
    }

    private void addParams(Substance s, String ... names) {
        int i = 0;
        for (String n : names) {
            double[] lim = this.LIMITS.get(n);
            this.parameterRepo.save(Parameter.builder().name(n).substance(s).unit(this.unitFor(n)).lowerLimit(lim != null ? Double.valueOf(lim[0]) : null).upperLimit(lim != null ? Double.valueOf(lim[1]) : null).sortOrder(i++).active(true).build());
        }
    }

    private String unitFor(String n) {
        switch (n) {
            case "pH": {
                return "";
            }
            case "Conduct": {
                return "\u00b5S/cm";
            }
            case "Foaming Height": {
                return "ml";
            }
            case "Foaming Breaktime": {
                return "s";
            }
            case "CO2 Content": {
                return "%";
            }
        }
        return "ppm";
    }

    private Area area(String name, int sort) {
        return Area.builder().name(name).sortOrder(sort).active(true).build();
    }

    private DetailArea detailArea(String name, Area area, int sort) {
        return this.detailAreaRepo.save(DetailArea.builder().name(name).area(area).sortOrder(sort).active(true).build());
    }

    private Substance substance(String name, DetailArea da, int sort) {
        return this.substanceRepo.save(Substance.builder().name(name).detailArea(da).sortOrder(sort).active(true).build());
    }

    private void seedSchedules() {
        Iterable<Substance> all = this.substanceRepo.findAll();
        for (Substance s : all) {
            List<Parameter> params;
            String areaName = s.getDetailArea().getArea().getName();
            if (!"Utilities".equals(areaName) || (params = this.parameterRepo.findBySubstanceIdAndActiveTrueOrderBySortOrderAscNameAsc(s.getId())).isEmpty()) continue;
            for (DayOfWeek d : DayOfWeek.values()) {
                for (Shift sh : Shift.values()) {
                    this.scheduleRepo.save(RoutineSchedule.builder().dayOfWeek(d).shift(sh).substance(s).parameters(new HashSet<Parameter>(params)).active(true).build());
                }
            }
        }
    }
}

