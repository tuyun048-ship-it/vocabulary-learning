package com.vocab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class VocabularyApplication {

    static {
        // 业务层统一使用 UTC 存储；固定 JVM 时区避免 JDBC 驱动再次换算 LocalDateTime。
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(VocabularyApplication.class, args);
    }
}