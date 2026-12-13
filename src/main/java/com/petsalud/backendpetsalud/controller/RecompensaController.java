package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.hateoas.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.service.RecompensaService;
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
@RequestMapping("/api/recompensas")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @Autowired
    private RecompensaModelAssembler recompensaModelAssembler;

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarTodasLasRecompensas() {
        List<Recompensa> recompensas = recompensaService.listarTodasLasRecompensas();
        return ResponseEntity.ok(recompensaModelAssembler.toCollectionModel(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarTodasLasRecompensas()).withSelfRel()
        ));
    }

    @PostMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @PathVariable Long usuarioId,
            @RequestBody Recompensa recompensa) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, recompensa);
        return ResponseEntity.ok(recompensaModelAssembler.toModel(nuevaRecompensa));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENTE', 'EMPLEADO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(@PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(recompensaModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropioUsuario(authentication, #usuarioId))")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @PathVariable Long usuarioId) {
        List<Recompensa> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId);
        return ResponseEntity.ok(recompensaModelAssembler.toCollectionModel(
                recompensas,
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel()
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarRecompensa(@PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}
