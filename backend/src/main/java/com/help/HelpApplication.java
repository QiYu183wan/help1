package com.help;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.help.mapper")
public class HelpApplication {

    public static void main(String[] args) {
        SpringApplication.run(HelpApplication.class, args);
    }
}
