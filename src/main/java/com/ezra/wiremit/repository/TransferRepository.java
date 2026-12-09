package com.ezra.wiremit.repository;

import com.ezra.wiremit.entity.Transfer;
import com.ezra.wiremit.enums.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransferRepository  extends JpaRepository<Transfer, Long> {

    List<Transfer> findByCustomer_IdOrderByCreatedAtDescIdDesc(Long customerId);

    List<Transfer> findByCustomer_IdAndStatusOrderByCreatedAtDescIdDesc(Long customerId, TransferStatus status);


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update Transfer t
           set t.status = :cancelled
         where t.id = :id
           and t.status = :pending
        """)
    int cancelIfPending(
            @Param("id") Long id,
            @Param("pending") TransferStatus pending,
            @Param("cancelled") TransferStatus cancelled
    );

}
