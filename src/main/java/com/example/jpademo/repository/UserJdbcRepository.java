package com.example.jpademo.repository;

import com.example.jpademo.entity.Status;
import com.example.jpademo.entity.User;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JdbcTemplate 对照实现：与 UserRepository 提供等价能力，但全部手写 SQL。
 * 用于对比 Spring Data JPA 与 JdbcTemplate 在代码量、方言处理、功能边界上的差异。
 */
@Repository
public class UserJdbcRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserJdbcRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 与 JPA 的 @CreatedDate/@LastModifiedDate 对应：JdbcTemplate 需手动维护审计列 */
    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        int age = rs.getInt("age");
        user.setAge(rs.wasNull() ? null : age);
        String status = rs.getString("status");
        user.setStatus(status == null ? null : Status.valueOf(status));
        long version = rs.getLong("version");
        user.setVersion(rs.wasNull() ? null : version);
        return user;
    };

    // ---------- 对应 JpaRepository.save ----------
    public Long insert(String username, int age, Status status) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "insert into t_user (username, age, status, version) values (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, username);
            ps.setInt(2, age);
            ps.setString(3, status.name());
            ps.setLong(4, 0L);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    // ---------- 对应 findByUsername ----------
    public User findByUsername(String username) {
        List<User> list = jdbcTemplate.query(
                "select * from t_user where username = ?", USER_ROW_MAPPER, username);
        return list.isEmpty() ? null : list.get(0);
    }

    // ---------- 对应 findByAgeBetween ----------
    public List<User> findByAgeBetween(int minAge, int maxAge) {
        return jdbcTemplate.query(
                "select * from t_user where age between ? and ? order by id",
                USER_ROW_MAPPER, minAge, maxAge);
    }

    // ---------- 对应原生 SQL LIKE 查询 ----------
    public List<User> searchByUsername(String pattern) {
        return jdbcTemplate.query(
                "select * from t_user where username like ? order by id",
                USER_ROW_MAPPER, pattern);
    }

    // ---------- 对应 countGroupByStatus ----------
    public Map<String, Long> countGroupByStatus() {
        Map<String, Long> result = new LinkedHashMap<>();
        jdbcTemplate.query("select status, count(*) as cnt from t_user group by status", rs -> {
            result.put(rs.getString("status"), rs.getLong("cnt"));
        });
        return result;
    }

    // ---------- 对应 @Modifying updateStatusByAge ----------
    public int updateStatusByAge(Status status, int age) {
        return jdbcTemplate.update(
                "update t_user set status = ? where age < ?", status.name(), age);
    }

    // ---------- 对应接口投影：JdbcTemplate 直接返回 Map ----------
    public List<Map<String, Object>> findSummariesByStatus(Status status) {
        return jdbcTemplate.queryForList(
                "select username, age from t_user where status = ? order by id",
                new Object[]{status.name()});
    }

    /**
     * 分页：JPA 的 Pageable 由 Hibernate 方言自动翻译，JdbcTemplate 必须手写方言 SQL。
     * 这是抽象泄漏的典型案例：Derby 用 OFFSET/FETCH，MySQL/H2 用 LIMIT/OFFSET。
     */
    public List<User> findPage(int offset, int size) {
        String product = jdbcTemplate.execute(
                (ConnectionCallback<String>) con -> con.getMetaData().getDatabaseProductName());
        if (product != null && product.toLowerCase().contains("derby")) {
            return jdbcTemplate.query(
                    "select * from t_user order by id offset ? rows fetch next ? rows only",
                    USER_ROW_MAPPER, offset, size);
        }
        return jdbcTemplate.query(
                "select * from t_user order by id limit ? offset ?",
                USER_ROW_MAPPER, size, offset);
    }

    /** JdbcTemplate 的强项：批量写入，无持久化上下文开销 */
    public int[] batchInsert(List<User> users) {
        return jdbcTemplate.batchUpdate(
                "insert into t_user (username, age, status, version) values (?, ?, ?, ?)",
                new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(PreparedStatement ps, int i) throws SQLException {
                        User user = users.get(i);
                        ps.setString(1, user.getUsername());
                        ps.setInt(2, user.getAge());
                        ps.setString(3, user.getStatus().name());
                        ps.setLong(4, 0L);
                    }

                    @Override
                    public int getBatchSize() {
                        return users.size();
                    }
                });
    }

    public long count() {
        Long count = jdbcTemplate.queryForObject("select count(*) from t_user", Long.class);
        return count == null ? 0L : count;
    }

    public void deleteAll() {
        jdbcTemplate.update("delete from t_order");
        jdbcTemplate.update("delete from t_user");
    }

    /** 构造测试数据用的轻量对象 */
    public static User user(String username, int age, Status status) {
        User user = new User();
        user.setUsername(username);
        user.setAge(age);
        user.setStatus(status);
        return user;
    }

    public List<User> findAll() {
        return new ArrayList<>(jdbcTemplate.query("select * from t_user order by id", USER_ROW_MAPPER));
    }
}
