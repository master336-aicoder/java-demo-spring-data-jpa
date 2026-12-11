package com.example.jpademo.repository;

import com.example.jpademo.entity.Status;
import com.example.jpademo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 演示四种查询方式：
 * 1) 方法名派生查询
 * 2) @Query JPQL
 * 3) @Query 原生 SQL
 * 4) 继承 JpaSpecificationExecutor 支持动态条件查询
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    // ---------- 1. 派生查询：Spring Data 按方法名解析 ----------
    Optional<User> findByUsername(String username);

    List<User> findByAgeBetween(int minAge, int maxAge);

    List<User> findByStatusOrderByCreatedAtDesc(Status status);

    long countByStatus(Status status);

    boolean existsByUsername(String username);

    void deleteByUsername(String username);

    // ---------- 2. JPQL 查询 ----------
    @Query("select u from User u where u.age >= :age order by u.createdAt desc")
    List<User> findByAgeGreaterThanEqual(@Param("age") int age);

    @Query("select u.status, count(u) from User u group by u.status")
    List<Object[]> countGroupByStatus();

    // ---------- 3. 原生 SQL 查询 ----------
    // 注意：用 ":keyword" 而非 "%:keyword%"，由调用方传入完整 LIKE 模式（如 "%tom%"），
    // 避免 Spring Data 展开成 CONCAT(...) 导致 Derby 不兼容。
    @Query(value = "select * from t_user where username like :keyword", nativeQuery = true)
    List<User> searchByUsernameNative(@Param("keyword") String keyword);

    // ---------- 4. 修改型查询：需 @Modifying，且必须在事务中调用 ----------
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update User u set u.status = :status where u.age < :age")
    int updateStatusByAge(@Param("status") Status status, @Param("age") int age);

    // ---------- 5. 接口投影：只查询部分字段，避免加载整个实体 ----------
    interface UserSummary {
        String getUsername();

        Integer getAge();
    }

    @Query("select u.username as username, u.age as age from User u where u.status = :status")
    List<UserSummary> findSummariesByStatus(@Param("status") Status status);
}
