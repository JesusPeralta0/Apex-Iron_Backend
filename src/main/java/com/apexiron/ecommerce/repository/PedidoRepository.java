package com.apexiron.ecommerce.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apexiron.ecommerce.model.Pedido;

// repositorio jpa para operaciones crud de pedido
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

  // busca pedidos pertenecientes a un usuario especifico
  List<Pedido> findByUsuario_Id(Integer usuarioId);

  // se agrego esta consulta para comprobar si un usuario tiene pedidos sin cargar todos sus registros en memoria al intentar eliminarlo
  boolean existsByUsuario_Id(Integer usuarioId);

  // busca pedidos filtrados por estado
  List<Pedido> findByEstado(String estado);

  // busca pedidos filtrados por fecha
  List<Pedido> findByFechaPedido(LocalDate fechaPedido);
}
