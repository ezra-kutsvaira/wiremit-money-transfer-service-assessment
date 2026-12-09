package com.ezra.wiremit.dto;

import com.ezra.wiremit.entity.Recipient;

public record RecipientSummary(Long id, Long customerId, String fullName, String email) {
    public static RecipientSummary from(Recipient recipient) {
        return new RecipientSummary(recipient.getId(), recipient.getCustomer().getId(), recipient.getFullName(), recipient.getEmail());
    }
}
