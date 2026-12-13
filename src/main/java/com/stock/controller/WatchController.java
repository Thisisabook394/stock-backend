package com.stock.controller;

import com.stock.service.WatchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class WatchController {

    private final WatchService watchService;

    public WatchController(WatchService watchService) {
        this.watchService = watchService;
    }

    @GetMapping("/watches")
    public List<Map<String, Object>> list(@RequestAttribute("userId") Long userId) {
        return watchService.listWithQuote(userId);
    }

    @PostMapping("/watches")
    public Map<String, Object> add(@RequestAttribute("userId") Long userId,
                                   @RequestBody Map<String, String> body) {
        return watchService.add(userId, body.get("code"));
    }

    @DeleteMapping("/watches/{id}")
    public Map<String, Object> delete(@RequestAttribute("userId") Long userId,
                                      @PathVariable Long id) {
        watchService.delete(userId, id);
        return Map.of("ok", true);
    }
}