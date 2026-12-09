package com.ezra.wiremit.controller;

import com.ezra.wiremit.dto.ErrorResponse;
import com.ezra.wiremit.dto.HealthResponse;
import com.ezra.wiremit.service.DatabaseHealthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final DatabaseHealthService databaseHealthService;

    public HealthController(DatabaseHealthService databaseHealthService){
        this.databaseHealthService = databaseHealthService;
    }

    @GetMapping("/health")
    public ResponseEntity<?> health(){
        if(databaseHealthService.isDatabaseAvailable()){
            return ResponseEntity.ok(new HealthResponse("ok"));
        }

        //return clear 503 body while keeping database internals private
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                ErrorResponse.of(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Database is unavailable",
                        "/health"
                )
        );
    }
}
