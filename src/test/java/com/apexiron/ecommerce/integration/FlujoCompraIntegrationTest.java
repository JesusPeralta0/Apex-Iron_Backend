package com.apexiron.ecommerce.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class FlujoCompraIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Test
  @DisplayName("Flujo completo autenticado: Admin crea catalogo, Cliente se registra, compra, ajusta stock y se validan protecciones 409")
  void flujoCompletoDeCompraYStock() throws Exception {
    // se inserto un administrador directo en base de datos porque ese rol no puede asignarse por endpoint
    Usuario admin = new Usuario(
        "Admin",
        "Apex",
        "admin.flujo@apexiron.com",
        passwordEncoder.encode("AdminPass2026!"),
        "5500000001",
        "Oficina Central 1");
    admin.setIsAdmin(true);
    admin = usuarioRepository.saveAndFlush(admin);

    MvcResult loginAdmin = mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "admin.flujo@apexiron.com",
                  "contrasena": "AdminPass2026!"
                }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.usuario.isAdmin").value(true))
        .andReturn();
    String adminBearer = "Bearer " + extraerString(loginAdmin, "token");

    // se creo una categoria inicial con sesion de administrador para asociar el producto
    MvcResult catResult = mockMvc.perform(post("/api/categorias")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "categoria": "Suplementos",
                  "nombre": "Proteinas",
                  "descripcion": "Proteinas aisladas y concentradas"
                }
                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.idCategoria").isNumber())
        .andReturn();
    int categoriaId = extraerInt(catResult, "idCategoria");

    // se creo un producto con inventario inicial para comprobar los descuentos y restauraciones de stock
    MvcResult prodResult = mockMvc.perform(post("/api/productos")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Whey Isolate 2kg",
                  "descripcion": "Proteina aislada sabor vainilla",
                  "precio": 500.00,
                  "stock": 10,
                  "categoriaId": %d
                }
                """.formatted(categoriaId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.stock").value(10))
        .andReturn();
    int productoId = extraerInt(prodResult, "idProducto");

    // se registro un cliente por la ruta publica de autenticacion para obtener su token jwt
    MvcResult userResult = mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Laura",
                  "apellido": "Gomez",
                  "correo": "Laura.Flujo@ApexIron.com",
                  "contrasena": "ApexIron2026!",
                  "telefono": "5512345678",
                  "direccion": "Av. Reforma 123"
                }
                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.usuario.correo").value("laura.flujo@apexiron.com"))
        .andExpect(jsonPath("$.usuario.isAdmin").value(false))
        .andReturn();
    String clienteBearer = "Bearer " + extraerString(userResult, "token");
    int usuarioId = extraerUsuarioId(userResult);

    // se verifico que el registro publico rechaza correos repetidos aunque cambien mayusculas y minusculas
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Laura",
                  "apellido": "Gomez",
                  "correo": "laura.flujo@apexiron.com",
                  "contrasena": "OtraClave2026!",
                  "telefono": "5512345679",
                  "direccion": "Av. Reforma 124"
                }
                """))
        .andExpect(status().isConflict());

    // se comprobo que el cliente puede restaurar su sesion y editar su perfil sin reenviar la contrasena
    mockMvc.perform(get("/api/auth/me")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(usuarioId))
        .andExpect(jsonPath("$.correo").value("laura.flujo@apexiron.com"));

    mockMvc.perform(put("/api/usuarios/" + usuarioId)
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Laura Actualizada",
                  "apellido": "Gomez",
                  "correo": "laura.flujo@apexiron.com",
                  "telefono": "5598765432",
                  "direccion": "Av. Reforma 999"
                }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nombre").value("Laura Actualizada"))
        .andExpect(jsonPath("$.telefono").value("5598765432"));

    // se registro un pedido autenticado vinculado al cliente creado
    MvcResult pedidoResult = mockMvc.perform(post("/api/pedidos")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "fechaPedido": "2026-12-01",
                  "estado": "PENDIENTE",
                  "usuarioId": %d
                }
                """.formatted(usuarioId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.usuarioId").value(usuarioId))
        .andReturn();
    int pedidoId = extraerInt(pedidoResult, "idPedido");

    // se agrego un detalle de pedido y se verifico el calculo del subtotal y el descuento de inventario
    MvcResult detalleResult = mockMvc.perform(post("/api/detalles-pedido")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "idPedido": %d,
                  "idProducto": %d,
                  "cantidad": 3
                }
                """.formatted(pedidoId, productoId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.subtotal").value(1500.00))
        .andReturn();
    int detalleId = extraerInt(detalleResult, "idDetalle");

    mockMvc.perform(get("/api/productos/" + productoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(7));

    // se aumento la cantidad del detalle para comprobar el recalculo del subtotal y el nuevo descuento de inventario
    mockMvc.perform(patch("/api/detalles-pedido/" + detalleId + "/cantidad")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .param("cantidad", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subtotal").value(2500.00));

    mockMvc.perform(get("/api/productos/" + productoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(5));

    // se verifico que pedir mas unidades de las disponibles devuelve conflicto por inventario insuficiente
    mockMvc.perform(post("/api/detalles-pedido")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "idPedido": %d,
                  "idProducto": %d,
                  "cantidad": 20
                }
                """.formatted(pedidoId, productoId)))
        .andExpect(status().isConflict());

    // se verifico que no se pueden borrar registros con dependencias activas
    mockMvc.perform(delete("/api/categorias/" + categoriaId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isConflict());
    mockMvc.perform(delete("/api/productos/" + productoId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isConflict());
    mockMvc.perform(delete("/api/usuarios/" + usuarioId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isConflict());
    mockMvc.perform(delete("/api/pedidos/" + pedidoId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isConflict());

    // se elimino el detalle de pedido y se verifico que el inventario regreso a su valor original
    mockMvc.perform(delete("/api/detalles-pedido/" + detalleId)
            .header(HttpHeaders.AUTHORIZATION, clienteBearer))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/productos/" + productoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(10));

    // se eliminaron las entidades en orden inverso para dejar limpia la base de datos de prueba
    mockMvc.perform(delete("/api/pedidos/" + pedidoId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/usuarios/" + usuarioId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/productos/" + productoId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/categorias/" + categoriaId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    usuarioRepository.deleteById(admin.getId());
  }

  private int extraerInt(MvcResult result, String campo) throws Exception {
    JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
    return json.get(campo).asInt();
  }

  private String extraerString(MvcResult result, String campo) throws Exception {
    JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
    return json.get(campo).asText();
  }

  private int extraerUsuarioId(MvcResult result) throws Exception {
    JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
    return json.get("usuario").get("id").asInt();
  }
}
