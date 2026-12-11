package com.example.jpademo.profile;

import com.example.jpademo.support.AbstractJpaIntegrationTest;
import org.springframework.test.context.ActiveProfiles;

/** 使用本地 MySQL 8.0.35 跑通全部 JPA 测试 */
@ActiveProfiles("mysql")
public class MySqlIntegrationTest extends AbstractJpaIntegrationTest {
}
