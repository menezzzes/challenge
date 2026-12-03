package com.ebanx.challenge.controller;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ebanx.challenge.dto.AccountResponse;
import com.ebanx.challenge.dto.EventRequest;
import com.ebanx.challenge.dto.EventResponse;
import com.ebanx.challenge.service.AccountNotFoundException;
import com.ebanx.challenge.service.AccountService;
import com.ebanx.challenge.service.AccountService.TransferResult;
import com.ebanx.challenge.service.InvalidOperationException;

@RestController
public class AccountController {

	private final AccountService accountService;

	public AccountController(AccountService accountService) {
		this.accountService = accountService;
	}

	@PostMapping("/reset")
	public ResponseEntity<String> reset() {
		accountService.reset();
		return ResponseEntity.ok("OK");
	}

	@GetMapping("/balance")
	public ResponseEntity<String> getBalance(@RequestParam("account_id") String accountId) {
		BigDecimal balance = accountService.getBalance(accountId);
		return ResponseEntity.ok(balance.toPlainString());
	}

	@PostMapping("/event")
	public ResponseEntity<EventResponse> handleEvent(@RequestBody EventRequest request) {
		if (request.type() == null) {
			throw new InvalidOperationException("Event type is required");
		}

		EventResponse response = switch (request.type()) {
			case "deposit" -> deposit(request);
			case "withdraw" -> withdraw(request);
			case "transfer" -> transfer(request);
			default -> throw new InvalidOperationException("Unknown event type: " + request.type());
		};
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@ExceptionHandler(AccountNotFoundException.class)
	public ResponseEntity<String> handleAccountNotFound() {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body("0");
	}

	@ExceptionHandler(InvalidOperationException.class)
	public ResponseEntity<String> handleInvalidOperation(InvalidOperationException exception) {
		return ResponseEntity.badRequest().body(exception.getMessage());
	}

	private EventResponse deposit(EventRequest request) {
		BigDecimal balance = accountService.deposit(request.destination(), request.amount());
		return new EventResponse(null, new AccountResponse(request.destination(), balance));
	}

	private EventResponse withdraw(EventRequest request) {
		BigDecimal balance = accountService.withdraw(request.origin(), request.amount());
		return new EventResponse(new AccountResponse(request.origin(), balance), null);
	}

	private EventResponse transfer(EventRequest request) {
		TransferResult result = accountService.transfer(request.origin(), request.destination(), request.amount());
		return new EventResponse(
				new AccountResponse(request.origin(), result.originBalance()),
				new AccountResponse(request.destination(), result.destinationBalance()));
	}

}
