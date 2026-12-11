# Guía de flujos del Help Desk

## Acceso

El Help Desk tiene dos entradas en el frontend:

- **Bailarín o usuario autenticado:** abre **Centro de ayuda** desde el menú de usuario o visita `/soporte`.
- **Administrador:** abre **Help Desk** desde el menú lateral del panel administrativo o visita `/admin/helpdesk`.

Si no has iniciado sesión, la ruta `/soporte` te redirige al inicio de sesión. El panel administrativo requiere el rol `ADMIN`.

## Flujo del bailarín: buscar una solución

1. Entra a **Centro de ayuda** y selecciona **Guías y soluciones**.
2. Busca por palabra clave o filtra por categoría.
3. Abre un artículo para consultar sus síntomas, causa y pasos de solución.
4. Si el problema continúa, usa **¿No se resolvió? Crear ticket** para abrir una solicitud con la guía y categoría seleccionadas.

Al consultar un artículo publicado, el sistema incrementa su contador de uso.

## Flujo del bailarín: crear y seguir un ticket

1. En **Centro de ayuda → Mis solicitudes**, pulsa **Crear solicitud**.
2. Elige el tipo:
   - **Incidente:** algo que funcionaba dejó de funcionar o está fallando.
   - **Petición:** necesitas un servicio o cambio de datos.
3. Selecciona una categoría disponible para ese tipo.
4. Escribe el asunto y describe qué ocurrió o qué necesitas. No incluyas contraseñas, documentos u otros datos sensibles.
5. Indica el impacto y la urgencia. La prioridad y el plazo inicial del SLA se calculan automáticamente.
6. Envía la solicitud. El ticket queda registrado con un código `TCK-AAAA-NNNN`.
7. Selecciónalo en la lista para revisar estado, prioridad, plazo de atención, respuestas y solución aplicada.
8. Responde en la conversación para aportar información adicional. Las respuestas del usuario son públicas para el solicitante y soporte.
9. Si el ticket está **resuelto** y el problema continúa, usa **Reabrir ticket**; queda registrado en el historial. Si el ticket ya está **cerrado**, no se puede reabrir desde la cuenta del bailarín: crea una nueva solicitud con el botón **Crear ticket**.
10. Si soporte escala el caso al equipo de desarrollo, el ticket muestra un resumen del avance recibido desde Jira. El usuario no ve la clave, el enlace ni los comentarios internos de Jira.

Un usuario solo puede consultar y responder sus propios tickets. Las notas internas del equipo de soporte no se muestran en este portal.

## Prioridad y SLA

El Help Desk calcula la prioridad a partir del impacto y la urgencia:

| Impacto \ Urgencia | Alta | Media | Baja |
|---|---:|---:|---:|
| Alto | Crítica | Alta | Media |
| Medio | Alta | Media | Baja |
| Bajo | Media | Baja | Baja |

Plazos iniciales configurados:

| Prioridad | Plazo |
|---|---:|
| Crítica | 1 hora |
| Alta | 4 horas |
| Media | 24 horas |
| Baja | 72 horas |

Un administrador puede corregir impacto o urgencia; al hacerlo, se recalculan prioridad y fecha límite. El dashboard contabiliza tickets abiertos, prioridad crítica/alta y tickets vencidos de SLA.

## Flujo del administrador: atender un ticket

1. Entra a **Panel admin → Help Desk → Tickets**.
2. Busca por código, asunto o descripción, y filtra por estado o prioridad.
3. Abre un ticket para consultar al solicitante, categoría, descripción, conversación e historial.
4. Cambia el estado según el avance, asigna un agente administrativo y, si corresponde, ajusta impacto y urgencia.
5. Responde al solicitante o activa **Nota privada para soporte** para registrar información interna. Las notas privadas solo se incluyen en la vista administrativa.
6. Para resolver, escribe la solución aplicada y pulsa **Resolver**.
7. Si la atención terminó, cambia el estado de **Resuelto** a **Cerrado**. El solicitante ya no puede reabrir ese ticket; si el cierre fue accidental, un administrador puede reabrirlo desde la gestión del ticket.
8. Vincula un problema conocido cuando el incidente se relaciona con una causa raíz registrada.
9. Si el caso requiere un cambio de software, selecciona **Escalar a Jira** y clasifícalo como **Bug confirmado**, **Nueva funcionalidad** o **Deuda técnica**. Revisa antes que el título y la descripción no incluyan datos personales: esos campos, junto con categoría y prioridad, se copian al issue de Jira.

El ticket de soporte permanece en Help Desk y conserva su SLA y conversación. Solo soporte/admin decide el escalamiento; los bailarines no crean issues en Jira. En el proyecto `KAN`, los bugs confirmados y la deuda técnica se crean como `Tarea`, mientras que las nuevas funcionalidades se crean como `Historia`; ambos tipos están disponibles en el proyecto. La clasificación queda indicada también en la descripción. El issue queda vinculado al ticket y se trabaja en el Kanban normal del equipo. No se sincronizan comentarios ni se cambia automáticamente el estado de soporte. Un webhook autenticado de Jira actualiza únicamente el resumen de avance que ve el bailarín. Los detalles y el enlace del issue son visibles solo en administración.

Las transiciones no válidas son rechazadas por el backend. El recorrido normal es:

`Nuevo → Asignado → En proceso → Pendiente usuario / Resuelto → Cerrado`

Desde **Resuelto** o **Cerrado** se permite **Reabierto**; luego puede volver a asignarse, procesarse o resolverse. Cada cambio se agrega al historial inmutable del ticket.

## Flujo del administrador: eventos del sistema

1. Abre la pestaña **Eventos**.
2. Consulta código, origen, tipo, modo, fecha, ticket relacionado y estado de procesamiento.
3. Para registrar un evento manualmente, especifica tipo, origen, modo, código y mensaje técnico.
4. En modo **Pasivo**, el evento se conserva como registro y no crea ticket.
5. En modo **Activo**, una advertencia o excepción genera automáticamente un ticket de incidente, lo enlaza al evento y lo deja en la cola de soporte. Los eventos informativos no generan ticket, salvo que se marque que superaron un umbral.
6. Marca el evento como procesado o pendiente desde la tabla cuando corresponda.

Los mensajes de eventos deben ser técnicos y no contener DNI de ocho dígitos, correos, contraseñas o tokens. La validación rechaza mensajes que parezcan incluir esos datos.

## Flujo del administrador: problemas y errores conocidos

1. Abre **Problemas** y crea o edita un problema.
2. Registra título, descripción, tipo reactivo/proactivo, estado, causa raíz, workaround, solución definitiva y responsable.
3. Para guardar un problema en estado **Error conocido**, se requieren causa raíz y workaround.
4. El sistema genera un código con formato `PRB-AAAA-NNN`.
5. Vincula el problema a los tickets relacionados desde el detalle del ticket. El vínculo y su eliminación quedan en el historial.

## Flujo del administrador: base de conocimiento

1. Abre **Conocimiento** y crea un artículo con título, síntomas, causa, solución paso a paso y categoría.
2. Opcionalmente, vincúlalo con un problema registrado.
3. Déjalo como borrador o marca **Publicar para bailarines**.
4. Los artículos publicados aparecen en el portal de autoservicio; los borradores solo son visibles en administración.
5. Edita el artículo cuando cambien los pasos o la causa conocida.

## Flujo del administrador: categorías

En **Categorías**, el administrador puede editar el nombre visible y activar o desactivar una categoría. Las categorías inactivas dejan de aparecer al crear tickets, pero los tickets existentes conservan la categoría registrada.

## Endpoints del backend

Las rutas para usuarios autenticados están bajo `/api/helpdesk`:

- `GET /categorias`
- `GET /conocimiento`, `GET /conocimiento/{id}`
- `GET /tickets`, `POST /tickets`, `GET /tickets/{id}`
- `POST /tickets/{id}/comentarios`, `POST /tickets/{id}/reabrir`

Las rutas administrativas requieren autoridad `ADMIN` y están bajo `/api/admin/helpdesk`:

- `/dashboard`, `/categorias`, `/agentes`
- `/tickets` y sus acciones `/estado`, `/asignacion`, `/clasificacion`, `/solucion`, `/escalar-jira`, `/problema`, `/comentarios`
- `/eventos` y `/eventos/{id}/procesado`
- `/problemas`
- `/conocimiento`

El webhook firmado de Jira recibe actualizaciones en `POST /api/webhooks/jira`; no acepta JWT, pero requiere una firma HMAC-SHA256 válida (`X-Hub-Signature`).

## Datos y auditoría

El backend persiste tickets, comentarios, historial, eventos, problemas, categorías y artículos en las tablas de la migración `V18__helpdesk.sql`; la relación con Jira se agrega en `V19__jira_helpdesk_integration.sql`, sin editar migraciones previas. La bitácora del ticket no se puede actualizar ni borrar. Los tickets automáticos se enlazan con su evento de origen y los códigos se generan con contadores transaccionales por año.

### Configuración de Jira Cloud

En `ClubLibertadBackend/.env` (no subirlo al repositorio), define:

```dotenv
JIRA_BASE_URL=https://tu-sitio.atlassian.net
JIRA_EMAIL=cuenta-de-servicio@ejemplo.com
JIRA_API_TOKEN=token-de-api-de-atlassian
JIRA_PROJECT_KEY=KAN
JIRA_WEBHOOK_SECRET=secreto-largo-compartido
```

Usa una cuenta de servicio con permisos mínimos para ver el proyecto `KAN` y crear issues; genera el API token desde Atlassian y guárdalo solo en el `.env`/secrets del entorno. No compartas tokens en chats, issues o el código.

En Jira Cloud, configura un webhook para `Issue updated`, limitado al proyecto `KAN`, con una URL pública HTTPS que termine en `/api/webhooks/jira` y el mismo secreto definido en `JIRA_WEBHOOK_SECRET`. Jira firma el cuerpo con HMAC-SHA256 y el backend rechaza firmas ausentes o incorrectas. Para Docker local, Jira no puede alcanzar `localhost`; el endpoint debe estar desplegado públicamente con HTTPS para recibir eventos. Si las credenciales de creación o el secreto no están configurados, la escalación fallará explícitamente y no se mostrará como creada.

La referencia `OCR_DNI` y el origen de evento `OCR` son registros históricos/categóricos del Help Desk; **no vuelven a habilitar el OCR ni el endpoint que se retiró**.

## Archivos principales

- Pantalla del usuario: [`HelpDesk.tsx`](./ClubLibertadFrontend/src/pages/HelpDesk.tsx)
- Administración: [`AdminHelpDesk.tsx`](./ClubLibertadFrontend/src/pages/admin/AdminHelpDesk.tsx)
- Contratos y llamadas frontend: [`api.ts`](./ClubLibertadFrontend/src/services/api.ts)
- Rutas frontend: [`App.tsx`](./ClubLibertadFrontend/src/App.tsx)
- Endpoints administrativos: [`AdminHelpDeskController.java`](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/controller/AdminHelpDeskController.java)
- Endpoints de usuario: [`HelpDeskController.java`](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/controller/HelpDeskController.java)
- Reglas y persistencia: [`HelpDeskServiceImpl.java`](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/service/impl/HelpDeskServiceImpl.java)
- Esquema base: [`V18__helpdesk.sql`](./ClubLibertadBackend/src/main/resources/db/migration/V18__helpdesk.sql)
- Vínculo Jira: [`V19__jira_helpdesk_integration.sql`](./ClubLibertadBackend/src/main/resources/db/migration/V19__jira_helpdesk_integration.sql)

## Estado de validación

La guía describe los flujos conectados al código actual. El build de frontend terminó correctamente; reportó un aviso por un icono importado y no usado, que luego se retiró sin repetir el build. La prueba general de arranque del backend no pudo conectar con PostgreSQL en `localhost:5433`. La ejecución aislada de pruebas tampoco concluyó: Maven no encontró la clase seleccionada en ese intento.
