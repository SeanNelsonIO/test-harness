package com.example.service;

import com.example.service.model.Claim;
import com.example.service.model.ClaimRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/claim")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping("/{claimantId}")
    public ResponseEntity<String> getClaim(@PathVariable String claimantId) {
        return claimService.getClaim(claimantId);
    }

    @PostMapping
    public ResponseEntity<Claim> createClaim(
            @RequestBody ClaimRequest request,
            @RequestHeader Map<String, String> headers) throws Exception {
        Claim claim = claimService.createClaim(request, headers);
        return ResponseEntity.status(201).body(claim);
    }
}
