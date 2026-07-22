package com.tinyshop.order.dto;

import com.tinyshop.payment.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderCreateRequest(
        @NotEmpty List<Long> cartItemIds,
        @Valid @NotNull ShippingInfoRequest shippingInfo,
        @NotNull PaymentMethod paymentMethod
) {
}
