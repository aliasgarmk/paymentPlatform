package com.paymentplatform.account.service;

import com.paymentplatform.account.entity.Account;
import com.paymentplatform.account.entity.Account.AccountStatus;
import com.paymentplatform.account.repository.AccountRepository;
import com.paymentplatform.common.dto.request.CreateAccountRequest;
import com.paymentplatform.common.dto.request.CreditRequest;
import com.paymentplatform.common.dto.request.DebitRequest;
import com.paymentplatform.common.dto.response.AccountResponse;
import com.paymentplatform.common.dto.response.BalanceResponse;
import com.paymentplatform.common.exception.AccountFrozenException;
import com.paymentplatform.common.exception.AccountNotFoundException;
import com.paymentplatform.common.exception.InsufficientBalanceException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accountRepository;
    private final AccountCacheService cacheService;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        Account account = Account.builder()
                .ownerId(request.getOwnerId())
                .ownerName(request.getOwnerName())
                .balance(BigDecimal.ZERO)
                .currency(request.getCurrency() != null ? request.getCurrency() : "USD")
                .status(AccountStatus.ACTIVE)
                .build();

        account = accountRepository.save(account);
        log.info("Account created: id={}, ownerId={}", account.getId(), account.getOwnerId());
        return toResponse(account);
    }

    public AccountResponse getAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        return toResponse(account);
    }

    public List<AccountResponse> getAccountsByOwner(UUID ownerId) {
        return accountRepository.findByOwnerId(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    public BalanceResponse getBalance(UUID accountId) {
        BalanceResponse cached = cacheService.getCachedBalance(accountId);
        if (cached != null) {
            return cached;
        }

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        BalanceResponse response = BalanceResponse.builder()
                .accountId(accountId)
                .balance(account.getBalance())
                .currency(account.getCurrency())
                .fromCache(false)
                .build();

        cacheService.cacheBalance(accountId, response);
        return response;
    }

    @Transactional
    public AccountResponse debit(UUID accountId, DebitRequest request) {
        Account account = accountRepository.findByIdWithOptimisticLock(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        validateActiveAccount(account);

        if (account.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException(accountId, request.getAmount(), account.getBalance());
        }

        account.setBalance(account.getBalance().subtract(request.getAmount()));
        account = accountRepository.save(account);

        cacheService.evictBalance(accountId);
        log.info("Account debited: id={}, amount={}, newBalance={}", accountId, request.getAmount(), account.getBalance());
        return toResponse(account);
    }

    @Transactional
    public AccountResponse credit(UUID accountId, CreditRequest request) {
        Account account = accountRepository.findByIdWithOptimisticLock(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        validateActiveAccount(account);

        account.setBalance(account.getBalance().add(request.getAmount()));
        account = accountRepository.save(account);

        cacheService.evictBalance(accountId);
        log.info("Account credited: id={}, amount={}, newBalance={}", accountId, request.getAmount(), account.getBalance());
        return toResponse(account);
    }

    private void validateActiveAccount(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountFrozenException(account.getId());
        }
    }

    private AccountResponse toResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .ownerId(account.getOwnerId())
                .ownerName(account.getOwnerName())
                .balance(account.getBalance())
                .currency(account.getCurrency())
                .status(account.getStatus().name())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
