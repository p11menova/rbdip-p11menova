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
    private final CustomerRepository customers;
    private final OrderRequestValidator validator;
    private final OrderCatalog catalog;
    private final OrderConfirmation confirmation;
    private final PricingCalculator pricingCalculator = new PricingCalculator();

    OrderService(OrderRepository orders, OrderItemRepository items, CustomerRepository customers,
            OrderRequestValidator validator, OrderCatalog catalog, OrderConfirmation confirmation) {
        this.orders = orders;
        this.items = items;
        this.customers = customers;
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

        Order order = orders.save(new Order(findCustomer(request), NEW_ORDER));
        items.saveAll(lines.stream()
                .map(line -> new OrderItem(order.getId(), line.product(), line.quantity()))
                .toList());
        confirmation.send(request.customerFullName(), order.getId(), total);
        return order;
    }

    private Customer findCustomer(CreateOrderRequest request) {
        CustomerName name = CustomerName.split(request.customerFullName());
        return customers.findFirstByFirstNameAndLastNameAndAddressAndPhoneOrderById(
                        name.firstName(), name.lastName(), request.customerAddress(), request.customerPhone())
                .orElseGet(() -> customers.save(new Customer(name, request.customerAddress(), request.customerPhone())));
    }
}
