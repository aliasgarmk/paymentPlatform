package com.paymentplatform.account.controller;

import com.paymentplatform.account.service.AccountService;
import com.paymentplatform.common.dto.request.CreateAccountRequest;
import com.paymentplatform.common.dto.request.CreditRequest;
import com.paymentplatform.common.dto.request.DebitRequest;
import com.paymentplatform.common.dto.response.AccountResponse;
import com.paymentplatform.common.dto.response.BalanceResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        AccountResponse response = accountService.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccount(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.getAccount(id));
    }

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<List<AccountResponse>> getAccountsByOwner(@PathVariable UUID ownerId) {
        return ResponseEntity.ok(accountService.getAccountsByOwner(ownerId));
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.getBalance(id));
    }

    @PostMapping("/{id}/debit")
    public ResponseEntity<AccountResponse> debit(
            @PathVariable UUID id,
            @Valid @RequestBody DebitRequest request) {
        return ResponseEntity.ok(accountService.debit(id, request));
    }

    @PostMapping("/{id}/credit")
    public ResponseEntity<AccountResponse> credit(
            @PathVariable UUID id,
            @Valid @RequestBody CreditRequest request) {
        return ResponseEntity.ok(accountService.credit(id, request));
    }
}
