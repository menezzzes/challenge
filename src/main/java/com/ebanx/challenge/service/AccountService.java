package com.ebanx.challenge.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class AccountService {

	private final Map<String, BigDecimal> balances = new HashMap<>();

	public synchronized BigDecimal getBalance(String accountId) {
		BigDecimal balance = balances.get(accountId);
		if (balance == null) {
			throw new AccountNotFoundException(accountId);
		}
		return balance;
	}

	public synchronized BigDecimal deposit(String destinationId, BigDecimal amount) {
		validateAccountId(destinationId);
		validateAmount(amount);

		BigDecimal newBalance = balances.getOrDefault(destinationId, BigDecimal.ZERO).add(amount);
		balances.put(destinationId, newBalance);
		return newBalance;
	}

	public synchronized BigDecimal withdraw(String originId, BigDecimal amount) {
		validateAccountId(originId);
		validateAmount(amount);

		BigDecimal currentBalance = getBalance(originId);
		validateSufficientFunds(currentBalance, amount);

		BigDecimal newBalance = currentBalance.subtract(amount);
		balances.put(originId, newBalance);
		return newBalance;
	}

	public synchronized TransferResult transfer(String originId, String destinationId, BigDecimal amount) {
		validateAccountId(originId);
		validateAccountId(destinationId);
		validateAmount(amount);
		if (originId.equals(destinationId)) {
			throw new InvalidOperationException("Origin and destination must be different accounts");
		}

		BigDecimal originBalance = getBalance(originId);
		validateSufficientFunds(originBalance, amount);

		BigDecimal newOriginBalance = originBalance.subtract(amount);
		BigDecimal newDestinationBalance = balances.getOrDefault(destinationId, BigDecimal.ZERO).add(amount);
		balances.put(originId, newOriginBalance);
		balances.put(destinationId, newDestinationBalance);
		return new TransferResult(newOriginBalance, newDestinationBalance);
	}

	public synchronized void reset() {
		balances.clear();
	}

	private void validateAccountId(String accountId) {
		if (accountId == null || accountId.isBlank()) {
			throw new InvalidOperationException("Account id is required");
		}
	}

	private void validateAmount(BigDecimal amount) {
		if (amount == null) {
			throw new InvalidOperationException("Amount is required");
		}
		if (amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidOperationException("Amount must be greater than zero");
		}
	}

	private void validateSufficientFunds(BigDecimal balance, BigDecimal amount) {
		if (balance.compareTo(amount) < 0) {
			throw new InvalidOperationException("Insufficient funds");
		}
	}

	public record TransferResult(BigDecimal originBalance, BigDecimal destinationBalance) {
	}

}
