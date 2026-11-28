package com.mystreet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mystreet.domain.Order;
import com.mystreet.domain.OrderStatus;
import com.mystreet.domain.PaymentMethod;
import com.mystreet.domain.Product;
import com.mystreet.domain.User;
import com.mystreet.dto.CreateOrderRequest;
import com.mystreet.dto.OrderItemRequest;
import com.mystreet.dto.OrderResponse;
import com.mystreet.exception.BadRequestException;
import com.mystreet.exception.ConflictException;
import com.mystreet.exception.ResourceNotFoundException;
import com.mystreet.repository.OrderRepository;
import com.mystreet.repository.ProductRepository;
import com.mystreet.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final String EMAIL = "ana@test.com";

    @Mock
    OrderRepository orders;

    @Mock
    ProductRepository products;

    @Mock
    UserRepository users;

    private OrderService service;
    private final UUID productId = UUID.randomUUID();
    private User user;
    private Product product;

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, products, users);

        user = new User();
        user.setEmail(EMAIL);
        user.setFullName("Ana");

        product = new Product();
        ReflectionTestUtils.setField(product, "id", productId);
        product.setName("Samba OG");
        product.setBrand("Adidas");
        product.setPrice(new BigDecimal("100.00"));
        product.setStockQty(5);
        product.setSizes(Set.of("8", "9"));
    }

    private CreateOrderRequest request(OrderItemRequest... items) {
        return new CreateOrderRequest(PaymentMethod.CASH_ON_DELIVERY, List.of(items));
    }

    @Test
    void create_validOrder_usesServerPriceAndDecrementsStock() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(products.findAllById(any())).thenReturn(List.of(product));
        when(products.decrementStock(productId, 2)).thenReturn(1);
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = service.create(EMAIL, request(new OrderItemRequest(productId, "9", 2)));

        assertThat(response.status()).isEqualTo(OrderStatus.PLACED);
        assertThat(response.paymentMethod()).isEqualTo("CASH_ON_DELIVERY");
        assertThat(response.total()).isEqualByComparingTo("200.00");
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).unitPrice()).isEqualByComparingTo("100.00");
        verify(products).decrementStock(productId, 2);
    }

    @Test
    void create_quantityAboveStock_throwsConflictWithoutTouchingInventory() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(products.findAllById(any())).thenReturn(List.of(product));

        assertThatThrownBy(() -> service.create(EMAIL, request(new OrderItemRequest(productId, "9", 6))))
                .isInstanceOf(ConflictException.class);

        verify(products, never()).decrementStock(any(UUID.class), anyInt());
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void create_whenAtomicDecrementAffectsNoRows_throwsConflict() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(products.findAllById(any())).thenReturn(List.of(product));
        when(products.decrementStock(productId, 1)).thenReturn(0); // otro pedido se llevó la última unidad

        assertThatThrownBy(() -> service.create(EMAIL, request(new OrderItemRequest(productId, "9", 1))))
                .isInstanceOf(ConflictException.class);

        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void create_sameProductInTwoSizes_sumsQuantitiesAgainstStock() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(products.findAllById(any())).thenReturn(List.of(product));

        CreateOrderRequest twoSizes = request(
                new OrderItemRequest(productId, "8", 3),
                new OrderItemRequest(productId, "9", 3)); // 6 en total, hay 5

        assertThatThrownBy(() -> service.create(EMAIL, twoSizes)).isInstanceOf(ConflictException.class);
        verify(products, never()).decrementStock(any(UUID.class), anyInt());
    }

    @Test
    void create_unknownProduct_throwsNotFound() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(products.findAllById(any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(EMAIL, request(new OrderItemRequest(productId, "9", 1))))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(products, never()).decrementStock(any(UUID.class), anyInt());
    }

    @Test
    void create_sizeNotOfferedForProduct_throwsBadRequest() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(products.findAllById(any())).thenReturn(List.of(product));

        assertThatThrownBy(() -> service.create(EMAIL, request(new OrderItemRequest(productId, "13", 1))))
                .isInstanceOf(BadRequestException.class);
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void mine_returnsOrdersOfThatUser() {
        Order order = new Order();
        order.setUser(user);
        order.setPaymentMethod("MOCK_UPI");
        order.setTotal(new BigDecimal("50.00"));
        when(orders.findByUserEmailOrderByCreatedAtDesc(EMAIL)).thenReturn(List.of(order));

        List<OrderResponse> result = service.mine(EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).paymentMethod()).isEqualTo("MOCK_UPI");
    }

    @Test
    void get_orderOfAnotherUser_throwsNotFound() {
        UUID orderId = UUID.randomUUID();
        when(orders.findByIdAndUserEmail(orderId, EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(EMAIL, orderId)).isInstanceOf(ResourceNotFoundException.class);
    }
}
