package com.apexiron.ecommerce.dto;

// cree este dto de entrada porque faltaba recibir los datos al crear un detalle y no conviene exponer la entidad ni aceptar precios del cliente
public class DetallePedidoRequestDTO {

    private Integer idPedido;
    private Integer idProducto;
    private Integer cantidad;

    // deje el constructor vacio porque jackson lo necesita para deserializar el json de las peticiones
    public DetallePedidoRequestDTO() {
    }

    // agregue el constructor completo para facilitar la creacion del dto en pruebas y dentro del proyecto
    public DetallePedidoRequestDTO(Integer idPedido, Integer idProducto, Integer cantidad) {
        this.idPedido = idPedido;
        this.idProducto = idProducto;
        this.cantidad = cantidad;
    }

    public Integer getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(Integer idPedido) {
        this.idPedido = idPedido;
    }

    public Integer getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(Integer idProducto) {
        this.idProducto = idProducto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}
