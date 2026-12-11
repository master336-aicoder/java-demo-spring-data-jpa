package com.example.jpademo.support;

import com.example.jpademo.entity.Order;
import com.example.jpademo.entity.Status;
import com.example.jpademo.entity.User;
import com.example.jpademo.repository.OrderRepository;
import com.example.jpademo.repository.UserJdbcRepository;
import com.example.jpademo.repository.UserRepository;
import com.example.jpademo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.data.domain.Page;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 所有 JPA 使用方式的集成测试基类。
 * 三个 profile 子类（mysql / h2 / derby）继承本类，一次验证三套数据库。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractJpaIntegrationTest {

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected OrderRepository orderRepository;

    @Autowired
    protected UserService userService;

    @Autowired
    protected UserJdbcRepository userJdbcRepository;

    @Autowired
    protected TestRestTemplate restTemplate;

    @LocalServerPort
    protected int port;

    @BeforeEach
    void cleanUp() {
        orderRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void testCrudAndAuditing() {
        User saved = userService.createUser("alice", 28, Status.ACTIVE);
        assertNotNull(saved.getId(), "主键应由数据库生成");
        assertEquals(28, saved.getAge());
        assertEquals(Status.ACTIVE, saved.getStatus());
        assertNotNull(saved.getCreatedAt(), "@CreatedDate 应自动填充");
        assertNotNull(saved.getUpdatedAt(), "@LastModifiedDate 应自动填充");

        User found = userRepository.findById(saved.getId()).orElseThrow(AssertionError::new);
        assertEquals("alice", found.getUsername());

        found.setAge(29);
        userRepository.saveAndFlush(found);
        assertEquals(29, userRepository.findById(saved.getId()).orElseThrow(AssertionError::new).getAge());

        assertTrue(userRepository.existsByUsername("alice"));
        assertEquals(1, userRepository.countByStatus(Status.ACTIVE));

        userRepository.deleteById(saved.getId());
        assertFalse(userRepository.existsByUsername("alice"));
    }

    @Test
    void testDerivedQueries() {
        userService.createUser("bob", 22, Status.ACTIVE);
        userService.createUser("carol", 35, Status.INACTIVE);
        userService.createUser("dave", 41, Status.ACTIVE);

        assertTrue(userRepository.findByUsername("bob").isPresent());
        assertEquals(2, userRepository.findByAgeBetween(20, 40).size());
        List<User> active = userRepository.findByStatusOrderByCreatedAtDesc(Status.ACTIVE);
        assertEquals(2, active.size());
        assertEquals(2, userRepository.countGroupByStatus().size(), "状态分组应有 ACTIVE/INACTIVE 两组");
    }

    @Test
    void testJpqlAndProjection() {
        userService.createUser("eve", 18, Status.ACTIVE);
        userService.createUser("frank", 33, Status.ACTIVE);
        userService.createUser("grace", 45, Status.INACTIVE);

        List<User> jpql = userRepository.findByAgeGreaterThanEqual(30);
        assertEquals(2, jpql.size());

        List<UserRepository.UserSummary> summaries = userRepository.findSummariesByStatus(Status.ACTIVE);
        assertEquals(2, summaries.size());
        assertNotNull(summaries.get(0).getUsername());
        assertNotNull(summaries.get(0).getAge());

        assertEquals(3, userRepository.countGroupByStatus().stream().mapToLong(r -> ((Number) r[1]).longValue()).sum());
    }

    @Test
    void testNativeQuery() {
        userService.createUser("native_alice", 25, Status.ACTIVE);
        userService.createUser("native_bob", 26, Status.ACTIVE);
        userService.createUser("other", 27, Status.ACTIVE);

        List<User> result = userRepository.searchByUsernameNative("%native%");
        assertEquals(2, result.size(), "原生 SQL LIKE 查询应在三种数据库上一致");
    }

    @Test
    void testSpecificationAndPagination() {
        userService.createUser("spec_a", 20, Status.ACTIVE);
        userService.createUser("spec_b", 30, Status.ACTIVE);
        userService.createUser("spec_c", 40, Status.INACTIVE);

        List<User> dynamic = userService.dynamicQuery("spec", 25, Status.ACTIVE);
        assertEquals(1, dynamic.size());
        assertEquals("spec_b", dynamic.get(0).getUsername());

        Page<User> page0 = userService.pageQuery(0, 2, null);
        assertEquals(2, page0.getContent().size());
        assertEquals(3, page0.getTotalElements());
        assertTrue(page0.hasNext());

        Page<User> page1 = userService.pageQuery(1, 2, null);
        assertEquals(1, page1.getContent().size());

        Page<User> activePage = userService.pageQuery(0, 10, Status.ACTIVE);
        assertEquals(2, activePage.getTotalElements());
    }

    @Test
    void testRelationshipCascade() {
        User user = userService.createUserWithOrder("order_owner", 30, "ORDER-001", new BigDecimal("99.90"));
        assertNotNull(user.getId());
        assertEquals(1, user.getOrders().size(), "级联保存应同时持久化订单");

        List<Order> orders = userService.findOrdersByUsername("order_owner");
        assertEquals(1, orders.size());
        assertEquals("ORDER-001", orders.get(0).getOrderNo());
        assertEquals(0, new BigDecimal("99.90").compareTo(orders.get(0).getAmount()));

        List<Order> fetched = orderRepository.findByAmountGreaterThanWithUser(new BigDecimal("50"));
        assertEquals(1, fetched.size());
        assertNotNull(fetched.get(0).getUser(), "JOIN FETCH 应加载关联用户");
    }

    @Test
    void testModifyingQueryAndTransactionRollback() {
        userService.createUser("young", 15, Status.ACTIVE);
        userService.createUser("old", 50, Status.ACTIVE);

        int updated = userService.batchUpdateStatusByAge(Status.INACTIVE, 18);
        assertEquals(1, updated, "@Modifying 批量更新只影响符合条件的行");
        assertEquals(Status.INACTIVE, userRepository.findByUsername("young").orElseThrow(AssertionError::new).getStatus());

        long before = userRepository.count();
        assertThrows(IllegalStateException.class, () -> userService.createThenFail("rollback_user"));
        assertEquals(before, userRepository.count(), "事务回滚后数据不应增加");
        assertFalse(userRepository.existsByUsername("rollback_user"));
    }

    @Test
    void testOptimisticLocking() {
        User saved = userService.createUser("lock_user", 30, Status.ACTIVE);
        Long id = saved.getId();

        // 两个独立加载的实体持有相同版本号，模拟并发场景
        User first = userRepository.findById(id).orElseThrow(AssertionError::new);
        userService.detachAll();
        User second = userRepository.findById(id).orElseThrow(AssertionError::new);

        first.setAge(31);
        userRepository.saveAndFlush(first);

        second.setAge(32);
        assertThrows(ObjectOptimisticLockingFailureException.class,
                () -> userRepository.saveAndFlush(second),
                "@Version 乐观锁应拒绝过期版本的更新");
    }

    @Test
    void testJpaVsJdbcTemplate() {
        // 同一张表：JPA 写入（审计字段自动填充） vs JdbcTemplate 写入（手动维护）
        User jpaUser = userService.createUser("jpa_user", 30, Status.ACTIVE);
        Long jdbcId = userJdbcRepository.insert("jdbc_user", 28, Status.ACTIVE);
        assertNotNull(jdbcId, "JdbcTemplate 插入应返回生成主键");
        assertNotNull(jpaUser.getCreatedAt());

        // 等价查询：结果应一致
        List<User> jpaList = userRepository.findByAgeBetween(20, 40);
        List<User> jdbcList = userJdbcRepository.findByAgeBetween(20, 40);
        assertEquals(jpaList.size(), jdbcList.size(), "两种实现查询同一条件结果数应相同");
        assertEquals(2, jdbcList.size());

        // LIKE 查询
        assertEquals(1, userJdbcRepository.searchByUsername("%jpa%").size());

        // 分组统计
        Map<String, Long> stats = userJdbcRepository.countGroupByStatus();
        assertEquals(2L, stats.get("ACTIVE"));

        // 投影：JPA 接口投影 vs JdbcTemplate Map 投影
        List<UserRepository.UserSummary> jpaSummary = userRepository.findSummariesByStatus(Status.ACTIVE);
        List<Map<String, Object>> jdbcSummary = userJdbcRepository.findSummariesByStatus(Status.ACTIVE);
        assertEquals(jpaSummary.size(), jdbcSummary.size());

        // 分页：JPA Pageable 自动方言翻译 vs JdbcTemplate 手写方言 SQL
        assertEquals(2, userJdbcRepository.findPage(0, 2).size());

        // JdbcTemplate 强项：批量写入 + 批量更新
        int[] batch = userJdbcRepository.batchInsert(java.util.Arrays.asList(
                UserJdbcRepository.user("batch_1", 20, Status.INACTIVE),
                UserJdbcRepository.user("batch_2", 21, Status.INACTIVE)));
        assertEquals(2, batch.length);
        assertEquals(2, userJdbcRepository.updateStatusByAge(Status.INACTIVE, 22));
        assertEquals(4, userJdbcRepository.count());
    }

    @Test
    void testHttpEndpoints() {
        String base = "http://localhost:" + port + "/api/users";

        User created = restTemplate.postForObject(
                base + "?username=http_user&age=27&status=ACTIVE", null, User.class);
        assertNotNull(created);
        assertNotNull(created.getId());

        User byName = restTemplate.getForObject(base + "/by-name?username=http_user", User.class);
        assertNotNull(byName);
        assertEquals(created.getId(), byName.getId());

        User[] list = restTemplate.getForObject(base, User[].class);
        assertNotNull(list);
        assertEquals(1, list.length);

        User[] dynamic = restTemplate.getForObject(base + "/dynamic?minAge=20&status=ACTIVE", User[].class);
        assertEquals(1, dynamic.length);

        assertEquals(1, userRepository.count());
    }
}
