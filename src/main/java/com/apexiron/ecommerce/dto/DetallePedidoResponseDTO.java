package com.apexiron.ecommerce.dto;

import java.math.BigDecimal;

public class DetallePedidoResponseDTO {

    private Integer idDetalle;
    private Integer idPedido;
    private Integer idProducto;
    // agregue nombreproducto para que el frontend pueda mostrar el resumen del pedido sin hacer peticiones extra por cada producto
    private String nombreProducto;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal subtotal;

    // agregue constructor vacio explicito para asegurar la deserializacion con jackson al tener otro constructor con parametros
    public DetallePedidoResponseDTO() {
    }

    // agregue constructor completo para armar el dto mas limpio desde el servicio y facilitar las pruebas unitarias
    public DetallePedidoResponseDTO(
            Integer idDetalle,
            Integer idPedido,
            Integer idProducto,
            String nombreProducto,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal subtotal) {
        this.idDetalle = idDetalle;
        this.idPedido = idPedido;
        this.idProducto = idProducto;
        this.nombreProducto = nombreProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
    }

    public Integer getIdDetalle() { return idDetalle; }
    public void setIdDetalle(Integer idDetalle) { this.idDetalle = idDetalle; }

    public Integer getIdPedido() { return idPedido; }
    public void setIdPedido(Integer idPedido) { this.idPedido = idPedido; }

    public Integer getIdProducto() { return idProducto; }
    public void setIdProducto(Integer idProducto) { this.idProducto = idProducto; }

    // agregue getter y setter de nombreproducto para exponer el nombre del producto en la respuesta json
    public String getNombreProducto() { return nombreProducto; }
    public void setNombreProducto(String nombreProducto) { this.nombreProducto = nombreProducto; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
