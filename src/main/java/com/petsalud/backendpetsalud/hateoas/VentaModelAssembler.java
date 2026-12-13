package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Venta;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Venta.
 * Conecta cada transaccion con el cliente comprador, su historial de compras,
 * sus recompensas acumuladas y los productos adquiridos.
 */
@Component
public class VentaModelAssembler implements RepresentationModelAssembler<Venta, EntityModel<Venta>> {

    @Override
    public EntityModel<Venta> toModel(Venta venta) {
        EntityModel<Venta> model = EntityModel.of(venta);

        if (venta.getId() != null) {
            model.add(linkTo(methodOn(VentaController.class).obtenerVentaPorId(venta.getId())).withSelfRel());
        }
        model.add(linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withRel("ventas"));

        if (venta.getUsuario() != null && venta.getUsuario().getId() != null) {
            Long usuarioId = venta.getUsuario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("cliente"));
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId))
                    .withRel("ventas-usuario"));
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                    .withRel("recompensas-usuario"));
        }

        model.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("catalogo-productos"));

        if (venta.getProductos() != null) {
            Set<Long> productosProcesados = new LinkedHashSet<>();
            for (Producto producto : venta.getProductos()) {
                if (producto != null && producto.getId() != null && productosProcesados.add(producto.getId())) {
                    model.add(linkTo(methodOn(ProductoController.class).obtenerProductoPorId(producto.getId()))
                            .withRel("producto-" + producto.getId()));
                }
            }
        }

        return model;
    }

    public CollectionModel<EntityModel<Venta>> toCollectionModel(List<Venta> ventas, Link selfLink) {
        List<EntityModel<Venta>> modelos = ventas.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
