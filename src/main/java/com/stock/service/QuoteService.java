package com.stock.service;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QuoteService {

    public Map<String, Object> fetchBasic(String code) {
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

    /** 代码 / 名称 / 拼音首字母 联想 */
    public List<Map<String, Object>> search(String keyword) {
        List<Map<String, Object>> out = new ArrayList<>();

        try {
            String url = "http://smartbox.gtimg.cn/s3/?q="
                    + URLEncoder.encode(keyword, "UTF-8") + "&t=all";

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Referer", "https://finance.qq.com")
                    .build();

            HttpResponse<byte[]> response =
                    client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            String text = new String(response.body(), "GBK");

            int s = text.indexOf("\"");
            int e = text.lastIndexOf("\"");
            if (s < 0 || e <= s) return out;

            String data = text.substring(s + 1, e);

            for (String item : data.split("\\^")) {
                String[] p = item.split("~");
                if (p.length < 3) continue;

                String market = p[0];
                if (!"sh".equals(market) && !"sz".equals(market) && !"bj".equals(market)) continue;

                Map<String, Object> m = new HashMap<>();
                m.put("code", market + p[1]);
                m.put("name", p[2]);
                out.add(m);

                if (out.size() >= 10) break;
            }
        } catch (Exception e) {
            // 忽略，返回空列表
        }

        return out;
    }
}