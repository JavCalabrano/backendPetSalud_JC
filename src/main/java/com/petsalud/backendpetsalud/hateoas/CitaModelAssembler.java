package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.entity.Cita;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Cita.
 * Agrega enlaces hipermedia dinamicos hacia la propia cita, la coleccion de citas,
 * la mascota y su historial clinico, el veterinario asignado y las transiciones
 * de estado disponibles (completar/cancelar) cuando la cita sigue Agendada.
 */
@Component
public class CitaModelAssembler implements RepresentationModelAssembler<Cita, EntityModel<Cita>> {

    @Override
    public EntityModel<Cita> toModel(Cita cita) {
        EntityModel<Cita> model = EntityModel.of(cita);

        if (cita.getId() != null) {
            model.add(linkTo(methodOn(CitaController.class).obtenerCitaPorId(cita.getId())).withSelfRel());
        }
        model.add(linkTo(methodOn(CitaController.class).listarTodasLasCitas()).withRel("citas"));

        if (cita.getMascota() != null && cita.getMascota().getId() != null) {
            Long mascotaId = cita.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                    .withRel("expedientes-mascota"));
        }

        if (cita.getVeterinario() != null && cita.getVeterinario().getId() != null) {
            Long veterinarioId = cita.getVeterinario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(veterinarioId)).withRel("veterinario"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId))
                    .withRel("agenda-veterinario"));
        }

        if (cita.getId() != null && "Agendada".equals(cita.getEstado())) {
            model.add(linkTo(methodOn(CitaController.class).actualizarEstadoCita(cita.getId(), "Completada"))
                    .withRel("completar"));
            model.add(linkTo(methodOn(CitaController.class).cancelarCita(cita.getId()))
                    .withRel("cancelar"));
        }

        return model;
    }

    public CollectionModel<EntityModel<Cita>> toCollectionModel(List<Cita> citas, Link selfLink) {
        List<EntityModel<Cita>> modelos = citas.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
