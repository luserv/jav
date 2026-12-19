# Cómo se hizo: trámites ciudadanos en Azure

Sistema para enviar solicitudes, permisos y reclamos a una institución y seguir su estado. Es un proyecto de demostración.

- `api/`: API REST en Spring Boot 4 y Java 21. La interfaz en Svelte está en `api/web/` y se sirve desde el mismo contenedor.
- `infra/`: infraestructura en Terraform. Los pasos para desplegar, probar y borrar están en [infra/README.md](../infra/README.md).
- [Manual de usuario](manual.md), con capturas.

![Revisión de un trámite](img/05-revision.png)

## Arquitectura

```mermaid
flowchart LR
  ciudadano[Ciudadano] -->|sin cuenta, con código| app[App Service B1]
  funcionario[Funcionario] -->|1. login| entra[Microsoft Entra ID]
  funcionario -->|2. HTTPS + token con rol| app
  github[GitHub Actions] -->|imagen probada y escaneada| acr[Container Registry]
  acr -->|imagen Docker| app
  app -->|logs y telemetría| logs[Log Analytics y Application Insights]
  subgraph vnet[VNet 10.10.0.0/16]
    snetapp[snet-app]
    pesql[Endpoint privado SQL]
    pekv[Endpoint privado Key Vault]
  end
  app --> snetapp
  snetapp --> pesql --> sql[(Azure SQL)]
  snetapp --> pekv --> kv[Key Vault]
```

## Decisiones de la aplicación

**Ciudadanos sin cuenta.** Reciben un código aleatorio de 100 bits. La base de datos solo guarda su hash, así que nadie puede leer los códigos. La consulta va por `POST` para que el código no quede en direcciones ni en registros de acceso.

**Cédula cifrada.** Se valida el dígito verificador y se guarda con AES-256-GCM. La lista de trámites no la muestra, solo el detalle.

**Roles en Entra ID.** `FUNCIONARIO` revisa y decide. `ADMIN` además reabre trámites decididos. Una cuenta del tenant sin rol no ve nada.

**Flujo de estados con historial.** Un trámite no se puede aprobar sin pasar por revisión, y un rechazo exige motivo. Cada cambio guarda fecha, nombre e identificador del funcionario. Si dos personas cambian el mismo trámite a la vez, la segunda recibe un aviso.

**La app no arranca si falta configuración.** La base de datos, la validación de tokens y la clave de cifrado no tienen valor por defecto.

## Decisiones de infraestructura

**App Service B1, no F1.** El plan gratuito F1 no se integra con una VNet. Sin esa integración, la app no llega a una base de datos privada.

**Base de datos y Key Vault sin acceso público.** Solo aceptan tráfico por sus endpoints privados. Las zonas DNS privadas hacen que la app use los nombres normales de Azure y llegue a una IP interna.

**Sin contraseñas.** La app usa una identidad administrada para entrar a Azure SQL, leer Key Vault y descargar su imagen. Azure SQL solo acepta cuentas de Entra ID.

**La clave de cifrado no queda en Terraform.** Se genera como valor efímero y se escribe en Key Vault por la API de administración, porque el vault está cerrado a internet. El estado de Terraform no la contiene.

**Alerta de presupuesto desde el inicio.** Avisa por correo al 50 % y al 90 %. No detiene el gasto: para eso está `terraform destroy`.

## CI/CD

El [pipeline](../.github/workflows/pipeline.yml) corre en cada pull request y en cada push a `main`:

1. Revisa el formato y la validez de Terraform.
2. Ejecuta los tests de la API y construye la imagen.
3. Escanea la imagen con Trivy. Se detiene si hay una vulnerabilidad alta o crítica que ya tiene arreglo.
4. Solo en `main`: publica la imagen con el identificador del commit, la despliega y espera a que la app responda con esa versión.

**Sin contraseñas guardadas.** GitHub entra a Azure con un token temporal (OIDC). Azure solo lo acepta desde la rama `main` de este repositorio. Esa identidad puede publicar imágenes y configurar esta app, pero no tiene permisos sobre la base de datos, Key Vault ni la red.

**Terraform se aplica a mano.** El estado es local y los cambios de infraestructura se revisan antes de aplicarlos.

## Monitoreo

Los logs de App Service y la auditoría de Key Vault llegan a Log Analytics. Application Insights registra las peticiones y las consultas SQL. La app envía esos datos con su identidad administrada. Hay un límite diario de 0,15 GB para controlar el costo.

Estas alertas avisan por correo:

| Alerta | Cuándo avisa |
|---|---|
| `app-caida` | La comprobación de salud baja del 100 % |
| `arranque-fallido` | La app no logra arrancar |
| `errores-servidor` | Más de 5 respuestas 5xx en 15 minutos |
| `prueba-de-codigos` | Una IP prueba más de 20 códigos de seguimiento inexistentes en 15 minutos |
| `rol-borrado` | Se borra una asignación de rol del proyecto |

Consultas KQL útiles, en el área de trabajo de Log Analytics:

```kusto
// Errores del servidor por dirección
AppServiceHTTPLogs
| where ScStatus >= 500
| summarize Errores = count() by CsUriStem, ScStatus
| order by Errores desc

// Operaciones más lentas
AppRequests
| summarize Total = count(), p95 = percentile(DurationMs, 95) by Name
| order by p95 desc

// Arranques fallidos
AppServicePlatformLogs
| where Message has "startup probe failed"
| project TimeGenerated, Message

// Accesos a Key Vault
AzureDiagnostics
| where Category == "AuditEvent"
| summarize Total = count() by OperationName, httpStatusCode_d
```

## Cómo se probó

| Prueba | Resultado |
|---|---|
| Tests de la API con H2: flujo de estados, roles, cifrado y validación | 6 pasan |
| Recorrido completo en navegador contra SQL Server 2022 en Docker, con login simulado | Correcto, también en pantalla de 360 px |
| Despliegue en Azure, diciembre de 2026 | `terraform plan` sin diferencias después de `apply` |
| Recorrido en Azure con login real: enviar, revisar, rechazar y consultar | Correcto |
| Despliegue automático desde GitHub Actions | Correcto; la app respondió con la versión del commit |
| Alerta `errores-servidor` | Se activó durante una caída real, la del arranque lento |
| Acceso público a Azure SQL y Key Vault | Desactivado; Key Vault responde 403 desde internet |

Para repetir los tests, desde `api/`:

```bash
./mvnw verify
```

## Problemas encontrados

- **Azure for Students no alcanzó.** Limitaba las regiones, y el tenant de la institución no deja que los usuarios registren aplicaciones. Sin ese registro no hay login con Entra ID. Se usó una suscripción personal.
- **Cuotas de una cuenta nueva.** En `eastus2` la cuota de App Service B1 era 0 y Azure SQL estaba restringido. `terraform plan` no lo detecta. Se desplegó en `canadaeast`.
- **Recrear con los mismos nombres.** Al cambiar de región, Terraform no vio que las subredes se borraron con la VNet, y hubo que ejecutar `apply` otra vez. Minutos después desapareció el rol `AcrPull` nuevo y la app respondió 503. El registro de actividad mostró que el borrado venía de la misma operación de cambio de región. `terraform plan` detectó el rol faltante y `apply` lo restauró.
- **GitHub cambió el identificador del repositorio en sus tokens.** Ahora incluye números de identificación, y Azure rechazó el primer despliegue. El valor correcto sale de `gh api repos/OWNER/NAME/actions/oidc/customization/sub`.
- **Arranque lento con el monitoreo.** En un solo núcleo, el agente de Application Insights alargó el arranque más allá de los 230 segundos que espera App Service, y la app quedó caída unos minutos. Se volvió a la imagen anterior y se subió el límite a 600 segundos. La alerta `app-caida` no avisó, porque Azure no publica la métrica de salud hasta que la app arranca. Por eso existe `arranque-fallido`.
- **Token de base de datos tardío.** Con la CPU ocupada en el arranque, el primer token de acceso a Azure SQL superó los 20 segundos y la app se reinició. Ahora reintenta la conexión.
- **Cambio en el provider `azurerm` 5.** El enlace entre la zona DNS privada y la VNet ahora pide `private_dns_zone_id`.

## Límites conocidos

- La app deja de responder unos minutos en cada despliegue. Evitarlo exige un plan con ranuras de despliegue (Standard o superior).
- Si un despliegue falla, hay que volver a la imagen anterior a mano.
- La identidad de la app es administradora de la base de datos. Darle menos permisos exige ejecutar `CREATE USER` desde dentro de la VNet.
- La app recibe tráfico directo de internet y los formularios públicos no tienen límite de envíos. Falta Application Gateway con WAF.
- No hay rotación de la clave de cifrado. Si se reemplaza, las cédulas guardadas ya no se pueden leer.
- No se registra quién consulta los datos personales, solo quién cambia el estado.

## Pendiente

1. Notificaciones por correo, reporte en PDF y clasificación con IA.
2. WAF y Azure Policy.
3. Sentinel.
4. Versión en AKS.
