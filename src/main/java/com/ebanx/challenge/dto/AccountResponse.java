package com.ebanx.challenge.dto;

import java.math.BigDecimal;

public record AccountResponse(String id, BigDecimal balance) {
}
