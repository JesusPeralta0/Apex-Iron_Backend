package com.apexiron.ecommerce.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// expone de forma estatica las imagenes subidas al servidor bajo /uploads/**
@Configuration
public class WebConfig implements WebMvcConfigurer {

  private final String uploadsDir;

  public WebConfig(@Value("${app.uploads.dir:uploads}") String uploadsDir) {
    this.uploadsDir = uploadsDir;
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    Path rutaAbsoluta = Paths.get(uploadsDir).toAbsolutePath().normalize();
    String ubicacion = rutaAbsoluta.toUri().toString();
    if (!ubicacion.endsWith("/")) {
      ubicacion = ubicacion + "/";
    }
    registry.addResourceHandler("/uploads/**")
        .addResourceLocations(ubicacion);
  }
}
