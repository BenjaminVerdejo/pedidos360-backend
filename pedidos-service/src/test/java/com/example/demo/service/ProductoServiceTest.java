package com.example.demo.service;

import com.example.demo.dto.ProductoRequest;
import com.example.demo.model.Producto;
import com.example.demo.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias del catalogo de productos. */
class ProductoServiceTest {

    private ProductoRepository repository;
    private ProductoService service;

    @BeforeEach
    void setUp() {
        repository = mock(ProductoRepository.class);
        service = new ProductoService(repository);
        when(repository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static ProductoRequest request(String icono) {
        return new ProductoRequest("  Teclado  ", " Mecanico ", " Accesorios ", new BigDecimal("59990"), 10, icono, true);
    }

    @Test
    @DisplayName("CAT-01 sin categoria lista el catalogo completo")
    void listarTodo() {
        when(repository.findAllByOrderByCategoriaAscNombreAsc()).thenReturn(List.of(new Producto()));
        assertThat(service.listar(null)).hasSize(1);
        assertThat(service.listar("  ")).hasSize(1);
        verify(repository, never()).findByCategoriaIgnoreCaseOrderByNombreAsc(any());
    }

    @Test
    @DisplayName("CAT-02 con categoria filtra por esa categoria")
    void listarPorCategoria() {
        when(repository.findByCategoriaIgnoreCaseOrderByNombreAsc("Audio")).thenReturn(List.of());
        assertThat(service.listar(" Audio ")).isEmpty();
        verify(repository).findByCategoriaIgnoreCaseOrderByNombreAsc("Audio");
    }

    @Test
    @DisplayName("CAT-03 crear recorta los textos y guarda todos los campos")
    void crear() {
        Producto creado = service.crear(request("⌨️"));
        assertThat(creado.getNombre()).isEqualTo("Teclado");
        assertThat(creado.getDescripcion()).isEqualTo("Mecanico");
        assertThat(creado.getCategoria()).isEqualTo("Accesorios");
        assertThat(creado.getPrecio()).isEqualByComparingTo("59990");
        assertThat(creado.getStock()).isEqualTo(10);
        assertThat(creado.getIcono()).isEqualTo("⌨️");
        assertThat(creado.isDestacado()).isTrue();
    }

    @Test
    @DisplayName("CAT-04 sin icono se asigna uno por defecto")
    void iconoPorDefecto() {
        assertThat(service.crear(request(null)).getIcono()).isEqualTo("📦");
        assertThat(service.crear(request(" ")).getIcono()).isEqualTo("📦");
    }

    @Test
    @DisplayName("CAT-05 actualizar un producto existente cambia sus datos")
    void actualizar() {
        Producto existente = new Producto("Viejo", "x", "y", BigDecimal.ONE, 1, "📦", false);
        existente.setId(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(existente));

        Optional<Producto> r = service.actualizar(7L, request("⌨️"));

        assertThat(r).isPresent();
        ArgumentCaptor<Producto> guardado = ArgumentCaptor.forClass(Producto.class);
        verify(repository).save(guardado.capture());
        assertThat(guardado.getValue().getId()).isEqualTo(7L);
        assertThat(guardado.getValue().getNombre()).isEqualTo("Teclado");
    }

    @Test
    @DisplayName("CAT-06 actualizar o eliminar un producto inexistente no modifica nada")
    void inexistente() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        when(repository.existsById(99L)).thenReturn(false);

        assertThat(service.actualizar(99L, request(null))).isEmpty();
        assertThat(service.eliminar(99L)).isFalse();
        verify(repository, never()).deleteById(any());
    }

    @Test
    @DisplayName("CAT-07 eliminar un producto existente")
    void eliminar() {
        when(repository.existsById(3L)).thenReturn(true);
        assertThat(service.eliminar(3L)).isTrue();
        verify(repository).deleteById(3L);
    }
}
