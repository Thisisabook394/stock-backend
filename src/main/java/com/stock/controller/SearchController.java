package com.stock.controller;

import com.stock.service.QuoteService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final QuoteService quoteService;

    public SearchController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestParam String q) {
        if (q == null || q.trim().isEmpty()) {
            return List.of();
        }
        return quoteService.search(q.trim());
    }
}