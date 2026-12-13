package com.stock.controller;

import com.stock.service.HoldingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HoldingController {

    private final HoldingService holdingService;

    public HoldingController(HoldingService holdingService) {
        this.holdingService = holdingService;
    }

    @GetMapping("/holdings")
    public List<Map<String, Object>> list(@RequestAttribute("userId") Long userId) {
        return holdingService.listWithQuote(userId);
    }
}