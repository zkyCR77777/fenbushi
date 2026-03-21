package com.example.flashsale.product.model;

import java.time.LocalDateTime;

public class Product {

    private Long id;
    private String name;
    private String description;
    private Long priceCents;
    private LocalDateTime flashSaleStart;
    private LocalDateTime flashSaleEnd;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getPriceCents() {
        return priceCents;
    }

    public void setPriceCents(Long priceCents) {
        this.priceCents = priceCents;
    }

    public LocalDateTime getFlashSaleStart() {
        return flashSaleStart;
    }

    public void setFlashSaleStart(LocalDateTime flashSaleStart) {
        this.flashSaleStart = flashSaleStart;
    }

    public LocalDateTime getFlashSaleEnd() {
        return flashSaleEnd;
    }

    public void setFlashSaleEnd(LocalDateTime flashSaleEnd) {
        this.flashSaleEnd = flashSaleEnd;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
