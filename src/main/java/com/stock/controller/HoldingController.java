package com.stock.controller;

import com.stock.entity.Holding;
import com.stock.mapper.HoldingMapper;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HoldingController {

    private final HoldingMapper holdingMapper;

    public HoldingController(HoldingMapper holdingMapper) {
        this.holdingMapper = holdingMapper;
    }

    @GetMapping("/holdings")
    public List<Map<String, Object>> list() throws Exception {
        List<Holding> holdings = holdingMapper.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Holding h : holdings) {
            Map<String, Object> q = fetchQuote(h.getCode());
            double price = (q == null) ? 0 : (double) q.get("price");
            double prevClose = (q == null) ? 0 : (double) q.get("prevClose");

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
            result.add(m);
        }
        return result;
    }

    @PostMapping("/holdings")
    public Map<String, Object> add(@RequestBody Holding h) {
        Map<String, Object> q = fetchQuote(h.getCode());
        Map<String, Object> resp = new HashMap<>();

        if (q == null) {
            resp.put("ok", false);
            resp.put("error", "股票代码无效");
            return resp;
        }

        h.setName((String) q.get("name"));
        holdingMapper.insert(h);

        resp.put("ok", true);
        return resp;
    }

    private Map<String, Object> fetchQuote(String code) {
        try {
            String url = "http://qt.gtimg.cn/q=" + code;
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Referer", "https://finance.qq.com")
                    .build();
            HttpResponse<byte[]> response =
                    client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            String text = new String(response.body(), "GBK");
            String data = text.substring(text.indexOf("\"") + 1, text.lastIndexOf("\""));
            String[] p = data.split("~");

            Map<String, Object> m = new HashMap<>();
            m.put("name", p[1]);
            m.put("price", Double.parseDouble(p[3]));
            m.put("prevClose", Double.parseDouble(p[4]));
            return m;
        } catch (Exception e) {
            return null;
        }
    }

    private double round(double v) {
        return Math.round(v * 100) / 100.0;
    }


    @DeleteMapping("/holdings/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        holdingMapper.deleteById(id);
        Map<String, Object> resp = new HashMap<>();
        resp.put("ok", true);
        return resp;
    }
}