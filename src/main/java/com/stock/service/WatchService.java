package com.stock.service;

import com.stock.entity.Watch;
import com.stock.mapper.WatchMapper;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class WatchService {

    private final WatchMapper watchMapper;
    private final QuoteService quoteService;

    public WatchService(WatchMapper watchMapper, QuoteService quoteService) {
        this.watchMapper = watchMapper;
        this.quoteService = quoteService;
    }

    public List<Map<String, Object>> listWithQuote(Long userId) {
        List<Watch> list = watchMapper.findByUser(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Watch w : list) {
            Map<String, Object> q = quoteService.fetchBasic(w.getCode());
            Map<String, Object> m = new HashMap<>();
            m.put("id", w.getId());
            m.put("code", w.getCode());
            m.put("name", q == null ? w.getName() : (String) q.get("name"));
            m.put("price", q == null ? 0 : q.get("price"));
            m.put("prevClose", q == null ? 0 : q.get("prevClose"));
            m.put("change", q == null ? 0 : round((double) q.get("price") - (double) q.get("prevClose")));
            double prev = q == null ? 0 : (double) q.get("prevClose");
            double price = q == null ? 0 : (double) q.get("price");
            m.put("changePercent", prev == 0 ? 0 : round((price - prev) / prev * 100));
            result.add(m);
        }

        return result;
    }

    public Map<String, Object> add(Long userId, String code) {
        Map<String, Object> resp = new HashMap<>();

        Map<String, Object> q = quoteService.fetchBasic(code);
        if (q == null) {
            resp.put("ok", false);
            resp.put("error", "股票代码无效");
            return resp;
        }

        Watch w = new Watch();
        w.setUserId(userId);
        w.setCode(code);
        w.setName((String) q.get("name"));

        try {
            watchMapper.insert(w);
        } catch (Exception e) {
            resp.put("ok", false);
            resp.put("error", "已经加过了");
            return resp;
        }

        resp.put("ok", true);
        return resp;
    }

    public void delete(Long userId, Long id) {
        watchMapper.deleteByIdAndUser(id, userId);
    }

    private double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}