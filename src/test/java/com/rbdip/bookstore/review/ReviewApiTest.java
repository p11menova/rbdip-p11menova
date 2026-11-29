package com.rbdip.bookstore.review;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.CreateOrderRequest;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class ReviewApiTest extends AbstractIntegrationTest {

    @Autowired
    private PurchaseLookup purchases;

    @Test
    void acceptsReviewsFromBothCustomersAndGuests() {
        long purchased = createProduct("Первая книга");
        long other = createProduct("Вторая книга");
        var order = new CreateOrderRequest("Анна Петрова", "Санкт-Петербург", null, null, null,
                List.of(new CreateOrderRequest.Item(purchased, 1)));
        assertThat(restTemplate.postForEntity("/orders", order, Map.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        assertThat(purchases.hasPurchased(purchased, "Анна Петрова")).isTrue();
        assertThat(purchases.hasPurchased(other, "Анна Петрова")).isFalse();
        assertThat(purchases.hasPurchased(purchased, "Иван Петров")).isFalse();

        String path = "/products/" + purchased + "/reviews";
        assertThat(restTemplate.postForEntity(path,
                Map.of("authorName", "Анна Петрова", "rating", 5, "comment", "Хорошая книга"), Map.class)
                .getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(restTemplate.postForEntity(path, Map.of("rating", 4), Map.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        var reviews = restTemplate.getForEntity(path, List.class);
        assertThat(reviews.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<?> body = reviews.getBody();
        assertThat(body).hasSize(2);
        assertThat(body).anySatisfy(review -> assertThat(review).isEqualTo(
                Map.of("authorName", "Анна Петрова", "rating", 5, "comment", "Хорошая книга")));
        assertThat(body).anySatisfy(review -> assertThat(review).isEqualTo(
                Map.of("authorName", "anonymous", "rating", 4, "comment", "")));
    }

    private long createProduct(String name) {
        var created = restTemplate.postForEntity("/products", Map.of("name", name, "price", "100.00"), Map.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return Long.parseLong(created.getBody().get("id").toString());
    }
}
