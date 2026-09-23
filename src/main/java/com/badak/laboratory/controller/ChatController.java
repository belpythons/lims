package com.badak.laboratory.controller;

import com.badak.laboratory.model.ChatMessage;
import com.badak.laboratory.model.User;
import com.badak.laboratory.service.UserService;
import com.badak.laboratory.service.ai.LabAssistantService;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(value={"/chat"})
public class ChatController {
    private final LabAssistantService labAssistantService;
    private final UserService userService;

    public ChatController(LabAssistantService labAssistantService, UserService userService) {
        this.labAssistantService = labAssistantService;
        this.userService = userService;
    }

    @GetMapping
    public String chatPage(Model model) {
        model.addAttribute("pageTitle", "Lab Assistant Chat");
        return "chat/index";
    }

    @PostMapping(value={"/send"})
    @ResponseBody
    public ResponseEntity<Map<String, Object>> sendMessage(@RequestBody Map<String, String> payload, Principal principal) {
        String message = payload.get("message");
        User user = this.userService.findByUsername(principal.getName());
        ChatMessage chatMessage = this.labAssistantService.processMessage(message, user);
        LinkedHashMap<String, Object> response = new LinkedHashMap<String, Object>();
        response.put("message", chatMessage.getMessage());
        response.put("response", chatMessage.getResponse());
        response.put("intent", chatMessage.getIntent());
        response.put("timestamp", chatMessage.getCreatedAt().toString());
        return ResponseEntity.ok(response);
    }
}

