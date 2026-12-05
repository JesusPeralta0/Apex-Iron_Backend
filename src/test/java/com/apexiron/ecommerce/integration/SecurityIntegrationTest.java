package com.apexiron.ecommerce.integration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.mock.web.MockMultipartFile;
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
class SecurityIntegrationTest {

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
  @DisplayName("Rutas publicas funcionan sin token y rutas protegidas devuelven 401 JSON sin token o con token invalido")
  void rutasPublicasYProtegidasSinToken() throws Exception {
    mockMvc.perform(get("/api/health")).andExpect(status().isOk());
    mockMvc.perform(get("/api/categorias")).andExpect(status().isOk());
    mockMvc.perform(get("/api/productos")).andExpect(status().isOk());

    mockMvc.perform(get("/api/auth/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.error").value("Unauthorized"))
        .andExpect(jsonPath("$.path").value("/api/auth/me"));

    mockMvc.perform(get("/api/usuarios"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401));

    mockMvc.perform(get("/api/auth/me")
            .header(HttpHeaders.AUTHORIZATION, "Bearer token.falso.invalido"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401));
  }

  @Test
  @DisplayName("Registro cifra contrasena con BCrypt, ignora intentos de escalar isAdmin y valida roles y propiedad de recursos")
  void rolesPropiedadBcryptYProteccionIsAdmin() throws Exception {
    // se registro al usuario a intentando enviar isAdmin en true para comprobar que se ignora y siempre queda en falso
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "UsuarioA",
                  "apellido": "Cliente",
                  "correo": "usera.sec@apexiron.com",
                  "contrasena": "UserAPass2026!",
                  "telefono": "5511111111",
                  "direccion": "Calle A 1",
                  "isAdmin": true
                }
                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.requiereVerificacion").value(true));
    MvcResult regA = verificarCorreoYAutenticar("usera.sec@apexiron.com", "UsuarioA");
    String tokenA = "Bearer " + extraerString(regA, "token");
    int idA = extraerUsuarioId(regA);

    // se comprobo que la contrasena guardada en base de datos esta cifrada con bcrypt y no en texto plano
    Usuario guardadoA = usuarioRepository.findById(idA).orElseThrow();
    assertNotEquals("UserAPass2026!", guardadoA.getContrasena());
    assertTrue(passwordEncoder.matches("UserAPass2026!", guardadoA.getContrasena()));
    assertFalse(guardadoA.getIsAdmin());

    // se registro al usuario b para validar que el usuario a no puede leer ni modificar recursos ajenos
    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "UsuarioB",
                  "apellido": "Cliente",
                  "correo": "userb.sec@apexiron.com",
                  "contrasena": "UserBPass2026!",
                  "telefono": "5522222222",
                  "direccion": "Calle B 2"
                }
                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.requiereVerificacion").value(true));
    MvcResult regB = verificarCorreoYAutenticar("userb.sec@apexiron.com", "UsuarioB");
    String tokenB = "Bearer " + extraerString(regB, "token");
    int idB = extraerUsuarioId(regB);

    // se comprobo que login con contrasena incorrecta devuelve 401
    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "usera.sec@apexiron.com",
                  "contrasena": "ClaveEquivocada1!"
                }
                """))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401));

    // se comprobo que un cliente normal recibe 403 en rutas exclusivas de administrador
    mockMvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403));

    mockMvc.perform(post("/api/categorias")
            .header(HttpHeaders.AUTHORIZATION, tokenA)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "categoria": "Ropa",
                  "nombre": "Playeras",
                  "descripcion": "Ropa deportiva"
                }
                """))
        .andExpect(status().isForbidden());

    MockMultipartFile imgCliente = new MockMultipartFile(
        "files", "foto.png", MediaType.IMAGE_PNG_VALUE,
        new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
    mockMvc.perform(multipart("/api/productos/imagenes")
            .file(imgCliente)
            .header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden());

    mockMvc.perform(put("/api/productos/1/imagenes")
            .header(HttpHeaders.AUTHORIZATION, tokenA)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"imagenes\":[\"/res/productos/a.png\"]}"))
        .andExpect(status().isForbidden());

    // se comprobo que el usuario a recibe 403 al intentar acceder o modificar el perfil del usuario b
    mockMvc.perform(get("/api/usuarios/" + idB).header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden());

    mockMvc.perform(put("/api/usuarios/" + idB)
            .header(HttpHeaders.AUTHORIZATION, tokenA)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Hack",
                  "apellido": "Intento",
                  "correo": "userb.sec@apexiron.com",
                  "telefono": "5522222222",
                  "direccion": "Calle B 2"
                }
                """))
        .andExpect(status().isForbidden());

    mockMvc.perform(delete("/api/usuarios/" + idB).header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden());

    // se creo un pedido para el usuario b y se verifico que el usuario a no puede verlo ni crear pedidos para b
    MvcResult pedidoBRes = mockMvc.perform(post("/api/pedidos")
            .header(HttpHeaders.AUTHORIZATION, tokenB)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "fechaPedido": "2026-12-01",
                  "estado": "PENDIENTE",
                  "usuarioId": %d
                }
                """.formatted(idB)))
        .andExpect(status().isCreated())
        .andReturn();
    int pedidoBId = extraerInt(pedidoBRes, "idPedido");

    mockMvc.perform(post("/api/pedidos")
            .header(HttpHeaders.AUTHORIZATION, tokenA)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "fechaPedido": "2026-12-01",
                  "estado": "PENDIENTE",
                  "usuarioId": %d
                }
                """.formatted(idB)))
        .andExpect(status().isForbidden());

    mockMvc.perform(get("/api/pedidos/" + pedidoBId).header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden());

    mockMvc.perform(get("/api/pedidos/usuario/" + idB).header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden());

    mockMvc.perform(get("/api/detalles-pedido/pedido/" + pedidoBId).header(HttpHeaders.AUTHORIZATION, tokenA))
        .andExpect(status().isForbidden());

    mockMvc.perform(patch("/api/pedidos/" + pedidoBId + "/estado")
            .header(HttpHeaders.AUTHORIZATION, tokenB)
            .param("estado", "PAGADO"))
        .andExpect(status().isForbidden());

    // se promovio un administrador directo en base de datos para comprobar acceso administrativo completo
    Usuario admin = new Usuario(
        "AdminSec",
        "Root",
        "admin.sec@apexiron.com",
        passwordEncoder.encode("AdminSec2026!"),
        "5533333333",
        "Oficina 2");
    admin.setIsAdmin(true);
    admin = usuarioRepository.saveAndFlush(admin);

    MvcResult loginAdmin = mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "admin.sec@apexiron.com",
                  "contrasena": "AdminSec2026!"
                }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.usuario.isAdmin").value(true))
        .andReturn();
    String adminBearer = "Bearer " + extraerString(loginAdmin, "token");

    mockMvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isOk());

    mockMvc.perform(patch("/api/pedidos/" + pedidoBId + "/estado")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .param("estado", "PAGADO"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.estado").value("PAGADO"));

    // limpieza de datos creados en la prueba
    mockMvc.perform(delete("/api/pedidos/" + pedidoBId).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/usuarios/" + idA).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/usuarios/" + idB).header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isNoContent());
    usuarioRepository.deleteById(admin.getId());
  }

  private MvcResult verificarCorreoYAutenticar(String correo, String nombre) throws Exception {
    ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoVerificacion(eq(correo), eq(nombre), otpCaptor.capture(), anyInt());
    return mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "%s",
                  "codigo": "%s"
                }
                """.formatted(correo, otpCaptor.getValue())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.usuario.isAdmin").value(false))
        .andReturn();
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
