package com.mystreet.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mystreet.domain.Product;
import com.mystreet.exception.ConflictException;
import com.mystreet.repository.ProductRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ProductServiceDeleteTest {

    @Mock
    ProductRepository repository;

    @InjectMocks
    ProductService service;

    @Test
    void delete_existingProduct_removesItAndFlushes() {
        UUID id = UUID.randomUUID();
        Product product = new Product();
        when(repository.findById(id)).thenReturn(Optional.of(product));

        service.delete(id);

        verify(repository).delete(product);
        verify(repository).flush();
    }

    @Test
    void delete_productReferencedByOrders_throwsConflict() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(new Product()));
        doThrow(new DataIntegrityViolationException("fk_order_items_product")).when(repository).flush();

        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ConflictException.class);
    }
}
