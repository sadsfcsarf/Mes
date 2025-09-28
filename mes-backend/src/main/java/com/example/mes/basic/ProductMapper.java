package com.example.mes.basic;

import com.example.mes.domain.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {
  List<Product> list(@Param("code") String code, @Param("name") String name);
}