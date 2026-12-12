package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.ApiSecuredResponses;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes médicos", description = "Gestión de expedientes médicos")
@ApiSecuredResponses
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @PostMapping
    @Operation(summary = "Registra la consulta en el expediente médico con el ID de la mascota, veterinario y el texto de registro")
    @ApiResponse(responseCode = "200", description = "Registro completado")
    @ApiResponse(responseCode = "404", description = "Mascota o veterinario no existe", content = @Content)
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN')")
    public ResponseEntity<ExpedienteMedico> agregarRegistro(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @RequestBody ExpedienteMedico registro) {
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, registro);
        return ResponseEntity.ok(nuevoRegistro);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un registro médico por el ID del expediente")
    @ApiResponse(responseCode = "200", description = "Expediente encontrado")
    @ApiResponse(responseCode = "404", description = "Expediente no existe", content = @Content)
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeExpediente(authentication, #id))")
    public ResponseEntity<ExpedienteMedico> obtenerRegistroPorId(@PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Obtiene los expedientes de una mascota por el ID de la mascota")
    @ApiResponse(responseCode = "200", description = "Lista de expedientes médicos encontrado")
    @ApiResponse(responseCode = "404", description = "Mascota no existe", content = @Content)
    @PreAuthorize("hasAnyRole('VETERINARIO', 'GERENTE', 'ADMIN') or (hasRole('CLIENTE') and @seguridadUsuario.esPropietarioDeMascota(authentication, #mascotaId))")
    public ResponseEntity<List<ExpedienteMedico>> listarRegistrosPorMascota(@PathVariable Long mascotaId) {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId);
        return ResponseEntity.ok(registros);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un expediente por su ID")
    @ApiResponse(responseCode = "204", description = "Expediente eliminado")
    @ApiResponse(responseCode = "404", description = "Expediente no existe", content = @Content)
    @PreAuthorize("hasAnyRole('GERENTE', 'ADMIN')")
    public ResponseEntity<Void> eliminarRegistro(@PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }
}
