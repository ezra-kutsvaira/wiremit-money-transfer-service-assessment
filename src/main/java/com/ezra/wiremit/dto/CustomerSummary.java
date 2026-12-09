package com.ezra.wiremit.dto;

import com.ezra.wiremit.entity.Customer;

public record CustomerSummary(Long id, String fullName, String email) {
    public static CustomerSummary from(Customer customer) {
        return new CustomerSummary(customer.getId(), customer.getFullName(), customer.getEmail());
    }
}
