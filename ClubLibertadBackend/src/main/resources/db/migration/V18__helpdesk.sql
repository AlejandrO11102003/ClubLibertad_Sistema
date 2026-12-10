-- V18: Help Desk - tickets, eventos, problemas y base de conocimiento

CREATE TABLE ticket_categorias (
    codigo       VARCHAR(40) PRIMARY KEY,
    tipo         VARCHAR(20) NOT NULL,
    nombre       VARCHAR(100) NOT NULL,
    activa       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_ticket_categoria_tipo
        CHECK (tipo IN ('INCIDENTE', 'PETICION')),
    CONSTRAINT uk_ticket_categoria_tipo_codigo
        UNIQUE (tipo, codigo)
);

INSERT INTO ticket_categorias (codigo, tipo, nombre)
VALUES
    ('OCR_DNI', 'INCIDENTE', 'Lectura de DNI'),
    ('LOGIN', 'INCIDENTE', 'Inicio de sesión'),
    ('INSCRIPCION', 'INCIDENTE', 'Inscripciones'),
    ('CREDENCIAL', 'INCIDENTE', 'Credenciales'),
    ('RESULTADOS', 'INCIDENTE', 'Resultados'),
    ('NOTIFICACIONES', 'INCIDENTE', 'Notificaciones'),
    ('ANUNCIOS', 'INCIDENTE', 'Anuncios'),
    ('RENDIMIENTO', 'INCIDENTE', 'Rendimiento'),
    ('DISPONIBILIDAD', 'INCIDENTE', 'Disponibilidad'),
    ('OTRO', 'INCIDENTE', 'Otro incidente'),
    ('CAMBIO_DATOS', 'PETICION', 'Cambio de datos'),
    ('RESTABLECER_ACCESO', 'PETICION', 'Restablecimiento de acceso'),
    ('INSCRIPCION_PRESENCIAL', 'PETICION', 'Inscripción presencial'),
    ('SOLICITUD_ACCESO_ADMIN', 'PETICION', 'Solicitud de acceso administrativo'),
    ('CONSULTA_INFORMACION', 'PETICION', 'Consulta de información'),
    ('CORRECCION_RESULTADO', 'PETICION', 'Corrección de resultado');

CREATE TABLE ticket_codigo_consecutivos (
    anio          INTEGER PRIMARY KEY,
    consecutivo   INTEGER NOT NULL,
    CONSTRAINT chk_ticket_codigo_consecutivo
        CHECK (consecutivo BETWEEN 1 AND 9999)
);

CREATE TABLE tickets (
    id_ticket                 BIGSERIAL PRIMARY KEY,
    codigo                    VARCHAR(16) NOT NULL UNIQUE,
    tipo                      VARCHAR(20) NOT NULL,
    categoria                 VARCHAR(40) NOT NULL,
    titulo                    VARCHAR(200) NOT NULL,
    descripcion               TEXT NOT NULL,
    estado                    VARCHAR(30) NOT NULL DEFAULT 'NUEVO',
    impacto                   VARCHAR(10) NOT NULL,
    urgencia                  VARCHAR(10) NOT NULL,
    prioridad                 VARCHAR(10) NOT NULL,
    solicitante_id            BIGINT NOT NULL,
    asignado_a_id             BIGINT,
    concurso_id               BIGINT,
    inscripcion_id            BIGINT,
    problema_id               BIGINT,
    evento_origen_id          BIGINT,
    canal                     VARCHAR(10) NOT NULL DEFAULT 'WEB',
    fecha_creacion            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_primera_respuesta   TIMESTAMP,
    fecha_resolucion          TIMESTAMP,
    fecha_cierre              TIMESTAMP,
    fecha_limite_sla          TIMESTAMP,
    solucion_aplicada         TEXT,
    creado_automaticamente    BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT chk_ticket_codigo
        CHECK (codigo ~ '^TCK-[0-9]{4}-[0-9]{4}$'),
    CONSTRAINT chk_ticket_tipo
        CHECK (tipo IN ('INCIDENTE', 'PETICION')),
    CONSTRAINT fk_ticket_categoria
        FOREIGN KEY (tipo, categoria)
        REFERENCES ticket_categorias(tipo, codigo),
    CONSTRAINT chk_ticket_titulo
        CHECK (length(trim(titulo)) > 0),
    CONSTRAINT chk_ticket_estado
        CHECK (estado IN (
            'NUEVO', 'ASIGNADO', 'EN_PROCESO', 'PENDIENTE_USUARIO',
            'RESUELTO', 'CERRADO', 'REABIERTO'
        )),
    CONSTRAINT chk_ticket_impacto
        CHECK (impacto IN ('BAJO', 'MEDIO', 'ALTO')),
    CONSTRAINT chk_ticket_urgencia
        CHECK (urgencia IN ('BAJA', 'MEDIA', 'ALTA')),
    CONSTRAINT chk_ticket_prioridad
        CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA')),
    CONSTRAINT chk_ticket_canal
        CHECK (canal IN ('WEB', 'ADMIN', 'SISTEMA')),
    CONSTRAINT chk_ticket_fechas
        CHECK (
            (fecha_primera_respuesta IS NULL OR fecha_primera_respuesta >= fecha_creacion)
            AND (fecha_resolucion IS NULL OR fecha_resolucion >= fecha_creacion)
            AND (fecha_cierre IS NULL OR fecha_cierre >= fecha_creacion)
            AND (fecha_limite_sla IS NULL OR fecha_limite_sla >= fecha_creacion)
        ),
    CONSTRAINT fk_ticket_solicitante
        FOREIGN KEY (solicitante_id) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_ticket_asignado
        FOREIGN KEY (asignado_a_id) REFERENCES usuarios(id_usuario) ON DELETE SET NULL,
    CONSTRAINT fk_ticket_concurso
        FOREIGN KEY (concurso_id) REFERENCES concursos(id_concurso) ON DELETE SET NULL,
    CONSTRAINT fk_ticket_inscripcion
        FOREIGN KEY (inscripcion_id) REFERENCES inscripciones(id_inscripcion) ON DELETE SET NULL,
    CONSTRAINT uk_ticket_evento_origen
        UNIQUE (evento_origen_id)
);

CREATE TABLE ticket_comentarios (
    id_ticket_comentario BIGSERIAL PRIMARY KEY,
    ticket_id            BIGINT NOT NULL,
    autor_id             BIGINT NOT NULL,
    mensaje              TEXT NOT NULL,
    interno              BOOLEAN NOT NULL DEFAULT FALSE,
    fecha                TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_ticket_comentario_mensaje
        CHECK (length(trim(mensaje)) > 0),
    CONSTRAINT fk_ticket_comentario_ticket
        FOREIGN KEY (ticket_id) REFERENCES tickets(id_ticket) ON DELETE CASCADE,
    CONSTRAINT fk_ticket_comentario_autor
        FOREIGN KEY (autor_id) REFERENCES usuarios(id_usuario)
);

CREATE TABLE ticket_historial (
    id_ticket_historial BIGSERIAL PRIMARY KEY,
    ticket_id           BIGINT NOT NULL,
    usuario_id          BIGINT,
    accion              VARCHAR(30) NOT NULL,
    valor_anterior      TEXT,
    valor_nuevo         TEXT,
    detalle             TEXT,
    fecha               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_ticket_historial_accion
        CHECK (accion IN (
            'CREADO', 'ASIGNADO', 'CAMBIO_ESTADO', 'CAMBIO_PRIORIDAD',
            'COMENTARIO', 'ESCALADO', 'REABIERTO', 'CERRADO'
        )),
    CONSTRAINT fk_ticket_historial_ticket
        FOREIGN KEY (ticket_id) REFERENCES tickets(id_ticket),
    CONSTRAINT fk_ticket_historial_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id_usuario)
);

CREATE FUNCTION impedir_modificacion_ticket_historial()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'El historial de tickets es inmutable';
END;
$$;

CREATE TRIGGER trg_ticket_historial_inmutable
BEFORE UPDATE OR DELETE ON ticket_historial
FOR EACH ROW
EXECUTE FUNCTION impedir_modificacion_ticket_historial();

CREATE TABLE eventos_sistema (
    id_evento        BIGSERIAL PRIMARY KEY,
    tipo             VARCHAR(20) NOT NULL,
    origen           VARCHAR(30) NOT NULL,
    modo             VARCHAR(10) NOT NULL,
    codigo           VARCHAR(80) NOT NULL,
    mensaje          VARCHAR(1000) NOT NULL,
    metrica_valor    NUMERIC(14, 3),
    umbral_superado  BOOLEAN NOT NULL DEFAULT FALSE,
    fecha            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    procesado        BOOLEAN NOT NULL DEFAULT FALSE,
    ticket_id        BIGINT,

    CONSTRAINT chk_evento_tipo
        CHECK (tipo IN ('INFORMATIVO', 'ADVERTENCIA', 'EXCEPCION')),
    CONSTRAINT chk_evento_origen
        CHECK (origen IN (
            'OCR', 'IMPORTACION_EXCEL', 'VENCIMIENTOS_JOB',
            'AUTH', 'HEALTH', 'INSCRIPCIONES'
        )),
    CONSTRAINT chk_evento_modo
        CHECK (modo IN ('ACTIVO', 'PASIVO')),
    CONSTRAINT chk_evento_codigo
        CHECK (length(trim(codigo)) > 0),
    CONSTRAINT chk_evento_mensaje
        CHECK (length(trim(mensaje)) > 0),
    CONSTRAINT fk_evento_ticket
        FOREIGN KEY (ticket_id) REFERENCES tickets(id_ticket) ON DELETE SET NULL
);

CREATE TABLE problemas (
    id_problema          BIGSERIAL PRIMARY KEY,
    codigo               VARCHAR(16) NOT NULL UNIQUE,
    titulo               VARCHAR(200) NOT NULL,
    descripcion          TEXT NOT NULL,
    estado               VARCHAR(20) NOT NULL DEFAULT 'ABIERTO',
    tipo                 VARCHAR(15) NOT NULL,
    causa_raiz           TEXT,
    workaround           TEXT,
    solucion_definitiva  TEXT,
    fecha_apertura       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre         TIMESTAMP,
    responsable_id       BIGINT,

    CONSTRAINT chk_problema_codigo
        CHECK (codigo ~ '^PRB-[0-9]{4}-[0-9]{3}$'),
    CONSTRAINT chk_problema_estado
        CHECK (estado IN (
            'ABIERTO', 'EN_ANALISIS', 'ERROR_CONOCIDO', 'RESUELTO', 'CERRADO'
        )),
    CONSTRAINT chk_problema_tipo
        CHECK (tipo IN ('REACTIVO', 'PROACTIVO')),
    CONSTRAINT chk_problema_error_conocido
        CHECK (
            estado <> 'ERROR_CONOCIDO'
            OR (
                causa_raiz IS NOT NULL
                AND workaround IS NOT NULL
                AND length(trim(causa_raiz)) > 0
                AND length(trim(workaround)) > 0
            )
        ),
    CONSTRAINT chk_problema_fechas
        CHECK (
            fecha_cierre IS NULL
            OR (fecha_cierre >= fecha_apertura AND estado IN ('RESUELTO', 'CERRADO'))
        ),
    CONSTRAINT fk_problema_responsable
        FOREIGN KEY (responsable_id) REFERENCES usuarios(id_usuario) ON DELETE SET NULL
);

CREATE TABLE problema_codigo_consecutivos (
    anio          INTEGER PRIMARY KEY,
    consecutivo   INTEGER NOT NULL,
    CONSTRAINT chk_problema_codigo_consecutivo
        CHECK (consecutivo BETWEEN 1 AND 999)
);

CREATE TABLE base_conocimiento (
    id_articulo          BIGSERIAL PRIMARY KEY,
    titulo               VARCHAR(200) NOT NULL,
    sintomas             TEXT NOT NULL,
    causa                TEXT NOT NULL,
    solucion_paso_a_paso TEXT NOT NULL,
    categoria            VARCHAR(40) NOT NULL,
    problema_id          BIGINT,
    publicado            BOOLEAN NOT NULL DEFAULT FALSE,
    veces_utilizado      INTEGER NOT NULL DEFAULT 0,
    autor_id             BIGINT,
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_conocimiento_veces_utilizado
        CHECK (veces_utilizado >= 0),
    CONSTRAINT fk_conocimiento_categoria
        FOREIGN KEY (categoria) REFERENCES ticket_categorias(codigo),
    CONSTRAINT fk_conocimiento_problema
        FOREIGN KEY (problema_id) REFERENCES problemas(id_problema) ON DELETE SET NULL,
    CONSTRAINT fk_conocimiento_autor
        FOREIGN KEY (autor_id) REFERENCES usuarios(id_usuario) ON DELETE SET NULL
);

ALTER TABLE tickets
    ADD CONSTRAINT fk_ticket_problema
        FOREIGN KEY (problema_id) REFERENCES problemas(id_problema) ON DELETE SET NULL,
    ADD CONSTRAINT fk_ticket_evento_origen
        FOREIGN KEY (evento_origen_id) REFERENCES eventos_sistema(id_evento) ON DELETE SET NULL;

CREATE INDEX idx_ticket_categoria_tipo ON tickets(tipo, categoria);
CREATE INDEX idx_ticket_categoria_catalogo_activo
    ON ticket_categorias(tipo, activa);
CREATE INDEX idx_ticket_estado ON tickets(estado);
CREATE INDEX idx_ticket_prioridad ON tickets(prioridad);
CREATE INDEX idx_ticket_solicitante ON tickets(solicitante_id);
CREATE INDEX idx_ticket_asignado ON tickets(asignado_a_id);
CREATE INDEX idx_ticket_concurso ON tickets(concurso_id);
CREATE INDEX idx_ticket_inscripcion ON tickets(inscripcion_id);
CREATE INDEX idx_ticket_problema ON tickets(problema_id);
CREATE INDEX idx_ticket_fecha_creacion ON tickets(fecha_creacion DESC);
CREATE INDEX idx_ticket_sla_abierto ON tickets(fecha_limite_sla)
    WHERE fecha_cierre IS NULL AND fecha_limite_sla IS NOT NULL;
CREATE INDEX idx_ticket_evento_origen ON tickets(evento_origen_id)
    WHERE evento_origen_id IS NOT NULL;

CREATE INDEX idx_ticket_comentario_ticket_fecha
    ON ticket_comentarios(ticket_id, fecha);
CREATE INDEX idx_ticket_historial_ticket_fecha
    ON ticket_historial(ticket_id, fecha);
CREATE INDEX idx_ticket_historial_usuario ON ticket_historial(usuario_id);
CREATE INDEX idx_evento_fecha ON eventos_sistema(fecha DESC);
CREATE INDEX idx_evento_tipo_origen_fecha
    ON eventos_sistema(tipo, origen, fecha DESC);
CREATE INDEX idx_evento_codigo_fecha ON eventos_sistema(codigo, fecha DESC);
CREATE INDEX idx_evento_pendiente ON eventos_sistema(procesado, fecha)
    WHERE procesado = FALSE;
CREATE INDEX idx_evento_ticket ON eventos_sistema(ticket_id);
CREATE INDEX idx_problema_estado_tipo ON problemas(estado, tipo);
CREATE INDEX idx_problema_responsable ON problemas(responsable_id);
CREATE INDEX idx_conocimiento_publicado_categoria
    ON base_conocimiento(publicado, categoria);
CREATE INDEX idx_conocimiento_problema ON base_conocimiento(problema_id);

COMMENT ON TABLE ticket_categorias IS 'Catálogo configurable de categorías y tipo de ticket';
COMMENT ON TABLE tickets IS 'Incidentes y peticiones de servicio del Help Desk';
COMMENT ON TABLE ticket_comentarios IS 'Conversación del ticket; los comentarios internos solo los ve soporte';
COMMENT ON TABLE ticket_historial IS 'Bitácora inmutable de cambios de cada ticket';
COMMENT ON TABLE eventos_sistema IS 'Eventos activos y pasivos registrados por los componentes del sistema';
COMMENT ON TABLE problemas IS 'Problemas reactivos/proactivos y errores conocidos';
COMMENT ON TABLE base_conocimiento IS 'Artículos de soporte publicados o en borrador';
COMMENT ON COLUMN eventos_sistema.mensaje IS
    'Mensaje técnico sin datos personales, números de documento, credenciales ni texto reconocido';
COMMENT ON COLUMN tickets.prioridad IS
    'Prioridad calculada por la matriz de impacto y urgencia y reglas de negocio';

INSERT INTO problemas (
    codigo, titulo, descripcion, estado, tipo, causa_raiz,
    workaround, solucion_definitiva, fecha_apertura, fecha_cierre
)
VALUES
    (
        'PRB-2026-001',
        'Lectura automática del DNI retirada',
        'Incidente histórico: la lectura de documentos mediante una imagen no reconocía los datos de forma confiable.',
        'RESUELTO',
        'REACTIVO',
        'La extracción dependía de recortes heurísticos y del reconocimiento de texto, que no fue confiable en las imágenes recibidas.',
        'Ingresar manualmente el número de DNI y el año de nacimiento durante el registro.',
        'Se retiró la lectura automática y el registro volvió al ingreso manual de los datos.',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP
    ),
    (
        'PRB-2026-002',
        'Inscripción bloqueada por género o pareja',
        'Una solicitud de inscripción no puede completarse cuando falta el género o la pareja no cumple las reglas de inscripción.',
        'ERROR_CONOCIDO',
        'REACTIVO',
        'El flujo de inscripción requiere perfiles con género válido y parejas mixtas según las reglas vigentes.',
        'Completar o corregir el género del perfil y verificar que la pareja cumpla las reglas antes de enviar la solicitud.',
        NULL,
        CURRENT_TIMESTAMP,
        NULL
    ),
    (
        'PRB-2026-003',
        'Correo de recuperación no recibido',
        'El usuario no recibe el enlace solicitado para restablecer su contraseña.',
        'ERROR_CONOCIDO',
        'REACTIVO',
        'El servicio SMTP está desactivado o no tiene credenciales válidas en el entorno.',
        'Verificar la configuración de correo o derivar la solicitud a administración para asistir con el acceso.',
        NULL,
        CURRENT_TIMESTAMP,
        NULL
    ),
    (
        'PRB-2026-004',
        'Solicitud de inscripción vencida',
        'Una invitación de pareja aparece vencida y ya no puede aceptarse.',
        'ERROR_CONOCIDO',
        'REACTIVO',
        'La invitación expiró al superar el plazo de respuesta o alcanzar la fecha de inicio del concurso.',
        'Enviar una nueva invitación si el concurso continúa publicado; de lo contrario, consultar la inscripción presencial.',
        NULL,
        CURRENT_TIMESTAMP,
        NULL
    ),
    (
        'PRB-2026-005',
        'Filas inválidas al importar resultados',
        'Una importación de resultados rechaza filas del archivo de carga.',
        'ERROR_CONOCIDO',
        'REACTIVO',
        'Las filas pueden referenciar documentos sin inscripción confirmada, categorías no asociadas o etapas no válidas.',
        'Corregir el archivo usando la plantilla oficial y validar inscripciones, categorías y etapas antes de reimportar.',
        NULL,
        CURRENT_TIMESTAMP,
        NULL
    ),
    (
        'PRB-2026-006',
        'Número de documento duplicado entre tipos',
        'El registro informa que un número de documento ya está en uso, aunque se ingrese con otro tipo de documento.',
        'ERROR_CONOCIDO',
        'REACTIVO',
        'La restricción de unicidad existente se aplica al número del documento sin distinguir el tipo.',
        'Verificar el tipo y número registrados y derivar a soporte una corrección de datos si corresponde.',
        NULL,
        CURRENT_TIMESTAMP,
        NULL
    );

INSERT INTO problema_codigo_consecutivos (anio, consecutivo)
VALUES (2026, 6);

INSERT INTO base_conocimiento (
    titulo, sintomas, causa, solucion_paso_a_paso, categoria,
    problema_id, publicado, veces_utilizado
)
SELECT
    seed.titulo,
    seed.sintomas,
    seed.causa,
    seed.solucion_paso_a_paso,
    seed.categoria,
    problemas.id_problema,
    TRUE,
    0
FROM (
    VALUES
        (
            'Registrar el DNI sin lectura automática',
            'El formulario no completa automáticamente el número o el año de nacimiento.',
            'El registro no utiliza lectura automática de imágenes.',
            '1. Escribe el DNI de ocho dígitos. 2. Ingresa manualmente el año de nacimiento. 3. Continúa con el resto del formulario.',
            'OCR_DNI',
            'PRB-2026-001'
        ),
        (
            'Resolver bloqueos de inscripción por datos de pareja',
            'No se puede enviar o aceptar una invitación de inscripción.',
            'El perfil puede carecer de género válido o la pareja puede incumplir las reglas vigentes.',
            '1. Revisa los datos del perfil de ambos bailarines. 2. Corrige el género si está incompleto. 3. Vuelve a intentar la inscripción.',
            'INSCRIPCION',
            'PRB-2026-002'
        ),
        (
            'Qué hacer si no llega el correo de recuperación',
            'No aparece el enlace de recuperación en la bandeja de entrada.',
            'El envío SMTP puede estar desactivado o mal configurado.',
            '1. Revisa correo no deseado. 2. Espera unos minutos. 3. Si no llega, contacta a administración para recibir asistencia.',
            'RESTABLECER_ACCESO',
            'PRB-2026-003'
        ),
        (
            'Renovar una invitación de inscripción vencida',
            'La solicitud de pareja aparece vencida y no permite responder.',
            'La solicitud superó su plazo o el concurso alcanzó su fecha de inicio.',
            '1. Comprueba que el concurso siga publicado y admita inscripciones. 2. Si está disponible, envía una nueva invitación. 3. Si no, consulta la opción presencial.',
            'INSCRIPCION',
            'PRB-2026-004'
        ),
        (
            'Corregir filas rechazadas en resultados',
            'La importación del archivo de resultados reporta filas inválidas.',
            'Puede haber documentos sin inscripción confirmada, categorías no asociadas o etapas no reconocidas.',
            '1. Usa la plantilla oficial. 2. Verifica los documentos y sus inscripciones. 3. Confirma la categoría y etapa. 4. Reintenta la importación.',
            'RESULTADOS',
            'PRB-2026-005'
        ),
        (
            'Resolver un documento marcado como duplicado',
            'El registro indica que el número ya existe para otro tipo de documento.',
            'La base de datos mantiene una restricción de unicidad sobre el número sin distinguir tipo.',
            '1. Confirma el número y tipo de documento. 2. No crees otra cuenta con el mismo número. 3. Solicita a soporte la revisión de los datos existentes.',
            'CAMBIO_DATOS',
            'PRB-2026-006'
        )
) AS seed(titulo, sintomas, causa, solucion_paso_a_paso, categoria, codigo_problema)
JOIN problemas ON problemas.codigo = seed.codigo_problema;
