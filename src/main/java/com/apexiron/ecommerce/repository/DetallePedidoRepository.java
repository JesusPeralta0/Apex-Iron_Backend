package com.apexiron.ecommerce.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.apexiron.ecommerce.model.DetallePedido;

@Repository
public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Integer> {

    // agregue entitygraph en las consultas para cargar pedido y producto de una sola vez y evitar consultas extra al mapear el dto
    @Override
    @EntityGraph(attributePaths = {"pedido", "producto"})
    List<DetallePedido> findAll();

    // cargue pedido y producto con entitygraph para evitar que hibernate dispare una consulta extra al leer el id o nombre del producto
    @Override
    @EntityGraph(attributePaths = {"pedido", "producto"})
    Optional<DetallePedido> findById(Integer id);

    // agregue entitygraph aqui porque al listar los detalles de un pedido se generaban consultas repetidas por cada producto en modo lazy
    @EntityGraph(attributePaths = {"pedido", "producto"})
    List<DetallePedido> findByPedidoIdPedido(Integer idPedido);

    // agregue entitygraph en la busqueda por producto para traer las relaciones listas y no penalizar el rendimiento al convertir a dto
    @EntityGraph(attributePaths = {"pedido", "producto"})
    List<DetallePedido> findByProductoId(Integer idProducto);
}
