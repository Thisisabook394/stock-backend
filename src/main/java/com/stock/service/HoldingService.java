package com.stock.service;

import com.stock.entity.Holding;
import com.stock.entity.TradeRecord;
import com.stock.mapper.HoldingMapper;
import com.stock.mapper.TradeRecordMapper;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class HoldingService {

    private final HoldingMapper holdingMapper;
    private final TradeRecordMapper tradeRecordMapper;
    private final QuoteService quoteService;

    public HoldingService(HoldingMapper holdingMapper,
                          TradeRecordMapper tradeRecordMapper,
                          QuoteService quoteService) {
        this.holdingMapper = holdingMapper;
        this.tradeRecordMapper = tradeRecordMapper;
        this.quoteService = quoteService;
    }

    public List<Map<String, Object>> listWithQuote(Long userId) {
        List<Holding> holdings = holdingMapper.findByUser(userId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Holding h : holdings) {
            Map<String, Object> q = quoteService.fetchBasic(h.getCode());
            double price = q == null ? 0 : ((Number) q.get("price")).doubleValue();
            double prevClose = q == null ? 0 : ((Number) q.get("prevClose")).doubleValue();

            double marketValue = price * h.getShares();
            double costValue = h.getCost() * h.getShares();
            double profit = marketValue - costValue;
            double profitPercent = costValue == 0 ? 0 : profit / costValue * 100;

            Map<String, Object> m = new HashMap<>();
            m.put("id", h.getId());
            m.put("code", h.getCode());
            m.put("name", h.getName());
            m.put("shares", h.getShares());
            m.put("cost", h.getCost());
            m.put("price", price);
            m.put("prevClose", prevClose);
            m.put("marketValue", round(marketValue));
            m.put("costValue", round(costValue));
            m.put("profit", round(profit));
            m.put("profitPercent", round(profitPercent));
            m.put("realized", h.getRealized() == null ? 0 : round(h.getRealized()));
            result.add(m);
        }

        return result;
    }

    /** 按流水全量重算该用户的持仓 */
    public void rebuild(Long userId) {
        holdingMapper.deleteByUser(userId);

        List<TradeRecord> all = tradeRecordMapper.findAscByUser(userId);
        Map<String, Holding> map = new LinkedHashMap<>();

        for (TradeRecord r : all) {
            Holding h = map.get(r.getCode());
            if (h == null) {
                h = new Holding();
                h.setUserId(userId);
                h.setCode(r.getCode());
                h.setName(r.getName());
                h.setShares(0);
                h.setCost(0.0);
                h.setRealized(0.0);
                map.put(r.getCode(), h);
            }

            double amount = r.getPrice() * r.getShares();
            double fee = r.getFee() == null ? 0 : r.getFee();

            if ("BUY".equals(r.getType())) {
                int newShares = h.getShares() + r.getShares();
                double newCost = (h.getCost() * h.getShares() + amount + fee) / newShares;
                h.setShares(newShares);
                h.setCost(newCost);
            } else if ("SELL".equals(r.getType())) {
                double costPrice = h.getShares() > 0 ? h.getCost() : 0;
                double realized = (r.getPrice() - costPrice) * r.getShares() - fee;
                h.setRealized(h.getRealized() + realized);
                h.setShares(h.getShares() - r.getShares());
            } else if ("DIVIDEND".equals(r.getType())) {
                // 现金分红：计入已实现收益，股数不变
                h.setRealized(h.getRealized() + amount - fee);
            } else if ("SPLIT".equals(r.getType())) {
                // 送股：股数增加，总成本不变 → 每股成本要摊薄
                int newShares = h.getShares() + r.getShares();
                if (newShares > 0 && h.getShares() > 0) {
                    h.setCost(h.getCost() * h.getShares() / newShares);
                }
                h.setShares(newShares);
            }
        }

        for (Holding h : map.values()) {
            if (h.getShares() > 0) {
                holdingMapper.insert(h);
            }
        }
    }

    private double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}