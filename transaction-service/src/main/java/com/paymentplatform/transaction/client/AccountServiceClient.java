package com.paymentplatform.transaction.client;

import com.paymentplatform.common.dto.request.CreditRequest;
import com.paymentplatform.common.dto.request.DebitRequest;
import com.paymentplatform.common.dto.response.AccountResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@FeignClient(name = "account-service", url = "${account-service.url:http://localhost:8081}")
public interface AccountServiceClient {

    @PostMapping("/accounts/{id}/debit")
    AccountResponse debit(@PathVariable("id") UUID accountId, @RequestBody DebitRequest request);

    @PostMapping("/accounts/{id}/credit")
    AccountResponse credit(@PathVariable("id") UUID accountId, @RequestBody CreditRequest request);
}
