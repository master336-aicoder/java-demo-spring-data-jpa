package com.example.jpademo.service;

import com.example.jpademo.entity.Order;
import com.example.jpademo.entity.Status;
import com.example.jpademo.entity.User;
import com.example.jpademo.repository.OrderRepository;
import com.example.jpademo.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示 Spring Data JPA 的事务、Specification 动态查询、分页与级联操作。
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public UserService(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public User createUser(String username, int age, Status status) {
        User user = new User();
        user.setUsername(username);
        user.setAge(age);
        user.setStatus(status);
        return userRepository.save(user);
    }

    /** 级联保存：保存用户时同时保存订单 */
    @Transactional
    public User createUserWithOrder(String username, int age, String orderNo, BigDecimal amount) {
        User user = new User();
        user.setUsername(username);
        user.setAge(age);
        user.setStatus(Status.ACTIVE);

        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setAmount(amount);
        user.addOrder(order);

        return userRepository.save(user);
    }

    /** Specification 动态条件查询：条件按需拼接，避免拼字符串 SQL */
    public List<User> dynamicQuery(String username, Integer minAge, Status status) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(username)) {
                predicates.add(cb.like(root.get("username"), "%" + username + "%"));
            }
            if (minAge != null) {
                predicates.add(cb.ge(root.get("age"), minAge));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return userRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"));
    }

    /** 分页 + 排序 */
    public Page<User> pageQuery(int page, int size, Status status) {
        Specification<User> spec = (root, query, cb) ->
                status == null ? cb.conjunction() : cb.equal(root.get("status"), status);
        return userRepository.findAll(spec, PageRequest.of(page, size, Sort.by("id").ascending()));
    }

    /** @Modifying 查询必须在事务中执行，因此封装在 Service 层 */
    @Transactional
    public int batchUpdateStatusByAge(Status status, int age) {
        return userRepository.updateStatusByAge(status, age);
    }

    /** 演示事务回滚：先保存，再抛异常，外层调用方可验证数据未落库 */
    @Transactional
    public void createThenFail(String username) {
        createUser(username, 20, Status.ACTIVE);
        throw new IllegalStateException("intentional rollback for demo");
    }

    /** 清空持久化上下文，用于测试中模拟并发更新（触发乐观锁） */
    public void detachAll() {
        entityManager.clear();
    }

    public List<Order> findOrdersByUsername(String username) {
        return orderRepository.findByUserUsername(username);
    }
}
