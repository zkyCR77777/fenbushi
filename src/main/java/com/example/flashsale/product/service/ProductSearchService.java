package com.example.flashsale.product.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.flashsale.product.ProductMapper;
import com.example.flashsale.product.model.Product;
import com.example.flashsale.product.search.ProductEsDoc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品搜索：索引至 Elasticsearch，多字段 match 查询。
 */
@Service
@ConditionalOnBean(ElasticsearchClient.class)
public class ProductSearchService {

    private static final Logger log = LoggerFactory.getLogger(ProductSearchService.class);
    private static final String INDEX = "products";

    private final ElasticsearchClient client;
    private final ProductMapper productMapper;

    public ProductSearchService(ElasticsearchClient client, ProductMapper productMapper) {
        this.client = client;
        this.productMapper = productMapper;
    }

    /** 全量重建索引（启动时调用）。 */
    @Transactional(readOnly = true)
    public void reindexAll() throws Exception {
        try {
            client.indices().create(c -> c.index(INDEX));
        } catch (ElasticsearchException e) {
            if (e.status() != 400) {
                throw e;
            }
            log.debug("索引已存在: {}", INDEX);
        }

        List<Product> all = productMapper.listAll();
        for (Product p : all) {
            ProductEsDoc doc = toDoc(p);
            client.index(i -> i.index(INDEX).id(String.valueOf(p.getId())).document(doc));
        }
        client.indices().refresh(r -> r.index(INDEX));
        log.info("Elasticsearch 索引重建完成，条数={}", all.size());
    }

    @Transactional(readOnly = true)
    public List<Product> searchProducts(String q) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        String query = q.trim();
        SearchResponse<ProductEsDoc> resp;
        try {
            resp = client.search(s -> s
                            .index(INDEX)
                            .query(queryBuilder -> queryBuilder.multiMatch(m -> m
                                    .query(query)
                                    .fields("name^2", "description"))),
                    ProductEsDoc.class);
        } catch (Exception e) {
            log.warn("ES 查询失败: {}", e.getMessage());
            return List.of();
        }

        return resp.hits().hits().stream()
                .map(Hit::source)
                .map(this::toProduct)
                .collect(Collectors.toList());
    }

    private ProductEsDoc toDoc(Product p) {
        ProductEsDoc d = new ProductEsDoc();
        d.setId(p.getId());
        d.setName(p.getName());
        d.setDescription(p.getDescription());
        d.setPriceCents(p.getPriceCents());
        return d;
    }

    private Product toProduct(ProductEsDoc d) {
        Product p = new Product();
        p.setId(d.getId());
        p.setName(d.getName());
        p.setDescription(d.getDescription());
        p.setPriceCents(d.getPriceCents());
        return p;
    }
}
