package com.rbdip.bookstore.order;

import com.rbdip.bookstore.review.PurchaseLookup;
import org.springframework.stereotype.Component;

@Component
class OrderPurchaseLookup implements PurchaseLookup {

    private final OrderItemRepository items;

    OrderPurchaseLookup(OrderItemRepository items) {
        this.items = items;
    }

    @Override
    public boolean hasPurchased(Long productId, String customerName) {
        CustomerName name = CustomerName.split(customerName);
        return items.existsByProductIdAndOrderCustomerFirstNameAndOrderCustomerLastName(
                productId, name.firstName(), name.lastName());
    }
}
