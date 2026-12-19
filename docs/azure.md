# Cómo se hizo: trámites ciudadanos en Azure

Sistema para enviar solicitudes, permisos y reclamos a una institución y seguir su estado. Es un proyecto de demostración.

El repo empezó como una app de escritorio en Swing con MySQL local (`src/`). Este proyecto es independiente de ella.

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
  acr[Container Registry] -->|imagen Docker| app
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

## Cómo se probó

| Prueba | Resultado |
|---|---|
| Tests de la API con H2: flujo de estados, roles, cifrado y validación | 6 pasan |
| Recorrido completo en navegador contra SQL Server 2022 en Docker, con login simulado | Correcto, también en pantalla de 360 px |
| Despliegue en Azure, diciembre de 2026 | `terraform plan` sin diferencias después de `apply` |
| Recorrido en Azure con login real: enviar, revisar, rechazar y consultar | Correcto |
| Acceso público a Azure SQL y Key Vault | Desactivado; Key Vault responde 403 desde internet |

Para repetir los tests, desde `api/`:

```bash
./mvnw verify
```

## Problemas encontrados

- **Azure for Students no alcanzó.** Limitaba las regiones, y el tenant de la institución no deja que los usuarios registren aplicaciones. Sin ese registro no hay login con Entra ID. Se usó una suscripción personal.
- **Cuotas de una cuenta nueva.** En `eastus2` la cuota de App Service B1 era 0 y Azure SQL estaba restringido. `terraform plan` no lo detecta. Se desplegó en `canadaeast`.
- **Recrear con los mismos nombres.** Al cambiar de región, Terraform no vio que las subredes se borraron con la VNet, y hubo que ejecutar `apply` otra vez. Minutos después desapareció el rol `AcrPull` nuevo y la app respondió 503. El registro de actividad mostró que el borrado venía de la misma operación de cambio de región. `terraform plan` detectó el rol faltante y `apply` lo restauró.
- **Cambio en el provider `azurerm` 5.** El enlace entre la zona DNS privada y la VNet ahora pide `private_dns_zone_id`.

## Límites conocidos

- La identidad de la app es administradora de la base de datos. Darle menos permisos exige ejecutar `CREATE USER` desde dentro de la VNet.
- La app recibe tráfico directo de internet y los formularios públicos no tienen límite de envíos. Falta Application Gateway con WAF.
- No hay rotación de la clave de cifrado. Si se reemplaza, las cédulas guardadas ya no se pueden leer.
- No se registra quién consulta los datos personales, solo quién cambia el estado.

## Pendiente

1. Notificaciones por correo, reporte en PDF y clasificación con IA.
2. CI/CD con GitHub Actions.
3. WAF y Azure Policy.
4. Application Insights, alertas, consultas KQL y Sentinel.
5. Versión en AKS.
