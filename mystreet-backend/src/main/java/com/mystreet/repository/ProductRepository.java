package com.mystreet.repository;

import com.mystreet.domain.Product;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository
        extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    /**
     * Descuento atómico de stock: solo actualiza si queda inventario suficiente.
     * Devuelve las filas afectadas (0 = stock insuficiente). Al ser una sola sentencia SQL,
     * dos pedidos simultáneos no pueden vender la misma unidad dos veces.
     */
    @Modifying
    @Query("update Product p set p.stockQty = p.stockQty - :quantity "
            + "where p.id = :id and p.stockQty >= :quantity")
    int decrementStock(@Param("id") UUID id, @Param("quantity") int quantity);
}
