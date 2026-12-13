package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad ExpedienteMedico.
 * Enlaza cada ficha clinica con su mascota, su historial completo, sus citas medicas,
 * el veterinario firmante y la operacion de eliminacion.
 */
@Component
public class ExpedienteMedicoModelAssembler
        implements RepresentationModelAssembler<ExpedienteMedico, EntityModel<ExpedienteMedico>> {

    @Override
    public EntityModel<ExpedienteMedico> toModel(ExpedienteMedico expediente) {
        EntityModel<ExpedienteMedico> model = EntityModel.of(expediente);

        if (expediente.getId() != null) {
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).obtenerRegistroPorId(expediente.getId()))
                    .withSelfRel());
        }
        model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosRegistros()).withRel("expedientes"));

        if (expediente.getMascota() != null && expediente.getMascota().getId() != null) {
            Long mascotaId = expediente.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                    .withRel("historial-mascota"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId))
                    .withRel("citas-mascota"));
        }

        if (expediente.getVeterinario() != null && expediente.getVeterinario().getId() != null) {
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(expediente.getVeterinario().getId()))
                    .withRel("veterinario"));
        }

        if (expediente.getId() != null) {
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).eliminarRegistro(expediente.getId()))
                    .withRel("eliminar"));
        }

        return model;
    }

    public CollectionModel<EntityModel<ExpedienteMedico>> toCollectionModel(
            List<ExpedienteMedico> expedientes, Link selfLink) {
        List<EntityModel<ExpedienteMedico>> modelos = expedientes.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
