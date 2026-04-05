package com.fees.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateInvoiceRequest {

    @NotBlank(message = "studentId is required")
    private String studentId;

    @NotNull(message = "lineItems are required")
    @Size(min = 1, message = "At least one line item is required")
    @Valid
    private List<LineItemRequest> lineItems;

    @NotNull(message = "dueDate is required")
    private LocalDate dueDate;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LineItemRequest {

        @NotBlank(message = "description is required")
        private String description;

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be positive")
        private BigDecimal amount;
    }
}
