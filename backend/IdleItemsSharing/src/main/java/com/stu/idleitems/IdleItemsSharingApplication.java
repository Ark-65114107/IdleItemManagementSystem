package com.stu.idleitems;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.stu.idleitems.mapper")
public class IdleItemsSharingApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdleItemsSharingApplication.class, args);
    }
}
