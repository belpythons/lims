/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Role;
import com.badak.laboratory.model.User;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.repository.UserRepository;
import com.badak.laboratory.repository.WorkerRepository;
import com.badak.laboratory.service.HrEmployeeService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;
import java.util.NoSuchElementException;

@Controller
@RequestMapping(value={"/admin/user-settings"})
public class UserSettingsController {
    public static final List<String> LEVELS = Arrays.asList("User", "Analyst", "Manager", "Supervisor");
    private final HrEmployeeService hrEmployeeService;
    private final WorkerRepository workerRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;

    public UserSettingsController(HrEmployeeService hrEmployeeService, WorkerRepository workerRepo, UserRepository userRepo, RoleRepository roleRepo, PasswordEncoder passwordEncoder) {
        this.hrEmployeeService = hrEmployeeService;
        this.workerRepo = workerRepo;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.passwordEncoder = passwordEncoder;
    }

    private String roleForLevel(String level) {
        switch (level == null ? "" : level) {
            case "Analyst": {
                return "ANALYST";
            }
            case "Manager": {
                return "MANAGER";
            }
            case "Supervisor": {
                return "SUPERVISOR";
            }
        }
        return "CUSTOMER";
    }

    private String levelOf(User u) {
        HashSet r = new HashSet();
        u.getRoles().forEach(x -> r.add(x.getName()));
        if (r.contains("ADMIN")) {
            return "Admin";
        }
        if (r.contains("SUPERVISOR")) {
            return "Supervisor";
        }
        if (r.contains("MANAGER")) {
            return "Manager";
        }
        if (r.contains("ANALYST")) {
            return "Analyst";
        }
        return "User";
    }

    private Role roleFor(String level) {
        String name = this.roleForLevel(level);
        return this.roleRepo.findByName(name).orElseGet(() -> this.roleRepo.save(Role.builder().name(name).build()));
    }

    @GetMapping
    public String page(@RequestParam(required=false) String q, @RequestParam(defaultValue="0") int page, Model model) {
        model.addAttribute("pageTitle", "Pengaturan User");
        int pageSize = 50;
        List<Map<String, String>> hrUsers = this.hrEmployeeService.findAllSearch(q, page * pageSize, pageSize);
        int total = this.hrEmployeeService.count(q);
        model.addAttribute("ldapUsers", hrUsers);
        model.addAttribute("ldapCount", total);
        model.addAttribute("hrAvailable", this.hrEmployeeService.isAvailable());
        model.addAttribute("q", q);
        model.addAttribute("page", page);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", (int)Math.ceil((double)total / (double)pageSize));
        model.addAttribute("levels", LEVELS);
        ArrayList users = new ArrayList();
        for (User u : this.userRepo.findAll()) {
            LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("fullName", u.getFullName());
            m.put("department", u.getDepartment());
            m.put("employeeId", u.getEmployeeId());
            m.put("enabled", u.isEnabled());
            m.put("level", this.levelOf(u));
            users.add(m);
        }
        model.addAttribute("users", users);
        return "admin/user_settings";
    }

    @PostMapping(value={"/user/save"})
    public String saveUser(@RequestParam(required=false) Long id, @RequestParam String username, @RequestParam(required=false) String password, @RequestParam String fullName, @RequestParam(required=false) String employeeId, @RequestParam(required=false) String department, @RequestParam(required=false) String section, @RequestParam(required=false) String jabatan, @RequestParam String level, RedirectAttributes ra) {
        try {
            User u;
            if (id != null) {
                u = (User)this.userRepo.findById(id).orElseThrow(NoSuchElementException::new);
            } else {
                if (this.userRepo.existsByUsername(username)) {
                    ra.addFlashAttribute("error", "Username sudah dipakai.");
                    return "redirect:/admin/user-settings#manual";
                }
                u = new User();
                u.setUsername(username);
                u.setEnabled(true);
                u.setPassword(this.passwordEncoder.encode(password != null && !password.trim().isEmpty() ? password : "badak123"));
            }
            u.setFullName(fullName);
            u.setEmployeeId(this.emptyToNull(employeeId));
            u.setDepartment(department);
            if (id != null && password != null && !password.trim().isEmpty()) {
                u.setPassword(this.passwordEncoder.encode(password));
            }
            u.setRoles(new HashSet<Role>(new HashSet<>(Arrays.asList(this.roleFor(level)))));
            this.userRepo.save(u);
            this.upsertWorker(fullName, employeeId, section, department, jabatan);
            ra.addFlashAttribute("success", "User '" + username + "' (" + level + ") tersimpan.");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal simpan user: " + e.getMessage());
        }
        return "redirect:/admin/user-settings#manual";
    }

    @PostMapping(value={"/user/{id}/delete"})
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        try {
            this.userRepo.deleteById(id);
            ra.addFlashAttribute("success", "User dihapus.");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Tidak bisa dihapus.");
        }
        return "redirect:/admin/user-settings#manual";
    }

    @PostMapping(value={"/import"})
    public String importLdap(@RequestParam String name, @RequestParam(required=false) String nopeg, @RequestParam(required=false) String section, @RequestParam(required=false) String department, @RequestParam(required=false) String jabatan, @RequestParam(defaultValue="User") String level, RedirectAttributes ra) {
        try {
            String username = nopeg != null && !nopeg.trim().isEmpty() ? nopeg : name.trim().toLowerCase().replaceAll("[^a-z0-9]+", ".");
            this.upsertWorker(name, nopeg, section, department, jabatan);
            if (!this.userRepo.existsByUsername(username)) {
                User u = new User();
                u.setUsername(username);
                u.setPassword(this.passwordEncoder.encode(username));
                u.setFullName(name);
                u.setEmployeeId(this.emptyToNull(nopeg));
                u.setDepartment(department);
                u.setEnabled(true);
                u.setRoles(new HashSet<Role>(new HashSet<>(Arrays.asList(this.roleFor(level)))));
                this.userRepo.save(u);
                ra.addFlashAttribute("success", "User LDAP '" + name + "' diimpor sebagai " + level + " (username & password awal: " + username + ").");
            } else {
                ra.addFlashAttribute("success", "User '" + name + "' sudah ada \u2014 data master diperbarui.");
            }
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal impor: " + e.getMessage());
        }
        return "redirect:/admin/user-settings#manual";
    }

    private void upsertWorker(String name, String nopeg, String section, String department, String jabatan) {
        Worker w = nopeg != null && !nopeg.trim().isEmpty() ? this.workerRepo.findFirstByNopeg(nopeg).orElseGet(Worker::new) : new Worker();
        w.setName(name);
        if (nopeg != null && !nopeg.trim().isEmpty()) {
            w.setNopeg(nopeg);
        }
        w.setSection(section);
        w.setDepartment(department);
        w.setJabatan(jabatan);
        w.setActive(true);
        this.workerRepo.save(w);
    }

    private String emptyToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s;
    }
}

