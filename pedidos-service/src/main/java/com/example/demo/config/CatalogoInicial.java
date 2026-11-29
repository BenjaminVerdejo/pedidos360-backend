package com.example.demo.config;

import com.example.demo.model.Producto;
import com.example.demo.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Carga el catalogo de ejemplo la primera vez que arranca el servicio (tabla productos vacia). */
@Component
public class CatalogoInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoInicial.class);

    private final ProductoRepository repository;

    public CatalogoInicial(ProductoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        List<Producto> productos = List.of(
                p("Notebook Pro 14", "Procesador de 12 núcleos, 16 GB RAM y SSD de 1 TB. Ideal para desarrollo.", "Computación", 899990, 12, "💻", true),
                p("Notebook Air 13", "Liviano, 8 GB RAM, SSD de 512 GB y batería para todo el día.", "Computación", 649990, 20, "💻", false),
                p("Monitor 27\" QHD", "Panel IPS 2560x1440 a 144 Hz con bordes ultradelgados.", "Computación", 249990, 15, "🖥️", true),
                p("Disco SSD 1 TB", "Unidad NVMe de alta velocidad: hasta 3.500 MB/s de lectura.", "Computación", 79990, 40, "💾", false),
                p("Smartphone X 128 GB", "Pantalla OLED de 6,1\", triple cámara y carga rápida.", "Smartphones", 499990, 25, "📱", true),
                p("Smartwatch Fit", "Monitor de ritmo cardíaco, GPS y 7 días de batería.", "Smartphones", 99990, 30, "⌚", false),
                p("Audífonos ANC", "Cancelación activa de ruido y 30 horas de reproducción.", "Audio", 149990, 18, "🎧", true),
                p("Parlante Bluetooth", "Resistente al agua, sonido 360° y 12 horas de batería.", "Audio", 49990, 35, "🔊", false),
                p("Teclado mecánico RGB", "Switches táctiles, iluminación RGB y formato compacto.", "Accesorios", 59990, 22, "⌨️", false),
                p("Mouse inalámbrico", "Sensor de 16.000 DPI, silencioso y recargable.", "Accesorios", 19990, 50, "🖱️", false),
                p("Cargador USB-C 65 W", "Carga notebook y teléfono a la vez con tecnología GaN.", "Accesorios", 24990, 60, "🔌", false),
                p("Webcam Full HD", "1080p a 60 fps con micrófono dual para reuniones.", "Accesorios", 39990, 28, "📷", false)
        );
        repository.saveAll(productos);
        log.info("Catalogo inicial cargado: {} productos", productos.size());
    }

    private static Producto p(String nombre, String descripcion, String categoria, long precio,
                              int stock, String icono, boolean destacado) {
        return new Producto(nombre, descripcion, categoria, BigDecimal.valueOf(precio), stock, icono, destacado);
    }
}
