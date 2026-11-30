package com.apexiron.ecommerce.service;

import com.apexiron.ecommerce.dto.DetallePedidoResponseDTO;
import com.apexiron.ecommerce.model.DetallePedido;
import com.apexiron.ecommerce.repository.DetallePedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DetallePedidoServiceImpl implements DetallePedidoService {

    private final DetallePedidoRepository repository;

    public DetallePedidoServiceImpl(DetallePedidoRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public DetallePedidoResponseDTO buscarPorId(Integer id) {
        DetallePedido d = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Detalle no encontrado: " + id));
        return toDTO(d);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DetallePedidoResponseDTO> listarPorPedido(Integer idPedido) {
        return repository.findByPedidoIdPedido(idPedido).stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DetallePedidoResponseDTO> listarPorProducto(Integer idProducto) {
        return repository.findByProductoId(idProducto).stream().map(this::toDTO).toList();
    }

    private DetallePedidoResponseDTO toDTO(DetallePedido d) {
        DetallePedidoResponseDTO dto = new DetallePedidoResponseDTO();
        dto.setIdDetalle(d.getIdDetalle());
        dto.setIdPedido(d.getPedido().getIdPedido());
        dto.setIdProducto(d.getProducto().getIdProducto());
        dto.setCantidad(d.getCantidad());
        dto.setPrecioUnitario(d.getPrecioUnitario());
        dto.setSubtotal(d.getSubtotal());
        return dto;
    }
}
