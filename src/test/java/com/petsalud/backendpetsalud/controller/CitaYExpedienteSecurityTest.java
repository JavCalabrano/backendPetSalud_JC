package com.petsalud.backendpetsalud.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Pruebas de Seguridad y Endpoints - Modulo Clinico (Cita y ExpedienteMedico)")
class CitaYExpedienteSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private RecompensaRepository recompensaRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario cliente1;
    private Usuario cliente2;
    private Usuario empleado;
    private Usuario veterinario;
    private Usuario gerente;
    private Mascota mascotaCliente1;
    private Mascota mascotaCliente2;
    private LocalDateTime fechaFutura;

    @BeforeEach
    void setUp() {
        ventaRepository.deleteAll();
        recompensaRepository.deleteAll();
        notificacionRepository.deleteAll();
        expedienteMedicoRepository.deleteAll();
        citaRepository.deleteAll();
        mascotaRepository.deleteAll();
        productoRepository.deleteAll();
        usuarioRepository.deleteAll();

        cliente1 = crearUsuario("c1.clinico@petsalud.cl", "Clave1234!", "Ana", Rol.CLIENTE);
        cliente2 = crearUsuario("c2.clinico@petsalud.cl", "Clave1234!", "Pedro", Rol.CLIENTE);
        empleado = crearUsuario("emp.clinico@petsalud.cl", "Clave1234!", "Luis", Rol.EMPLEADO);
        veterinario = crearUsuario("vet.clinico@petsalud.cl", "Clave1234!", "Dra. Sofia", Rol.VETERINARIO);
        gerente = crearUsuario("ger.clinico@petsalud.cl", "Clave1234!", "Carlos", Rol.GERENTE);

        mascotaCliente1 = mascotaRepository.save(Mascota.builder()
                .nombre("Luna")
                .especie("Felino")
                .raza("Siames")
                .fechaNacimiento(LocalDate.of(2023, 3, 10))
                .sexo("Hembra")
                .propietario(cliente1)
                .build());

        mascotaCliente2 = mascotaRepository.save(Mascota.builder()
                .nombre("Rocky")
                .especie("Canino")
                .raza("Labrador")
                .fechaNacimiento(LocalDate.of(2021, 7, 20))
                .sexo("Macho")
                .propietario(cliente2)
                .build());

        fechaFutura = LocalDateTime.now().plusDays(3).withHour(10).withMinute(30).withSecond(0).withNano(0);
    }

    private Usuario crearUsuario(String email, String rawPassword, String nombre, Rol rol) {
        return usuarioRepository.save(Usuario.builder()
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .nombre(nombre)
                .apellido("PetSalud")
                .rol(rol)
                .build());
    }

    private String obtenerToken(String email, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("1. Rechaza con 401 accesos no autenticados a endpoints de citas y expedientes")
    void rechazaAccesosNoAutenticados() throws Exception {
        mockMvc.perform(get("/api/citas/mascota/" + mascotaCliente1.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/expedientes/mascota/" + mascotaCliente1.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("2. CLIENTE gestiona citas propias pero recibe 403 ante citas ajenas (anti-IDOR) o acciones de staff")
    void permisosYAntiIdorEnCitasParaCliente() throws Exception {
        String tokenCliente1 = obtenerToken("c1.clinico@petsalud.cl", "Clave1234!");
        String tokenCliente2 = obtenerToken("c2.clinico@petsalud.cl", "Clave1234!");
        String fechaIso = fechaFutura.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        // Cliente 1 agenda cita para su propia mascota
        MvcResult createResult = mockMvc.perform(post("/api/citas")
                        .param("mascotaId", mascotaCliente1.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .param("fechaHora", fechaIso)
                        .param("motivo", "Vacunacion anual")
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Agendada"))
                .andExpect(jsonPath("$.motivo").value("Vacunacion anual"))
                .andReturn();

        Long citaId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Cliente 1 consulta su propia cita y lista citas de su mascota
        mockMvc.perform(get("/api/citas/" + citaId)
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(citaId));

        mockMvc.perform(get("/api/citas/mascota/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citaList.length()").value(1));

        // Cliente 2 (otro propietario) NO puede ver, agendar ni cancelar citas de la mascota de Cliente 1
        mockMvc.perform(get("/api/citas/" + citaId)
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/citas/mascota/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/citas")
                        .param("mascotaId", mascotaCliente1.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .param("fechaHora", fechaFutura.plusHours(2).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                        .param("motivo", "Intento ajeno")
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/citas/" + citaId)
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        // Cliente 1 NO puede cambiar estado clinico ni listar agenda del veterinario o entre fechas
        mockMvc.perform(put("/api/citas/" + citaId + "/estado")
                        .param("estado", "Completada")
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/citas/veterinario/" + veterinario.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/citas/entre-fechas")
                        .param("inicio", fechaFutura.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                        .param("fin", fechaFutura.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isForbidden());

        // Cliente 1 cancela su propia cita (cambia estado a Cancelada)
        mockMvc.perform(delete("/api/citas/" + citaId)
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isNoContent());

        Cita citaCancelada = citaRepository.findById(citaId).orElseThrow();
        assertThat(citaCancelada.getEstado()).isEqualTo("Cancelada");
    }

    @Test
    @DisplayName("3. VETERINARIO gestiona agenda, cambia estados y valida conflictos/errores de formato (400/404)")
    void gestionDeCitasPorVeterinarioYValidaciones() throws Exception {
        String tokenVet = obtenerToken("vet.clinico@petsalud.cl", "Clave1234!");
        String fechaIso = fechaFutura.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        // Agendar primera cita
        MvcResult primera = mockMvc.perform(post("/api/citas")
                        .param("mascotaId", mascotaCliente1.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .param("fechaHora", fechaIso)
                        .param("motivo", "Control general")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andReturn();
        Long citaId = objectMapper.readTree(primera.getResponse().getContentAsString()).get("id").asLong();

        // Conflicto de horario en la misma fecha/hora -> 400 Bad Request
        mockMvc.perform(post("/api/citas")
                        .param("mascotaId", mascotaCliente2.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .param("fechaHora", fechaIso)
                        .param("motivo", "Choque de agenda")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El veterinario ya tiene una cita agendada en ese horario"));

        // Formato de fecha invalido -> 400 Bad Request (no 500)
        mockMvc.perform(post("/api/citas")
                        .param("mascotaId", mascotaCliente2.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .param("fechaHora", "2026-99-99")
                        .param("motivo", "Fecha invalida")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Formato de Fecha Invalido"));

        // Listar agenda por veterinario y entre fechas
        mockMvc.perform(get("/api/citas/veterinario/" + veterinario.getId())
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citaList.length()").value(1));

        mockMvc.perform(get("/api/citas/entre-fechas")
                        .param("inicio", fechaFutura.minusHours(1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                        .param("fin", fechaFutura.plusHours(1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citaList.length()").value(1));

        // Actualizar estado a Completada
        mockMvc.perform(put("/api/citas/" + citaId + "/estado")
                        .param("estado", "Completada")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"));

        // Cita inexistente -> 404 Not Found
        mockMvc.perform(get("/api/citas/99999")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("4. Expedientes medicos protegidos: solo VETERINARIO/GERENTE/ADMIN escriben, EMPLEADO bloqueado y CLIENTE sin IDOR")
    void permisosYPrivacidadEnExpedientesMedicos() throws Exception {
        String tokenVet = obtenerToken("vet.clinico@petsalud.cl", "Clave1234!");
        String tokenEmp = obtenerToken("emp.clinico@petsalud.cl", "Clave1234!");
        String tokenCliente1 = obtenerToken("c1.clinico@petsalud.cl", "Clave1234!");
        String tokenCliente2 = obtenerToken("c2.clinico@petsalud.cl", "Clave1234!");
        String tokenGerente = obtenerToken("ger.clinico@petsalud.cl", "Clave1234!");

        String bodyValido = """
                {
                  "descripcion": "Control dermatologico",
                  "diagnostico": "Alergia estacional leve",
                  "tratamiento": "Antihistaminico oral 7 dias"
                }
                """;

        // EMPLEADO no puede crear expedientes medicos (principio de minimo privilegio)
        mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", mascotaCliente1.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .header("Authorization", "Bearer " + tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyValido))
                .andExpect(status().isForbidden());

        // VETERINARIO crea expediente completo correctamente
        MvcResult created = mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", mascotaCliente1.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .header("Authorization", "Bearer " + tokenVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyValido))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnostico").value("Alergia estacional leve"))
                .andReturn();
        Long expId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // VETERINARIO recibe 400 si intenta guardar expediente incompleto
        mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", mascotaCliente1.getId().toString())
                        .param("veterinarioId", veterinario.getId().toString())
                        .header("Authorization", "Bearer " + tokenVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descripcion\":\"Solo nota\",\"diagnostico\":\"\",\"tratamiento\":\"\"}"))
                .andExpect(status().isBadRequest());

        // EMPLEADO no puede leer datos clinicos sensibles
        mockMvc.perform(get("/api/expedientes/" + expId)
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/expedientes/mascota/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenEmp))
                .andExpect(status().isForbidden());

        // CLIENTE 1 puede consultar el historial medico de SU propia mascota
        mockMvc.perform(get("/api/expedientes/" + expId)
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(expId));

        mockMvc.perform(get("/api/expedientes/mascota/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedienteMedicoList.length()").value(1));

        // CLIENTE 2 recibe 403 Forbidden al intentar ver expediente de la mascota de CLIENTE 1 (anti-IDOR)
        mockMvc.perform(get("/api/expedientes/" + expId)
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/expedientes/mascota/" + mascotaCliente1.getId())
                        .header("Authorization", "Bearer " + tokenCliente2))
                .andExpect(status().isForbidden());

        // VETERINARIO consulta expediente inexistente -> 404 Not Found
        mockMvc.perform(get("/api/expedientes/99999")
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isNotFound());

        // VETERINARIO NO puede eliminar expediente, GERENTE SI puede
        mockMvc.perform(delete("/api/expedientes/" + expId)
                        .header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/expedientes/" + expId)
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isNoContent());

        assertThat(expedienteMedicoRepository.findById(expId)).isEmpty();
    }
}
