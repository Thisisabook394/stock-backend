package com.stock.controller;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ArticleController {

    private static final String UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    @GetMapping("/article")
    public Map<String, Object> article(@RequestParam String url) {
        Map<String, Object> m = new HashMap<>();

        try {
            Document doc = Jsoup.connect(url)
                    .userAgent(UA)
                    .timeout(8000)
                    .ignoreHttpErrors(true)
                    .get();

            Element body = doc.selectFirst("#artibody, #article, .article-content, .article, .content");
            if (body == null) body = doc.body();

            if (body != null) {
                body.select("script, style, iframe, blockquote").remove();
            }

            List<String> ps = new ArrayList<>();
            if (body != null) {
                for (Element p : body.select("p")) {
                    String t = p.text().trim();
                    if (t.length() >= 8) ps.add(t);
                }
            }

            m.put("ok", true);
            m.put("title", doc.title());
            m.put("paragraphs", ps);
        } catch (Exception e) {
            m.put("ok", false);
            m.put("error", String.valueOf(e.getMessage()));
        }

        return m;
    }
}