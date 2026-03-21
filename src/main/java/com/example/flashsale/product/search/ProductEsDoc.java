package com.example.flashsale.product.search;

/**
 * Elasticsearch 文档模型（与 {@link com.example.flashsale.product.model.Product} 字段对齐以便展示）。
 */
public class ProductEsDoc {

    private Long id;
    private String name;
    private String description;
    private Long priceCents;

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
}
