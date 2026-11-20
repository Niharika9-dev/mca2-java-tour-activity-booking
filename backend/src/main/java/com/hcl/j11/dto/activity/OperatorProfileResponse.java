package com.hcl.j11.dto.activity;

import java.math.BigDecimal;
import java.util.List;

/** Angular `OperatorProfile`. */
public record OperatorProfileResponse(
        Long operatorId,
        String businessName,
        String city,
        BigDecimal rating,
        Integer reviewCount,
        Integer operatingSince,
        List<String> languages,
        boolean verified) {
}
