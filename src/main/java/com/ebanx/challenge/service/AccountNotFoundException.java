package com.ebanx.challenge.service;

public class AccountNotFoundException extends RuntimeException {

	public AccountNotFoundException(String accountId) {
		super("Account not found: " + accountId);
	}

}
