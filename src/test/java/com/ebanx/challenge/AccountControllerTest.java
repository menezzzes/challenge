package com.ebanx.challenge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

@SpringBootTest
@AutoConfigureMockMvc
class AccountControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@BeforeEach
	void resetState() throws Exception {
		mockMvc.perform(post("/reset"))
				.andExpect(status().isOk())
				.andExpect(content().string("OK"));
	}

	@Test
	void officialFlowKeepsConsistentState() throws Exception {
		getBalance("1234")
				.andExpect(status().isNotFound())
				.andExpect(content().string("0"));

		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":10}")
				.andExpect(status().isCreated())
				.andExpect(jsonBody("{\"destination\":{\"id\":\"100\",\"balance\":10}}"));

		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":10}")
				.andExpect(status().isCreated())
				.andExpect(jsonBody("{\"destination\":{\"id\":\"100\",\"balance\":20}}"));

		getBalance("100")
				.andExpect(status().isOk())
				.andExpect(content().string("20"));

		postEvent("{\"type\":\"withdraw\",\"origin\":\"200\",\"amount\":10}")
				.andExpect(status().isNotFound())
				.andExpect(content().string("0"));

		postEvent("{\"type\":\"withdraw\",\"origin\":\"100\",\"amount\":5}")
				.andExpect(status().isCreated())
				.andExpect(jsonBody("{\"origin\":{\"id\":\"100\",\"balance\":15}}"));

		getBalance("100")
				.andExpect(status().isOk())
				.andExpect(content().string("15"));

		postEvent("{\"type\":\"transfer\",\"origin\":\"100\",\"amount\":15,\"destination\":\"300\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonBody("{\"origin\":{\"id\":\"100\",\"balance\":0},\"destination\":{\"id\":\"300\",\"balance\":15}}"));

		getBalance("100").andExpect(content().string("0"));
		getBalance("300").andExpect(content().string("15"));

		postEvent("{\"type\":\"transfer\",\"origin\":\"200\",\"amount\":15,\"destination\":\"300\"}")
				.andExpect(status().isNotFound())
				.andExpect(content().string("0"));

		postEvent("{\"type\":\"withdraw\",\"origin\":\"300\",\"amount\":100}")
				.andExpect(status().isBadRequest());

		getBalance("100").andExpect(content().string("0"));
		getBalance("300").andExpect(content().string("15"));
		getBalance("200").andExpect(status().isNotFound());
	}

	@Test
	void withdrawWithInsufficientFundsReturns400AndKeepsBalance() throws Exception {
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":10}");

		postEvent("{\"type\":\"withdraw\",\"origin\":\"100\",\"amount\":11}")
				.andExpect(status().isBadRequest());

		getBalance("100").andExpect(content().string("10"));
	}

	@Test
	void transferFromMissingOriginReturns404AndDoesNotCreateDestination() throws Exception {
		postEvent("{\"type\":\"transfer\",\"origin\":\"200\",\"amount\":15,\"destination\":\"999\"}")
				.andExpect(status().isNotFound())
				.andExpect(content().string("0"));

		getBalance("999").andExpect(status().isNotFound());
	}

	@Test
	void transferWithInsufficientFundsReturns400AndChangesNothing() throws Exception {
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":10}");

		postEvent("{\"type\":\"transfer\",\"origin\":\"100\",\"amount\":11,\"destination\":\"999\"}")
				.andExpect(status().isBadRequest());

		getBalance("100").andExpect(content().string("10"));
		getBalance("999").andExpect(status().isNotFound());
	}

	@Test
	void transferToSameAccountReturns400() throws Exception {
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":10}");

		postEvent("{\"type\":\"transfer\",\"origin\":\"100\",\"amount\":5,\"destination\":\"100\"}")
				.andExpect(status().isBadRequest());

		getBalance("100").andExpect(content().string("10"));
	}

	@Test
	void invalidAmountReturns400AndDoesNotCreateAccount() throws Exception {
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":-10}")
				.andExpect(status().isBadRequest());
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":0}")
				.andExpect(status().isBadRequest());
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\"}")
				.andExpect(status().isBadRequest());

		getBalance("100").andExpect(status().isNotFound());
	}

	@Test
	void unknownOrMissingEventTypeReturns400() throws Exception {
		postEvent("{\"type\":\"refund\",\"destination\":\"100\",\"amount\":10}")
				.andExpect(status().isBadRequest());
		postEvent("{\"destination\":\"100\",\"amount\":10}")
				.andExpect(status().isBadRequest());

		getBalance("100").andExpect(status().isNotFound());
	}

	@Test
	void resetClearsAllAccounts() throws Exception {
		postEvent("{\"type\":\"deposit\",\"destination\":\"100\",\"amount\":10}");

		mockMvc.perform(post("/reset"))
				.andExpect(status().isOk())
				.andExpect(content().string("OK"));

		getBalance("100")
				.andExpect(status().isNotFound())
				.andExpect(content().string("0"));
	}

	private ResultActions postEvent(String json) throws Exception {
		return mockMvc.perform(post("/event")
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	private ResultActions getBalance(String accountId) throws Exception {
		return mockMvc.perform(get("/balance").param("account_id", accountId));
	}

	private ResultMatcher jsonBody(String expectedJson) {
		return content().json(expectedJson, JsonCompareMode.STRICT);
	}

}
