package com.apexiron.ecommerce.controller;

import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.service.DetallePedidoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/detalles-pedido")
public class DetallePedidoController {

    private final DetallePedidoService service;

    public DetallePedidoController(DetallePedidoService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public DetallePedidoResponseDTO obtener(@PathVariable Integer id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/pedido/{idPedido}")
    public List<DetallePedidoResponseDTO> porPedido(@PathVariable Integer idPedido) {
        return service.listarPorPedido(idPedido);
    }

    @GetMapping("/producto/{idProducto}")
    public List<DetallePedidoResponseDTO> porProducto(@PathVariable Integer idProducto) {
        return service.listarPorProducto(idProducto);
    }
}