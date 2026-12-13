package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.entity.Mascota;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Ensamblador HATEOAS para la entidad Mascota.
 * Enlaza cada mascota con su propietario, sus citas agendadas, sus expedientes medicos
 * y las operaciones disponibles sobre el recurso.
 */
@Component
public class MascotaModelAssembler implements RepresentationModelAssembler<Mascota, EntityModel<Mascota>> {

    @Override
    public EntityModel<Mascota> toModel(Mascota mascota) {
        EntityModel<Mascota> model = EntityModel.of(mascota);

        if (mascota.getId() != null) {
            Long id = mascota.getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(id)).withSelfRel());
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(id)).withRel("citas"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(id))
                    .withRel("expedientes"));
            model.add(linkTo(methodOn(MascotaController.class).eliminarMascota(id)).withRel("eliminar"));
        }

        model.add(linkTo(methodOn(MascotaController.class).listarTodasLasMascotas()).withRel("mascotas"));

        if (mascota.getPropietario() != null && mascota.getPropietario().getId() != null) {
            Long propietarioId = mascota.getPropietario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(propietarioId))
                    .withRel("propietario"));
            model.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId))
                    .withRel("mascotas-propietario"));
        }

        return model;
    }

    public CollectionModel<EntityModel<Mascota>> toCollectionModel(List<Mascota> mascotas, Link selfLink) {
        List<EntityModel<Mascota>> modelos = mascotas.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(modelos, selfLink);
    }
}
