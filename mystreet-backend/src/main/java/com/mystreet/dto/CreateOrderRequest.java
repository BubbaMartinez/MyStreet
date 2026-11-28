package com.mystreet.dto;

import com.mystreet.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** El cliente envía solo producto, talla y cantidad: los precios los decide siempre el servidor. */
public record CreateOrderRequest(
        @NotNull PaymentMethod paymentMethod,
        @NotEmpty @Valid List<OrderItemRequest> items) {
}
