package com.example.mes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;

@SpringBootApplication
@MapperScan({"com.example.mes.basic", "com.example.mes.inventory", "com.example.mes.partners", "com.example.mes.devices", "com.example.mes.system", "com.example.mes.quality", "com.example.mes.production", "com.example.mes.purchasing", "com.example.mes.sales", "com.example.mes.notifications", "com.example.mes.dashboard"})
public class MesApplication {
  public static void main(String[] args) {
    SpringApplication.run(MesApplication.class, args);
  }
}