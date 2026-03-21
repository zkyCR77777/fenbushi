-- 示例商品与库存（可重复执行时需配合 defer 或手动清空；作业环境建议首次初始化）
INSERT INTO products (id, name, description, price_cents, flash_sale_start, flash_sale_end)
VALUES (1, '示例商品 A', '演示用', 9900, NULL, NULL)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO inventory (product_id, total_qty, available_qty, version)
VALUES (1, 100, 100, 0)
ON DUPLICATE KEY UPDATE total_qty = VALUES(total_qty), available_qty = VALUES(available_qty);
