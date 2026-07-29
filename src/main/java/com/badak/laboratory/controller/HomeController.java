/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    @GetMapping(value={"/home"})
    public String home(Model model) {
        model.addAttribute("pageTitle", "Menu Utama");
        return "home";
    }
}

