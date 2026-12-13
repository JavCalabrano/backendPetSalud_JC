package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuracion central de OpenAPI 3 (OAS) y Swagger UI para Clinica Veterinaria PetSalud.
 * Define metadatos institucionales del contrato REST y el esquema de seguridad Bearer JWT
 * para autenticar y validar endpoints protegidos directamente desde Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI petSaludOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API REST Clinica Veterinaria PetSalud")
                        .version("1.0.0")
                        .description("Documentacion OpenAPI 3 (OAS) con soporte HATEOAS (HAL) y seguridad JWT/RBAC "
                                + "para la gestion de citas medicas, expedientes clinicos, mascotas, productos, "
                                + "ventas, recompensas, notificaciones y auditoria de Clinica PetSalud.")
                        .contact(new Contact()
                                .name("Equipo Desarrollo Backend II - PetSalud")
                                .email("soporte@petsalud.cl"))
                        .license(new License()
                                .name("Uso Academico - Duoc UC (PBY2202)")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Servidor local de desarrollo")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Ingrese el token JWT obtenido desde POST /api/auth/login (sin el prefijo Bearer).")));
    }
}
