package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final String NEW_ORDER = "new";

    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final OrderRequestValidator validator;
    private final OrderCatalog catalog;
    private final OrderConfirmation confirmation;
    private final PricingCalculator pricingCalculator = new PricingCalculator();

    OrderService(OrderRepository orders, OrderItemRepository items, OrderRequestValidator validator,
            OrderCatalog catalog, OrderConfirmation confirmation) {
        this.orders = orders;
        this.items = items;
        this.validator = validator;
        this.catalog = catalog;
        this.confirmation = confirmation;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        validator.validate(request);
        List<OrderCatalog.Line> lines = catalog.resolve(request.items());
        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lines.stream().map(OrderCatalog.Line::priced).toList(), request.customerType(), request.couponCode());

        Order order = orders.save(new Order(
                request.customerFullName(), request.customerAddress(), request.customerPhone(), NEW_ORDER));
        items.saveAll(lines.stream()
                .map(line -> new OrderItem(order.getId(), line.product().getName(),
                        line.product().getPrice(), line.quantity()))
                .toList());
        confirmation.send(request.customerFullName(), order.getId(), total);
        return order;
    }
}
