package com.apexiron.ecommerce.security;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.apexiron.ecommerce.exception.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

// se creo la configuracion de seguridad sin estado para proteger rutas con tokens y separar accesos publicos, de usuario y de administrador
@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      JwtService jwtService,
      ObjectMapper objectMapper) throws Exception {

    JwtAuthenticationFilter jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtService);

    http
        .csrf(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(ex -> ex
            .authenticationEntryPoint((request, response, authException) ->
                writeError(
                    request,
                    response,
                    objectMapper,
                    HttpStatus.UNAUTHORIZED,
                    "No autenticado. Se requiere un token JWT válido."))
            .accessDeniedHandler((request, response, accessDeniedException) ->
                writeError(
                    request,
                    response,
                    objectMapper,
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para realizar esta acción.")))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .requestMatchers("/api/health").permitAll()
            .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
            .requestMatchers(HttpMethod.POST,
                "/api/auth/register",
                "/api/auth/verify-email",
                "/api/auth/resend-verification",
                "/api/auth/login",
                "/api/auth/forgot-password",
                "/api/auth/reset-password").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()

            // catalogo publico en lectura; reseñas abiertas a clientes autenticados; administracion solo para administradores
            .requestMatchers(HttpMethod.GET, "/api/categorias", "/api/categorias/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/productos/*/resenas").authenticated()
            .requestMatchers(HttpMethod.DELETE, "/api/productos/*/resenas/*").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/categorias", "/api/categorias/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/categorias/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/categorias/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/productos", "/api/productos/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/productos/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/productos/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/productos/**").hasRole("ADMIN")

            // gestion de usuarios listados y creacion administrativa restringidos a administradores
            .requestMatchers(HttpMethod.GET, "/api/usuarios").hasRole("ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/usuarios").hasRole("ADMIN")
            .requestMatchers("/api/usuarios/**").authenticated()

            // pedidos con consultas globales y cambios de estado solo para administradores
            .requestMatchers(HttpMethod.GET, "/api/pedidos").hasRole("ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/pedidos/estado/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/pedidos/fecha/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/pedidos/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PATCH, "/api/pedidos/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/pedidos/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/pedidos/usuario/**").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/pedidos/**").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/pedidos", "/api/pedidos/checkout").authenticated()

            // detalles de pedido con consultas globales solo para administradores
            .requestMatchers(HttpMethod.GET, "/api/detalles-pedido").hasRole("ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/detalles-pedido/producto/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/detalles-pedido").authenticated()
            .requestMatchers("/api/detalles-pedido/**").authenticated()

            .anyRequest().authenticated())
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }

  private void writeError(
      HttpServletRequest request,
      HttpServletResponse response,
      ObjectMapper objectMapper,
      HttpStatus status,
      String message) throws IOException {
    response.setStatus(status.value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    ApiErrorResponse body = ApiErrorResponse.of(
        status.value(), status.getReasonPhrase(), message, request.getRequestURI());
    objectMapper.writeValue(response.getWriter(), body);
  }
}
