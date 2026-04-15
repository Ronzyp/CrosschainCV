package com.demo.relayer;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.demo.relayer.mapper")
@EnableScheduling
public class RelayerDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(RelayerDemoApplication.class, args);
    }
}
