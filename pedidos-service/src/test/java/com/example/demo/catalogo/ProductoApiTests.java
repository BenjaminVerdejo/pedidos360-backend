package com.example.demo.catalogo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de la API del catalogo: datos iniciales, control de acceso y validacion. */
@SpringBootTest
@ActiveProfiles("test")
class ProductoApiTests {

    private static final SimpleGrantedAuthority SCOPE = new SimpleGrantedAuthority("SCOPE_Pedidos.Access");
    private static final SimpleGrantedAuthority ADMIN = new SimpleGrantedAuthority("ROLE_Admin");
    private static final String URL = "/api/productos";
    private static final String PRODUCTO = "{\"nombre\":\"Tablet 11\",\"descripcion\":\"Pantalla 11 pulgadas\","
            + "\"categoria\":\"Computación\",\"precio\":299990,\"stock\":5,\"icono\":\"📱\",\"destacado\":false}";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    @DisplayName("CAT-08 sin token el catalogo responde 401")
    void sinToken() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("CAT-09 con el scope se lista el catalogo inicial")
    void listaCatalogoInicial() throws Exception {
        mvc.perform(get(URL).with(jwt().authorities(SCOPE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(12)))
                .andExpect(jsonPath("$[0].precio").exists());
    }

    @Test
    @DisplayName("CAT-10 filtrar por categoria devuelve solo esa categoria")
    void filtraPorCategoria() throws Exception {
        mvc.perform(get(URL).param("categoria", "Audio").with(jwt().authorities(SCOPE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].categoria", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("Audio"))));
    }

    @Test
    @DisplayName("CAT-11 crear producto sin rol Admin responde 403")
    void crearSinAdmin() throws Exception {
        mvc.perform(post(URL).with(jwt().authorities(SCOPE))
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CAT-12 Admin crea un producto y queda disponible")
    void crearConAdmin() throws Exception {
        mvc.perform(post(URL).with(jwt().authorities(SCOPE, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.nombre").value("Tablet 11"));
    }

    @Test
    @DisplayName("CAT-13 precio negativo responde 400")
    void precioInvalido() throws Exception {
        mvc.perform(post(URL).with(jwt().authorities(SCOPE, ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(PRODUCTO.replace("299990", "-1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("CAT-14 eliminar sin rol Admin responde 403 y un id inexistente 404")
    void eliminar() throws Exception {
        mvc.perform(delete(URL + "/1").with(jwt().authorities(SCOPE))).andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/999999").with(jwt().authorities(SCOPE, ADMIN))).andExpect(status().isNotFound());
    }
}
