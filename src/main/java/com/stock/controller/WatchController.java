package com.stock.controller;

import com.stock.entity.Watch;
import com.stock.mapper.WatchMapper;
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
public class WatchController {

    private final WatchMapper watchMapper;

    public WatchController(WatchMapper watchMapper) {
        this.watchMapper = watchMapper;
    }

    @GetMapping("/watches")
    public List<Map<String, Object>> list() {
        List<Watch> watches = watchMapper.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Watch w : watches) {
            Map<String, Object> q = fetchQuote(w.getCode());
            double price = (q == null) ? 0 : (double) q.get("price");
            double prevClose = (q == null) ? 0 : (double) q.get("prevClose");
            double change = price - prevClose;
            double changePercent = prevClose == 0 ? 0 : change / prevClose * 100;

            Map<String, Object> m = new HashMap<>();
            m.put("id", w.getId());
            m.put("code", w.getCode());
            m.put("name", w.getName());
            m.put("price", price);
            m.put("change", Math.round(change * 100) / 100.0);
            m.put("changePercent", Math.round(changePercent * 100) / 100.0);
            result.add(m);
        }
        return result;
    }

    @PostMapping("/watches")
    public Map<String, Object> add(@RequestBody Watch w) {
        Map<String, Object> q = fetchQuote(w.getCode());
        Map<String, Object> resp = new HashMap<>();

        if (q == null) {
            resp.put("ok", false);
            resp.put("error", "股票代码无效");
            return resp;
        }

        w.setName((String) q.get("name"));
        watchMapper.insert(w);

        resp.put("ok", true);
        return resp;
    }

    @DeleteMapping("/watches/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        watchMapper.deleteById(id);
        Map<String, Object> resp = new HashMap<>();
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
} 