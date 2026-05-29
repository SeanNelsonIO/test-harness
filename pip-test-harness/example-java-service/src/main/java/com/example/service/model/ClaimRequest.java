package com.example.service.model;

import lombok.Data;

@Data
public class ClaimRequest {
    private String claimantId;
    private String nino;
}
