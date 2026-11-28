# Semana 6 — Desarrollo Backend II (PBY2202)
## Aplicando mecanismos de autenticación en microservicios y validando su implementación con pruebas unitarias
### Avance de Informe Técnico — Parte Persona 1 (Entorno, Módulo Clínico `Cita` / `ExpedienteMedico` y Seguridad)

| Campo | Detalle |
|---|---|
| **Integrantes** | *(Completar nombres de Persona 1 y Persona 2)* |
| **Asignatura** | Desarrollo Backend II (PBY2202) |
| **Carrera** | *(Completar carrera)* |
| **Profesor** | *(Completar nombre del docente)* |
| **Fecha** | *(Completar fecha de entrega)* |
| **Repositorio GitHub** | *(Pegar enlace HTTPS final del repositorio)* |

---

## 1. Resumen técnico del avance respecto a las semanas anteriores

Durante las **semanas 4 y 5**, el trabajo sobre el backend de **Clínica Veterinaria PetSalud** (desarrollado con **Spring Boot 3.3.6**, **Java 17** y **Spring Data JPA**) se centró en analizar los riesgos de seguridad del sistema y consolidar una arquitectura de autenticación y autorización acorde a buenas prácticas OWASP y a la normativa chilena de protección de datos personales (Ley N° 19.628 / Ley N° 21.719):

- **Autenticación sin estado (Stateless) con JWT (`JJWT 0.12.6`)**: Mediante `JwtUtil` y `JwtAuthenticationFilter` se implementó la emisión y validación criptográfica de tokens firmados con `HMAC-SHA256`, evitando el uso de sesiones en servidor (`SessionCreationPolicy.STATELESS`).
- **Protección de credenciales con `BCryptPasswordEncoder`**: Las contraseñas se almacenan con hash irreversible y sal aleatoria (factor 10), y el atributo `password` permanece oculto en las respuestas JSON (`JsonProperty.Access.WRITE_ONLY`).
- **Autorización basada en roles (RBAC) y defensa en profundidad**: Se definieron cinco roles (`CLIENTE`, `EMPLEADO`, `VETERINARIO`, `GERENTE`, `ADMIN`) con doble capa de control: reglas declarativas por ruta/método HTTP en `SecurityConfig` y anotaciones `@PreAuthorize` a nivel de controlador.
- **Control de acceso a nivel de objeto (anti-IDOR) y monitoreo de seguridad**: Se incorporó el componente `UsuarioSecurity` (`@seguridadUsuario`), el servicio de auditoría y bloqueo por fuerza bruta (`SecurityAuditService`, HTTP `429`), cabeceras HTTP de endurecimiento (`CSP`, `X-Content-Type-Options`, `X-Frame-Options`, `HSTS`) y un manejador global de excepciones (`GlobalExceptionHandler`) para impedir filtración de trazas internas.

Esta base arquitectónica permitió que en la **Semana 6** el enfoque evolucionara desde la implementación defensiva hacia la **verificación automatizada y cuantificable**: aislar las reglas de negocio críticas mediante **pruebas unitarias con JUnit 5 y Mockito**, comprobar el cumplimiento efectivo de los controles de autenticación/autorización en los endpoints mediante **MockMvc + JWT reales**, medir objetivamente la **cobertura de código con JaCoCo** y detectar debilidades ocultas tanto en seguridad como en lógica de dominio para corregirlas de forma trazable.

---

## 2. Descripción paso a paso de la configuración del entorno de pruebas unitarias

Para asegurar una ejecución reproducible, independiente de una base de datos externa y con reportes automáticos en formatos **HTML y XML**, se configuró el entorno del proyecto Maven siguiendo la estructura estándar:

```text
backendpetsalud/
├── pom.xml
└── src/
    ├── main/java/com/petsalud/backendpetsalud/
    │   ├── controller/   # CitaController, ExpedienteMedicoController, etc.
    │   ├── entity/       # Cita, ExpedienteMedico, Mascota, Venta, Usuario, Rol...
    │   ├── repository/   # Interfaces Spring Data JPA
    │   ├── security/     # SecurityConfig, JwtUtil, UsuarioSecurity, GlobalExceptionHandler...
    │   └── service/      # CitaServiceImpl, ExpedienteMedicoServiceImpl, etc.
    └── test/
        ├── java/com/petsalud/backendpetsalud/
        │   ├── controller/  # CitaYExpedienteSecurityTest
        │   ├── security/    # UsuarioSecurityTest
        │   ├── service/     # CitaServiceImplTest, ExpedienteMedicoServiceImplTest
        │   ├── BackendpetsaludApplicationTests.java
        │   └── SecurityIntegrationTests.java
        └── resources/
            └── application.properties   # Perfil de pruebas con H2 en memoria
```

### Paso 1: Verificación de dependencias de pruebas en `pom.xml`
Se verificó la presencia de las dependencias base en `pom.xml` (gestionadas por `spring-boot-starter-parent` 3.3.6):
- `org.springframework.boot:spring-boot-starter-test` (`scope: test`): provee **JUnit 5 (Jupiter)**, **Mockito**, **AssertJ**, **Hamcrest** y **Spring MockMvc**.
- `org.springframework.security:spring-security-test` (`scope: test`): habilita el soporte para pruebas de autenticación y autorización de Spring Security.
- `com.h2database:h2` (`scope: runtime`): motor relacional en memoria configurado en `src/test/resources/application.properties` (`jdbc:h2:mem:petsalud_test;MODE=MySQL`, `ddl-auto=create-drop`, `petsalud.seed.enabled=false`) para aislar completamente el entorno de pruebas.

### Paso 2: Configuración de Maven Surefire y JaCoCo para reportes HTML y XML
Se configuró `jacoco-maven-plugin` **0.8.13** junto con `maven-surefire-plugin` **3.5.2** en `pom.xml`. Se incorporó `@{argLine}` en la configuración de Surefire para que el agente de instrumentación de JaCoCo y el agente `byte-buddy-agent` (requerido por Mockito en Java 17) operen simultáneamente sin sobrescribirse:

```xml
<properties>
    <java.version>17</java.version>
    <maven-surefire-plugin.version>3.5.2</maven-surefire-plugin.version>
    <jacoco-maven-plugin.version>0.8.13</jacoco-maven-plugin.version>
</properties>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-surefire-plugin</artifactId>
            <configuration>
                <argLine>@{argLine} -javaagent:${settings.localRepository}/net/bytebuddy/byte-buddy-agent/${byte-buddy.version}/byte-buddy-agent-${byte-buddy.version}.jar</argLine>
            </configuration>
        </plugin>
        <plugin>
            <groupId>org.jacoco</groupId>
            <artifactId>jacoco-maven-plugin</artifactId>
            <version>${jacoco-maven-plugin.version}</version>
            <executions>
                <execution>
                    <id>prepare-agent</id>
                    <goals>
                        <goal>prepare-agent</goal>
                    </goals>
                </execution>
                <execution>
                    <id>report</id>
                    <phase>test</phase>
                    <goals>
                        <goal>report</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

### Paso 3: Ejecución y rutas de reportes generados
Con un único comando se limpian artefactos previos, se compila el proyecto, se ejecutan todas las pruebas unitarias y de seguridad, y se generan automáticamente los reportes en XML y HTML:

```bash
./mvnw clean test
```

- **Reportes XML y TXT de JUnit/Surefire**: `target/surefire-reports/TEST-*.xml` y `target/surefire-reports/*.txt`
- **Reporte HTML interactivo de cobertura JaCoCo**: `target/site/jacoco/index.html`
- **Reportes XML y CSV de cobertura JaCoCo**: `target/site/jacoco/jacoco.xml` y `target/site/jacoco/jacoco.csv`

---

## 3. Diseño y justificación de las pruebas unitarias (Módulo Clínico y Seguridad — Persona 1)

El diseño de pruebas aplicó el patrón **AAA (Arrange–Act–Assert)** separando dos niveles complementarios:
1. **Pruebas unitarias puras (`@ExtendWith(MockitoExtension.class)`)**: verifican la lógica de negocio y el control de propiedad de recursos aislando la base de datos mediante mocks (`@Mock` e `@InjectMocks`), lo que entrega ejecución en milisegundos y cobertura precisa de cada rama y caso límite.
2. **Pruebas de seguridad y controladores (`@SpringBootTest` + `@AutoConfigureMockMvc`)**: ejecutan peticiones HTTP reales con tokens JWT firmados para validar la integración completa de filtros de autenticación, reglas RBAC en `SecurityConfig`, `@PreAuthorize`, control anti-IDOR y respuestas JSON de `GlobalExceptionHandler`.

### 3.1. Entidad y Servicio `Cita` — `CitaServiceImplTest` (17 casos de prueba)
**Justificación:** La gestión de citas involucra reglas críticas de negocio (asignación a veterinarios válidos, prevención de choques de agenda y ciclo de vida de estados `Agendada` / `Completada` / `Cancelada`).

| Escenario | Tipo | Qué valida |
|---|---|---|
| `agendarCita_Exitoso` | Éxito | Crea cita en estado `"Agendada"`, asocia mascota y usuario `VETERINARIO`, normaliza motivo (`trim`) y persiste. |
| `agendarCita_FechaNula_LanzaExcepcion` | Error | Rechaza fecha nula con `IllegalArgumentException` sin invocar `save`. |
| `agendarCita_FechaPasada_LanzaExcepcion` | Caso límite | Impide agendar citas con fecha/hora anterior al instante actual. |
| `agendarCita_MotivoVacio_LanzaExcepcion` | Error | Rechaza motivo nulo o compuesto solo por espacios en blanco. |
| `agendarCita_MascotaNoEncontrada_LanzaExcepcion` | Error | Verifica integridad referencial cuando la mascota no existe. |
| `agendarCita_VeterinarioNoEncontrado_LanzaExcepcion` | Error | Verifica integridad referencial cuando el veterinario no existe. |
| `agendarCita_UsuarioNoEsVeterinario_LanzaExcepcion` | Seguridad/Negocio | Impide asignar un usuario con rol `CLIENTE` (u otro no clínico) como veterinario. |
| `agendarCita_ConflictoDeHorario_LanzaExcepcion` | Caso límite | Detecta choque horario del veterinario (ignorando citas canceladas) y bloquea duplicación. |
| `obtenerCitaPorId_ExistenteYNoExistente` | Éxito / Límite | Retorna `Optional` presente si existe y `Optional.empty()` si no existe. |
| `actualizarEstadoCita_ACompletada_Exitoso` | Éxito | Permite transición válida desde `Agendada` hacia `Completada`. |
| `actualizarEstadoCita_EstadoInvalido_LanzaExcepcion` | Error | Rechaza estados nulos o fuera del catálogo permitido (`Agendada`, `Completada`, `Cancelada`). |
| `actualizarEstadoCita_CitaNoEncontrada_LanzaExcepcion` | Error | Lanza excepción si el ID de la cita no existe. |
| `actualizarEstadoCita_CitaFinalizada_LanzaExcepcion` | Caso límite | Impide alterar el estado de citas que ya están `Completada` o `Cancelada`. |
| `cancelarCita_Exitoso` | Éxito | Marca la cita como `"Cancelada"` preservando historial y liberando el bloque horario. |
| `cancelarCita_InexistenteOCompletada_LanzaExcepcion` | Error / Límite | Impide cancelar citas inexistentes o que ya fueron atendidas (`Completada`). |
| `listarCitasPorMascotaYVeterinario` | Éxito / Límite | Comprueba consultas por mascota, por veterinario y resultado vacío. |
| `listarCitasEntreFechas_ValidoEInvalido` | Éxito / Límite / Error | Valida rango normal, límite `inicio == fin` y rechaza rangos invertidos o con extremos nulos. |

### 3.2. Entidad y Servicio `ExpedienteMedico` — `ExpedienteMedicoServiceImplTest` (8 casos de prueba)
**Justificación:** Los expedientes contienen datos clínicos sensibles; es indispensable asegurar que todo registro esté completo (descripción, diagnóstico y tratamiento) y emitido exclusivamente por un profesional con rol `VETERINARIO`.

| Escenario | Tipo | Qué valida |
|---|---|---|
| `agregarRegistro_Completo_Exitoso` | Éxito | Registra expediente con todos sus campos obligatorios, fecha automática y vínculos a mascota y veterinario. |
| `agregarRegistro_Incompleto_LanzaExcepcion` | Error / Límite | Rechaza expediente nulo o con `descripcion`, `diagnostico` o `tratamiento` vacíos/nulos. |
| `agregarRegistro_MascotaNoEncontrada_LanzaExcepcion` | Error | Impide crear registros clínicos huérfanos sin mascota registrada. |
| `agregarRegistro_VeterinarioNoEncontrado_LanzaExcepcion` | Error | Verifica existencia del profesional clínico asignado. |
| `agregarRegistro_UsuarioSinRolVeterinario_LanzaExcepcion` | Seguridad/Negocio | Impide que un `EMPLEADO` o `CLIENTE` figure como veterinario firmante de un expediente. |
| `obtenerRegistroPorId_ExistenteYNoExistente` | Éxito / Límite | Valida búsqueda exitosa y manejo de ID inexistente. |
| `listarRegistrosPorMascota` | Éxito / Límite | Valida recuperación del historial completo y lista vacía para mascotas sin fichas. |
| `eliminarRegistro_ExistenteYNoExistente` | Éxito / Error | Verifica eliminación válida y lanzamiento de excepción si el registro no existe. |

### 3.3. Componente Anti-IDOR `UsuarioSecurity` — `UsuarioSecurityTest` (4 bloques de prueba)
**Justificación:** Garantiza que las expresiones SpEL de `@PreAuthorize` (`@seguridadUsuario.esPropietarioDeMascota`, `esPropietarioDeCita`, `esPropietarioDeExpediente` y `esPropioUsuario`) evalúen correctamente la titularidad del recurso ante usuarios legítimos, terceros, sesiones nulas/no autenticadas, entidades sin propietario y recursos inexistentes.

### 3.4. Seguridad HTTP y Roles — `CitaYExpedienteSecurityTest` (4 pruebas integrales)
**Justificación:** Valida de extremo a extremo la autenticación JWT (`401`), la matriz RBAC (`200`/`204` vs `403`), la prevención de accesos horizontales entre clientes (**IDOR**), el bloqueo del rol `EMPLEADO` en fichas clínicas y el manejo controlado de errores `400` y `404`.

> *[Espacio para integrar las subsecciones **3.5 Mascota** y **3.6 Venta** elaboradas por la Persona 2.]*

---

## 4. Análisis de resultados, endpoints protegidos y ajustes realizados (Módulo Persona 1)

### 4.1. Endpoints protegidos mediante autenticación y roles

Todos los endpoints del módulo clínico requieren token JWT válido (retornan `401 Unauthorized` si no existe token o si fue adulterado) y aplican la siguiente matriz de autorización verificada por pruebas automatizadas:

| Endpoint | Método | Sin Token | `CLIENTE` (propio) | `CLIENTE` (ajeno) | `EMPLEADO` | `VETERINARIO` | `GERENTE` / `ADMIN` |
|---|---|:---:|:---:|:---:|:---:|:---:|:---:|
| `/api/citas` | `POST` | 401 | **200** | 403 (IDOR) | **200** | **200** | **200** |
| `/api/citas/{id}` | `GET` | 401 | **200** | 403 (IDOR) | **200** | **200** | **200** |
| `/api/citas/mascota/{mascotaId}` | `GET` | 401 | **200** | 403 (IDOR) | **200** | **200** | **200** |
| `/api/citas/{id}` | `DELETE` | 401 | **204** | 403 (IDOR) | **204** | **204** | **204** |
| `/api/citas/{id}/estado` | `PUT` | 401 | 403 | 403 | **200** | **200** | **200** |
| `/api/citas/veterinario/{id}` | `GET` | 401 | 403 | 403 | **200** | **200** | **200** |
| `/api/citas/entre-fechas` | `GET` | 401 | 403 | 403 | **200** | **200** | **200** |
| `/api/expedientes` | `POST` | 401 | 403 | 403 | **403** | **200** | **200** |
| `/api/expedientes/{id}` | `GET` | 401 | **200** | 403 (IDOR) | **403** | **200** | **200** |
| `/api/expedientes/mascota/{mascotaId}` | `GET` | 401 | **200** | 403 (IDOR) | **403** | **200** | **200** |
| `/api/expedientes/{id}` | `DELETE` | 401 | 403 | 403 | 403 | 403 | **204** |

### 4.2. Hallazgos detectados y ajustes aplicados al código y reglas de seguridad

Durante el análisis previo y el diseño de escenarios negativos se identificaron **6 deficiencias concretas** en el backend base, que fueron corregidas y verificadas mediante pruebas automatizadas:

| # | Problema / Vulnerabilidad detectada | Archivo afectado | Ajuste aplicado | Prueba que valida la corrección |
|---|---|---|---|---|
| 1 | **Exceso de privilegios (`EMPLEADO` en expedientes):** Tanto `SecurityConfig` como `ExpedienteMedicoController` permitían al rol `EMPLEADO` crear y consultar expedientes médicos sensibles, vulnerando el principio de mínimo privilegio. | `SecurityConfig.java`, `ExpedienteMedicoController.java` | Se retiró el rol `EMPLEADO` de `POST` y `GET` en `/api/expedientes/**`, limitando la escritura a `VETERINARIO`/`GERENTE`/`ADMIN` y la lectura a dichos roles o al `CLIENTE` propietario. | `CitaYExpedienteSecurityTest` (test 4) |
| 2 | **Vulnerabilidad IDOR en citas y expedientes:** Cualquier `CLIENTE` autenticado podía ver, agendar o cancelar citas de mascotas de otros clientes y leer sus expedientes médicos cambiando el ID en la URL. | `UsuarioSecurity.java`, `CitaController.java`, `ExpedienteMedicoController.java` | Se agregaron los métodos `esPropietarioDeMascota`, `esPropietarioDeCita` y `esPropietarioDeExpediente` en `UsuarioSecurity` y se aplicaron en `@PreAuthorize`. | `UsuarioSecurityTest`, `CitaYExpedienteSecurityTest` (tests 2 y 4) |
| 3 | **Ausencia de control de horarios y validaciones en `Cita`:** `CitaServiceImpl` permitía fechas pasadas, motivos vacíos, asignar no-veterinarios, agendar dos citas simultáneas al mismo veterinario y aceptar cualquier texto como estado; además `cancelarCita` eliminaba físicamente el registro sin validar existencia. | `CitaRepository.java`, `CitaServiceImpl.java` | Se implementó `existsByVeterinarioIdAndFechaHoraAndEstadoNot`, validación de rol `VETERINARIO`, fechas futuras, catálogo de estados válidos (`Agendada`, `Completada`, `Cancelada`), bloqueo de transiciones desde citas finalizadas y cancelación lógica preservando historial. | `CitaServiceImplTest` (17 tests), `CitaYExpedienteSecurityTest` (test 3) |
| 4 | **Expedientes incompletos o firmados por no-veterinarios:** `ExpedienteMedicoServiceImpl` permitía guardar registros sin diagnóstico/tratamiento y aceptar cualquier ID de usuario como veterinario. | `ExpedienteMedicoServiceImpl.java` | Se exigió completitud obligatoria de `descripcion`, `diagnostico` y `tratamiento` y se verificó `veterinario.getRol() == Rol.VETERINARIO`. | `ExpedienteMedicoServiceImplTest` (tests 2 y 5) |
| 5 | **Eliminación silenciosa de expedientes inexistentes:** `eliminarRegistro(id)` no verificaba si el registro existía antes de invocar `deleteById`. | `ExpedienteMedicoServiceImpl.java` | Se añadió verificación previa con `existsById(id)`, lanzando `IllegalArgumentException` si no existe. | `ExpedienteMedicoServiceImplTest` (test 8) |
| 6 | **Error `500` por fechas mal formateadas:** Enviar una fecha inválida a `/api/citas` lanzaba `DateTimeParseException`, capturada como error interno `500` en lugar de `400 Bad Request`. | `GlobalExceptionHandler.java` | Se agregó `@ExceptionHandler(DateTimeParseException.class)` devolviendo `400 Bad Request` con mensaje claro en formato ISO-8601. | `CitaYExpedienteSecurityTest` (test 3) |

---

## 5. Resultados de ejecución, análisis de cobertura y evidencias (Avance Persona 1)

### 5.1. Resumen de ejecución de pruebas (`./mvnw clean test`)

| Clase de prueba | Tipo | Pruebas | Fallidas | Errores | Omitidas | Tiempo |
|---|---|---:|---:|---:|---:|---:|
| `CitaServiceImplTest` *(Persona 1)* | Unitaria (Mockito) | 17 | 0 | 0 | 0 | 0,172 s |
| `ExpedienteMedicoServiceImplTest` *(Persona 1)* | Unitaria (Mockito) | 8 | 0 | 0 | 0 | 0,024 s |
| `UsuarioSecurityTest` *(Persona 1)* | Unitaria (Mockito) | 4 | 0 | 0 | 0 | 1,989 s |
| `CitaYExpedienteSecurityTest` *(Persona 1)* | Seguridad / MockMvc | 4 | 0 | 0 | 0 | 15,530 s |
| `SecurityIntegrationTests` *(Regresión)* | Seguridad / MockMvc | 6 | 0 | 0 | 0 | 3,866 s |
| `BackendpetsaludApplicationTests` *(Regresión)* | Contexto Spring | 1 | 0 | 0 | 0 | 1,345 s |
| **Total actual (previo a integración Persona 2)** | — | **40** | **0** | **0** | **0** | **33,257 s** |

### 5.2. Cobertura JaCoCo del módulo de Persona 1 (`target/site/jacoco/jacoco.csv`)

| Clase evaluada | Instrucciones cubiertas | Ramas (Branches) | Líneas cubiertas | Métodos cubiertos |
|---|---:|---:|---:|---:|
| `CitaServiceImpl` | 227 / 227 (**100,0%**) | 28 / 28 (**100,0%**) | 49 / 49 (**100,0%**) | 13 / 13 (**100,0%**) |
| `ExpedienteMedicoServiceImpl` | 130 / 130 (**100,0%**) | 16 / 18 (**88,9%**) | 29 / 29 (**100,0%**) | 7 / 7 (**100,0%**) |
| `CitaController` | 75 / 75 (**100,0%**) | N/A | 19 / 19 (**100,0%**) | 8 / 8 (**100,0%**) |
| `ExpedienteMedicoController` | 39 / 39 (**100,0%**) | N/A | 10 / 10 (**100,0%**) | 5 / 5 (**100,0%**) |
| `UsuarioSecurity` | 170 / 170 (**100,0%**) | 40 / 40 (**100,0%**) | 36 / 36 (**100,0%**) | 9 / 9 (**100,0%**) |
| `SecurityConfig` | 467 / 467 (**100,0%**) | N/A | 51 / 51 (**100,0%**) | 13 / 13 (**100,0%**) |
| **Total Módulo Persona 1** | **1.108 / 1.108 (100,0%)** | **84 / 86 (97,7%)** | **194 / 194 (100,0%)** | **55 / 55 (100,0%)** |

### 5.3. Evidencia de consola

```text
[INFO] --- surefire:3.5.2:test (default-test) @ backendpetsalud ---
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- UsuarioSecurityTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- CitaYExpedienteSecurityTest
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0 -- CitaServiceImplTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- ExpedienteMedicoServiceImplTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- SecurityIntegrationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- BackendpetsaludApplicationTests
[INFO]
[INFO] Results:
[INFO] Tests run: 40, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] --- jacoco:0.8.13:report (report) @ backendpetsalud ---
[INFO] Loading execution data file .../target/jacoco.exec
[INFO] Analyzed bundle 'backendpetsalud' with 32 classes
[INFO] BUILD SUCCESS
```

> **Capturas de pantalla recomendadas para pegar en el documento Word:**
> 1. Captura de la terminal ejecutando `./mvnw clean test` mostrando `Tests run: 40, Failures: 0, Errors: 0` y `BUILD SUCCESS`.
> 2. Captura del reporte HTML de JaCoCo (`target/site/jacoco/index.html`) abierto en el navegador, destacando los paquetes `service`, `controller` y `security` (y luego la captura consolidada tras integrar las pruebas de la Persona 2).

---

## 6. Respuesta inicial a Preguntas de Apoyo y Recomendaciones (Aporte Persona 1)

### Preguntas de Apoyo (para consolidar con Persona 2)
- **¿Qué métricas indican que las pruebas unitarias cumplen con los requerimientos del sistema?**
  1. **Tasa de aprobación del 100%** (40/40 pruebas exitosas, 0 errores, 0 omitidas) sin degradar las pruebas de regresión de semanas anteriores.
  2. **Cobertura de instrucciones y líneas del 100%** y **97,7% en ramas** en las clases clínicas y de seguridad (`CitaServiceImpl`, `ExpedienteMedicoServiceImpl`, `CitaController`, `ExpedienteMedicoController`, `UsuarioSecurity`, `SecurityConfig`), verificando que tanto caminos felices como excepciones se ejecutan efectivamente.
  3. **Validación explícita de códigos HTTP de seguridad (`401`, `403`, `400`, `404`)** en todos los endpoints críticos.
- **¿Cómo mejoraste el código tras identificar fallos en las pruebas?**
  Al contrastar los requerimientos funcionales y de seguridad con el código base, se cerró la fuga de privilegios del rol `EMPLEADO` sobre expedientes médicos, se implementó protección anti-IDOR por titularidad de mascota/cita/expediente, se añadieron validaciones de agenda y estados permitidos en citas, se exigió completitud clínica en expedientes y se estandarizó el error `400` para fechas mal formateadas.
- **¿Cómo aseguraste la cobertura de los casos límite en las entidades?**
  Se diseñaron pruebas explícitas para valores frontera y entradas anómalas: campos `null` y cadenas en blanco, fechas en el pasado, rangos con `inicio == fin` e invertidos (`fin < inicio`), conflictos exactos de horario, transiciones prohibidas desde citas ya `Completada`/`Cancelada`, IDs inexistentes y autenticación nula o de terceros propietarios.

### Recomendaciones de mejora identificadas desde el módulo clínico (para consolidar con Persona 2)
1. **Validación declarativa con Bean Validation (`jakarta.validation`) y DTOs dedicados:** Reemplazar la recepción directa de entidades JPA (`@RequestBody ExpedienteMedico`) por DTOs con anotaciones `@NotBlank`, `@NotNull` y `@Future` para reforzar la validación en el borde de la API y prevenir *Mass Assignment*.
2. **Enum tipado para estados de `Cita` (`EstadoCita`):** Migrar el atributo `String estado` a un `enum` persistido con `@Enumerated(EnumType.STRING)` para garantizar seguridad de tipos en compilación y base de datos.
3. **Bloqueos de agenda con duración configurable e índice único parcial:** Complementar la verificación en `CitaServiceImpl` con una restricción en base de datos y control de ventanas de tiempo (ej. bloques de 30 minutos) para evitar condiciones de carrera ante solicitudes concurrentes.
4. **Umbral mínimo de cobertura en CI/CD (`jacoco:check`):** Incorporar una regla `jacoco:check` (por ejemplo, ≥80% de líneas en servicios y seguridad) en un flujo de GitHub Actions para impedir merges que reduzcan la calidad del proyecto.

> *[Espacio para que la Persona 2 agregue el análisis consolidado de cobertura global, la explicación de aporte a la calidad del sistema, las recomendaciones de `Mascota` y `Venta`, y el enlace final de GitHub.]*
