# ClubLibertad — documentación funcional y requisitos

> **Estado del documento:** inventario de comportamiento observado en el código fuente del proyecto. No reemplaza pruebas de aceptación ni constituye una certificación de que todos los escenarios funcionen en producción.
>
> **Estado particular del OCR de DNI:** el flujo está implementado parcialmente, pero los logs compartidos el 9 de diciembre de 2026 muestran que todavía no reconoce de manera confiable el DNI y puede tardar demasiado. Se documenta como una función pendiente de validación y estabilización, no como una función operativa confirmada.

## 1. Propósito del sistema

ClubLibertad, presentado también como **Entre Pañuelos**, es una plataforma para gestionar bailarines, concursos de marinera, parejas e inscripciones, resultados oficiales, trayectoria competitiva, logros, anuncios y funciones administrativas.

La aplicación permite que el público consulte concursos, categorías, resultados y perfiles públicos; que los bailarines mantengan su perfil, soliciten inscripciones con pareja y consulten su historial; y que el equipo administrador gestione el contenido operativo del sistema.

## 2. Alcance y actores

### 2.1 Visitante

- Consulta concursos publicados o cerrados y sus categorías.
- Consulta categorías activas.
- Consulta resultados publicados.
- Consulta perfiles públicos de bailarines y bailarines destacados.
- Consulta anuncios vigentes.
- Puede iniciar el registro o iniciar sesión.

### 2.2 Bailarín autenticado

- Mantiene una cuenta identificada por DNI o Carné de Extranjería (CE).
- Consulta y actualiza sus datos de perfil.
- Busca a otro bailarín activo por tipo y número de documento para invitarlo como pareja.
- Envía y responde solicitudes de inscripción.
- Consulta sus inscripciones, notificaciones, credenciales, resultados y trayectoria.
- Puede admirar o dejar de admirar perfiles públicos de otros bailarines.

### 2.3 Administrador

- Gestiona concursos, categorías, bailarines, inscripciones administrativas, resultados e importaciones Excel.
- Gestiona anuncios y sus imágenes.
- Consulta indicadores agregados del sistema desde el panel administrativo.

## 3. Arquitectura y tecnologías

| Componente | Tecnología observada | Responsabilidad |
|---|---|---|
| Frontend | React, TypeScript, React Router, Tailwind CSS | Rutas y pantallas web, formularios, navegación y consumo de la API. |
| Backend | Java 17, Spring Boot, Spring MVC, Spring Security, Spring Data JPA | API REST, reglas de negocio, autenticación, permisos y persistencia. |
| Base de datos | PostgreSQL | Cuentas, perfiles, concursos, inscripciones, resultados y demás datos del dominio. |
| Migraciones | Flyway | Evolución versionada del esquema de la base de datos. |
| Autenticación | JWT y BCrypt | Sesiones sin estado y almacenamiento de contraseñas como hash. |
| OCR | Tesseract con idioma inglés (`eng`) dentro del Dockerfile del backend | Lectura local de recortes del DNI durante el registro. |
| Archivos de anuncios | Sistema de archivos bajo `UPLOADS_DIR` | Persistencia de flyers de anuncios. |
| Contenedores | Docker Compose | Ejecución conjunta del frontend, backend y PostgreSQL. |

El backend valida el esquema de base de datos con Hibernate (`ddl-auto=validate`) y aplica los cambios de estructura mediante Flyway.

## 4. Requisitos funcionales observados

Los siguientes requisitos describen la funcionalidad que el código intenta ofrecer hoy. La etiqueta **[No validado]** indica que la implementación requiere comprobación manual o que hay evidencia reciente de fallos.

### 4.1 Cuenta, acceso y perfil

- **RF-001 — Registrar cuenta:** el sistema permite crear una cuenta de bailarín con tipo de documento, número, año de nacimiento, contraseña y datos de perfil.
- **RF-002 — Identificador por tipo de documento:** el sistema admite DNI de ocho dígitos y CE alfanumérico de 6 a 20 caracteres. El servicio comprueba la combinación de tipo y número; además, la migración inicial conserva una restricción de unicidad sobre el número sin tipo, por lo que un mismo valor no puede repetirse entre DNI y CE en la base de datos.
- **RF-003 — Proteger contraseñas:** la contraseña se almacena como hash BCrypt; no se persiste en texto plano.
- **RF-004 — Iniciar sesión:** una persona puede autenticarse usando el tipo y número de documento junto con su contraseña. Una cuenta desactivada no puede iniciar sesión.
- **RF-005 — Restringir por rol:** las rutas administrativas requieren rol `ADMIN`; las funciones de bailarín requieren autenticación según la ruta.
- **RF-006 — Consultar y modificar perfil:** un usuario autenticado puede consultar y actualizar datos personales/deportivos tales como nombres, apellidos, email, teléfono, ciudad, nacionalidad, género, categoría declarada, academia, año de inicio, marinera favorita, biografía y URL de fotografía.
- **RF-007 — Recuperar contraseña:** el usuario solicita un enlace mediante tipo y número de documento. El token tiene expiración configurable, se almacena como hash SHA-256 y solo puede usarse una vez. El envío por correo depende de la configuración SMTP; en modo de desarrollo puede registrarse el enlace en logs.
- **RF-008 — Verificar salud del backend:** existe una ruta de health check para comprobar que la aplicación responde.

### 4.2 Registro OCR de DNI

- **RF-009 — Subir imagen para lectura:** durante el registro con DNI se puede enviar una imagen JPG o PNG al endpoint OCR. La aplicación limita el tamaño de imagen a 5 MB en la lógica del servicio.
- **RF-010 — No guardar imagen de DNI:** la imagen se procesa como entrada de la petición y no se utiliza el servicio de persistencia de flyers para guardarla. El backend Docker incorpora Tesseract y los datos de inglés para leer la zona MRZ.
- **RF-011 — Extraer número y año:** el backend intenta reconocer el número del DNI y el año de nacimiento; el formulario pretende completar automáticamente el número y solicita confirmar el año. El usuario debe recortar/encuadrar el DNI completo antes de subirlo. El número se lee con OCR desde la casilla superior derecha de una cuadrícula de 2 columnas × 6 filas; el año se extrae de un recorte ampliado en escala de grises de las dos primeras líneas MRZ.
- **RF-012 — Permitir reintento:** si el número o el año no se reconocen, la interfaz permite seleccionar otra imagen e intentar de nuevo.
- **RF-013 — Mantener flujo CE separado:** el CE continúa registrándose con número y fecha/año ingresados por el usuario; el requisito de OCR aplica al flujo DNI.
- **Estado de RF-009 a RF-012: [No validado].** Los logs compartidos muestran peticiones que tardaron alrededor de 17–20 segundos, falta de reconocimiento de la etiqueta “DNI” y expiración del límite de OCR. La función no debe considerarse confiable hasta que se compruebe el número, el año, los errores recuperables y el tiempo de respuesta con imágenes reales representativas.
- **Diagnóstico OCR en Render:** cada solicitud emite eventos `DNI_OCR id=... stage=... event=...`; busca el mismo `id` para recorrer la petición. `IMAGE_VALIDATION` y `IMAGE_DECODE` informan problemas de carga/formato; `GRID_CELL_2_CROP` confirma el recorte de la casilla superior derecha; `GRID_CELL_2_OCR` y `MRZ_OCR` registran inicio, duración, timeout o salida del proceso; `*_PARSE` y `NUMBER_MATCH` muestran si se reconocieron los campos y si coincidieron. Los logs no incluyen el nombre, número, fecha/año de nacimiento ni texto OCR del documento.
- **Límite funcional:** el OCR es lectura de texto, no comprueba autenticidad del documento, titularidad ni correspondencia biométrica con la persona que se registra.

### 4.3 Concursos y categorías

- **RF-014 — Consultar concursos:** visitantes pueden listar concursos publicados y cerrados y ver su detalle. Los concursos en borrador no se exponen en la consulta pública.
- **RF-015 — Administrar concursos:** un administrador puede crear, consultar, modificar y eliminar concursos.
- **RF-016 — Validar fechas del concurso:** cuando existe fecha de fin, no puede ser anterior a la fecha de inicio. El concurso incluye nombre, lugar, fechas, banner, estado y categorías asociadas.
- **RF-017 — Publicar/gestionar estado:** el estado contempla `BORRADOR`, `PUBLICADO` y `CERRADO`. El flujo de inscripción normal requiere que el concurso esté `PUBLICADO`.
- **RF-018 — Configurar categorías de concurso:** cada asignación de categoría a concurso puede tener cupo y precio. No se permite repetir una categoría en el mismo concurso.
- **RF-019 — Mantener categorías usadas:** al actualizar un concurso, las asignaciones conservadas se actualizan en sitio; las nuevas categorías deben estar activas. La asociación repetida concurso-categoría está limitada por unicidad.
- **RF-020 — Administrar catálogo de categorías:** administradores pueden crear, actualizar y activar/desactivar categorías. Los nombres se validan para no duplicarse ignorando mayúsculas/minúsculas.
- **RF-021 — Consultar categorías disponibles:** el público recibe únicamente categorías activas.
- **Nota sobre edad y categoría:** el usuario guarda año de nacimiento y la categoría contiene límites de edad en el modelo, pero la regla de inscripción inspeccionada no calcula la edad del bailarín ni valida que corresponda a `edad_min`/`edad_max`. La categoría se selecciona como asignación del concurso. No debe asumirse que existe una validación automática de elegibilidad por edad sin comprobar otras capas o incorporar esa regla.

### 4.4 Parejas e inscripciones

- **RF-022 — Enviar invitación a pareja:** un bailarín autenticado puede solicitar inscripción a un concurso y categoría invitando a otro bailarín existente por tipo y número de documento.
- **RF-023 — Validar participantes:** no se permite invitarse a sí mismo; la pareja debe existir, tener rol de bailarín y estar activa. Ambos deben tener género registrado y ser de géneros distintos (`HOMBRE` y `MUJER`).
- **RF-024 — Evitar inscripciones activas duplicadas:** un participante no puede figurar en más de una inscripción `PENDIENTE` o `CONFIRMADA` para la misma categoría y concurso. El esquema también define índices únicos parciales para ambos lados de la pareja.
- **RF-025 — Respetar cupo:** el sistema cuenta solicitudes pendientes y confirmadas en la categoría. `cupo = NULL` equivale a capacidad sin límite configurado. La asignación de categoría se bloquea dentro de la transacción para reducir el riesgo de exceder el límite por peticiones concurrentes.
- **RF-026 — Confirmar por aceptación:** la invitación se crea `PENDIENTE`; solo la pareja invitada puede aceptarla o rechazarla. La aceptación confirma la inscripción; el rechazo la marca `RECHAZADA`.
- **RF-027 — Cerrar inscripciones regulares:** la inscripción y la aceptación solo están disponibles mientras el concurso está publicado y hasta el día anterior a su fecha de inicio, según la zona `America/Lima`. La fecha límite es `fecha_inicio - 1 día`.
- **RF-028 — Vencer solicitudes:** la solicitud tiene vencimiento a los siete días de su creación. También se vence si llega el día de inicio del concurso sin respuesta.
- **RF-029 — Ejecución automática de vencimientos:** el servicio programado ejecuta el vencimiento al iniciar la aplicación y diariamente a medianoche de Lima; la lógica de vencimiento también se aplica al consultar listas de solicitudes.
- **RF-030 — Notificar cambios de estado:** se crean notificaciones internas al recibir invitación y al ser aceptada o rechazada. La notificación se asocia a la inscripción.
- **RF-031 — Inscripción presencial por administrador:** solo se permite el día del concurso. El administrador registra dos bailarines activos, distintos entre sí, valida pareja mixta, duplicados y cupo; la inscripción queda `CONFIRMADA` de inmediato y ambos participantes reciben notificación.
- **RF-032 — Consultar/exportar inscripciones:** el administrador puede filtrar inscripciones del concurso por categoría/estado, hacer búsqueda textual y exportar el listado a Excel.

### 4.5 Resultados, trayectoria y comunidad

- **RF-033 — Cargar resultados Excel:** un administrador puede importar resultados de un concurso publicado o cerrado. La hoja inicial debe incluir `categoria`, `dni_solicitante`, `dni_pareja` y `etapa`; `posicion` y `puntaje` pueden ser opcionales en la lógica de parseo.
- **RF-034 — Validar filas importadas:** el sistema comprueba formato de DNI, pareja distinta, etapa válida, categoría asociada al concurso, existencia de inscripción confirmada para esa pareja/categoría y duplicados en el archivo. Registra filas válidas e inválidas y detalles de error.
- **RF-035 — Actualizar resultado por inscripción:** importar de nuevo la misma combinación de concurso, categoría e inscripción actualiza el registro existente en lugar de duplicarlo.
- **RF-036 — Publicar resultados:** las filas válidas importadas quedan marcadas publicadas. El público puede consultar resultados publicados por concurso; cada bailarín autenticado puede consultar los propios.
- **RF-037 — Generar plantilla Excel:** administración puede descargar una plantilla con inscripciones confirmadas para facilitar la carga.
- **RF-038 — Recalcular trayectoria:** al importarse resultados, se recalcula la trayectoria y el nivel de los bailarines implicados.
- **RF-039 — Calcular estadísticas:** la trayectoria presenta concursos, participaciones con posición registrada, primeros/segundos/terceros puestos, promedio de posición y mejor posición.
- **RF-040 — Calcular nivel competitivo:** el nivel de 0.0 a 5.0 combina rendimiento (40%), proporción de primeros puestos (30%), experiencia (20%) y años de trayectoria (10%). Sin resultados con posición, el nivel queda pendiente.
- **RF-041 — Generar logros:** posiciones 1, 2 y 3 producen logros de campeón, subcampeón y tercer lugar; se evita duplicar el mismo logro para el mismo bailarín, concurso, categoría y tipo.
- **RF-042 — Consultar perfiles públicos y destacados:** se exponen datos de perfil y trayectoria pública; la lista de destacados limita el parámetro solicitado a un máximo de 24.
- **RF-043 — Admirar perfiles:** un usuario autenticado puede admirar y dejar de admirar a otro. No puede admirarse a sí mismo; no se duplican relaciones y el perfil muestra total de admiradores y si el usuario actual ya lo admira.

### 4.6 Credenciales, notificaciones y anuncios

- **RF-044 — Consultar credenciales:** se listan credenciales correspondientes a inscripciones confirmadas. El detalle se autoriza únicamente a uno de los dos participantes de esa inscripción.
- **RF-045 — Gestionar notificaciones:** un usuario consulta sus propias notificaciones, cuenta las no leídas y marca una o todas como leídas. No puede modificar notificaciones de otro usuario.
- **RF-046 — Mostrar anuncios vigentes:** el frontend usa anuncios activos y dentro de sus fechas de vigencia para el carrusel del inicio. Si no existen, el contenido de inicio puede recurrir a bailarines destacados (según el README y las pantallas).
- **RF-047 — Administrar anuncios:** el administrador crea, actualiza, activa/desactiva, reordena y elimina anuncios. Se aceptan enlaces relativos que comiencen por `/` o enlaces `http(s)`.
- **RF-048 — Persistir flyers:** imágenes de anuncio JPG, PNG o WEBP, máximo 5 MB, se validan por firma del archivo, se guardan bajo `UPLOADS_DIR/anuncios/` y se sirven mediante URL pública. Una imagen compartida no se elimina hasta dejar de estar referenciada.

## 5. Escenarios principales

### 5.1 Registro de bailarín con CE

1. La persona elige CE e ingresa su número.
2. Completa manualmente los datos de registro, incluida la fecha de nacimiento.
3. La aplicación valida formato, campos obligatorios, contraseña y aceptación de términos.
4. El backend verifica que el par tipo/documento no exista, crea usuario y perfil, y devuelve una respuesta de registro.
5. La interfaz muestra confirmación y conduce al inicio de sesión.

### 5.2 Registro con DNI y OCR

1. La persona elige DNI y selecciona una imagen JPG o PNG.
2. La interfaz envía la imagen al endpoint de lectura; el backend valida el archivo y ejecuta Tesseract.
3. El backend intenta leer el número y el año de nacimiento; la interfaz pretende completar el DNI en modo solo lectura.
4. La interfaz muestra el año para confirmación. Si es incorrecto o no se detecta, se permite seleccionar otra imagen.
5. Tras completar y confirmar los datos, se envía el registro JSON normal.
6. **Resultado pendiente:** este flujo ha fallado en los intentos reportados; no se debe asumir que la etapa 2–4 está operativa hasta su validación.

### 5.3 Invitación y respuesta de pareja

1. El bailarín elige un concurso y una categoría habilitados.
2. Busca una pareja existente por documento y envía la invitación.
3. El backend valida concurso, fecha límite, categoría, cuenta activa, género, duplicados y cupo.
4. Se crea una inscripción pendiente y se notifica a la pareja invitada.
5. La pareja acepta o rechaza antes del vencimiento y mientras el concurso aún admita respuestas.
6. El estado se actualiza y se notifica al solicitante. Una inscripción confirmada puede dar acceso a la credencial.

### 5.4 Registro de pareja presencial

1. Un administrador abre la opción de registro administrativo el día del concurso.
2. Selecciona concurso/categoría y los dos bailarines con cuentas activas.
3. El backend aplica reglas de pareja mixta, inscripción activa y cupo.
4. Guarda la inscripción como confirmada y notifica a ambos bailarines.

### 5.5 Publicación de resultados

1. El administrador obtiene plantilla o prepara un Excel con los encabezados requeridos.
2. Importa el archivo en un concurso no borrador.
3. Cada fila se valida contra una inscripción confirmada de esa pareja y categoría.
4. Las filas válidas se publican; las inválidas se guardan como detalle de importación.
5. El sistema recalcula estadísticas, nivel y logros de bailarines afectados.
6. Los resultados publicados quedan disponibles para consultas públicas y personales.

## 6. Reglas y estados de dominio

### 6.1 Estados de concurso

| Estado | Comportamiento relevante |
|---|---|
| `BORRADOR` | No aparece en consulta pública y no admite inscripciones ni carga de resultados. |
| `PUBLICADO` | Visible; permite inscripción regular antes de la fecha límite. |
| `CERRADO` | Sigue visible públicamente; admite consulta/importación de resultados según las validaciones del servicio, pero no inscripción regular. |

### 6.2 Estados de inscripción

| Estado | Significado |
|---|---|
| `PENDIENTE` | Pareja invitada todavía no responde; consume cupo y cuenta como inscripción activa. |
| `CONFIRMADA` | Pareja aceptó o un administrador la confirmó presencialmente; consume cupo. |
| `RECHAZADA` | Pareja rechazó la invitación; deja de contar como activa. |
| `VENCIDA` | Venció por tiempo o por cierre del concurso; deja de contar como activa. |

### 6.3 Género y categorías

El esquema actual limita el campo de género del perfil a `HOMBRE` o `MUJER` y la modalidad de categoría a pareja mixta. El servicio bloquea inscripciones si falta el género de cualquiera o si ambos son iguales. Esta regla puede impedir la inscripción a parejas del mismo género.

## 7. Pantallas y navegación frontend

Las rutas se declaran en `ClubLibertadFrontend/src/App.tsx`.

| Ruta | Acceso | Función |
|---|---|---|
| `/` | Público | Inicio, contenido promocional/anuncios y destacados. |
| `/login` | Público | Inicio de sesión. |
| `/registro`, `/registro-bailarin` | Público | Registro de bailarín. |
| `/restablecer-contrasena` | Público | Completar cambio de contraseña con token. |
| `/panel` | Bailarín | Panel personal. |
| `/perfil` | Autenticado | Edición y consulta de perfil. |
| `/concursos`, `/concursos/:id` | Público | Listado y detalle de concurso. |
| `/resultados` | Público | Resultados públicos. |
| `/como-funciona` | Público | Instrucciones del producto. |
| `/comunidad`, `/bailarines/:id` | Público | Comunidad, destacados y perfil público. |
| `/inscripcion/:concursoId` | Autenticado | Solicitar inscripción con pareja. |
| `/inscripciones`, `/mi-pareja` | Autenticado | Inscripciones propias y solicitudes recibidas. |
| `/notificaciones` | Autenticado | Bandeja de notificaciones. |
| `/credencial`, `/credencial/:inscripcionId` | Autenticado | Listado y detalle de credenciales. |
| `/admin` y subrutas | Administrador | Dashboard, concursos, resultados, inscripciones, bailarines, categorías y anuncios. |

## 8. API REST por área

Prefijo general: `/api`. Los endpoints administrativos están bajo `/api/admin` y requieren rol de administrador. Las rutas marcadas como públicas en seguridad pueden consultarse sin token; operaciones de bailarín requieren autenticación.

| Área | Rutas observadas |
|---|---|
| Autenticación | `POST /auth/register`, `POST /auth/login`, `GET /auth/me`, `POST /auth/forgot-password`, `POST /auth/reset-password`, `POST /auth/dni/ocr` (multipart). |
| Salud | `GET /health`. |
| Concursos | `GET /concursos`, `GET /concursos/{id}`; administración CRUD en `/admin/concursos`. |
| Categorías | `GET /categorias`; administración en `/admin/categorias` con crear/editar/activar. |
| Inscripciones | `POST /inscripciones`, `GET /inscripciones/mias`, `GET /inscripciones/pendientes`, `POST /inscripciones/{id}/aceptar`, `POST /inscripciones/{id}/rechazar`. |
| Inscripciones administrativas | `/admin/inscripciones`: crear, listar, obtener detalle y exportar por concurso. |
| Bailarines | Buscar, destacados, perfil público y operaciones de admiradores bajo `/bailarines`. |
| Perfil y trayectoria | `GET/PUT /perfil`, `GET /trayectoria/mia`. |
| Resultados | `GET /concursos/{concursoId}/resultados`, `GET /resultados/mios`; administración en `/admin/resultados` para importaciones, listados y plantilla. |
| Notificaciones | Listar, contar no leídas, marcar una o todas leídas bajo `/notificaciones`. |
| Credenciales | Listar y obtener por ID de inscripción bajo `/credenciales`. |
| Anuncios | `GET /anuncios`; administración CRUD, activar, ordenar y subir imagen en `/admin/anuncios`. |

La respuesta estándar del backend usa un sobre con estado/mensaje/datos. Los errores de negocio se presentan como mensajes HTTP de error; la validación del cliente también muestra errores de campo en formularios.

## 9. Modelo de datos resumido

| Entidad/tabla | Propósito y relaciones principales |
|---|---|
| `usuarios` | Credenciales, tipo/número de documento, año de nacimiento, rol y estado activo. Tiene perfil uno-a-uno. |
| `perfiles` | Identidad visible y datos de contacto/deportivos; contiene estadísticas resumidas y nivel calculado. |
| `concursos` | Nombre, lugar, fechas, banner y estado. Se relaciona con categorías y resultados. |
| `categorias` | Nombre único, límites de edad opcionales, modalidad y estado activo. |
| `concurso_categorias` | Asociación concurso-categoría con cupo y precio. |
| `inscripciones` | Concurso, categoría, solicitante, pareja, estado, fechas de solicitud/respuesta/vencimiento. |
| `notificaciones` | Destinatario, tipo, mensaje, referencia opcional y estado leído. |
| `resultados` | Resultado de una inscripción en concurso/categoría, etapa, posición, puntaje y publicación. |
| `importaciones` | Historial de cargas Excel, archivo, conteo de filas válidas/erróneas y errores. |
| `logros` | Reconocimientos de posiciones 1–3, vinculados a bailarín, concurso y categoría. |
| `admiradores` | Relación entre dos usuarios; impide duplicados y auto-admiración. |
| `anuncios` | Contenido del carrusel, URL de imagen/enlace, vigencia, orden y estado. |
| `password_reset_tokens` | Hash del token, vencimiento, uso y usuario asociado. |

Las migraciones versionadas están en `ClubLibertadBackend/src/main/resources/db/migration`. El historial observado comprende versiones `V1` a `V17` (no todas las numeraciones intermedias tienen archivo). Las migraciones posteriores agregan, entre otros, inscripción/resultados, trayectoria, categorías activas, anuncios, soporte CE, recuperación de contraseña, nacionalidad, admiradores y reglas de género/modalidad mixta.

## 10. Requisitos no funcionales y privacidad

- **RNF-001 — Autenticación:** usar JWT para solicitudes autenticadas y codificar las contraseñas con BCrypt.
- **RNF-002 — Autorización:** restringir operaciones administrativas al rol `ADMIN`; una persona solo puede actuar sobre sus notificaciones y credenciales relacionadas con sus propias inscripciones.
- **RNF-003 — Integridad:** usar transacciones de base de datos y restricciones/índices para proteger relaciones, estados y unicidad de inscripciones.
- **RNF-004 — Migraciones:** evolucionar el esquema mediante Flyway y validar el esquema al iniciar el backend.
- **RNF-005 — Zona horaria:** reglas de fecha límite y vencimiento de concurso deben considerar `America/Lima`.
- **RNF-006 — Privacidad del DNI:** la foto del DNI no se debe guardar como flyer ni persistir intencionalmente en base de datos. El OCR debe evitar imprimir número, imagen o texto reconocido en logs.
- **RNF-007 — Archivos de anuncios:** validar formato por contenido real y limitar las imágenes a 5 MB.
- **RNF-008 — Errores:** responder con mensajes entendibles para errores de negocio, validación, permisos y recursos ausentes.
- **RNF-009 — Despliegue:** proporcionar ejecución local con Docker Compose y exponer los servicios mediante puertos configurables.
- **RNF-010 — Configuración sensible:** valores de producción como contraseñas, secreto JWT, CORS y correo deben configurarse fuera del código. No copiar valores de desarrollo a un entorno productivo.

## 11. Despliegue y operación

### Docker Compose

El archivo `docker-compose.yml` define:

- PostgreSQL con volumen persistente para datos.
- Backend Spring Boot, que aplica migraciones Flyway al iniciar.
- Frontend servido por Nginx.
- Dependencias de arranque: el backend espera que la base de datos esté saludable; el frontend espera al backend.

Comandos básicos desde la raíz:

```powershell
docker compose up -d --build
docker compose ps
docker compose logs -f backend
docker compose down
```

En configuración local del proyecto, el frontend se publica en el puerto 3000, el backend en 8080 y PostgreSQL escucha en 5433 desde el host (5432 dentro de Docker). El volumen de PostgreSQL mantiene la información entre reinicios. `docker compose down -v` elimina también el volumen y por tanto borra los datos locales de la base.

### Ejecución separada

- Backend: Java 17 y Maven Wrapper en `ClubLibertadBackend`.
- Frontend: Node.js/npm en `ClubLibertadFrontend`.
- OCR local de DNI: requiere Tesseract con datos del idioma `eng` en el `PATH`, o configurar `TESSERACT_COMMAND`. Docker instala esos paquetes desde el Dockerfile del backend.

## 12. Limitaciones y asuntos que no deben darse por cumplidos

1. **OCR de DNI:** está en código, pero los logs anteriores al último ajuste reportaron fallos de reconocimiento y tiempos cercanos al límite. La lectura por color/zona y la interpretación de la MRZ son heurísticas; requieren validación con documentos en distintas orientaciones, fondos, iluminación y versiones del DNI. No se debe considerar lista para producción hasta demostrar precisión y rendimiento.
2. **Validación de edad/categoría:** existen año de nacimiento y límites de edad en datos, pero el flujo de inscripción inspeccionado no comprueba edad contra los límites de categoría.
3. **Autenticidad de DNI:** el OCR extrae texto; no valida firma, holograma, QR, vigencia ni titularidad.
4. **CE y OCR:** CE conserva ingreso manual; no se realiza lectura OCR para CE.
5. **Correo de recuperación:** el envío SMTP solo funciona cuando está configurado y habilitado; la configuración por defecto está desactivada.
6. **Perfil fotográfico:** el perfil contiene una URL de fotografía; no se debe asumir que existe un flujo completo de carga de foto de perfil sin verificarlo por separado.
7. **Verificación funcional integral:** esta documentación no afirma que todas las rutas hayan sido probadas en producción; los resultados del OCR informados por el usuario indican explícitamente que ese flujo requiere corrección.

## 13. Archivos de referencia

- [README de puesta en marcha](./README.md)
- [Aplicación y rutas frontend](./ClubLibertadFrontend/src/App.tsx)
- [Configuración del frontend](./ClubLibertadFrontend/package.json)
- [Configuración del backend](./ClubLibertadBackend/pom.xml)
- [Configuración Spring](./ClubLibertadBackend/src/main/resources/application.properties)
- [Reglas de seguridad](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/config/SecurityConfig.java)
- [Servicio de inscripciones](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/service/impl/InscripcionServiceImpl.java)
- [Servicio de inscripción administrativa](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/service/impl/AdminInscripcionServiceImpl.java)
- [Servicio de resultados](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/service/impl/ResultadoServiceImpl.java)
- [Servicio de trayectoria](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/service/impl/TrayectoriaServiceImpl.java)
- [Servicio OCR de DNI](./ClubLibertadBackend/src/main/java/com/entrepanuelo/dance/service/impl/DniOcrServiceImpl.java)
- [Docker Compose](./docker-compose.yml)

---

**Mantenimiento:** actualizar este documento cuando cambien reglas de negocio, permisos, rutas, entidades o estados. La fuente de verdad para comportamiento implementado es el código y las migraciones, no solo el texto de este inventario.
