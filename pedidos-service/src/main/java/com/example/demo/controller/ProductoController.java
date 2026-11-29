package com.example.demo.controller;

import com.example.demo.dto.ProductoRequest;
import com.example.demo.model.Producto;
import com.example.demo.service.ProductoService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Catalogo de productos. Consultar requiere el scope Pedidos.Access;
 * crear, modificar y eliminar requieren ademas el rol Admin.
 */
@RestController
@RequestMapping("/api/productos")
@PreAuthorize("hasAuthority('SCOPE_Pedidos.Access')")
public class ProductoController {

    private static final Logger auditoria = LoggerFactory.getLogger("AUDITORIA");
    private static final String SOLO_ADMIN = "hasAuthority('SCOPE_Pedidos.Access') and hasRole('Admin')";

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public List<Producto> listar(@RequestParam(required = false) String categoria) {
        return productoService.listar(categoria);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Producto> obtener(@PathVariable Long id) {
        return productoService.obtener(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize(SOLO_ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crear(@Valid @RequestBody ProductoRequest req, Authentication auth) {
        Producto creado = productoService.crear(req);
        auditoria.info("accion=CREAR_PRODUCTO producto={} usuario={}", creado.getId(), usuario(auth));
        return creado;
    }

    @PutMapping("/{id}")
    @PreAuthorize(SOLO_ADMIN)
    public ResponseEntity<Producto> actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest req,
                                               Authentication auth) {
        return productoService.actualizar(id, req)
                .map(p -> {
                    auditoria.info("accion=ACTUALIZAR_PRODUCTO producto={} usuario={}", id, usuario(auth));
                    return ResponseEntity.ok(p);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(SOLO_ADMIN)
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication auth) {
        boolean eliminado = productoService.eliminar(id);
        if (eliminado) {
            auditoria.info("accion=ELIMINAR_PRODUCTO producto={} usuario={}", id, usuario(auth));
        }
        return eliminado ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    private static String usuario(Authentication auth) {
        return auth != null ? auth.getName() : "anonimo";
    }
}
