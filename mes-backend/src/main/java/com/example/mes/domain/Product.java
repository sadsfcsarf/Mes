package com.example.mes.domain;

public class Product {
  private Long id;
  private Long tenantId;
  private String code;
  private String name;
  private String brand;
  private String customerPartNo;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Long getTenantId() { return tenantId; }
  public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public String getBrand() { return brand; }
  public void setBrand(String brand) { this.brand = brand; }

  public String getCustomerPartNo() { return customerPartNo; }
  public void setCustomerPartNo(String customerPartNo) { this.customerPartNo = customerPartNo; }
}