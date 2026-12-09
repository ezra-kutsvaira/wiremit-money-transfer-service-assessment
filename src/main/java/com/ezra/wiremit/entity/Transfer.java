package com.ezra.wiremit.entity;

import com.ezra.wiremit.enums.TransferStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transfers")
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(
                    name = "recipient_id",
                    referencedColumnName = "id",
                    nullable = false
            ),
            @JoinColumn(
                    name = "customer_id",
                    referencedColumnName = "customer_id",
                    insertable = false,
                    updatable = false,
                    nullable = false
            )
    })
    private Recipient recipient;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal fee;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    /
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransferStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Transfer() {
    }

    public Transfer(Customer customer, Recipient recipient, BigDecimal amount, BigDecimal fee, BigDecimal total) {
        this.customer = customer;
        this.recipient = recipient;
        this.amount = amount;
        this.fee = fee;
        this.total = total;
        this.status = TransferStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Recipient getRecipient() {
        return recipient;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
