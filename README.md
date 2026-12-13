# 持仓 · Holding Book

> 记下每一笔，看清每一分。

个人持仓记账工具。手工录入买卖与分红送股，自动推算持仓成本与盈亏，附带行情、资讯与收益分析。

单页前端（Vue 3 全局版，无构建步骤）+ Spring Boot 后端，本地一条命令即可运行。

---

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 17、Spring Boot 3.4.1 |
| 持久层 | MyBatis（注解 SQL） |
| 数据库 | MySQL 8 |
| 构建 | Maven |
| 前端 | 原生 HTML + Vue 3（global build），无 Node、无打包 |
| 图表 | Canvas 2D 手绘 |
| 抓取 | Java HttpClient + jsoup |

---

## 快速开始

### 1. 建库

```sql
CREATE DATABASE stock DEFAULT CHARSET utf8mb4;
USE stock;

CREATE TABLE app_user (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  username   VARCHAR(50)  NOT NULL,
  password   VARCHAR(100) NOT NULL,
  created_at DATETIME     NOT NULL,
  token      VARCHAR(64),
  UNIQUE KEY uk_username (username)
);

CREATE TABLE holding (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id  BIGINT       NOT NULL DEFAULT 1,
  code     VARCHAR(16)  NOT NULL,
  name     VARCHAR(32)  NOT NULL,
  shares   INT          NOT NULL DEFAULT 0,
  cost     DECIMAL(12,3) NOT NULL DEFAULT 0,
  realized DECIMAL(12,2) NOT NULL DEFAULT 0,
  UNIQUE KEY uk_holding_user_code (user_id, code)
);

CREATE TABLE trade_record (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT       NOT NULL DEFAULT 1,
  code       VARCHAR(16)  NOT NULL,
  name       VARCHAR(32)  NOT NULL,
  type       VARCHAR(20)  NOT NULL,
  trade_date DATE,
  price      DECIMAL(12,3) NOT NULL DEFAULT 0,
  shares     INT          NOT NULL DEFAULT 0,
  fee        DECIMAL(10,2) NOT NULL DEFAULT 0,
  note       VARCHAR(255)
);

CREATE TABLE watch (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT      NOT NULL DEFAULT 1,
  code    VARCHAR(16) NOT NULL,
  name    VARCHAR(32) NOT NULL,
  UNIQUE KEY uk_watch_user_code (user_id, code)
);

CREATE TABLE nav_snapshot (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT        NOT NULL,
  snap_date    DATE          NOT NULL,
  market_value DECIMAL(14,2) DEFAULT 0,
  cost_value   DECIMAL(14,2) DEFAULT 0,
  UNIQUE KEY uk_nav_user_date (user_id, snap_date)
);
```

### 2. 改配置

`src/main/resources/application.yml` 里的数据库账号密码：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/stock?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: root
    password: 你的密码
```

**注意**：`mybatis.configuration.map-underscore-to-camel-case: true` 必须保留，
否则 `trade_date`、`snap_date` 这类字段会映射成 `null`。

### 3. 启动

```bash
mvn spring-boot:run
```

打开 <http://localhost:8081>，先注册账号。

**改了 `static/` 下的前端文件必须重启后端**——Spring Boot 只在启动时把资源复制到 `target/classes`。

---

## 项目结构

四层，业务逻辑不写在 Controller 里。

```
com.stock
├── StockApplication
├── config
│   ├── AuthInterceptor      校验 X-Token，写入 userId 请求属性
│   └── WebConfig            注册拦截器，/api/auth/** 放行
├── controller               只负责收参数、调 service、返回结果
│   ├── AuthController       /api/auth/**
│   ├── HoldingController    /api/holdings
│   ├── TradeController      /api/trades
│   ├── WatchController      /api/watches
│   ├── MarketController     /api/indices /detail /kline /minute
│   ├── NavController        /api/nav/**
│   ├── NewsController       /api/news /announcements
│   ├── ArticleController    /api/article
│   └── SearchController     /api/search
├── service                  全部业务逻辑
│   ├── AuthService          注册、登录、token
│   ├── HoldingService       持仓查询、流水重算
│   ├── TradeService         增删改流水
│   ├── WatchService         自选
│   ├── QuoteService         行情抓取、搜索联想
│   └── NavService           净值快照、历史曲线
├── mapper                   纯 SQL
└── entity                   表映射
```

---

## 接口

除 `/api/auth/**` 外，所有接口都需要请求头 `X-Token`。

### 账号

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 注册，body: `{username, password}` |
| POST | `/api/auth/login` | 登录，返回 `{ok, username, token}` |

### 账本

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/holdings` | 持仓 + 实时行情 + 盈亏 |
| GET | `/api/trades` | 流水列表 |
| POST | `/api/trades` | 记一笔 |
| PUT | `/api/trades` | 修改一笔 |
| DELETE | `/api/trades/{id}` | 删除一笔（删后自动重算持仓） |
| GET | `/api/watches` | 自选 + 行情 |
| POST | `/api/watches` | 添加自选 |
| DELETE | `/api/watches/{id}` | 移除自选 |

### 行情

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/indices` | 四大指数 |
| GET | `/api/detail?code=` | 个股详情、五档 |
| GET | `/api/kline?code=&days=` | 日 K |
| GET | `/api/minute?code=` | 分时 |
| GET | `/api/search?q=` | 代码 / 名称 / 拼音联想 |

### 分析

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/nav/snapshot` | 记录今天的净值 |
| GET | `/api/nav/history` | 历史净值与每日盈亏 |

### 资讯

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/news?num=&page=` | 财经快讯 |
| GET | `/api/announcements?code=` | 个股公告 |
| GET | `/api/article?url=` | 抓取正文段落 |

---

## 交易模型

持仓不是手工维护的，**由流水重算得出**。每次增删改流水都会触发全量重放：

```
按 trade_date、id 升序逐笔处理：

BUY       新成本 = (原成本 × 原股数 + 成交额 + 费用) ÷ 新股数
SELL      已实现 += (卖出价 − 持仓成本) × 股数 − 费用；股数减少，每股成本不变
DIVIDEND  已实现 += 每股派息 × 股数 − 费用；股数与成本不变
SPLIT     股数增加，总成本不变（每股成本自动摊薄）
```

股数归零的股票不会保留在 `holding` 表里。

---

## 功能

**账号**：注册登录、BCrypt 加密、token 鉴权、数据按用户隔离

**账本**：买入 / 卖出 / 分红 / 送股、流水编辑删除、CSV 导出

**行情**：K 线、分时、五档盘口、报价、公司公告

**分析**：总资产、收益曲线、盈亏日历、持仓集中度、盈亏贡献、模拟计算

**自选**：添加移除、实时涨跌

**资讯**：财经快讯、站内阅读正文、刷新 / 换一批、收藏

**界面**：四套主题、三档字号、自定义背景图、代码联想、数量快捷键、响应式

---

## 已知限制

- 登录 token 存在数据库，退出登录不会作废（缺少 logout 接口）
- 净值快照需要每天打开一次首页才会记录
- 资讯正文靠抓取，部分站点可能拿不到
- 没有价格提醒、多账户、分红除权自动识别

---

## 数据来源

行情与资讯来自公开接口（腾讯行情、新浪财经、东方财富公告），仅供个人参考，不构成投资建议。

---

## 免责声明

本项目仅用于个人记账与学习，不提供任何投资建议、不代客理财、不接入交易通道。
