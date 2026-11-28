package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias - UsuarioSecurity (Prevencion de IDOR)")
class UsuarioSecurityTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private VentaRepository ventaRepository;

    @InjectMocks
    private UsuarioSecurity usuarioSecurity;

    private Usuario clientePropietario;
    private Usuario otroCliente;
    private Authentication authPropietario;
    private Mascota mascotaPropia;
    private Mascota mascotaAjena;

    @BeforeEach
    void setUp() {
        clientePropietario = Usuario.builder()
                .id(1L)
                .email("ana@petsalud.cl")
                .password("hash")
                .rol(Rol.CLIENTE)
                .build();

        otroCliente = Usuario.builder()
                .id(2L)
                .email("pedro@petsalud.cl")
                .password("hash")
                .rol(Rol.CLIENTE)
                .build();

        UsuarioDetails details = new UsuarioDetails(clientePropietario);
        authPropietario = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());

        mascotaPropia = Mascota.builder().id(10L).nombre("Luna").propietario(clientePropietario).build();
        mascotaAjena = Mascota.builder().id(20L).nombre("Rocky").propietario(otroCliente).build();
    }

    @Test
    @DisplayName("esPropioUsuario valida identidad y rechaza autenticacion nula o no autenticada")
    void esPropioUsuario() {
        Authentication noAutenticado = new UsernamePasswordAuthenticationToken("anon", null);
        Authentication principalTexto = new UsernamePasswordAuthenticationToken("texto", null, java.util.List.of());

        assertThat(usuarioSecurity.esPropioUsuario(authPropietario, 1L)).isTrue();
        assertThat(usuarioSecurity.esPropioUsuario(authPropietario, 2L)).isFalse();
        assertThat(usuarioSecurity.esPropioUsuario(authPropietario, null)).isFalse();
        assertThat(usuarioSecurity.esPropioUsuario(null, 1L)).isFalse();
        assertThat(usuarioSecurity.esPropioUsuario(noAutenticado, 1L)).isFalse();
        assertThat(usuarioSecurity.esPropioUsuario(principalTexto, 1L)).isFalse();
    }

    @Test
    @DisplayName("esPropietarioDeMascota permite solo al dueno y rechaza terceros o mascotas inexistentes")
    void esPropietarioDeMascota() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascotaPropia));
        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(mascotaAjena));
        when(mascotaRepository.findById(30L)).thenReturn(Optional.of(Mascota.builder().id(30L).build()));
        when(mascotaRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(usuarioSecurity.esPropietarioDeMascota(authPropietario, 10L)).isTrue();
        assertThat(usuarioSecurity.esPropietarioDeMascota(authPropietario, 20L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeMascota(authPropietario, 30L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeMascota(authPropietario, 404L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeMascota(authPropietario, null)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeMascota(null, 10L)).isFalse();
    }

    @Test
    @DisplayName("esPropietarioDeCita permite solo al dueno de la mascota asociada")
    void esPropietarioDeCita() {
        Cita citaPropia = Cita.builder().id(100L).mascota(mascotaPropia).build();
        Cita citaAjena = Cita.builder().id(200L).mascota(mascotaAjena).build();
        Cita citaSinMascota = Cita.builder().id(300L).build();
        Cita citaMascotaSinDueno = Cita.builder().id(301L).mascota(Mascota.builder().id(31L).build()).build();

        when(citaRepository.findById(100L)).thenReturn(Optional.of(citaPropia));
        when(citaRepository.findById(200L)).thenReturn(Optional.of(citaAjena));
        when(citaRepository.findById(300L)).thenReturn(Optional.of(citaSinMascota));
        when(citaRepository.findById(301L)).thenReturn(Optional.of(citaMascotaSinDueno));
        when(citaRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(usuarioSecurity.esPropietarioDeCita(authPropietario, 100L)).isTrue();
        assertThat(usuarioSecurity.esPropietarioDeCita(authPropietario, 200L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeCita(authPropietario, 300L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeCita(authPropietario, 301L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeCita(authPropietario, 404L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeCita(authPropietario, null)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeCita(null, 100L)).isFalse();
    }

    @Test
    @DisplayName("esPropietarioDeExpediente permite solo al dueno de la mascota asociada")
    void esPropietarioDeExpediente() {
        ExpedienteMedico expPropio = ExpedienteMedico.builder().id(500L).mascota(mascotaPropia).build();
        ExpedienteMedico expAjeno = ExpedienteMedico.builder().id(600L).mascota(mascotaAjena).build();
        ExpedienteMedico expSinMascota = ExpedienteMedico.builder().id(700L).build();
        ExpedienteMedico expSinDueno = ExpedienteMedico.builder()
                .id(701L)
                .mascota(Mascota.builder().id(32L).build())
                .build();

        when(expedienteMedicoRepository.findById(500L)).thenReturn(Optional.of(expPropio));
        when(expedienteMedicoRepository.findById(600L)).thenReturn(Optional.of(expAjeno));
        when(expedienteMedicoRepository.findById(700L)).thenReturn(Optional.of(expSinMascota));
        when(expedienteMedicoRepository.findById(701L)).thenReturn(Optional.of(expSinDueno));
        when(expedienteMedicoRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(usuarioSecurity.esPropietarioDeExpediente(authPropietario, 500L)).isTrue();
        assertThat(usuarioSecurity.esPropietarioDeExpediente(authPropietario, 600L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeExpediente(authPropietario, 700L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeExpediente(authPropietario, 701L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeExpediente(authPropietario, 404L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeExpediente(authPropietario, null)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeExpediente(null, 500L)).isFalse();
    }

    @Test
    @DisplayName("esPropietarioDeVenta permite solo al cliente comprador")
    void esPropietarioDeVenta() {
        Venta ventaPropia = Venta.builder().id(800L).usuario(clientePropietario).build();
        Venta ventaAjena = Venta.builder().id(801L).usuario(otroCliente).build();
        Venta ventaSinUsuario = Venta.builder().id(802L).build();

        when(ventaRepository.findById(800L)).thenReturn(Optional.of(ventaPropia));
        when(ventaRepository.findById(801L)).thenReturn(Optional.of(ventaAjena));
        when(ventaRepository.findById(802L)).thenReturn(Optional.of(ventaSinUsuario));
        when(ventaRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(usuarioSecurity.esPropietarioDeVenta(authPropietario, 800L)).isTrue();
        assertThat(usuarioSecurity.esPropietarioDeVenta(authPropietario, 801L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeVenta(authPropietario, 802L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeVenta(authPropietario, 404L)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeVenta(authPropietario, null)).isFalse();
        assertThat(usuarioSecurity.esPropietarioDeVenta(null, 800L)).isFalse();
    }
}
