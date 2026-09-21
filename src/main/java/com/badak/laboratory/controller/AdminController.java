/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Role;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.service.UserService;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

@Controller
@RequestMapping(value={"/admin"})
public class AdminController {
    private final UserService userService;
    private final RoleRepository roleRepository;

    public AdminController(UserService userService, RoleRepository roleRepository) {
        this.userService = userService;
        this.roleRepository = roleRepository;
    }

    @GetMapping(value = {"", "/"})
    public String adminIndex(Authentication auth) {
        if (auth == null || auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            throw new AccessDeniedException("Akses hanya untuk Administrator");
        }
        return "redirect:/admin/user";
    }

    @GetMapping(value={"/users"})
    public String users(Model model) {
        model.addAttribute("users", this.userService.findAll());
        model.addAttribute("pageTitle", "Manajemen User");
        return "admin/users";
    }

    @GetMapping(value={"/users/add"})
    public String addUserForm(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("pageTitle", "Tambah User");
        return "admin/user_form";
    }

    @PostMapping(value={"/users/add"})
    public String addUser(@ModelAttribute User user, @RequestParam String role, RedirectAttributes ra) {
        try {
            if (this.userService.existsByUsername(user.getUsername())) {
                ra.addFlashAttribute("error", "Username sudah digunakan");
                return "redirect:/admin/users/add";
            }
            Role userRole = this.roleRepository.findByName(role.toUpperCase()).orElseGet(() -> this.roleRepository.save(Role.builder().name(role.toUpperCase()).build()));
            this.userService.createUser(user, new HashSet<Role>(Arrays.asList(userRole)));
            ra.addFlashAttribute("success", "User berhasil ditambahkan");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping(value={"/users/edit/{id}"})
    public String editUserForm(@PathVariable Long id, Model model) {
        User user = this.userService.findById(id);
        model.addAttribute("user", user);
        model.addAttribute("pageTitle", "Edit User");
        return "admin/user_form";
    }

    @PostMapping(value={"/users/edit/{id}"})
    public String editUser(@PathVariable Long id, @ModelAttribute User user, RedirectAttributes ra) {
        try {
            this.userService.updateUser(id, user);
            ra.addFlashAttribute("success", "User berhasil diupdate");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping(value={"/users/delete/{id}"})
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        try {
            this.userService.deleteUser(id);
            ra.addFlashAttribute("success", "User berhasil dihapus");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", "Error: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }
}

