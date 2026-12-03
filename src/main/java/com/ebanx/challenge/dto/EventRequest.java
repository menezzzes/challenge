package com.ebanx.challenge.dto;

import java.math.BigDecimal;

public record EventRequest(String type, String origin, String destination, BigDecimal amount) {
}
