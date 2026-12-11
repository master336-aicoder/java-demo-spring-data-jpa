package com.example.jpademo.profile;

import com.example.jpademo.support.AbstractJpaIntegrationTest;
import org.springframework.test.context.ActiveProfiles;

/** 使用 Apache Derby 内存数据库跑通全部 JPA 测试 */
@ActiveProfiles("derby")
public class DerbyIntegrationTest extends AbstractJpaIntegrationTest {
}
