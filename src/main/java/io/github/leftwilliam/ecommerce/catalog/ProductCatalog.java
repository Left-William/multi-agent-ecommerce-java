package io.github.leftwilliam.ecommerce.catalog;

import io.github.leftwilliam.ecommerce.domain.Product;

import java.util.List;

public interface ProductCatalog {

    List<Product> findAll();
}
