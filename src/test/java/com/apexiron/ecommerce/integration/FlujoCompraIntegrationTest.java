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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class FlujoCompraIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Test
  @DisplayName("Flujo completo de compra: Categoria -> Producto -> Usuario -> Pedido -> DetallePedido, stock y protecciones 409")
  void flujoCompletoDeCompraYStock() throws Exception {
    // se creo una categoria inicial para asociar el producto de la prueba integral
    MvcResult catResult = mockMvc.perform(post("/api/categorias")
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

    // se registro un usuario con mayusculas en el correo y simbolos en la clave para validar la normalizacion y el patron
    MvcResult userResult = mockMvc.perform(post("/api/usuarios")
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
        .andExpect(jsonPath("$.correo").value("laura.flujo@apexiron.com"))
        .andExpect(jsonPath("$.isAdmin").value(false))
        .andReturn();
    int usuarioId = extraerInt(userResult, "id");

    // se verifico que el sistema rechaza correos repetidos aunque cambien mayusculas y minusculas
    mockMvc.perform(post("/api/usuarios")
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

    // se comprobo que se puede actualizar el perfil del usuario sin reenviar su contrasena
    mockMvc.perform(put("/api/usuarios/" + usuarioId)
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

    // se registro un pedido vinculado al usuario creado
    MvcResult pedidoResult = mockMvc.perform(post("/api/pedidos")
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
            .param("cantidad", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subtotal").value(2500.00));

    mockMvc.perform(get("/api/productos/" + productoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(5));

    // se verifico que pedir mas unidades de las disponibles devuelve conflicto por inventario insuficiente
    mockMvc.perform(post("/api/detalles-pedido")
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
    mockMvc.perform(delete("/api/categorias/" + categoriaId)).andExpect(status().isConflict());
    mockMvc.perform(delete("/api/productos/" + productoId)).andExpect(status().isConflict());
    mockMvc.perform(delete("/api/usuarios/" + usuarioId)).andExpect(status().isConflict());
    mockMvc.perform(delete("/api/pedidos/" + pedidoId)).andExpect(status().isConflict());

    // se elimino el detalle de pedido y se verifico que el inventario regreso a su valor original
    mockMvc.perform(delete("/api/detalles-pedido/" + detalleId))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/productos/" + productoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(10));

    // se eliminaron las entidades en orden inverso para dejar limpia la base de datos de prueba
    mockMvc.perform(delete("/api/pedidos/" + pedidoId)).andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/usuarios/" + usuarioId)).andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/productos/" + productoId)).andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/categorias/" + categoriaId)).andExpect(status().isNoContent());
  }

  private int extraerInt(MvcResult result, String campo) throws Exception {
    JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
    return json.get(campo).asInt();
  }
}
