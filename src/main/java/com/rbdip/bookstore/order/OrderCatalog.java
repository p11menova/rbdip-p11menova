package com.rbdip.bookstore.order;

import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class OrderCatalog {

    private final ProductRepository products;
    private final OrderRequestValidator validator;

    OrderCatalog(ProductRepository products, OrderRequestValidator validator) {
        this.products = products;
        this.validator = validator;
    }

    List<Line> resolve(List<CreateOrderRequest.Item> items) {
        return items.stream().map(this::resolve).toList();
    }

    private Line resolve(CreateOrderRequest.Item item) {
        Product product = products.findById(item.productId())
                .orElseThrow(() -> new IllegalArgumentException("product " + item.productId() + " not found"));
        return new Line(product, validator.quantity(item));
    }

    record Line(Product product, int quantity) {
        PricingCalculator.LineItem priced() {
            return new PricingCalculator.LineItem(product.getPrice(), quantity);
        }
    }
}
