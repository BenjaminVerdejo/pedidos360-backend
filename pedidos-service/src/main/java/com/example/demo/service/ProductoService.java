package com.example.demo.service;

import com.example.demo.dto.ProductoRequest;
import com.example.demo.model.Producto;
import com.example.demo.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Logica del catalogo de productos. */
@Service
public class ProductoService {

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    /** Lista el catalogo completo o solo una categoria. */
    @Transactional(readOnly = true)
    public List<Producto> listar(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return repository.findAllByOrderByCategoriaAscNombreAsc();
        }
        return repository.findByCategoriaIgnoreCaseOrderByNombreAsc(categoria.trim());
    }

    @Transactional(readOnly = true)
    public Optional<Producto> obtener(Long id) {
        return repository.findById(id);
    }

    @Transactional
    public Producto crear(ProductoRequest req) {
        Producto p = new Producto();
        copiar(req, p);
        return repository.save(p);
    }

    @Transactional
    public Optional<Producto> actualizar(Long id, ProductoRequest req) {
        return repository.findById(id).map(p -> {
            copiar(req, p);
            return repository.save(p);
        });
    }

    @Transactional
    public boolean eliminar(Long id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        return true;
    }

    private static void copiar(ProductoRequest req, Producto p) {
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion().trim());
        p.setCategoria(req.categoria().trim());
        p.setPrecio(req.precio());
        p.setStock(req.stock());
        p.setIcono(req.icono() == null || req.icono().isBlank() ? "📦" : req.icono().trim());
        p.setDestacado(req.destacado());
    }
}
