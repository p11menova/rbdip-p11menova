package com.rbdip.bookstore.order;

record CustomerName(String firstName, String lastName) {

    static CustomerName split(String fullName) {
        int separator = fullName.indexOf(' ');
        if (separator < 0 || separator == fullName.length() - 1) {
            return new CustomerName(fullName, "");
        }
        return new CustomerName(fullName.substring(0, separator), fullName.substring(separator + 1));
    }
}
