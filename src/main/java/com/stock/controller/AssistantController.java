package com.stock.controller;

import com.stock.service.AssistantService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/assistant")
    public Map<String, Object> ask(@RequestBody Map<String, String> body) {
        return assistantService.answer(body.get("question"));
    }
}