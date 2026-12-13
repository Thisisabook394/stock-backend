package com.stock.service;

import com.stock.entity.TradeRecord;
import com.stock.mapper.TradeRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class TradeService {

    private final TradeRecordMapper tradeRecordMapper;
    private final HoldingService holdingService;
    private final QuoteService quoteService;

    public TradeService(TradeRecordMapper tradeRecordMapper,
                        HoldingService holdingService,
                        QuoteService quoteService) {
        this.tradeRecordMapper = tradeRecordMapper;
        this.holdingService = holdingService;
        this.quoteService = quoteService;
    }

    public List<TradeRecord> list(Long userId) {
        return tradeRecordMapper.findByUser(userId);
    }

    @Transactional
    public Map<String, Object> add(Long userId, TradeRecord r) {
        Map<String, Object> resp = new HashMap<>();

        Map<String, Object> q = quoteService.fetchBasic(r.getCode());
        if (q == null) {
            resp.put("ok", false);
            resp.put("error", "股票代码无效");
            return resp;
        }

        r.setUserId(userId);
        r.setName((String) q.get("name"));
        if (r.getFee() == null) r.setFee(0.0);
        if (r.getPrice() == null) r.setPrice(0.0);
        if (r.getTradeDate() == null) r.setTradeDate(LocalDate.now());

        tradeRecordMapper.insert(r);
        holdingService.rebuild(userId);

        resp.put("ok", true);
        return resp;
    }

    @Transactional
    public Map<String, Object> update(Long userId, TradeRecord r) {
        Map<String, Object> resp = new HashMap<>();

        Map<String, Object> q = quoteService.fetchBasic(r.getCode());
        if (q == null) {
            resp.put("ok", false);
            resp.put("error", "股票代码无效");
            return resp;
        }

        r.setUserId(userId);
        r.setName((String) q.get("name"));
        if (r.getFee() == null) r.setFee(0.0);
        if (r.getPrice() == null) r.setPrice(0.0);
        if (r.getTradeDate() == null) r.setTradeDate(LocalDate.now());

        tradeRecordMapper.update(r);
        holdingService.rebuild(userId);

        resp.put("ok", true);
        return resp;
    }

    @Transactional
    public Map<String, Object> delete(Long userId, Long id) {
        tradeRecordMapper.deleteByIdAndUser(id, userId);
        holdingService.rebuild(userId);

        Map<String, Object> resp = new HashMap<>();
        resp.put("ok", true);
        return resp;
    }
}