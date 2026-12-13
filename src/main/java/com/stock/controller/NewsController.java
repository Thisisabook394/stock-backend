package com.stock.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/api")
public class NewsController {

    private static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    /** 个股公告 */
    @GetMapping("/announcements")
    public List<Map<String, Object>> announcements(@RequestParam String code) {
        List<Map<String, Object>> result = new ArrayList<>();

        try {
            String pure = code.replaceAll("^(sh|sz|bj)", "");
            String url = "https://np-anotice-stock.eastmoney.com/api/security/ann"
                    + "?sr=-1&page_size=20&page_index=1&ann_type=A&client_source=web&stock_list=" + pure;

            String text = get(url, "https://data.eastmoney.com/");
            JsonNode root = new ObjectMapper().readTree(text);
            JsonNode list = root.path("data").path("list");

            if (list.isArray()) {
                for (JsonNode n : list) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("title", n.path("title").asText(""));
                    m.put("date", n.path("notice_date").asText(""));
                    String art = n.path("art_code").asText("");
                    m.put("url", art.isEmpty() ? "" :
                            "https://data.eastmoney.com/notices/detail/" + pure + "/" + art + ".html");
                    result.add(m);
                }
            }
        } catch (Exception e) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", String.valueOf(e.getMessage()));
            result.add(err);
        }

        return result;
    }

    /** 市场快讯（分页） */
    @GetMapping("/news")
    public List<Map<String, Object>> news(@RequestParam(defaultValue = "12") int num,
                                          @RequestParam(defaultValue = "1") int page) {
        List<Map<String, Object>> result = new ArrayList<>();

        try {
            String url = "https://feed.mix.sina.com.cn/api/roll/get"
                    + "?pageid=153&lid=2516&k=&num=" + num + "&page=" + page;

            String text = get(url, "https://finance.sina.com.cn/");
            JsonNode root = new ObjectMapper().readTree(text);
            JsonNode list = root.path("result").path("data");

            SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm");

            if (list.isArray()) {
                for (JsonNode n : list) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("title", n.path("title").asText(""));
                    m.put("url", n.path("url").asText(""));
                    m.put("intro", n.path("intro").asText(""));
                    m.put("media", n.path("media_name").asText(""));

                    String img = n.path("img").asText("");
                    if (img.isEmpty()) {
                        JsonNode images = n.path("images");
                        if (images.isArray() && images.size() > 0) {
                            img = images.get(0).path("u").asText("");
                        }
                    }
                    m.put("image", img);

                    String ct = n.path("ctime").asText("0");
                    try {
                        m.put("time", sdf.format(new Date(Long.parseLong(ct) * 1000L)));
                    } catch (Exception ignore) {
                        m.put("time", "");
                    }

                    result.add(m);
                }
            }
        } catch (Exception e) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", String.valueOf(e.getMessage()));
            result.add(err);
        }

        return result;
    }

    private String get(String url, String referer) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", UA)
                .header("Referer", referer)
                .header("Accept", "application/json,text/plain,*/*")
                .build();

        HttpResponse<byte[]> response =
                client.send(request, HttpResponse.BodyHandlers.ofByteArray());

        return new String(response.body(), "UTF-8");
    }
}