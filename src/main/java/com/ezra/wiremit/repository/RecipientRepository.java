package com.ezra.wiremit.repository;

import com.ezra.wiremit.entity.Recipient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface RecipientRepository extends JpaRepository<Recipient, Long> {

    Optional<Recipient> findByIdAndCustomer_Id(Long recipientId, Long customerId);

    List<Recipient> findByCustomer_IdOrderByFullNameAsc(Long customerId);

}
