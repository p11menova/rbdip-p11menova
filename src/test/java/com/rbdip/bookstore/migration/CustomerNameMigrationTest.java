package com.rbdip.bookstore.migration;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.CreateOrderRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.flyway.target=6")
class CustomerNameMigrationTest {

    private static final int WORKERS = 3;
    private static final int TIMEOUT_SECONDS = 15;
    private static final int HTTP_TIMEOUT_MILLIS = 5000;

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void servesOrderReadsAndWritesAcrossContractMigration() throws Exception {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(HTTP_TIMEOUT_MILLIS);
        factory.setReadTimeout(HTTP_TIMEOUT_MILLIS);
        http.getRestTemplate().setRequestFactory(factory);

        long productId = createProduct();
        exerciseOrders(productId, "Анна  Петрова");
        assertThat(jdbc.queryForObject("SELECT full_name FROM customers", String.class))
                .isEqualTo("Анна  Петрова");

        var started = new CountDownLatch(WORKERS);
        var migrated = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(WORKERS);
        try {
            var traffic = java.util.stream.IntStream.range(0, WORKERS)
                    .mapToObj(worker -> pool.submit(() -> {
                        String name = "Покупатель " + worker;
                        exerciseOrders(productId, name);
                        started.countDown();
                        while (migrated.getCount() != 0) {
                            exerciseOrders(productId, name);
                        }
                        exerciseOrders(productId, name);
                    }))
                    .toList();

            assertThat(started.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isTrue();
            Flyway.configure().dataSource(dataSource).load().migrate();
            migrated.countDown();
            for (var request : traffic) {
                request.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }
        } finally {
            migrated.countDown();
            pool.shutdownNow();
        }
    }

    private long createProduct() {
        var response = http.postForEntity("/products",
                Map.of("name", "Рефакторинг", "price", BigDecimal.TEN), Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return Long.parseLong(response.getBody().get("id").toString());
    }

    private void exerciseOrders(long productId, String name) {
        var request = new CreateOrderRequest(name, "Санкт-Петербург", null, null, null,
                List.of(new CreateOrderRequest.Item(productId, 1)));
        var created = http.postForEntity("/orders", request, Map.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Object id = created.getBody().get("id");

        var listed = http.getForEntity("/orders", List.class);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<?>) listed.getBody()).anySatisfy(row -> {
            Map<?, ?> order = (Map<?, ?>) row;
            assertThat(order.get("id")).isEqualTo(id);
            assertThat(order.get("customerFullName")).isEqualTo(name);
        });
    }
}
