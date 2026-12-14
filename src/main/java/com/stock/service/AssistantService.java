package com.stock.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;

@Service
public class AssistantService {

    @Value("${assistant.api-key:}")
    private String apiKey;

    @Value("${assistant.base-url:https://api.deepseek.com}")
    private String baseUrl;

    @Value("${assistant.model:deepseek-chat}")
    private String model;

    private static final String SYSTEM_PROMPT =
            "你是个人持仓记账工具「持仓」的站内助手，帮用户弄明白怎么操作。\n" +
                    "程序结构：首页（总资产/收益曲线/指数/涨跌榜）、行情（K线/分时/五档/公告）、" +
                    "持仓（记一笔/持仓/分析/模拟计算）、自选、流水（月统计/日历/编辑删除/导出）、资讯。\n" +
                    "规则：持仓由流水重算，不能直接删；成本按加权平均；" +
                    "分红计入已实现收益，送股摊薄成本；收益曲线靠每天打开首页存快照。\n" +
                    "要求：中文，口语，先说操作步骤，不超过 100 字。不确定就直说不确定。";

    private static class Rule {
        String keys;
        String answer;
        String tab;
        String label;

        Rule(String keys, String answer) { this.keys = keys; this.answer = answer; }
        Rule(String keys, String answer, String tab, String label) {
            this.keys = keys; this.answer = answer; this.tab = tab; this.label = label;
        }
    }

    private static final List<Rule> RULES = Arrays.asList(
            new Rule("记一笔|怎么记|记账|录入|添加交易|买入怎么|新建交易|开仓",
                    "「持仓」页顶部。选类型，代码框输名称/代码/拼音，下拉里点一下，自动填现价；填数量（有 100/500/1000/全部持仓 快捷键）和费用，点底部按钮。",
                    "holding", "去记一笔"),

            new Rule("卖出|卖掉|减仓|平仓",
                    "选「卖出」，填卖出价和股数。已实现盈亏 =（卖出价 − 持仓成本）× 股数 − 费用，自动累加到「已实现」。",
                    "holding", "去卖出"),

            new Rule("分红|派息|股息|除息",
                    "选「分红」，填每股派息和持股数量，费用填 0。金额 = 派息 × 股数，直接计入已实现收益，股数和成本价不变。",
                    "holding", "去记分红"),

            new Rule("送股|转股|拆股|除权|10送",
                    "选「送股」，只填新增股数。股数增加、总成本不变，所以每股成本自动摊薄。",
                    "holding", "去记送股"),

            new Rule("编辑|修改流水|改错了|写错了|记错了",
                    "「流水」页每条右边有「编辑」，点了跳到持仓页，表单自动填好，改完点「保存修改」，持仓会自动重算。",
                    "records", "去流水页"),

            new Rule("删除流水|删记录|删掉一笔",
                    "「流水」页每条右边有「删除」，删完持仓自动重算。这是唯一能改持仓的办法。",
                    "records", "去流水页"),

            new Rule("成本|均价|加权|成本价怎么",
                    "成本是每股成本，加权平均算：新成本 =（原成本 × 原股数 + 成交额 + 费用）÷ 新股数。买卖不改已卖出部分的成本。"),

            new Rule("已实现|实现收益|落袋",
                    "已实现 = 卖出时（卖出价 − 当时成本）× 股数 − 费用，加上分红金额。和浮动盈亏是两回事，浮动的只有还没卖的部分。"),

            new Rule("删除持仓|清仓|没有删除|怎么删持仓",
                    "持仓不能直接删，它是流水算出来的。去「流水」页删掉这只股票的所有记录，持仓就消失了。",
                    "records", "去流水页"),

            new Rule("收益曲线|净值|曲线|没有线|不显示曲线|画不出",
                    "曲线读的是每天保存的净值快照，至少两天才有线。每天打开一次首页就会自动记一条，慢慢积累。",

                    "home", "去首页"),

            new Rule("日历|月历|盈亏日历|格子空",
                    "日历同样来自净值快照。某天没打开过首页，那天就是空的，不是 bug。",
                    "records", "去流水页"),

            new Rule("自选|关注|收藏股票|加自选",
                    "「自选」页输入框输名称或代码，点添加。每只右下角有「移除」。",
                    "watch", "去自选"),

            new Rule("代码|怎么输|搜索|联想|拼音|找不到股票",
                    "代码框支持三种：中文名（浦发）、数字（600000）、拼音首字母（pfyh）。输两个字符弹下拉，点一下就自动补全。"),

            new Rule("快捷键|100股|全部持仓|批量填",
                    "数量下面有 100 / 500 / 1000 / 全部持仓 四个按钮。点「全部持仓」自动填这只股票当前持股数。"),

            new Rule("模拟|试算|加仓后|回本价|情景",
                    "「持仓」页最下面。填代码取价，再填数量和成本价，能算当前盈亏、滑块调涨跌看情景盈亏、填加仓算出新成本和回本价。",
                    "holding", "去模拟计算"),

            new Rule("K线|日k|蜡烛|k 线",
                    "「行情」页搜到股票后，右栏往下就是日 K，近 60 日，带 MA5 金线。上方是分时。",
                    "market", "去行情"),

            new Rule("分时|分钟|当天走势",
                    "「行情」页图表区上半部分是当日分时，虚线是昨收。",
                    "market", "去行情"),

            new Rule("五档|盘口|买卖五档|挂单",
                    "「行情」页左栏中部，卖五到卖一、买一到买五，价格和委托量。",
                    "market", "去行情"),

            new Rule("公告|公司公告|披露",
                    "「行情」页搜到股票后，下面有「公司公告」，点标题在站内看正文。",
                    "market", "去行情"),

            new Rule("资讯|新闻|快讯|刷新|换一批",
                    "「资讯」tab 顶部有刷新和换一批，点标题进站内阅读，正文自动抓取。",
                    "news", "去资讯"),

            new Rule("收藏|收藏夹|取消收藏",
                    "资讯详情页右上角「☆收藏」，资讯页顶部切「收藏 N」查看，点星号取消。数据存本机浏览器。",
                    "news", "去资讯"),

            new Rule("主题|配色|深色|夜间|颜色",
                    "「设置」里有四套主题：宣纸、墨夜、青瓷、暮山，点了立刻生效。",
                    null, null),

            new Rule("字号|字体大小|字太小|看不清",
                    "「设置」里字号有小/中/大三档。"),

            new Rule("背景|壁纸|换图|上传图片|照片",
                    "「设置」里上传背景图，会自动压缩到 1600px 存在浏览器本地，不上传服务器。"),

            new Rule("导出|CSV|Excel|表格",
                    "「流水」页有「导出 CSV」，列是日期、代码、名称、方向、价格、数量、费用，Excel 能直接打开。",
                    "records", "去流水页"),

            new Rule("数据|存哪|数据库|备份|丢不丢",
                    "存在本地 MySQL 的 stock 库，五张表。关浏览器不丢，硬盘坏了会丢，建议定期 mysqldump。"),

            new Rule("账号|注册|登录|多用户|隔离|别人看到",
                    "账号之间数据完全隔离，各自只看到自己的持仓和流水。token 存在浏览器 localStorage。"),

            new Rule("退出|登出|切换账号",
                    "左上角或侧边栏底部点「用户名 · 退出」。"),

            new Rule("行情来源|数据源|准不准|延迟",
                    "行情来自腾讯公开接口，快讯来自新浪，公告来自东方财富。都是公开接口，可能延迟或临时不可用。"),

            new Rule("不生效|没变化|改了没用|白改|刷新没用",
                    "改了 static 下的前端文件必须重启后端。Spring Boot 只在启动时把资源复制到 target/classes，然后浏览器 Ctrl+F5。"),

            new Rule("券商|对不上|不一致|为什么不一样",
                    "差异通常来自三处：1) 分红你按计入收益、券商可能摊薄成本；2) 你漏记送股/除权；3) 手续费分项。以券商为准。"),

            new Rule("卖多了|超过持仓|负数|消失了",
                    "目前没有数量校验，卖出超过持仓会让这只股票从列表消失，且不报错。记之前先看一眼持股数。"),

            new Rule("月统计|本月|这个月",
                    "「流水」页顶部有本月统计：买了几笔、卖了几笔、各多少金额。",
                    "records", "去流水页"),

            new Rule("涨跌榜|今天涨|涨最多|跌最多",
                    "首页「今日涨跌」自动从持仓和自选里挑出今天涨幅前三、跌幅前三。",
                    "home", "去首页"),

            new Rule("总资产|总盈亏|今日盈亏|首页",
                    "首页顶部大字是总资产，下面一行是今日盈亏和累计盈亏（含收益率）。",
                    "home", "去首页"),

            new Rule("怎么用|教程|第一次|新手|入门",
                    "三步上手：1) 持仓页记一笔（输代码、填数量）；2) 流水页能看到记录，可改可删；3) 首页看总资产和曲线。日常用就这三块。",
                    "holding", "去记一笔"),

            new Rule("建议|推荐|买什么|能赚钱|靠谱吗|投资",
                    "这个工具只记账和查行情，不提供买卖建议，也不接交易通道。"),

            new Rule("手机|移动端|app|小程序",
                    "本身就是网页，手机上用浏览器打开同一个地址就能用，布局会自动变窄。"),

            new Rule("密码|改密码|忘记密码",
                    "目前没有改密码功能。忘了就在数据库里删掉这个账号重新注册，或者直接改 app_user 表。")
    );

    public Map<String, Object> answer(String question) {
        Map<String, Object> resp = new HashMap<>();
        String q = question == null ? "" : question.trim();

        if (q.isEmpty()) {
            resp.put("answer", "你想问什么？");
            resp.put("source", "local");
            return resp;
        }

        if (apiKey != null && !apiKey.isBlank()) {
            String a = askLlm(q);
            if (a != null && !a.isBlank()) {
                resp.put("answer", a);
                resp.put("source", "llm");
                return resp;
            }
        }

        Rule best = null;
        int bestScore = 0;

        for (Rule r : RULES) {
            int score = 0;
            for (String k : r.keys.split("\\|")) {
                if (q.contains(k)) {
                    score += k.length() * 2 + 1;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = r;
            }
        }

        resp.put("source", "local");

        if (best == null) {
            resp.put("answer",
                    "这个我还答不上来。可以问我：怎么记一笔、分红怎么填、成本怎么算、"
                            + "收益曲线为什么不显示、持仓为什么不能删、数据存在哪。");
            return resp;
        }

        resp.put("answer", best.answer);
        if (best.tab != null) {
            resp.put("tab", best.tab);
            resp.put("label", best.label);
        }
        return resp;
    }

    private String askLlm(String q) {
        try {
            String body = new ObjectMapper().writeValueAsString(Map.of(
                    "model", model,
                    "temperature", 0.3,
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content", q)
                    )
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<byte[]> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofByteArray());

            JsonNode root = new ObjectMapper().readTree(new String(response.body(), "UTF-8"));
            JsonNode content = root.path("choices").path(0).path("message").path("content");

            return content.isMissingNode() ? null : content.asText();
        } catch (Exception e) {
            return null;
        }
    }
}