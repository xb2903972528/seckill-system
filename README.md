# seckill-system

> 基于 Spring Boot + Redis + RabbitMQ 的高并发秒杀系统 —— 一个能扛住瞬时流量的 Java 后端实战项目

![status](https://img.shields.io/badge/status-开发中-yellow)
![java](https://img.shields.io/badge/Java-17-blue)
![springboot](https://img.shields.io/badge/SpringBoot-3.x-green)
![license](https://img.shields.io/badge/license-MIT-lightgrey)

---

## 📖 项目简介

本项目是一个面向高并发场景的秒杀（限时抢购）系统，用于学习和实践 Java 后端在**瞬时高流量**下的核心技术方案。

项目重点解决秒杀场景下的三个经典问题：

- **超卖**：Redis 原子扣减 + 数据库兜底，保证库存绝不为负
- **高并发压垮数据库**：RabbitMQ 异步下单，把同步写库变成异步削峰
- **恶意刷单 / 流量洪峰**：令牌桶限流 + 用户维度防刷

> ⚠️ 本项目为个人学习项目，用于求职作品展示，非生产级系统。

---

## 🛠 技术栈

| 分类 | 技术 | 说明 |
| --- | --- | --- |
| 语言 | Java 17（编译目标） | 运行在 JDK 25 LTS 上 |
| 框架 | Spring Boot 3.5.16 | Web、自动装配、统一异常处理 |
| ORM | MyBatis-Plus | 简化 CRUD |
| 数据库 | MySQL 8.0 | 商品、库存、订单持久化 |
| 缓存 | Redis 7 | 库存预热、原子扣减、分布式锁、限流 |
| 消息队列 | RabbitMQ 3.x | 异步下单、削峰 |
| 反向代理 | Nginx | 静态资源、反向代理、限流 |
| 容器化 | Docker + Docker Compose | 一键启动依赖环境 |
| 压测 | JMeter | 接口性能测试 |
| 构建 | Maven 3.9 | 依赖管理 |

---

## ✨ 核心功能

| # | 功能 | 说明 | 状态 |
| --- | --- | --- | --- |
| 1 | 登录鉴权 | 用户名密码登录，JWT 无状态鉴权，拦截器校验 | ⬜ 未开始 |
| 2 | 商品列表 | 商品分页查询、秒杀活动列表、活动状态（未开始/进行中/已结束） | ⬜ 未开始 |
| 3 | 秒杀下单 | Redis 预扣库存 + Lua 原子脚本 + MQ 异步落库 | ⬜ 未开始 |
| 4 | 订单查询 | 根据订单号查询秒杀结果（排队中 / 成功 / 失败） | ⬜ 未开始 |
| 5 | 后台管理 | 秒杀活动创建、商品上下架、库存设置 | ⬜ 未开始 |

---

## 🔥 技术亮点

### 1. Redis + Lua 原子扣减，解决超卖

**问题**：`查库存 → 判断 > 0 → 扣减` 三步不是原子的，并发下多个请求可能同时判断成功，导致超卖。

**方案**：
- 活动开始前把库存预热到 Redis（`seckill:stock:{id}`）
- 用一段 Lua 脚本在 Redis 单线程内**原子执行**「判断库存 → 扣减 → 记录用户」，杜绝并发穿插
- 数据库层再用 `UPDATE ... SET stock = stock - 1 WHERE id = ? AND stock > 0` 兜底，双重保险
- 同一用户用 `SET` 记录已购标记，配合数据库唯一索引 `(user_id, seckill_id)` 防重复下单

**效果**：50 个并发请求抢 9 件剩余库存，成功 9 单、库存不足 41 单，最终 Redis 与数据库库存均归零且未出现负数；订单表 10 条记录对应 10 个不同用户，**无超卖、无重复下单**。

### 2. RabbitMQ 异步下单，削峰填谷

**问题**：秒杀瞬间上万请求同时写 MySQL，数据库连接池直接打满，接口大面积超时。

**方案**：
- 秒杀接口只做两件事：**Redis 预扣库存 + 发送 MQ 消息**，然后立即返回「排队中」
- 消费者以固定速率消费消息，慢慢写订单表，把瞬时流量摊平
- 前端轮询订单查询接口获取最终结果
- 消费端做**幂等**（订单号唯一索引 + 状态机），防止消息重复消费导致重复下单

**效果**：秒杀接口实测 **50 ms 返回**（同步写库时需等待数据库），订单由消费者按 `prefetch=1` 匀速落库。20 并发抢 10 件库存：入队 10 单、库存不足 10 单，最终订单表 10 条对应 10 个不同用户，**无超卖、无重复**。

### 3. 令牌桶限流 + 用户维度防刷（规划中，当前未实现）

> ⚠️ 本模块为后续规划，**当前代码尚未实现**，仅作方案记录。

**问题**：脚本刷单、同一用户高频请求，正常用户抢不到。

**方案**：
- **接口维度**：Guava `RateLimiter` 或 Redis + Lua 实现令牌桶，超出速率的请求直接快速失败
- **用户维度**：同一用户 N 秒内只允许 1 次请求，Redis `SETNX + EXPIRE` 实现
- **Nginx 层**：`limit_req` 做第一道粗粒度限流
- 可选增强：秒杀前增加图形验证码 / 答题，拉高机器人的成本

**效果**：恶意请求在网关层即被拦截，正常用户成功率显著提升。

---

## 🏗 系统架构

```
                    ┌──────────────┐
   浏览器 / JMeter ─▶│    Nginx     │  静态资源 + 反向代理 + 限流
                    └──────┬───────┘
                           │
                    ┌──────▼───────┐
                    │ Spring Boot  │  用户 / 商品 / 秒杀 / 订单
                    └──┬────┬────┬─┘
                       │    │    │
            ┌──────────┘    │    └──────────┐
            ▼               ▼               ▼
      ┌───────────┐   ┌───────────┐   ┌───────────┐
      │   Redis   │   │ RabbitMQ  │   │   MySQL   │
      │ 库存 / 缓存│   │  异步下单  │   │  持久化    │
      └───────────┘   └───────────┘   └───────────┘
```

**秒杀请求链路**：

```
用户请求 → Nginx 限流 → Spring Boot 拦截器（登录校验）
        → Redis 用户防重（SETNX）
        → Redis Lua 原子扣库存
        → 发送 MQ 消息 → 立即返回「排队中」
        → 消费者：落订单表 → 更新数据库库存
        → 前端轮询订单状态
```

---

## 🗄 数据库设计

| 表名 | 说明 | 关键字段 |
| --- | --- | --- |
| `t_user` | 用户表 | id, username, password(BCrypt), phone, create_time |
| `t_product` | 商品表 | id, name, price, stock, img, status |
| `t_seckill_product` | 秒杀活动表 | id, product_id, seckill_price, stock, start_time, end_time |
| `t_seckill_order` | 秒杀订单表 | id, order_no, user_id, seckill_id, status, create_time |
| `t_order` | 订单表 | id, order_no, user_id, product_id, amount, status |

**关键索引**：

- `t_seckill_order` 唯一索引 `uk_user_seckill (user_id, seckill_id)` —— 数据库层兜底防重复下单
- `t_seckill_order` 唯一索引 `uk_order_no (order_no)` —— 保证消费幂等
- `t_seckill_product` 索引 `idx_time (start_time, end_time)` —— 活动列表查询

---

## 🔌 核心接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/user/register` | 注册（BCrypt 加密存储密码） |
| POST | `/api/user/login` | 登录，返回 JWT |
| GET | `/api/user/me` | 当前登录用户（需 token） |
| GET | `/api/product/list` | 商品列表 |
| GET | `/api/product/page` | 商品分页 |
| GET | `/api/product/search` | 商品多条件查询 |
| POST | `/api/seckill/preload/{id}` | **库存预热**（需 token） |
| GET | `/api/seckill/stock/{id}` | 查询剩余库存（需 token） |
| POST | `/api/seckill/{id}` | **执行秒杀**（需 token，异步下单，立即返回） |
| GET | `/api/seckill/result/{id}` | 查询秒杀结果（需 token，前端轮询） |

**鉴权方式**：请求头 `Authorization: Bearer <token>`。未带 token 或 token 非法统一返回 `{"code":401,...}`。

统一返回结构：

```json
{
  "code": 200,
  "msg": "success",
  "data": {}
}
```

---

## 📁 项目结构

```
seckill-system
├── src/main/java/com/example/seckill
│   ├── SeckillApplication.java
│   ├── controller/          # 接口层
│   ├── service/             # 业务层
│   │   └── impl/
│   ├── mapper/              # 数据访问层
│   ├── entity/              # 数据库实体
│   ├── dto/                 # 请求/响应对象
│   ├── config/              # Redis / RabbitMQ / Web 配置
│   ├── common/              # 统一返回、异常、常量、工具类
│   └── mq/                  # 消息生产者与消费者
├── src/main/resources
│   ├── mapper/              # MyBatis XML
│   ├── lua/                 # 秒杀 Lua 脚本
│   └── application.yml
├── sql/                     # 建表脚本
├── docker-compose.yml       # Redis / MySQL / RabbitMQ 一键启动
└── README.md
```

---

## 🚀 本地运行

### 环境要求

| 组件 | 版本 |
| --- | --- |
| JDK | 25（LTS，运行时） |
| 编译目标 | Java 17（`<java.version>17</java.version>`） |
| Maven | 3.9.16 |
| Spring Boot | 3.5.16 |
| Lombok | 1.18.48 |

> ⚠️ JDK 23 之后 javac 不再隐式运行注解处理器，Lombok 必须在 `maven-compiler-plugin` 里显式配置 `<proc>full</proc>` 和 `annotationProcessorPaths`，否则会报 `setId/getId 找不到符号`。

### 启动方式

**方式一**：双击项目根目录的 `启动.cmd`

**方式二**：命令行

```bash
mvn spring-boot:run
```

### 启动后验证

| 接口 | 地址 | 期望 |
| --- | --- | --- |
| 健康检查 | http://localhost:8080/hello | 返回 `{"code":200,"msg":"ok",...}` |
| Lombok 验证 | http://localhost:8080/lombok | 返回带 `id`、`username` 的 JSON |

### 方式三：Docker Compose（一键起 MySQL + Redis + RabbitMQ + 应用）

```bash
mvn clean package -DskipTests
docker-compose up -d
```

> 需要本机已安装 Docker Desktop。
> 当前开发机为 Windows 11 家庭版且未启用 WSL2，**本机尚未验证**，该方式用于云服务器部署。

---

## 📊 压测结果

> 说明：使用 PowerShell 并发请求 + 直接核对 MySQL / Redis 数据，非 JMeter。

| 场景 | 并发请求 | 初始库存 | 成功 | 库存不足 | 最终库存 | 是否超卖 |
| --- | --- | --- | --- | --- | --- | --- |
| Redis + Lua（同步写库版） | 50 | 9 | 9 | 41 | 0 | 否 |
| Redis + Lua + RabbitMQ（异步版） | 20 | 10 | 10 | 10 | 0 | 否 |

- 异步下单接口实测耗时：**50 ms**（不含消费者落库时间）
- 两次压测后，订单表记录数均等于成功数，去重用户数等于订单数，**无重复下单**

---

## 📅 开发进度

- [x] 项目立项，完成 README
- [x] 环境搭建（JDK 25 / Maven 3.9.16 / MySQL 8.0.28 / Git）
- [x] 数据库建表（5 张表）
- [x] 统一返回结构 + 全局异常处理
- [x] 商品列表 / 分页 / 多条件查询（MyBatis-Plus）
- [x] Redis / RabbitMQ 环境
- [x] 用户登录 + JWT 鉴权
- [ ] 秒杀活动列表
- [x] **Redis 库存预热 + Lua 原子扣减**
- [x] **RabbitMQ 异步下单 + 消费幂等**
- [ ] 令牌桶限流 + 用户防刷（规划中）
- [ ] 订单查询
- [ ] 后台管理
- [ ] Docker 部署到云服务器
- [ ] JMeter 压测并回填数据
- [ ] 完善 README

---

## 👤 作者

- **姓名**：徐博
- **学校 / 专业**：扬州大学 · 软件工程（本科，2028 届）
- **求职意向**：Java 后端开发实习生（可实习时间 2027.01 – 2027.03）
- **邮箱**：2921191556@qq.com
- **GitHub**：[@xb2903972528](https://github.com/xb2903972528)
- **项目仓库**：[seckill-system](https://github.com/xb2903972528/seckill-system)

---

<!--
简历 / 求职描述可参考：
基于 Spring Boot + Redis + RabbitMQ 实现高并发秒杀系统：
- 使用 Redis + Lua 脚本原子扣减库存，配合数据库 stock > 0 条件更新兜底，50 并发压测零超卖；
- 通过 RabbitMQ 异步下单削峰，接口 50ms 返回，20 并发压测零重复下单；
- 基于 JWT 实现登录鉴权，userId 由 token 解析，避免越权下单。
-->
