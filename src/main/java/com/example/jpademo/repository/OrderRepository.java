package com.example.jpademo.repository;

import com.example.jpademo.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // 嵌套属性派生查询
    List<Order> findByUserUsername(String username);

    // JOIN FETCH：一次性抓取关联对象，避免 N+1 查询
    @Query("select distinct o from Order o join fetch o.user where o.amount > :amount")
    List<Order> findByAmountGreaterThanWithUser(@Param("amount") BigDecimal amount);
}
