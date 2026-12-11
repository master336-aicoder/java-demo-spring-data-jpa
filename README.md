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
