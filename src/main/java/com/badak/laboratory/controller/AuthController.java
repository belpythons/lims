/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Feedback;
import com.badak.laboratory.model.NewsItem;
import com.badak.laboratory.repository.FeedbackRepository;
import com.badak.laboratory.repository.NewsItemRepository;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.stream.Collectors;

@Controller
public class AuthController {
    private final NewsItemRepository newsRepo;
    private final FeedbackRepository feedbackRepo;
    private final com.badak.laboratory.blims.BlimsLandingData landingData;

    public AuthController(NewsItemRepository newsRepo, FeedbackRepository feedbackRepo,
                           com.badak.laboratory.blims.BlimsLandingData landingData) {
        this.newsRepo = newsRepo;
        this.feedbackRepo = feedbackRepo;
        this.landingData = landingData;
    }

    @GetMapping(value={"/"})
    public String root(Authentication auth, Model model, @RequestParam(value="feedback", required=false) String feedback) {
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return "redirect:/home";
        }
        if (feedback != null) {
            model.addAttribute("message", "Terima kasih, feedback Anda telah terkirim.");
        }
        model.addAttribute("news", this.topNews());
        this.addLandingData(model);
        return "landing";
    }

    private void addLandingData(Model model) {
        model.addAttribute("labAreas", this.landingData.labAreas());
        model.addAttribute("qualityPolicies", this.landingData.qualityPolicies());
        model.addAttribute("reports", this.landingData.reports());
    }

    private List<NewsItem> topNews() {
        return this.newsRepo.findByActiveTrueOrderBySortOrderAscPublishedAtDesc().stream().limit(4L).collect(Collectors.toList());
    }

    @GetMapping(value={"/login"})
    public String loginPage(@RequestParam(value="error", required=false) String error, @RequestParam(value="logout", required=false) String logout, Model model) {
        if (error != null) {
            model.addAttribute("error", "Username atau password salah.");
        }
        if (logout != null) {
            model.addAttribute("message", "Anda telah logout.");
        }
        model.addAttribute("news", this.topNews());
        this.addLandingData(model);
        return "landing";
    }

    @PostMapping(value={"/feedback"})
    public String submitFeedback(@RequestParam String name, @RequestParam(required=false) String email, @RequestParam(required=false) String subject, @RequestParam String message, RedirectAttributes ra) {
        this.feedbackRepo.save(Feedback.builder().name(name).email(email).subject(subject).message(message).build());
        return "redirect:/?feedback=ok#feedback";
    }
}

