package com.apexiron.ecommerce.integration;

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
class FlujoCompraIntegrationTest {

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

    // se subio una imagen de producto con sesion de administrador y se verifico su descarga publica
    byte[] pngValido = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02};
    MockMultipartFile archivoImg = new MockMultipartFile("files", "frontal.png", MediaType.IMAGE_PNG_VALUE, pngValido);
    MvcResult uploadResult = mockMvc.perform(multipart("/api/productos/imagenes")
            .file(archivoImg)
            .header(HttpHeaders.AUTHORIZATION, adminBearer))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.urls.length()").value(1))
        .andReturn();
    String imagenSubidaUrl = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
        .get("urls").get(0).asText();

    mockMvc.perform(get(imagenSubidaUrl))
        .andExpect(status().isOk());

    // se creo un producto con marca, modelo, calificacion e imagenes normalizadas
    MvcResult prodResult = mockMvc.perform(post("/api/productos")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "nombre": "Procesador AMD Ryzen 5 7600",
                  "descripcion": "Procesador Zen 4 de 6 nucleos",
                  "precio": 500.00,
                  "stock": 10,
                  "categoriaId": %d,
                  "marca": "AMD",
                  "modelo": "100-100001015BOX",
                  "calificacion": 4.8,
                  "imagenes": ["%s", "/res/productos/ryzen-vl.png"]
                }
                """.formatted(categoriaId, imagenSubidaUrl)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.stock").value(10))
        .andExpect(jsonPath("$.marca").value("AMD"))
        .andExpect(jsonPath("$.modelo").value("100-100001015BOX"))
        .andExpect(jsonPath("$.categoriaGrupo").value("Suplementos"))
        .andExpect(jsonPath("$.calificacion").value(4.8))
        .andExpect(jsonPath("$.imagenes.length()").value(2))
        .andExpect(jsonPath("$.imagenes[0]").value(imagenSubidaUrl))
        .andReturn();
    int productoId = extraerInt(prodResult, "idProducto");

    // se verifico la busqueda por marca y modelo mediante ?q= y ?nombre=
    mockMvc.perform(get("/api/productos").param("q", "1015box"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].idProducto").value(productoId));

    // se reemplazo la galeria del producto desde el endpoint dedicado de imagenes
    mockMvc.perform(put("/api/productos/" + productoId + "/imagenes")
            .header(HttpHeaders.AUTHORIZATION, adminBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "imagenes": ["/res/productos/ryzen-vf.png", "/res/productos/ryzen-vp.png"]
                }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.imagenes.length()").value(2))
        .andExpect(jsonPath("$.imagenes[0]").value("/res/productos/ryzen-vf.png"));

    // se registro un cliente por la ruta publica de autenticacion y se verifico su correo para obtener su token jwt
    mockMvc.perform(post("/api/auth/register")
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
        .andExpect(jsonPath("$.requiereVerificacion").value(true));

    ArgumentCaptor<String> otpLaura = ArgumentCaptor.forClass(String.class);
    verify(emailService).enviarCodigoVerificacion(
        eq("laura.flujo@apexiron.com"), eq("Laura"), otpLaura.capture(), anyInt());
    MvcResult userResult = mockMvc.perform(post("/api/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "correo": "laura.flujo@apexiron.com",
                  "codigo": "%s"
                }
                """.formatted(otpLaura.getValue())))
        .andExpect(status().isOk())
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

    // se registro un pedido autenticado vinculado al cliente creado incluyendo datos de checkout
    MvcResult pedidoResult = mockMvc.perform(post("/api/pedidos")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "fechaPedido": "2026-12-01",
                  "estado": "PENDIENTE",
                  "usuarioId": %d,
                  "metodoPago": "Pago en OXXO",
                  "nombreEnvio": "Laura Actualizada",
                  "telefonoEnvio": "5598765432",
                  "direccionEnvio": "Av. Reforma 999",
                  "referenciaPago": "4829 1039 5512 88"
                }
                """.formatted(usuarioId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.usuarioId").value(usuarioId))
        .andExpect(jsonPath("$.metodoPago").value("Pago en OXXO"))
        .andExpect(jsonPath("$.nombreEnvio").value("Laura Actualizada"))
        .andExpect(jsonPath("$.telefonoEnvio").value("5598765432"))
        .andExpect(jsonPath("$.direccionEnvio").value("Av. Reforma 999"))
        .andExpect(jsonPath("$.referenciaPago").value("4829 1039 5512 88"))
        .andExpect(jsonPath("$.total").value(0.00))
        .andReturn();
    int pedidoId = extraerInt(pedidoResult, "idPedido");

    // se agrego un detalle de pedido y se verifico el calculo del subtotal, total del pedido y descuento de inventario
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

    mockMvc.perform(get("/api/pedidos/" + pedidoId)
            .header(HttpHeaders.AUTHORIZATION, clienteBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1500.00));

    mockMvc.perform(get("/api/pedidos/usuario/" + usuarioId)
            .header(HttpHeaders.AUTHORIZATION, clienteBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].total").value(1500.00));

    mockMvc.perform(get("/api/productos/" + productoId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(7));

    // se aumento la cantidad del detalle para comprobar el recalculo del subtotal, total del pedido y nuevo descuento de inventario
    mockMvc.perform(patch("/api/detalles-pedido/" + detalleId + "/cantidad")
            .header(HttpHeaders.AUTHORIZATION, clienteBearer)
            .param("cantidad", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subtotal").value(2500.00));

    mockMvc.perform(get("/api/pedidos/" + pedidoId)
            .header(HttpHeaders.AUTHORIZATION, clienteBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(2500.00));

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
