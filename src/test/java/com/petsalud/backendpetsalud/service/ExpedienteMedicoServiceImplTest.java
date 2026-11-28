package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - ExpedienteMedicoServiceImpl")
class ExpedienteMedicoServiceImplTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteService;

    private Usuario veterinario;
    private Usuario empleado;
    private Mascota mascota;

    @BeforeEach
    void setUp() {
        Usuario propietario = Usuario.builder()
                .id(1L)
                .email("dueno@petsalud.cl")
                .nombre("Ana")
                .rol(Rol.CLIENTE)
                .build();

        veterinario = Usuario.builder()
                .id(3L)
                .email("dra.sofia@petsalud.cl")
                .nombre("Dra. Sofia")
                .rol(Rol.VETERINARIO)
                .build();

        empleado = Usuario.builder()
                .id(4L)
                .email("empleado@petsalud.cl")
                .nombre("Diego")
                .rol(Rol.EMPLEADO)
                .build();

        mascota = Mascota.builder()
                .id(20L)
                .nombre("Luna")
                .especie("Felino")
                .raza("Siames")
                .fechaNacimiento(LocalDate.of(2023, 3, 10))
                .sexo("Hembra")
                .propietario(propietario)
                .build();
    }

    @Test
    @DisplayName("Debe registrar un expediente medico completo asociado a mascota y veterinario")
    void agregarRegistro_Completo_Exitoso() {
        ExpedienteMedico entrada = ExpedienteMedico.builder()
                .descripcion("  Consulta por decaimiento  ")
                .diagnostico("  Gastritis leve  ")
                .tratamiento("  Dieta blanda por 5 dias  ")
                .build();

        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(veterinario));
        when(expedienteMedicoRepository.save(any(ExpedienteMedico.class))).thenAnswer(inv -> {
            ExpedienteMedico guardado = inv.getArgument(0);
            guardado.setId(50L);
            return guardado;
        });

        ExpedienteMedico resultado = expedienteService.agregarRegistro(20L, 3L, entrada);

        assertThat(resultado.getId()).isEqualTo(50L);
        assertThat(resultado.getMascota()).isEqualTo(mascota);
        assertThat(resultado.getVeterinario()).isEqualTo(veterinario);
        assertThat(resultado.getFecha()).isNotNull();
        assertThat(resultado.getDescripcion()).isEqualTo("Consulta por decaimiento");
        assertThat(resultado.getDiagnostico()).isEqualTo("Gastritis leve");
        assertThat(resultado.getTratamiento()).isEqualTo("Dieta blanda por 5 dias");
        verify(expedienteMedicoRepository).save(entrada);
    }

    @Test
    @DisplayName("Debe rechazar registro medico nulo o incompleto sin descripcion, diagnostico o tratamiento")
    void agregarRegistro_Incompleto_LanzaExcepcion() {
        ExpedienteMedico sinDescripcion = ExpedienteMedico.builder()
                .descripcion(" ")
                .diagnostico("Sano")
                .tratamiento("Ninguno")
                .build();
        ExpedienteMedico sinDiagnostico = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico(null)
                .tratamiento("Vacuna")
                .build();
        ExpedienteMedico sinTratamiento = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico("Otitis")
                .tratamiento("")
                .build();

        assertThatThrownBy(() -> expedienteService.agregarRegistro(20L, 3L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("descripcion, diagnostico y tratamiento");

        assertThatThrownBy(() -> expedienteService.agregarRegistro(20L, 3L, sinDescripcion))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> expedienteService.agregarRegistro(20L, 3L, sinDiagnostico))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> expedienteService.agregarRegistro(20L, 3L, sinTratamiento))
                .isInstanceOf(IllegalArgumentException.class);

        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar registro medico si la mascota no existe")
    void agregarRegistro_MascotaNoEncontrada_LanzaExcepcion() {
        ExpedienteMedico entrada = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico("Sano")
                .tratamiento("Desparasitacion")
                .build();
        when(mascotaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expedienteService.agregarRegistro(999L, 3L, entrada))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Mascota no encontrada");
    }

    @Test
    @DisplayName("Debe rechazar registro medico si el veterinario no existe")
    void agregarRegistro_VeterinarioNoEncontrado_LanzaExcepcion() {
        ExpedienteMedico entrada = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico("Sano")
                .tratamiento("Desparasitacion")
                .build();
        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expedienteService.agregarRegistro(20L, 999L, entrada))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Veterinario no encontrado");
    }

    @Test
    @DisplayName("Debe rechazar registro medico si el usuario asignado no posee rol VETERINARIO")
    void agregarRegistro_UsuarioSinRolVeterinario_LanzaExcepcion() {
        ExpedienteMedico entrada = ExpedienteMedico.builder()
                .descripcion("Control")
                .diagnostico("Sano")
                .tratamiento("Vacuna")
                .build();
        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(empleado));

        assertThatThrownBy(() -> expedienteService.agregarRegistro(20L, 4L, entrada))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rol VETERINARIO");
        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe obtener un expediente por ID cuando existe y retornar vacio si no existe")
    void obtenerRegistroPorId_ExistenteYNoExistente() {
        ExpedienteMedico expediente = ExpedienteMedico.builder()
                .id(50L)
                .diagnostico("Sano")
                .mascota(mascota)
                .veterinario(veterinario)
                .build();
        when(expedienteMedicoRepository.findById(50L)).thenReturn(Optional.of(expediente));
        when(expedienteMedicoRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(expedienteService.obtenerRegistroPorId(50L)).isPresent().contains(expediente);
        assertThat(expedienteService.obtenerRegistroPorId(404L)).isEmpty();
    }

    @Test
    @DisplayName("Debe listar historial medico de una mascota o lista vacia si no posee registros")
    void listarRegistrosPorMascota() {
        ExpedienteMedico exp1 = ExpedienteMedico.builder().id(1L).diagnostico("Vacunacion").build();
        ExpedienteMedico exp2 = ExpedienteMedico.builder().id(2L).diagnostico("Control").build();
        when(expedienteMedicoRepository.findByMascotaId(20L)).thenReturn(List.of(exp1, exp2));
        when(expedienteMedicoRepository.findByMascotaId(99L)).thenReturn(Collections.emptyList());

        assertThat(expedienteService.listarRegistrosPorMascota(20L)).containsExactly(exp1, exp2);
        assertThat(expedienteService.listarRegistrosPorMascota(99L)).isEmpty();
    }

    @Test
    @DisplayName("Debe eliminar un expediente existente y lanzar excepcion si no existe")
    void eliminarRegistro_ExistenteYNoExistente() {
        when(expedienteMedicoRepository.existsById(50L)).thenReturn(true);
        when(expedienteMedicoRepository.existsById(404L)).thenReturn(false);

        expedienteService.eliminarRegistro(50L);
        verify(expedienteMedicoRepository).deleteById(50L);

        assertThatThrownBy(() -> expedienteService.eliminarRegistro(404L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Expediente medico no encontrado");
        verify(expedienteMedicoRepository, never()).deleteById(404L);
    }
}
