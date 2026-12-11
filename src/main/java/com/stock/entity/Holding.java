package com.stock.entity;

public class Holding {

    private Long id;
    private String code;
    private String name;
    private Integer shares;
    private Double cost;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getShares() { return shares; }
    public void setShares(Integer shares) { this.shares = shares; }

    public Double getCost() { return cost; }
    public void setCost(Double cost) { this.cost = cost; }
}