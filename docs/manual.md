# Manual de usuario: Trámites ciudadanos

La aplicación permite enviar solicitudes, permisos y reclamos a una institución y seguir su estado.

> Es un proyecto de demostración. No ingreses datos personales reales. Los datos de las capturas son inventados y el nombre del funcionario está oculto.

- [Para ciudadanos](#para-ciudadanos)
- [Para funcionarios](#para-funcionarios)
- [Para administradores](#para-administradores)
- [Para desarrolladores](#para-desarrolladores)
- [Problemas comunes](#problemas-comunes)

## Para ciudadanos

No necesitas una cuenta.

### Enviar un trámite

1. Abre **Enviar trámite**.
2. Elige el tipo: solicitud, permiso o reclamo.
3. Escribe tus nombres y apellidos, y tu número de cédula: 10 dígitos, sin guion.
4. Explica qué necesitas.
5. Pulsa **Enviar trámite**.

![Formulario para enviar un trámite](img/01-enviar.png)

### Guardar el código

Al enviar el trámite aparece tu código de seguimiento. **Guárdalo en ese momento.** No se vuelve a mostrar y nadie puede recuperarlo, ni siquiera la institución.

No lo compartas: quien lo tenga puede ver el estado de tu trámite y las notas.

![Código de seguimiento de un trámite recién enviado](img/02-codigo.png)

### Consultar el estado

1. Abre **Consultar**.
2. Escribe el código. Puedes usar minúsculas y omitir los guiones.
3. Pulsa **Consultar**.

Verás el estado actual, la fecha de cada cambio y las notas que dejó la institución.

![Consulta de un trámite rechazado, con el motivo](img/03-consultar.png)

| Estado | Qué significa |
|---|---|
| Recibido | La institución tiene tu trámite y aún no lo revisa. |
| En revisión | Un funcionario lo está revisando. |
| Aprobado | Se aceptó. |
| Rechazado | No se aceptó. La nota explica el motivo. |

## Para funcionarios

Necesitas una cuenta de Microsoft de la institución con el rol **Funcionario** o **Administrador**.

### Iniciar sesión

1. Abre **Funcionarios** y pulsa **Iniciar sesión**.
2. Completa el inicio de sesión de Microsoft. La primera vez, Microsoft pide aceptar el acceso a la aplicación.

### Revisar un trámite

![Lista de trámites](img/04-lista.png)

1. En la lista, filtra por **Estado** si lo necesitas. Los más recientes aparecen primero.
2. Pulsa el número del trámite para abrirlo.
3. Pulsa **Pasar a revisión**.
4. Revisa los datos. Si hace falta, escribe una nota: el ciudadano podrá leerla.
5. Pulsa **Aprobar** o **Rechazar**. Para rechazar, la nota con el motivo es obligatoria.

![Trámite en revisión, con la nota y los botones para aprobar o rechazar](img/05-revision.png)

Cada cambio queda en el historial con fecha y autor. El ciudadano ve las fechas y las notas, pero no el nombre del funcionario.

## Para administradores

Un administrador hace lo mismo que un funcionario y, además, puede reabrir un trámite aprobado o rechazado con **Reabrir**. El trámite vuelve a **En revisión** y el historial anterior se conserva.

![Trámite rechazado con el botón Reabrir](img/06-reabrir.png)

Para dar acceso a otra persona, en el portal de Azure:

1. Abre **Microsoft Entra ID** y luego **Aplicaciones empresariales**.
2. Elige la aplicación, abre **Usuarios y grupos** y agrega a la persona con el rol que corresponda.

La persona debe cerrar sesión y volver a entrar para que el rol tenga efecto.

## Para desarrolladores

La documentación de la API está en `/swagger-ui/index.html`. Para probar las operaciones de funcionarios, pulsa **Authorize** y pega un token. En [infra/README.md](../infra/README.md) está el comando para obtenerlo.

![Documentación de la API en Swagger](img/07-swagger.png)

## Problemas comunes

| Mensaje | Qué hacer |
|---|---|
| Revisa los datos. El número de cédula debe ser válido. | Comprueba los 10 dígitos. La aplicación valida el dígito verificador. |
| No hay ningún trámite con ese código. | Revisa que el código esté completo. Si lo perdiste, envía el trámite de nuevo. |
| Tu cuenta no tiene el rol de funcionario. | Pide el rol a un administrador. Luego cierra sesión y vuelve a entrar. |
| Otra persona cambió este trámite. | Vuelve a la lista y ábrelo otra vez para ver su estado actual. |
| Escribe en la nota el motivo del rechazo. | Completa la nota antes de pulsar **Rechazar**. |
