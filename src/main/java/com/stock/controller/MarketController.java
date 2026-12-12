package com.stock.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
public class MarketController {

    private static final String[] INDEX_CODES = {
            "sh000001", "sz399001", "sz399006", "sh000300"
    };

    @GetMapping("/indices")
    public List<Map<String, Object>> indices() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (String code : INDEX_CODES) {
            Map<String, Object> q = fetch(code);
            if (q != null) list.add(q);
        }
        return list;
    }

    @GetMapping("/detail")
    public Map<String, Object> detail(@RequestParam String code) {
        return fetch(code);
    }

    private Map<String, Object> fetch(String code) {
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

            if (p.length < 40) return null;

            double price = num(p, 3);
            double prevClose = num(p, 4);
            double change = price - prevClose;
            double changePercent = prevClose == 0 ? 0 : change / prevClose * 100;

            Map<String, Object> m = new HashMap<>();
            m.put("code", code);
            m.put("name", str(p, 1));
            m.put("price", price);
            m.put("prevClose", prevClose);
            m.put("open", num(p, 5));
            m.put("high", num(p, 33));
            m.put("low", num(p, 34));
            m.put("change", round(change));
            m.put("changePercent", round(changePercent));
            m.put("volume", str(p, 6));
            m.put("amount", str(p, 37));
            m.put("turnover", str(p, 38));
            m.put("pe", str(p, 39));
            m.put("amplitude", str(p, 43));
            m.put("marketCap", str(p, 45));
            m.put("pb", str(p, 46));
            return m;
        } catch (Exception e) {
            return null;
        }
    }

    private double num(String[] p, int i) {
        try { return Double.parseDouble(p[i]); } catch (Exception e) { return 0; }
    }

    private String str(String[] p, int i) {
        try { return p[i]; } catch (Exception e) { return ""; }
    }

    private double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}