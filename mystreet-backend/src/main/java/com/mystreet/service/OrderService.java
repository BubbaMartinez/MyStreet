package com.mystreet.service;

import com.mystreet.domain.Order;
import com.mystreet.domain.OrderItem;
import com.mystreet.domain.OrderStatus;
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
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;

    public OrderService(OrderRepository orders, ProductRepository products, UserRepository users) {
        this.orders = orders;
        this.products = products;
        this.users = users;
    }

    /**
     * Crea un pedido en una sola transacción: si algo falla (producto, talla o stock),
     * no se guarda el pedido y se deshace cualquier descuento de inventario ya aplicado.
     */
    @Transactional
    public OrderResponse create(String userEmail, CreateOrderRequest request) {
        User user = users.findByEmail(userEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid session"));

        // El stock es por producto (no por talla): se suma la cantidad pedida de cada producto.
        // TreeMap ordena por id para descontar siempre en el mismo orden y evitar bloqueos cruzados.
        Map<UUID, Integer> quantityByProduct = new TreeMap<>();
        for (OrderItemRequest item : request.items()) {
            quantityByProduct.merge(item.productId(), item.quantity(), Integer::sum);
        }

        Map<UUID, Product> productsById = products.findAllById(quantityByProduct.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (OrderItemRequest item : request.items()) {
            Product product = productsById.get(item.productId());
            if (product == null) {
                throw new ResourceNotFoundException("Product not found: " + item.productId());
            }
            if (!product.getSizes().contains(item.size().trim())) {
                throw new BadRequestException(
                        "Size " + item.size().trim() + " is not available for  + product.getName() + ");
            }
        }

        quantityByProduct.forEach((productId, quantity) -> {
            Product product = productsById.get(productId);
            boolean insufficient = product.getStockQty() < quantity
                    || products.decrementStock(productId, quantity) == 0;
            if (insufficient) {
                throw new ConflictException("Insufficient stock for  + product.getName() + ");
            }
        });

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PLACED);
        order.setPaymentMethod(request.paymentMethod().name());

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest item : request.items()) {
            Product product = productsById.get(item.productId());
            OrderItem line = new OrderItem();
            line.setProduct(product);
            line.setSize(item.size().trim());
            line.setQuantity(item.quantity());
            line.setUnitPrice(product.getPrice()); // precio del servidor, nunca del cliente
            order.addItem(line);
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }
        order.setTotal(total.setScale(2, RoundingMode.HALF_UP));

        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> mine(String userEmail) {
        return orders.findByUserEmailOrderByCreatedAtDesc(userEmail).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(String userEmail, UUID orderId) {
        return orders.findByIdAndUserEmail(orderId, userEmail)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
    }
}
