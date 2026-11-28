CREATE TABLE product_images (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    image_url VARCHAR(1000) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_productimage_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);
