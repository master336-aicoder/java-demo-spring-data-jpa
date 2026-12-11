# Java Demo: Spring Data JPA 深度实战

一个覆盖 Spring Data JPA 主流使用方式的可运行示例工程，并新增 **JdbcTemplate 对照实现**用于对比选型，在 **MySQL / H2 / Apache Derby** 三种数据库上完成真实验证（30 个集成测试全部通过）。

## 技术栈

| 组件 | 版本 |
| --- | --- |
| JDK | 1.8.0_131 |
| Spring Boot | 2.7.18 |
| Spring Data JPA | 2.7.x（Boot BOM 托管） |
| Hibernate | 5.6.x |
| MySQL Connector/J | 8.0.33 |
| H2 | Boot BOM 托管（内存） |
| Apache Derby | 10.14.2.0（内存） |
| Maven | 3.6.3 |

## 覆盖的 JPA 使用方式

1. 实体关系映射：`@OneToMany` / `@ManyToOne`、级联保存、`orphanRemoval`
2. 主键生成：`GenerationType.IDENTITY`（三库兼容）
3. 审计字段：`@CreatedDate` / `@LastModifiedDate` + `@EnableJpaAuditing`
4. 乐观锁：`@Version`
5. 基础 CRUD：`JpaRepository.save/findById/deleteById`
6. 方法名派生查询：`findByUsername`、`findByAgeBetween`、`countByStatus`
7. JPQL：`@Query("select u from User ...")`
8. 原生 SQL：`@Query(nativeQuery = true)`
9. 修改型查询：`@Modifying` + 事务
10. 接口投影：只查询部分字段
11. 动态查询：`JpaSpecificationExecutor` + `Specification`
12. 分页排序：`Pageable` + `Page`
13. `JOIN FETCH` 解决 N+1
14. 事务控制与回滚
15. `@Enumerated(EnumType.STRING)` 枚举映射
16. `open-in-view: false` 关闭会话视图反模式
17. **JdbcTemplate 对照实现**：同功能手写 SQL 版，覆盖主键回填、RowMapper、批量插入/更新、方言分页
18. **JPA vs JdbcTemplate 对比接口**：`/api/compare/*` 直观展示结果一致性与行为差异
19. **注解全解手册**：博客第九章系统讲解工程用到的全部 38 个注解（作用/属性/用法/坑），含派生查询关键字表、事务传播行为表、跨库避坑守则

## 三种数据库 profile

| Profile | 数据库 | 端口 | 说明 |
| --- | --- | --- | --- |
| `mysql` | MySQL 8.0.35 | 8081 | 需先建库 `spring_data_jpa_demo` |
| `h2` | H2 内存库 | 8082 | 零配置，开箱即用 |
| `derby` | Derby 内存库 | 8083 | 零配置，方言最严格 |

## 运行

```bash
# MySQL（先建库）
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS spring_data_jpa_demo DEFAULT CHARACTER SET utf8mb4;"
mvn clean package -DskipTests
java -jar target/java-demo-spring-data-jpa-1.0.0.jar --spring.profiles.active=mysql

# H2
java -jar target/java-demo-spring-data-jpa-1.0.0.jar --spring.profiles.active=h2

# Derby
java -jar target/java-demo-spring-data-jpa-1.0.0.jar --spring.profiles.active=derby
```

## 验证

```bash
# 一次性跑三库全部 30 个集成测试
mvn test

# 单库验证
mvn test -Dtest=H2IntegrationTest
mvn test -Dtest=DerbyIntegrationTest
mvn test -Dtest=MySqlIntegrationTest

# HTTP 冒烟（MySQL profile，端口 8081）
./verify.sh
```

## 实测结论

- 三库各 10/10 测试通过，全量 30/30 通过。
- 真实 HTTP 请求验证：派生查询、JPQL、原生 SQL、接口投影、Specification、分页、分组统计均返回正确结果。
- JPA 与 JdbcTemplate 对比接口实测：`/api/compare/stats`、`/api/compare/projection`、`/api/compare/page` 结果一致；JdbcTemplate 写入的行审计字段为 null，直观体现框架能力边界。
- 跨库踩坑与 JdbcTemplate 选型对比见 `docs/spring-data-jpa-in-action.md` 第八章；全部 38 个注解的系统说明见第九章。

## 核心代码

- `entity/User.java`、`entity/Order.java` — 关系映射 / 审计 / 乐观锁
- `repository/UserRepository.java` — 派生查询 / JPQL / 原生 SQL / 投影 / @Modifying
- `service/UserService.java` — Specification / 分页 / 事务
- `support/AbstractJpaIntegrationTest.java` — 一套测试跑三库

---

# 关于作者

> 源码猿（master336）—— 一个把「踩过的坑」写成「别人脚下的路」的技术作者。

## 一句话介绍

**源码猿（master336）**，现就职于**某公司**，担任**高级技术架构师 / 产品售前专家**（腾讯云开发者社区认证）。长期深耕 Java 后端与分布式架构，近年将主要精力投向 **AI Agent、大模型私有化部署与工程化落地**，坚持用「能跑通、可复现、讲原理」的标准写每一篇文章。

## 身份与平台

| 平台 | 主页 | 身份 / 荣誉 |
| --- | --- | --- |
| CSDN 博客 | [master336.blog.csdn.net](https://master336.blog.csdn.net) | 人工智能领域**新星创作者**，原力等级 **298**，累计获赞 **461** 次、评论 **86** 条 |
| 腾讯云开发者社区 | [cloud.tencent.com/developer/user/1558800](https://cloud.tencent.com/developer/user/1558800) | 认证作者 · 某公司｜高级技术架构师、产品售前专家 |

## 技术视野

作者的写作版图横跨「从底层到应用、从传统工程到 AI 原生」的完整链路：

- **后端与架构**：Java、Spring / SpringBoot / SpringCloud、微服务架构、Maven
- **数据与存储**：MySQL、Redis、PostgreSQL、Greenplum、GaussDB、ETL 与大数据处理
- **运维与基础设施**：Linux、Nginx、操作系统、网络协议（TCP/UDP、HTTP/HTTPS、OSI 七层模型）、RabbitMQ
- **前端与客户端**：JavaScript、CSS、Vue.js、HTML、Android、微信小程序
- **AI 与智能化**：机器学习、NLP、图像处理、数据分析、AIGC
- **AI 工程化（近期主线）**：AI Agent 架构与多智能体协同、Ollama / ComfyUI 私有大模型部署、MCP 协议、Skill 资产化、大模型评测与上下文召回

## 写作风格

不同于「Hello World 式」的速食教程，作者的文章有三个鲜明特点：

1. **讲透原理** —— 不满足于告诉你「怎么做」，更在意解释「为什么这么做」；
2. **给出可落地的工程** —— 完整目录结构、核心代码、硬件选型、避坑清单，拿来就能改；
3. **有数据、有出处** —— 明确区分哪些是实测、哪些是预测、哪些不可横向比较，拒绝拍脑袋结论。

近期在腾讯云开发者社区连续产出《用 CodeArts 把一个自托管云相册真正做完》《Ollama 私有大模型部署与生态配置完全指南》《从零构建 AI Agent：一份写给工程师的深度开发指南》《一次讲透 HTTP 与 HTTPS》等长文，几乎保持日更节奏。

## 联系方式

- CSDN：[https://master336.blog.csdn.net](https://master336.blog.csdn.net)
- 腾讯云开发者社区：[https://cloud.tencent.com/developer/user/1558800](https://cloud.tencent.com/developer/user/1558800)

---

## ☕ 支持作者

看到这里，说明你已经陪我读到了文章的最后。

如果这些文字曾经帮你**少踩一个坑、少熬一个夜、少走一次弯路**，那它就是有价值的。写作这件事，靠的不只是兴趣，还有一台够用的机器、几个付费的实验环境、以及愿意花在查证与实测上的时间。

**你的每一份支持，都会变成下一篇文章里的一个真实实验、一次更深入的拆解。**

> 不用有压力 —— 一杯咖啡的钱，就足够让我开心很久。
> 当然，一个点赞、一条评论、一次转发，同样是最好的鼓励。

### 打赏渠道

<div align="center">

| 微信支付 | 支付宝 |
| :---: | :---: |
| ![微信支付二维码](images/wx.png) | ![支付宝二维码](images/zfb.jpg) |
| *推荐使用微信支付* | *支持信用卡 / 花呗付款* |

</div>

### 不打烊的支持方式

如果不方便打赏，下面这些同样珍贵：

- 👍 **点赞** —— 让更多人看到这篇内容
- ⭐ **收藏** —— 下次要用时能第一时间找到
- 💬 **评论** —— 你的问题常常是下一篇选题的起点
- 🔗 **转发** —— 把有用的东西分享给需要的朋友

感谢每一位读到这里的人。我们下篇文章见。

---

*Made with ❤️ by 源码猿（master336）*
