package com.example.demo.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Cuerpo de POST y PUT /api/productos (solo Admin). El id lo asigna el backend. */
public record ProductoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @NotBlank(message = "La descripcion es obligatoria")
        @Size(max = 255, message = "La descripcion no puede superar 255 caracteres")
        String descripcion,

        @NotBlank(message = "La categoria es obligatoria")
        @Size(max = 50, message = "La categoria no puede superar 50 caracteres")
        String categoria,

        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser mayor que 0")
        @DecimalMax(value = "99999999.99", message = "El precio supera el maximo permitido")
        @Digits(integer = 8, fraction = 2, message = "El precio admite hasta 2 decimales")
        BigDecimal precio,

        @Min(value = 0, message = "El stock no puede ser negativo")
        @Max(value = 100000, message = "El stock supera el maximo permitido")
        int stock,

        @Size(max = 16, message = "El icono no puede superar 16 caracteres")
        String icono,

        boolean destacado) {
}
