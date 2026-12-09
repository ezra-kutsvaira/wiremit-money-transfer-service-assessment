package com.ezra.wiremit.controller;

import com.ezra.wiremit.dto.CreateTransferRequest;
import com.ezra.wiremit.dto.TransferResponse;
import com.ezra.wiremit.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService){
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> create(@Valid @RequestBody CreateTransferRequest request){

        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.create(request));
    }

    @GetMapping("/{id}")
    public TransferResponse get(@PathVariable Long id){

        return transferService.get(id);
    }

    @PatchMapping("/{id}/cancel")
    public TransferResponse cancel(@PathVariable Long id) {

        return transferService.cancel(id);
    }
}
