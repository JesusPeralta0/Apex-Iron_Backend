package com.apexiron.ecommerce.integration;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.apexiron.ecommerce.model.Usuario;
import com.apexiron.ecommerce.repository.UsuarioRepository;
import com.apexiron.ecommerce.service.EmailService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class CheckoutYResenasIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @MockitoBean
  private EmailService emailService;

  @Test
  @DisplayName("Checkout atomico hace rollback completo en 409 y reseñas recalculan la calificacion del producto")
  void checkoutAtomicoYResenasCompletas() throws Exception {
    // crear admin para dar de alta categoria y productos
    Usuario admin = new Usuario(
        "Admin", "Checkout", "admin.chk@apexiron.com",
        passwordEncoder.encode("AdminChk2026!"), "5500000010", "Central 10");
    admin.setIsAdmin(true);
    admin = usuarioRepository.saveAndFlush(admin);

    String adminBearer = "Bearer " + extraer(mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"correo\":\"admin.chk@apexiron.com\",\"contrasena\":\"AdminChk2026!\"}"))
        .andExpect(status().isOk())
        .andReturn(), "token");

    int catId = extraerInt(mockMvc.perform(post("/api/categorias")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "categoria": "Perifericos y Accesorios",
                  "nombre": "Teclados y Mouse",
                  "descripcion": "Perifericos gamer"
                }
                """))
        .andExpect(status().isCreated())
        .andReturn(), "idCategoria");

    int prodAId = extraerInt(mockMvc.perform(post("/api/productos")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Mouse Logitech G502 HERO",
                  "descripcion": "Sensor HERO 25K",
                  "precio": 100.00,
                  "stock": 10,
                  "categoriaId": %d,
                  "marca": "Logitech",
                  "modelo": "G502 HERO",
                  "calificacion": null,
                  "imagenes": ["/res/productos/g502-vf.png"]
                }
                """.formatted(catId)))
        .andExpect(status().isCreated())
        .andReturn(), "idProducto");

    int prodBId = extraerInt(mockMvc.perform(post("/api/productos")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Teclado Mecanico Redragon",
                  "descripcion": "Switches rojos",
                  "precio": 250.00,
                  "stock": 2,
                  "categoriaId": %d,
                  "marca": "Redragon",
                  "modelo": "K552",
                  "calificacion": 4.0,
                  "imagenes": ["/res/productos/k552-vf.png"]
                }
                """.formatted(catId)))
        .andExpect(status().isCreated())
        .andReturn(), "idProducto");

    // registrar y verificar 2 clientes
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Ana",
                  "apellido": "Perez",
                  "correo": "ana.chk@apexiron.com",
                  "contrasena": "ClientePass1!",
                  "telefono": "5511112222",
                  "direccion": "Calle 1"
                }
                """))
        .andExpect(status().isCreated());
    ArgumentCaptor<String> otpAna = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoVerificacion(eq("ana.chk@apexiron.com"), eq("Ana"), otpAna.capture(), anyInt());
    MvcResult reg1 = mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"correo\":\"ana.chk@apexiron.com\",\"codigo\":\"" + otpAna.getValue() + "\"}"))
        .andExpect(status().isOk())
        .andReturn();
    String cliente1Bearer = "Bearer " + extraer(reg1, "token");
    int cliente1Id = objectMapper.readTree(reg1.getResponse().getContentAsString()).get("usuario").get("id").asInt();

    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Luis",
                  "apellido": "Diaz",
                  "correo": "luis.chk@apexiron.com",
                  "contrasena": "ClientePass2!",
                  "telefono": "5533334444",
                  "direccion": "Calle 2"
                }
                """))
        .andExpect(status().isCreated());
    ArgumentCaptor<String> otpLuis = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoVerificacion(eq("luis.chk@apexiron.com"), eq("Luis"), otpLuis.capture(), anyInt());
    MvcResult reg2 = mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"correo\":\"luis.chk@apexiron.com\",\"codigo\":\"" + otpLuis.getValue() + "\"}"))
        .andExpect(status().isOk())
        .andReturn();
    String cliente2Bearer = "Bearer " + extraer(reg2, "token");
    int cliente2Id = objectMapper.readTree(reg2.getResponse().getContentAsString()).get("usuario").get("id").asInt();

    // 1. Checkout atomico falla en el 2o producto -> debe revertir pedido y stock del 1o
    mockMvc.perform(post("/api/pedidos/checkout")
            .header(HttpHeaders.AUTHORIZATION, cliente1Bearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "estado": "PAGADO",
                  "metodoPago": "Tarjeta de Crédito / Débito",
                  "nombreEnvio": "Ana Perez",
                  "telefonoEnvio": "5511112222",
                  "direccionEnvio": "Calle 1",
                  "items": [
                    { "idProducto": %d, "cantidad": 3 },
                    { "idProducto": %d, "cantidad": 5 }
                  ]
                }
                """.formatted(prodAId, prodBId)))
        .andExpect(status().isConflict());

    mockMvc.perform(get("/api/productos/" + prodAId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(10));
    mockMvc.perform(get("/api/pedidos/usuario/" + cliente1Id)
            .header(HttpHeaders.AUTHORIZATION, cliente1Bearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));

    // 2. Checkout atomico valido crea pedido, 2 detalles, calcula total=800 y descuenta stock
    MvcResult checkoutOk = mockMvc.perform(post("/api/pedidos/checkout")
            .header(HttpHeaders.AUTHORIZATION, cliente1Bearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "estado": "PENDIENTE",
                  "metodoPago": "Transferencia SPEI",
                  "nombreEnvio": "Ana Perez",
                  "telefonoEnvio": "5511112222",
                  "direccionEnvio": "Calle 1",
                  "referenciaPago": "SPEI-998877",
                  "items": [
                    { "idProducto": %d, "cantidad": 3 },
                    { "idProducto": %d, "cantidad": 2 }
                  ]
                }
                """.formatted(prodAId, prodBId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.pedido.usuarioId").value(cliente1Id))
        .andExpect(jsonPath("$.pedido.total").value(800.00))
        .andExpect(jsonPath("$.pedido.referenciaPago").value("SPEI-998877"))
        .andExpect(jsonPath("$.detalles.length()").value(2))
        .andReturn();

    JsonNode chkJson = objectMapper.readTree(checkoutOk.getResponse().getContentAsString());
    int pedidoId = chkJson.get("pedido").get("idPedido").asInt();
    int det1Id = chkJson.get("detalles").get(0).get("idDetalle").asInt();
    int det2Id = chkJson.get("detalles").get(1).get("idDetalle").asInt();

    mockMvc.perform(get("/api/productos/" + prodAId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(7));
    mockMvc.perform(get("/api/productos/" + prodBId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(0));

    // 3. Reseñas: lectura publica, escritura solo autenticada, promedio automatico y permisos de borrado
    mockMvc.perform(get("/api/productos/" + prodAId + "/resenas"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));

    mockMvc.perform(post("/api/productos/" + prodAId + "/resenas")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"calificacion\":5,\"comentario\":\"Excelente precision\"}"))
        .andExpect(status().isUnauthorized());

    int resena1Id = extraerInt(mockMvc.perform(post("/api/productos/" + prodAId + "/resenas")
            .header(HttpHeaders.AUTHORIZATION, cliente1Bearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"calificacion\":5,\"comentario\":\"Excelente precision y ergonomia\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nombreUsuario").value("Ana Perez"))
        .andExpect(jsonPath("$.calificacion").value(5))
        .andReturn(), "idResena");

    int resena2Id = extraerInt(mockMvc.perform(post("/api/productos/" + prodAId + "/resenas")
            .header(HttpHeaders.AUTHORIZATION, cliente2Bearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"calificacion\":4,\"comentario\":\"Muy bueno, cable algo rigido\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.nombreUsuario").value("Luis Diaz"))
        .andReturn(), "idResena");

    // promedio de 5 y 4 = 4.5
    mockMvc.perform(get("/api/productos/" + prodAId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.calificacion").value(4.5));

    mockMvc.perform(get("/api/productos/" + prodAId + "/resenas"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));

    // cliente 2 no puede borrar reseña de cliente 1
    mockMvc.perform(delete("/api/productos/" + prodAId + "/resenas/" + resena1Id)
            .header(HttpHeaders.AUTHORIZATION, cliente2Bearer))
        .andExpect(status().isForbidden());

    // cliente 1 borra su reseña -> promedio queda en 4.0
    mockMvc.perform(delete("/api/productos/" + prodAId + "/resenas/" + resena1Id)
            .header(HttpHeaders.AUTHORIZATION, cliente1Bearer))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/productos/" + prodAId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.calificacion").value(4.0));

    // admin borra la reseña restante -> calificacion vuelve a null
    mockMvc.perform(delete("/api/productos/" + prodAId + "/resenas/" + resena2Id)
            .header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/productos/" + prodAId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.calificacion").value(nullValue()));

    // limpieza en orden inverso
    mockMvc.perform(delete("/api/detalles-pedido/" + det1Id).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/detalles-pedido/" + det2Id).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/pedidos/" + pedidoId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/productos/" + prodAId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/productos/" + prodBId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/categorias/" + catId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/usuarios/" + cliente1Id).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/usuarios/" + cliente2Id).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    usuarioRepository.deleteById(admin.getId());
  }

  private String extraer(MvcResult result, String campo) throws Exception {
    return objectMapper.readTree(result.getResponse().getContentAsString()).get(campo).asText();
  }

  private int extraerInt(MvcResult result, String campo) throws Exception {
    return objectMapper.readTree(result.getResponse().getContentAsString()).get(campo).asInt();
  }
}
