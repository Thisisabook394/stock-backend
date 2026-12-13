package com.stock.entity;

import java.time.LocalDate;

public class NavSnapshot {

    private Long id;
    private Long userId;
    private LocalDate snapDate;
    private Double marketValue;
    private Double costValue;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public LocalDate getSnapDate() { return snapDate; }
    public void setSnapDate(LocalDate snapDate) { this.snapDate = snapDate; }

    public Double getMarketValue() { return marketValue; }
    public void setMarketValue(Double marketValue) { this.marketValue = marketValue; }

    public Double getCostValue() { return costValue; }
    public void setCostValue(Double costValue) { this.costValue = costValue; }
}
