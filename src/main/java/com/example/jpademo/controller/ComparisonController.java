package com.example.jpademo.controller;

import com.example.jpademo.entity.Status;
import com.example.jpademo.entity.User;
import com.example.jpademo.repository.UserJdbcRepository;
import com.example.jpademo.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 同一功能分别用 Spring Data JPA 与 JdbcTemplate 执行，直观对比结果。
 */
@RestController
@RequestMapping("/api/compare")
public class ComparisonController {

    private final UserRepository userRepository;
    private final UserJdbcRepository userJdbcRepository;

    public ComparisonController(UserRepository userRepository, UserJdbcRepository userJdbcRepository) {
        this.userRepository = userRepository;
        this.userJdbcRepository = userJdbcRepository;
    }

    @GetMapping("/by-age")
    public Map<String, Object> byAge(@RequestParam int min, @RequestParam int max) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("jpa", userRepository.findByAgeBetween(min, max));
        result.put("jdbcTemplate", userJdbcRepository.findByAgeBetween(min, max));
        return result;
    }

    @GetMapping("/projection")
    public Map<String, Object> projection(@RequestParam(defaultValue = "ACTIVE") Status status) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("jpa", userRepository.findSummariesByStatus(status));
        result.put("jdbcTemplate", userJdbcRepository.findSummariesByStatus(status));
        return result;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> jpaStats = new LinkedHashMap<>();
        for (Object[] row : userRepository.countGroupByStatus()) {
            jpaStats.put(String.valueOf(row[0]), row[1]);
        }
        result.put("jpa", jpaStats);
        result.put("jdbcTemplate", userJdbcRepository.countGroupByStatus());
        return result;
    }

    /** 分页方言差异：JPA 用 Pageable，JdbcTemplate 手写 SQL */
    @GetMapping("/page")
    public Map<String, Object> page(@RequestParam(defaultValue = "0") int offset,
                                    @RequestParam(defaultValue = "2") int size) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<User> jpaPage = userRepository.findAll(
                org.springframework.data.domain.PageRequest.of(offset / size, size,
                        org.springframework.data.domain.Sort.by("id"))).getContent();
        result.put("jpa", jpaPage);
        result.put("jdbcTemplate", userJdbcRepository.findPage(offset, size));
        return result;
    }
}
