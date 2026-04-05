package com.fees.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GatewayWebhookPayload {

    @NotBlank(message = "event is required")
    private String event;

    @NotBlank(message = "gatewayReference is required")
    private String gatewayReference;

    @NotBlank(message = "invoiceId is required")
    private String invoiceId;

    @NotNull(message = "amount is required")
    private BigDecimal amount;

    @NotBlank(message = "currency is required")
    private String currency;

    @NotNull(message = "timestamp is required")
    private OffsetDateTime timestamp;
}
