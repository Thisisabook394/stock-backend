package com.stock.controller;

import com.stock.service.NavService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/nav")
public class NavController {

    private final NavService navService;

    public NavController(NavService navService) {
        this.navService = navService;
    }

    @PostMapping("/snapshot")
    public Map<String, Object> snapshot(@RequestAttribute("userId") Long userId) {
        navService.snapshot(userId);
        return Map.of("ok", true);
    }

    @GetMapping("/history")
    public List<Map<String, Object>> history(@RequestAttribute("userId") Long userId) {
        return navService.history(userId);
    }
}