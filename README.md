# Trámites ciudadanos

Aplicación web para enviar solicitudes, permisos y reclamos a una institución pública y seguir su estado en línea.

Es un proyecto de demostración, desplegado y probado en Azure en diciembre de 2026.

![Revisión de un trámite por un funcionario](docs/img/05-revision.png)

## Qué hace

- **Ciudadanos:** envían un trámite sin crear cuenta y lo consultan con un código privado.
- **Funcionarios:** inician sesión con Microsoft Entra ID, revisan cada trámite y lo aprueban o rechazan con un motivo.
- **Administradores:** además, reabren trámites ya decididos.

Cada cambio de estado queda registrado con fecha y autor.

## Seguridad

- La cédula se guarda cifrada con AES-256-GCM. La clave está en Azure Key Vault.
- La base de datos solo guarda el hash de los códigos de seguimiento.
- La app entra a Azure SQL con una identidad administrada, sin contraseñas.
- Azure SQL y Key Vault no aceptan conexiones desde internet.

## Tecnologías

| Parte | Con qué |
|---|---|
| API | Java 21, Spring Boot 4, Spring Security, Flyway, Swagger |
| Interfaz | Svelte 5, JavaScript, Vite |
| Base de datos | Azure SQL |
| Infraestructura | Terraform, App Service, VNet, Private Link, Key Vault, Container Registry |
| Acceso | Microsoft Entra ID |
| CI/CD | GitHub Actions, Trivy |
| Monitoreo | Application Insights, Log Analytics, KQL |

## Estructura

```
api/      API en Spring Boot y Dockerfile
api/web/  Interfaz en Svelte
infra/    Infraestructura en Terraform
docs/     Manual, decisiones y capturas
.github/  Pipeline de GitHub Actions
```

## Documentación

- [Manual de usuario](docs/manual.md)
- [Cómo se hizo](docs/azure.md): arquitectura, decisiones, pipeline, monitoreo y límites conocidos
- [Desplegar, probar y borrar](infra/README.md)

## Ejecutar los tests

Necesitas Java 21. Desde `api/`:

```bash
./mvnw verify
```
