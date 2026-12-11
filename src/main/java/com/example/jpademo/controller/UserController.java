package com.example.jpademo.controller;

import com.example.jpademo.entity.Status;
import com.example.jpademo.entity.User;
import com.example.jpademo.repository.UserRepository;
import com.example.jpademo.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把 Repository 的各种查询能力以 HTTP 接口暴露，便于跨数据库验证。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;

    public UserController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public User create(@RequestParam String username,
                       @RequestParam int age,
                       @RequestParam(defaultValue = "ACTIVE") Status status) {
        return userService.createUser(username, age, status);
    }

    @PostMapping("/with-order")
    public User createWithOrder(@RequestParam String username,
                                @RequestParam int age,
                                @RequestParam String orderNo,
                                @RequestParam BigDecimal amount) {
        return userService.createUserWithOrder(username, age, orderNo, amount);
    }

    @GetMapping("/{id}")
    public User get(@PathVariable Long id) {
        return userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("user not found: " + id));
    }

    @GetMapping
    public List<User> list() {
        return userRepository.findAll(Sort.by("id"));
    }

    /** 派生查询 */
    @GetMapping("/by-name")
    public User byName(@RequestParam String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    /** 派生查询：区间 */
    @GetMapping("/between")
    public List<User> between(@RequestParam int min, @RequestParam int max) {
        return userRepository.findByAgeBetween(min, max);
    }

    /** JPQL 查询 */
    @GetMapping("/jpql")
    public List<User> jpql(@RequestParam int age) {
        return userRepository.findByAgeGreaterThanEqual(age);
    }

    /** 原生 SQL 查询 */
    @GetMapping("/native")
    public List<User> nativeQuery(@RequestParam String keyword) {
        return userRepository.searchByUsernameNative("%" + keyword + "%");
    }

    /** 接口投影 */
    @GetMapping("/summary")
    public List<UserRepository.UserSummary> summary(@RequestParam(defaultValue = "ACTIVE") Status status) {
        return userRepository.findSummariesByStatus(status);
    }

    /** Specification 动态查询 */
    @GetMapping("/dynamic")
    public List<User> dynamic(@RequestParam(required = false) String username,
                              @RequestParam(required = false) Integer minAge,
                              @RequestParam(required = false) Status status) {
        return userService.dynamicQuery(username, minAge, status);
    }

    /** 分页排序 */
    @GetMapping("/page")
    public Page<User> page(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "2") int size,
                           @RequestParam(required = false) Status status) {
        return userService.pageQuery(page, size, status);
    }

    /** 分组统计（JPQL 聚合） */
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Object[] row : userRepository.countGroupByStatus()) {
            result.put(String.valueOf(row[0]), row[1]);
        }
        return result;
    }

    /** 修改型查询 */
    @PostMapping("/batch-update")
    public int batchUpdate(@RequestParam Status status, @RequestParam int age) {
        return userService.batchUpdateStatusByAge(status, age);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        userRepository.deleteById(id);
    }
}
