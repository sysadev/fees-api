package com.fees.entity;

import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineItem {
    private String description;
    private BigDecimal amount;
}
