package com.stock.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class QuoteController {

    @GetMapping("/quote")
    public Map<String, Object> quote(@RequestParam String code) throws Exception {

        String url = "http://qt.gtimg.cn/q=" + code;

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Referer", "https://finance.qq.com")
                .build();

        HttpResponse<byte[]> response =
                client.send(request, HttpResponse.BodyHandlers.ofByteArray());

        // 腾讯返回 GBK，必须用 GBK 解
        String text = new String(response.body(), "GBK");

        // v_sh600000="1~浦发银行~600000~10.33~10.27~10.42~..."
        String data = text.substring(text.indexOf("\"") + 1, text.lastIndexOf("\""));
        String[] p = data.split("~");

        double price = Double.parseDouble(p[3]);
        double prev = Double.parseDouble(p[4]);

        Map<String, Object> result = new HashMap<>();
        result.put("name", p[1]);
        result.put("code", p[2]);
        result.put("price", price);
        result.put("prevClose", prev);
        result.put("open", Double.parseDouble(p[5]));
        result.put("changePercent", Math.round((price - prev) / prev * 10000) / 100.0);

        return result;
    }
}