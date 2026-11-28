package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
@DisplayName("Pruebas Unitarias - CitaServiceImpl")
class CitaServiceImplTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CitaServiceImpl citaService;

    private Usuario propietario;
    private Usuario veterinario;
    private Mascota mascota;
    private LocalDateTime fechaFutura;

    @BeforeEach
    void setUp() {
        propietario = Usuario.builder()
                .id(1L)
                .email("cliente@petsalud.cl")
                .nombre("Camila")
                .apellido("Munoz")
                .rol(Rol.CLIENTE)
                .build();

        veterinario = Usuario.builder()
                .id(2L)
                .email("vet@petsalud.cl")
                .nombre("Dra. Valentina")
                .apellido("Rojas")
                .rol(Rol.VETERINARIO)
                .build();

        mascota = Mascota.builder()
                .id(10L)
                .nombre("Copito")
                .especie("Canino")
                .raza("Poodle")
                .fechaNacimiento(LocalDate.of(2022, 5, 14))
                .sexo("Macho")
                .propietario(propietario)
                .build();

        fechaFutura = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
    }

    @Test
    @DisplayName("Debe agendar cita correctamente con estado inicial Agendada y relaciones validas")
    void agendarCita_Exitoso() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(2L, fechaFutura, "Cancelada"))
                .thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocation -> {
            Cita guardada = invocation.getArgument(0);
            guardada.setId(100L);
            return guardada;
        });

        Cita resultado = citaService.agendarCita(10L, 2L, fechaFutura, "  Control anual de vacunas  ");

        assertThat(resultado.getId()).isEqualTo(100L);
        assertThat(resultado.getEstado()).isEqualTo("Agendada");
        assertThat(resultado.getMotivo()).isEqualTo("Control anual de vacunas");
        assertThat(resultado.getMascota()).isEqualTo(mascota);
        assertThat(resultado.getVeterinario()).isEqualTo(veterinario);
        assertThat(resultado.getFechaHora()).isEqualTo(fechaFutura);
        verify(citaRepository).save(any(Cita.class));
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si fechaHora es nula")
    void agendarCita_FechaNula_LanzaExcepcion() {
        assertThatThrownBy(() -> citaService.agendarCita(10L, 2L, null, "Control"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fecha y hora");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si fechaHora esta en el pasado")
    void agendarCita_FechaPasada_LanzaExcepcion() {
        LocalDateTime fechaPasada = LocalDateTime.now().minusHours(1);

        assertThatThrownBy(() -> citaService.agendarCita(10L, 2L, fechaPasada, "Urgencia"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("anterior a la actual");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si el motivo es nulo o vacio")
    void agendarCita_MotivoVacio_LanzaExcepcion() {
        assertThatThrownBy(() -> citaService.agendarCita(10L, 2L, fechaFutura, "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("motivo");

        assertThatThrownBy(() -> citaService.agendarCita(10L, 2L, fechaFutura, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("motivo");
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si la mascota no existe")
    void agendarCita_MascotaNoEncontrada_LanzaExcepcion() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> citaService.agendarCita(99L, 2L, fechaFutura, "Chequeo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Mascota no encontrada");
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si el veterinario no existe")
    void agendarCita_VeterinarioNoEncontrado_LanzaExcepcion() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> citaService.agendarCita(10L, 99L, fechaFutura, "Chequeo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Veterinario no encontrado");
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si el usuario asignado no tiene rol VETERINARIO")
    void agendarCita_UsuarioNoEsVeterinario_LanzaExcepcion() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));

        assertThatThrownBy(() -> citaService.agendarCita(10L, 1L, fechaFutura, "Chequeo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no tiene rol de veterinario");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe rechazar agendamiento si existe conflicto de horario para el veterinario")
    void agendarCita_ConflictoDeHorario_LanzaExcepcion() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(2L, fechaFutura, "Cancelada"))
                .thenReturn(true);

        assertThatThrownBy(() -> citaService.agendarCita(10L, 2L, fechaFutura, "Chequeo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ya tiene una cita agendada");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe obtener cita por ID existente y retornar vacio cuando no existe")
    void obtenerCitaPorId_ExistenteYNoExistente() {
        Cita cita = Cita.builder().id(5L).estado("Agendada").mascota(mascota).veterinario(veterinario).build();
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(citaService.obtenerCitaPorId(5L)).isPresent().contains(cita);
        assertThat(citaService.obtenerCitaPorId(404L)).isEmpty();
    }

    @Test
    @DisplayName("Debe actualizar estado de una cita Agendada a Completada")
    void actualizarEstadoCita_ACompletada_Exitoso() {
        Cita cita = Cita.builder()
                .id(5L)
                .estado("Agendada")
                .fechaHora(fechaFutura)
                .mascota(mascota)
                .veterinario(veterinario)
                .build();
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita actualizada = citaService.actualizarEstadoCita(5L, "Completada");

        assertThat(actualizada.getEstado()).isEqualTo("Completada");
        verify(citaRepository).save(cita);
    }

    @Test
    @DisplayName("Debe rechazar actualizacion con estado invalido o nulo")
    void actualizarEstadoCita_EstadoInvalido_LanzaExcepcion() {
        assertThatThrownBy(() -> citaService.actualizarEstadoCita(5L, "Reprogramada"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Estado de cita no valido");

        assertThatThrownBy(() -> citaService.actualizarEstadoCita(5L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Estado de cita no valido");
    }

    @Test
    @DisplayName("Debe rechazar actualizacion de estado cuando la cita no existe")
    void actualizarEstadoCita_CitaNoEncontrada_LanzaExcepcion() {
        when(citaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> citaService.actualizarEstadoCita(999L, "Completada"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cita no encontrada");
    }

    @Test
    @DisplayName("Debe impedir cambiar estado de una cita ya Completada o Cancelada")
    void actualizarEstadoCita_CitaFinalizada_LanzaExcepcion() {
        Cita citaCompletada = Cita.builder().id(6L).estado("Completada").build();
        Cita citaCancelada = Cita.builder().id(7L).estado("Cancelada").build();
        when(citaRepository.findById(6L)).thenReturn(Optional.of(citaCompletada));
        when(citaRepository.findById(7L)).thenReturn(Optional.of(citaCancelada));

        assertThatThrownBy(() -> citaService.actualizarEstadoCita(6L, "Cancelada"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Completada");

        assertThatThrownBy(() -> citaService.actualizarEstadoCita(7L, "Agendada"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cancelada");
    }

    @Test
    @DisplayName("Debe cancelar una cita Agendada cambiando su estado a Cancelada")
    void cancelarCita_Exitoso() {
        Cita cita = Cita.builder().id(8L).estado("Agendada").build();
        when(citaRepository.findById(8L)).thenReturn(Optional.of(cita));

        citaService.cancelarCita(8L);

        ArgumentCaptor<Cita> captor = ArgumentCaptor.forClass(Cita.class);
        verify(citaRepository).save(captor.capture());
        assertThat(captor.getValue().getEstado()).isEqualTo("Cancelada");
    }

    @Test
    @DisplayName("Debe lanzar excepcion al cancelar una cita inexistente o ya completada")
    void cancelarCita_InexistenteOCompletada_LanzaExcepcion() {
        when(citaRepository.findById(404L)).thenReturn(Optional.empty());
        Cita citaCompletada = Cita.builder().id(9L).estado("Completada").build();
        when(citaRepository.findById(9L)).thenReturn(Optional.of(citaCompletada));

        assertThatThrownBy(() -> citaService.cancelarCita(404L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cita no encontrada");

        assertThatThrownBy(() -> citaService.cancelarCita(9L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ya completada");
    }

    @Test
    @DisplayName("Debe listar citas por mascota y por veterinario")
    void listarCitasPorMascotaYVeterinario() {
        Cita cita = Cita.builder().id(1L).mascota(mascota).veterinario(veterinario).estado("Agendada").build();
        when(citaRepository.findByMascotaId(10L)).thenReturn(List.of(cita));
        when(citaRepository.findByVeterinarioId(2L)).thenReturn(List.of(cita));
        when(citaRepository.findByMascotaId(99L)).thenReturn(Collections.emptyList());

        assertThat(citaService.listarCitasPorMascota(10L)).containsExactly(cita);
        assertThat(citaService.listarCitasPorVeterinario(2L)).containsExactly(cita);
        assertThat(citaService.listarCitasPorMascota(99L)).isEmpty();
    }

    @Test
    @DisplayName("Debe listar citas en un rango de fechas valido y rechazar rangos invalidos")
    void listarCitasEntreFechas_ValidoEInvalido() {
        LocalDateTime inicio = fechaFutura;
        LocalDateTime fin = fechaFutura.plusDays(5);
        Cita cita = Cita.builder().id(1L).fechaHora(fechaFutura.plusDays(1)).estado("Agendada").build();

        when(citaRepository.findByFechaHoraBetween(inicio, fin)).thenReturn(List.of(cita));
        when(citaRepository.findByFechaHoraBetween(inicio, inicio)).thenReturn(List.of(cita));

        assertThat(citaService.listarCitasEntreFechas(inicio, fin)).containsExactly(cita);
        assertThat(citaService.listarCitasEntreFechas(inicio, inicio)).containsExactly(cita);

        assertThatThrownBy(() -> citaService.listarCitasEntreFechas(fin, inicio))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rango de fechas");

        assertThatThrownBy(() -> citaService.listarCitasEntreFechas(null, fin))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> citaService.listarCitasEntreFechas(inicio, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
