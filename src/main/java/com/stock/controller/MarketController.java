package com.stock.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    @GetMapping("/kline")
    public List<List<String>> kline(@RequestParam String code,
                                    @RequestParam(defaultValue = "60") int days) throws Exception {
        String url = "https://web.ifzq.gtimg.cn/appstock/app/fqkline/get?param="
                + code + ",day,,," + days + ",qfq";

        String text = get(url);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(text);
        JsonNode data = root.path("data").path(code);
        JsonNode arr = data.has("qfqday") ? data.get("qfqday") : data.get("day");

        List<List<String>> result = new ArrayList<>();
        if (arr != null && arr.isArray()) {
            for (JsonNode row : arr) {
                List<String> item = new ArrayList<>();
                for (JsonNode cell : row) item.add(cell.asText());
                result.add(item);
            }
        }
        return result;
    }

    @GetMapping("/minute")
    public List<List<String>> minute(@RequestParam String code) throws Exception {
        String url = "https://web.ifzq.gtimg.cn/appstock/app/minute/query?code=" + code;

        String text = get(url);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(text);
        JsonNode arr = root.path("data").path(code).path("data").path("data");

        List<List<String>> result = new ArrayList<>();
        if (arr != null && arr.isArray()) {
            for (JsonNode line : arr) {
                String s = line.asText();
                String[] parts = s.split(" ");
                if (parts.length >= 2) {
                    List<String> item = new ArrayList<>();
                    item.add(parts[0]);
                    item.add(parts[1]);
                    result.add(item);
                }
            }
        }
        return result;
    }

    private String get(String url) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Referer", "https://finance.qq.com")
                .build();
        HttpResponse<byte[]> response =
                client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        return new String(response.body(), "UTF-8");
    }

    private Map<String, Object> fetch(String code) {
        try {
            String url = "http://qt.gtimg.cn/q=" + code;
            String text = new String(
                    HttpClient.newHttpClient()
                            .send(HttpRequest.newBuilder()
                                            .uri(URI.create(url))
                                            .header("Referer", "https://finance.qq.com")
                                            .build(),
                                    HttpResponse.BodyHandlers.ofByteArray())
                            .body(),
                    "GBK");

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

            List<Map<String, Object>> bids = new ArrayList<>();
            List<Map<String, Object>> asks = new ArrayList<>();

            for (int i = 0; i < 5; i++) {
                Map<String, Object> b = new HashMap<>();
                b.put("price", str(p, 9 + i * 2));
                b.put("volume", str(p, 10 + i * 2));
                bids.add(b);

                Map<String, Object> a = new HashMap<>();
                a.put("price", str(p, 19 + i * 2));
                a.put("volume", str(p, 20 + i * 2));
                asks.add(a);
            }

            m.put("bids", bids);
            m.put("asks", asks);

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