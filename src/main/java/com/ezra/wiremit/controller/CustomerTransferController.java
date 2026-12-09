package com.ezra.wiremit.controller;

import com.ezra.wiremit.dto.TransferResponse;
import com.ezra.wiremit.dto.CustomerSummary;
import com.ezra.wiremit.dto.RecipientSummary;
import com.ezra.wiremit.enums.TransferStatus;
import com.ezra.wiremit.service.TransferService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/customers")
public class CustomerTransferController {

    private final TransferService transferService;

    public CustomerTransferController(TransferService transferService){
        this.transferService = transferService;
    }

    @GetMapping
    public List<CustomerSummary> listCustomers() {
        return transferService.listCustomers();
    }

    @GetMapping("/{id}/recipients")
    public List<RecipientSummary> listRecipients(@PathVariable Long id) {
        return transferService.listRecipients(id);
    }

    @GetMapping("/{id}/transfers")
    public List<TransferResponse> listTransfers(@PathVariable Long id, @RequestParam(required = false) TransferStatus status){
        return transferService.listForCustomer(id, status);
    }
}
