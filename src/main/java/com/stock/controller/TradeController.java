package com.stock.controller;

import com.stock.entity.TradeRecord;
import com.stock.service.TradeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TradeController {

    private final TradeService tradeService;

    public TradeController(TradeService tradeService) {
        this.tradeService = tradeService;
    }

    @GetMapping("/trades")
    public List<TradeRecord> list(@RequestAttribute("userId") Long userId) {
        return tradeService.list(userId);
    }

    @PostMapping("/trades")
    public Map<String, Object> add(@RequestAttribute("userId") Long userId,
                                   @RequestBody TradeRecord r) {
        return tradeService.add(userId, r);
    }

    @PutMapping("/trades")
    public Map<String, Object> update(@RequestAttribute("userId") Long userId,
                                      @RequestBody TradeRecord r) {
        return tradeService.update(userId, r);
    }

    @DeleteMapping("/trades/{id}")
    public Map<String, Object> delete(@RequestAttribute("userId") Long userId,
                                      @PathVariable Long id) {
        return tradeService.delete(userId, id);
    }
}