package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Componente auxiliar de autorizacion a nivel de objeto (prevencion de IDOR)
 * para garantizar que un CLIENTE solo acceda a sus propios datos personales,
 * mascotas, citas y expedientes medicos.
 */
@Component("seguridadUsuario")
public class UsuarioSecurity {

    private final MascotaRepository mascotaRepository;
    private final CitaRepository citaRepository;
    private final ExpedienteMedicoRepository expedienteMedicoRepository;

    @Autowired
    public UsuarioSecurity(
            MascotaRepository mascotaRepository,
            CitaRepository citaRepository,
            ExpedienteMedicoRepository expedienteMedicoRepository) {
        this.mascotaRepository = mascotaRepository;
        this.citaRepository = citaRepository;
        this.expedienteMedicoRepository = expedienteMedicoRepository;
    }

    public boolean esPropioUsuario(Authentication authentication, Long usuarioId) {
        Long authUserId = extraerUsuarioId(authentication);
        return authUserId != null && usuarioId != null && usuarioId.equals(authUserId);
    }

    public boolean esPropietarioDeMascota(Authentication authentication, Long mascotaId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || mascotaId == null) {
            return false;
        }
        return mascotaRepository.findById(mascotaId)
                .map(mascota -> mascota.getPropietario() != null
                        && authUserId.equals(mascota.getPropietario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeCita(Authentication authentication, Long citaId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || citaId == null) {
            return false;
        }
        return citaRepository.findById(citaId)
                .map(cita -> cita.getMascota() != null
                        && cita.getMascota().getPropietario() != null
                        && authUserId.equals(cita.getMascota().getPropietario().getId()))
                .orElse(false);
    }

    public boolean esPropietarioDeExpediente(Authentication authentication, Long expedienteId) {
        Long authUserId = extraerUsuarioId(authentication);
        if (authUserId == null || expedienteId == null) {
            return false;
        }
        return expedienteMedicoRepository.findById(expedienteId)
                .map(expediente -> expediente.getMascota() != null
                        && expediente.getMascota().getPropietario() != null
                        && authUserId.equals(expediente.getMascota().getPropietario().getId()))
                .orElse(false);
    }

    private Long extraerUsuarioId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UsuarioDetails usuarioDetails) {
            return usuarioDetails.getId();
        }
        return null;
    }
}
