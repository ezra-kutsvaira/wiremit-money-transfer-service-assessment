package com.ezra.wiremit.dto;

//For both application and database state for GET /health 
public record HealthResponse(String status, String database) {

}
