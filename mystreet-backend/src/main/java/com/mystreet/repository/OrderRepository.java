package com.mystreet.repository;

import com.mystreet.domain.Order;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    List<Order> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Order> findByUserEmailOrderByCreatedAtDesc(String email);

    /** Filtra por dueño: un pedido ajeno se comporta como si no existiera. */
    Optional<Order> findByIdAndUserEmail(UUID id, String email);
}
