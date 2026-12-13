package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.hateoas.MascotaModelAssembler;
import com.petsalud.backendpetsalud.service.MascotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/mascotas")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private MascotaModelAssembler mascotaModelAssembler;

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarTodasLasMascotas() {
        List<Mascota> mascotas = mascotaService.listarTodasLasMascotas();
        return ResponseEntity.ok(mascotaModelAssembler.toCollectionModel(
                mascotas,
                linkTo(methodOn(MascotaController.class).listarTodasLasMascotas()).withSelfRel()
        ));
    }

    @PostMapping("/propietario/{propietarioId}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #propietarioId))")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @PathVariable Long propietarioId,
            @RequestBody Mascota mascota) {
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        return ResponseEntity.ok(mascotaModelAssembler.toModel(nuevaMascota));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #id))")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(@PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(mascotaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #id))")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
            @PathVariable Long id,
            @RequestBody Mascota mascota) {
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
        return ResponseEntity.ok(mascotaModelAssembler.toModel(mascotaActualizada));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarMascota(@PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/propietario/{propietarioId}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #propietarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
            @PathVariable Long propietarioId) {
        List<Mascota> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId);
        return ResponseEntity.ok(mascotaModelAssembler.toCollectionModel(
                mascotas,
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withSelfRel()
        ));
    }
}
