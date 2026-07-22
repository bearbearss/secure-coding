package com.tinyshop.order.dto;

import com.tinyshop.order.ShippingInfo;

public record ShippingInfoResponse(
        String recipientName,
        String recipientPhone,
        String postcode,
        String address,
        String addressDetail
) {
    public static ShippingInfoResponse from(ShippingInfo info) {
        return new ShippingInfoResponse(
                info.getRecipientName(), info.getRecipientPhone(), info.getPostcode(),
                info.getAddress(), info.getAddressDetail());
    }
}
