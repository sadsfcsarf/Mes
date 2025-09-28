package com.example.mes.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

@Configuration
public class CorsConfig {

  @Value("${cors.allowed-origins}")
  private String allowedOrigins;

  @Value("${cors.allowed-methods}")
  private String allowedMethods;

  @Value("${cors.allowed-headers}")
  private String allowedHeaders;

  @Bean
  public CorsFilter corsFilter() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowCredentials(false); // 设置为 false 以支持 file:// 协议
    
    // 添加允许的源
    List<String> origins = Arrays.stream(allowedOrigins.split(",")).map(String::trim).collect(Collectors.toList());
    config.setAllowedOrigins(origins);
    
    // 也支持所有源（用于测试）
    config.addAllowedOriginPattern("*");
    
    config.setAllowedMethods(Arrays.stream(allowedMethods.split(",")).map(String::trim).collect(Collectors.toList()));
    config.setAllowedHeaders(Arrays.stream(allowedHeaders.split(",")).map(String::trim).collect(Collectors.toList()));
    config.setMaxAge(3600L);
    
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return new CorsFilter(source);
  }
}