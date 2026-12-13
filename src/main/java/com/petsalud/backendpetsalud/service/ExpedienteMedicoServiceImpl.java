package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ExpedienteMedicoServiceImpl implements ExpedienteMedicoService {

    private final ExpedienteMedicoRepository expedienteMedicoRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;

    @Autowired
    public ExpedienteMedicoServiceImpl(
            ExpedienteMedicoRepository expedienteMedicoRepository,
            MascotaRepository mascotaRepository,
            UsuarioRepository usuarioRepository) {
        this.expedienteMedicoRepository = expedienteMedicoRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public ExpedienteMedico agregarRegistro(Long mascotaId, Long veterinarioId, ExpedienteMedico registro) {
        if (registro == null
                || registro.getDescripcion() == null || registro.getDescripcion().isBlank()
                || registro.getDiagnostico() == null || registro.getDiagnostico().isBlank()
                || registro.getTratamiento() == null || registro.getTratamiento().isBlank()) {
            throw new IllegalArgumentException(
                    "El expediente medico debe incluir descripcion, diagnostico y tratamiento");
        }

        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() -> new IllegalArgumentException("Mascota no encontrada"));

        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new IllegalArgumentException("Veterinario no encontrado"));

        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new IllegalArgumentException(
                    "Solo un usuario con rol VETERINARIO puede registrar un expediente medico");
        }

        registro.setMascota(mascota);
        registro.setVeterinario(veterinario);
        registro.setFecha(LocalDateTime.now());
        registro.setDescripcion(registro.getDescripcion().trim());
        registro.setDiagnostico(registro.getDiagnostico().trim());
        registro.setTratamiento(registro.getTratamiento().trim());

        return expedienteMedicoRepository.save(registro);
    }

    @Override
    public Optional<ExpedienteMedico> obtenerRegistroPorId(Long id) {
        return expedienteMedicoRepository.findById(id);
    }

    @Override
    public List<ExpedienteMedico> listarRegistrosPorMascota(Long mascotaId) {
        return expedienteMedicoRepository.findByMascotaId(mascotaId);
    }

    @Override
    public List<ExpedienteMedico> listarTodosLosRegistros() {
        return expedienteMedicoRepository.findAll();
    }

    @Override
    public void eliminarRegistro(Long id) {
        if (!expedienteMedicoRepository.existsById(id)) {
            throw new IllegalArgumentException("Expediente medico no encontrado");
        }
        expedienteMedicoRepository.deleteById(id);
    }
}
