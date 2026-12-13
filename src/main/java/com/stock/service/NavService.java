package com.stock.service;

import com.stock.entity.NavSnapshot;
import com.stock.mapper.NavMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class NavService {

    private final NavMapper navMapper;
    private final HoldingService holdingService;

    public NavService(NavMapper navMapper, HoldingService holdingService) {
        this.navMapper = navMapper;
        this.holdingService = holdingService;
    }

    /** 记下今天的净值 */
    public void snapshot(Long userId) {
        List<Map<String, Object>> list = holdingService.listWithQuote(userId);

        double mv = 0, cv = 0;
        for (Map<String, Object> h : list) {
            mv += num(h.get("marketValue"));
            cv += num(h.get("costValue"));
        }

        navMapper.upsert(userId, LocalDate.now(), mv, cv);
    }

    /** 历史净值 + 每日盈亏 */
    public List<Map<String, Object>> history(Long userId) {
        List<NavSnapshot> list = navMapper.findByUser(userId);
        List<Map<String, Object>> out = new ArrayList<>();

        Double prevProfit = null;

        for (NavSnapshot n : list) {
            if (n.getSnapDate() == null) continue;

            double mv = n.getMarketValue() == null ? 0 : n.getMarketValue();
            double cv = n.getCostValue() == null ? 0 : n.getCostValue();
            double profit = mv - cv;

            Map<String, Object> m = new HashMap<>();
            m.put("date", n.getSnapDate().toString());
            m.put("marketValue", round(mv));
            m.put("costValue", round(cv));
            m.put("profit", round(profit));
            m.put("change", prevProfit == null ? 0 : round(profit - prevProfit));

            prevProfit = profit;
            out.add(m);
        }

        return out;
    }

    private double num(Object o) {
        return o == null ? 0 : ((Number) o).doubleValue();
    }

    private double round(double v) {
        return Math.round(v * 100) / 100;
    }
}