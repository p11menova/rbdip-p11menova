package com.rbdip.bookstore.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findFirstByFirstNameAndLastNameAndAddressAndPhoneOrderById(
            String firstName, String lastName, String address, String phone);
}
