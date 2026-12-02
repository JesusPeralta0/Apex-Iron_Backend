package com.apexiron.ecommerce.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.apexiron.ecommerce.dto.CheckoutRequestDTO;
import com.apexiron.ecommerce.dto.CheckoutResponseDTO;
import com.apexiron.ecommerce.dto.PedidoRequestDTO;
import com.apexiron.ecommerce.dto.PedidoResponseDTO;
import com.apexiron.ecommerce.service.PedidoService;

// controlador rest para pedidos
@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping
    public List<PedidoResponseDTO> obtenerTodos() {
        return pedidoService.obtenerTodos();
    }

    @GetMapping("/{idPedido}")
    public PedidoResponseDTO obtenerPorId(@PathVariable("idPedido") Integer idPedido) {
        return pedidoService.obtenerPorId(idPedido);
    }

    @GetMapping("/usuario/{usuarioId}")
    public List<PedidoResponseDTO> obtenerPorUsuario(@PathVariable("usuarioId") Integer usuarioId) {
        return pedidoService.obtenerPorUsuario(usuarioId);
    }

    @GetMapping("/estado/{estado}")
    public List<PedidoResponseDTO> obtenerPorEstado(@PathVariable("estado") String estado) {
        return pedidoService.obtenerPorEstado(estado);
    }

    @GetMapping("/fecha/{fecha}")
    public List<PedidoResponseDTO> obtenerPorFecha(@PathVariable("fecha") LocalDate fecha) {
        return pedidoService.obtenerPorFecha(fecha);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoResponseDTO crear(@RequestBody PedidoRequestDTO request) {
        return pedidoService.crear(request);
    }

    // crea el pedido, registra todos sus detalles y descuenta stock en una sola transaccion atomica
    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutResponseDTO realizarCheckout(@RequestBody CheckoutRequestDTO request) {
        return pedidoService.realizarCheckout(request);
    }

    @PutMapping("/{idPedido}")
    public PedidoResponseDTO actualizar(
            @PathVariable("idPedido") Integer idPedido, @RequestBody PedidoRequestDTO request) {
        return pedidoService.actualizar(idPedido, request);
    }

    // cambia solo el estado, ejemplo: patch /api/pedidos/1/estado?estado=enviado
    @PatchMapping("/{idPedido}/estado")
    public PedidoResponseDTO actualizarEstado(
            @PathVariable("idPedido") Integer idPedido, @RequestParam("estado") String estado) {
        return pedidoService.actualizarEstado(idPedido, estado);
    }

    @DeleteMapping("/{idPedido}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("idPedido") Integer idPedido) {
        pedidoService.eliminar(idPedido);
    }
}