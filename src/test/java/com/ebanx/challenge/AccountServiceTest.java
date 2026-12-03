package com.ebanx.challenge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ebanx.challenge.service.AccountNotFoundException;
import com.ebanx.challenge.service.AccountService;
import com.ebanx.challenge.service.AccountService.TransferResult;
import com.ebanx.challenge.service.InvalidOperationException;

class AccountServiceTest {

	private AccountService service;

	@BeforeEach
	void setUp() {
		service = new AccountService();
	}

	@Test
	void depositCreatesAccountWithAmount() {
		BigDecimal balance = service.deposit("100", new BigDecimal("10"));

		assertThat(balance).isEqualByComparingTo("10");
		assertThat(service.getBalance("100")).isEqualByComparingTo("10");
	}

	@Test
	void depositsAccumulate() {
		service.deposit("100", new BigDecimal("10"));

		BigDecimal balance = service.deposit("100", new BigDecimal("10"));

		assertThat(balance).isEqualByComparingTo("20");
	}

	@Test
	void getBalanceReturnsStoredValue() {
		service.deposit("100", new BigDecimal("20"));

		assertThat(service.getBalance("100")).isEqualByComparingTo("20");
	}

	@Test
	void getBalanceDoesNotCreateMissingAccount() {
		assertThatThrownBy(() -> service.getBalance("1234"))
				.isInstanceOf(AccountNotFoundException.class);

		assertThatThrownBy(() -> service.getBalance("1234"))
				.isInstanceOf(AccountNotFoundException.class);
	}

	@Test
	void withdrawDecreasesBalance() {
		service.deposit("100", new BigDecimal("20"));

		BigDecimal balance = service.withdraw("100", new BigDecimal("5"));

		assertThat(balance).isEqualByComparingTo("15");
		assertThat(service.getBalance("100")).isEqualByComparingTo("15");
	}

	@Test
	void withdrawFromMissingAccountFails() {
		assertThatThrownBy(() -> service.withdraw("200", new BigDecimal("10")))
				.isInstanceOf(AccountNotFoundException.class);

		assertThatThrownBy(() -> service.getBalance("200"))
				.isInstanceOf(AccountNotFoundException.class);
	}

	@Test
	void withdrawWithInsufficientFundsKeepsBalance() {
		service.deposit("100", new BigDecimal("10"));

		assertThatThrownBy(() -> service.withdraw("100", new BigDecimal("11")))
				.isInstanceOf(InvalidOperationException.class);

		assertThat(service.getBalance("100")).isEqualByComparingTo("10");
	}

	@Test
	void withdrawFullBalanceLeavesZero() {
		service.deposit("100", new BigDecimal("10"));

		BigDecimal balance = service.withdraw("100", new BigDecimal("10"));

		assertThat(balance).isEqualByComparingTo("0");
		assertThat(service.getBalance("100")).isEqualByComparingTo("0");
	}

	@Test
	void transferUpdatesBothAccounts() {
		service.deposit("100", new BigDecimal("15"));
		service.deposit("300", new BigDecimal("5"));

		TransferResult result = service.transfer("100", "300", new BigDecimal("10"));

		assertThat(result.originBalance()).isEqualByComparingTo("5");
		assertThat(result.destinationBalance()).isEqualByComparingTo("15");
		assertThat(service.getBalance("100")).isEqualByComparingTo("5");
		assertThat(service.getBalance("300")).isEqualByComparingTo("15");
	}

	@Test
	void transferCreatesMissingDestination() {
		service.deposit("100", new BigDecimal("15"));

		TransferResult result = service.transfer("100", "300", new BigDecimal("15"));

		assertThat(result.originBalance()).isEqualByComparingTo("0");
		assertThat(result.destinationBalance()).isEqualByComparingTo("15");
		assertThat(service.getBalance("300")).isEqualByComparingTo("15");
	}

	@Test
	void transferFromMissingOriginFailsAndDoesNotCreateDestination() {
		assertThatThrownBy(() -> service.transfer("200", "300", new BigDecimal("15")))
				.isInstanceOf(AccountNotFoundException.class);

		assertThatThrownBy(() -> service.getBalance("200"))
				.isInstanceOf(AccountNotFoundException.class);
		assertThatThrownBy(() -> service.getBalance("300"))
				.isInstanceOf(AccountNotFoundException.class);
	}

	@Test
	void transferWithInsufficientFundsKeepsBothBalances() {
		service.deposit("100", new BigDecimal("10"));
		service.deposit("300", new BigDecimal("5"));

		assertThatThrownBy(() -> service.transfer("100", "300", new BigDecimal("11")))
				.isInstanceOf(InvalidOperationException.class);

		assertThat(service.getBalance("100")).isEqualByComparingTo("10");
		assertThat(service.getBalance("300")).isEqualByComparingTo("5");
	}

	@Test
	void transferWithInsufficientFundsDoesNotCreateDestination() {
		service.deposit("100", new BigDecimal("10"));

		assertThatThrownBy(() -> service.transfer("100", "300", new BigDecimal("11")))
				.isInstanceOf(InvalidOperationException.class);

		assertThatThrownBy(() -> service.getBalance("300"))
				.isInstanceOf(AccountNotFoundException.class);
	}

	@Test
	void transferToSameAccountIsRejected() {
		service.deposit("100", new BigDecimal("10"));

		assertThatThrownBy(() -> service.transfer("100", "100", new BigDecimal("5")))
				.isInstanceOf(InvalidOperationException.class);

		assertThat(service.getBalance("100")).isEqualByComparingTo("10");
	}

	@Test
	void zeroOrNegativeAmountIsRejected() {
		service.deposit("100", new BigDecimal("10"));

		assertThatThrownBy(() -> service.deposit("100", BigDecimal.ZERO))
				.isInstanceOf(InvalidOperationException.class)
				.hasMessage("Amount must be greater than zero");
		assertThatThrownBy(() -> service.withdraw("100", new BigDecimal("-5")))
				.isInstanceOf(InvalidOperationException.class);
		assertThatThrownBy(() -> service.transfer("100", "300", new BigDecimal("-5")))
				.isInstanceOf(InvalidOperationException.class);

		assertThat(service.getBalance("100")).isEqualByComparingTo("10");
	}

	@Test
	void decimalAmountsAreExact() {
		service.deposit("100", new BigDecimal("0.1"));

		BigDecimal balance = service.deposit("100", new BigDecimal("0.2"));

		assertThat(balance).isEqualByComparingTo("0.3");
	}

	@Test
	void missingAmountIsRejected() {
		assertThatThrownBy(() -> service.deposit("100", null))
				.isInstanceOf(InvalidOperationException.class)
				.hasMessage("Amount is required");

		assertThatThrownBy(() -> service.getBalance("100"))
				.isInstanceOf(AccountNotFoundException.class);
	}

	@Test
	void missingAccountIdIsRejected() {
		assertThatThrownBy(() -> service.deposit(null, new BigDecimal("10")))
				.isInstanceOf(InvalidOperationException.class);
		assertThatThrownBy(() -> service.deposit(" ", new BigDecimal("10")))
				.isInstanceOf(InvalidOperationException.class);
	}

	@Test
	void resetClearsAllAccounts() {
		service.deposit("100", new BigDecimal("10"));
		service.deposit("300", new BigDecimal("5"));

		service.reset();

		assertThatThrownBy(() -> service.getBalance("100"))
				.isInstanceOf(AccountNotFoundException.class);
		assertThatThrownBy(() -> service.getBalance("300"))
				.isInstanceOf(AccountNotFoundException.class);
	}

}
