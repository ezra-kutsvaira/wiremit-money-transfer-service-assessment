package com.ezra.wiremit.service;
import com.ezra.wiremit.dto.CreateTransferRequest;
import com.ezra.wiremit.dto.TransferResponse;
import com.ezra.wiremit.dto.CustomerSummary;
import com.ezra.wiremit.dto.RecipientSummary;
import com.ezra.wiremit.entity.Customer;
import com.ezra.wiremit.entity.Recipient;
import com.ezra.wiremit.entity.Transfer;
import com.ezra.wiremit.enums.TransferStatus;
import com.ezra.wiremit.exception.CustomerNotFoundException;
import com.ezra.wiremit.exception.InvalidTransferRequestException;
import com.ezra.wiremit.exception.InvalidTransferStateException;
import com.ezra.wiremit.exception.TransferNotFoundException;
import com.ezra.wiremit.repository.CustomerRepository;
import com.ezra.wiremit.repository.RecipientRepository;
import com.ezra.wiremit.repository.TransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TransferService {

    private static final BigDecimal MIN_AMOUNT = new BigDecimal ("10.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal ("1000.00");

    private final CustomerRepository customerRepository;
    private final RecipientRepository recipientRepository;
    private final TransferRepository transferRepository;
    private final FeeCalculator feeCalculator;

    public TransferService(CustomerRepository customerRepository, RecipientRepository recipientRepository, TransferRepository transferRepository, FeeCalculator feeCalculator) {
        this.customerRepository = customerRepository;
        this.recipientRepository = recipientRepository;
        this.transferRepository = transferRepository;
        this.feeCalculator = feeCalculator;
    }

    @Transactional
    public TransferResponse create(CreateTransferRequest request) {

        validateAmount(request.amount());

        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new InvalidTransferRequestException(
                        "Customer " + request.customerId() + " does not exist"
                ));

        Recipient recipient = recipientRepository
                .findByIdAndCustomer_Id(request.recipientId(), request.customerId())
                .orElseThrow(() -> new InvalidTransferRequestException(
                        "Recipient " + request.recipientId() + " does not exist or does not belong to customer " + request.customerId()
                ));


        BigDecimal fee = feeCalculator.calculateFee(request.amount());
        BigDecimal total = feeCalculator.calculateTotal(request.amount());

        Transfer saved = transferRepository.save(new Transfer(customer, recipient, request.amount(), fee, total));

        return TransferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TransferResponse get(Long id) {
        Transfer transfer = transferRepository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException(id));
        return TransferResponse.from(transfer);
    }

    @Transactional
    public TransferResponse cancel(Long id) {
        int updated = transferRepository.cancelIfPending(id, TransferStatus.PENDING, TransferStatus.CANCELLED);

        if (updated == 1) {
            Transfer cancelled = transferRepository.findById(id)
                    .orElseThrow(() -> new TransferNotFoundException(id));
            return TransferResponse.from(cancelled);
        }


        Transfer existing = transferRepository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException(id));

        throw new InvalidTransferStateException(
                "Transfer " + id + " cannot be cancelled because its status is "
                        + existing.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> listForCustomer(Long customerId, TransferStatus status) {
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }

        List<Transfer> transfers = (status == null)
                ? transferRepository.findByCustomer_IdOrderByCreatedAtDescIdDesc(customerId)
                : transferRepository.findByCustomer_IdAndStatusOrderByCreatedAtDescIdDesc(
                customerId, status
        );

        return transfers.stream().map(TransferResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerSummary> listCustomers() {
        return customerRepository.findAll().stream().map(CustomerSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RecipientSummary> listRecipients(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }
        return recipientRepository.findByCustomer_IdOrderByFullNameAsc(customerId)
                .stream().map(RecipientSummary::from).toList();
    }

    private void validateAmount(BigDecimal amount) {

        if (amount == null) {
            throw new InvalidTransferRequestException("amount is required");
        }
        if (amount.scale() > 2) {
            throw new InvalidTransferRequestException("amount must have no more than 2 decimal places");
        }
        if (amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidTransferRequestException("amount must be between 10.00 and 1000.00");
        }
    }
}
