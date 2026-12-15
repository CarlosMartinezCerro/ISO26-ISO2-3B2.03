CREATE TABLE IF NOT EXISTS paciente (
    dni VARCHAR(255) NOT NULL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    apellidos VARCHAR(255) NOT NULL,
    fecha_nacimiento DATE NOT NULL,
    telefono VARCHAR(255)
);

-- CdU38: cuentas autenticables independientes de los datos funcionales. Los valores hash/salt
-- se generan al provisionar la cuenta; no se incluyen usuarios ni credenciales de demostración.
CREATE TABLE IF NOT EXISTS cuenta (
    identificador VARCHAR(100) NOT NULL PRIMARY KEY,
    hash_contrasena VARCHAR(128) NOT NULL,
    sal VARCHAR(64) NOT NULL,
    dni_funcional VARCHAR(255) NOT NULL,
    rol VARCHAR(40) NOT NULL,
    habilitada BOOLEAN NOT NULL DEFAULT TRUE,
    INDEX idx_cuenta_funcional (dni_funcional),
    CONSTRAINT chk_cuenta_rol CHECK (rol IN ('PACIENTE','MEDICO','PERSONAL_ADMINISTRATIVO','ADMINISTRADOR'))
);

CREATE TABLE IF NOT EXISTS solicitud (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    dni_paciente VARCHAR(255) NOT NULL,
    dni_medico VARCHAR(255) NULL,
    tipo_prueba VARCHAR(255) NOT NULL,
    prioridad VARCHAR(50) NOT NULL,
    estado VARCHAR(50) NOT NULL,
    fecha_solicitud DATETIME NULL,

    CONSTRAINT fk_solicitud_paciente
        FOREIGN KEY (dni_paciente) REFERENCES paciente(dni)
);

-- CdU15: para instalaciones existentes, añadir la columna nullable sin atribuir propietario
-- a solicitudes históricas cuyo médico responsable no puede determinarse.
-- ALTER TABLE solicitud ADD COLUMN dni_medico VARCHAR(255) NULL;

-- CdU30: para instalaciones existentes, añadir la fecha de la solicitud. Las solicitudes históricas
-- se quedan sin fecha (NULL) y van al final de su prioridad al ordenar por antigüedad.
-- ALTER TABLE solicitud ADD COLUMN fecha_solicitud DATETIME NULL;

-- CdU30 Gestionar prioridades: registro de cada cambio de prioridad, con su motivo.
CREATE TABLE IF NOT EXISTS cambio_prioridad (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_solicitud VARCHAR(255) NOT NULL,
    prioridad_anterior VARCHAR(50) NOT NULL,
    prioridad_nueva VARCHAR(50) NOT NULL,
    motivo VARCHAR(200) NOT NULL,
    fecha_cambio DATETIME NOT NULL,

    CONSTRAINT fk_cambio_prioridad_solicitud
        FOREIGN KEY (id_solicitud) REFERENCES solicitud(id),
    INDEX idx_cambio_prioridad_solicitud (id_solicitud)
);

-- CdU26 Reprogramar cita: si la tabla cita ya estaba creada, hay que añadirle las columnas a mano:
-- ALTER TABLE cita
--     ADD COLUMN motivo_cambio TEXT,
--     ADD COLUMN num_reprogramaciones INT NOT NULL DEFAULT 0;
CREATE TABLE IF NOT EXISTS cita (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    id_solicitud VARCHAR(255) NOT NULL UNIQUE,
    dni_paciente VARCHAR(255) NOT NULL,
    tipo_prueba VARCHAR(255) NOT NULL,
    fecha_hora DATETIME NOT NULL,
    sala VARCHAR(255) NOT NULL,
    estado VARCHAR(50) NOT NULL,
    motivo_cambio TEXT,
    num_reprogramaciones INT NOT NULL DEFAULT 0,

    CONSTRAINT fk_cita_paciente
        FOREIGN KEY (dni_paciente) REFERENCES paciente(dni)
);

CREATE TABLE IF NOT EXISTS solicitud_cambio_cita (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    id_cita VARCHAR(255) NOT NULL,
    dni_paciente VARCHAR(255) NOT NULL,
    fecha_hora_actual DATETIME NOT NULL,
    fecha_hora_propuesta DATETIME NOT NULL,
    motivo VARCHAR(500) NOT NULL,
    estado VARCHAR(50) NOT NULL,
    fecha_solicitud DATETIME NOT NULL,
    CONSTRAINT fk_cambio_cita FOREIGN KEY (id_cita) REFERENCES cita(id),
    CONSTRAINT fk_cambio_paciente FOREIGN KEY (dni_paciente) REFERENCES paciente(dni),
    INDEX idx_cambio_cita (id_cita),
    INDEX idx_cambio_estado (estado)
);

-- CdU5 Notificar (también CdU6 y CdU7, con otro tipo)
CREATE TABLE IF NOT EXISTS notificacion (
    id VARCHAR(20) NOT NULL PRIMARY KEY,
    dni_paciente VARCHAR(255) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    canal VARCHAR(20) NOT NULL,
    destino VARCHAR(255) NOT NULL,
    asunto VARCHAR(100) NOT NULL,
    mensaje VARCHAR(500) NOT NULL,
    fecha_envio DATETIME(6) NOT NULL,
    INDEX idx_notificacion_paciente (dni_paciente)
);

CREATE TABLE IF NOT EXISTS realizacion_prueba (
    id_cita VARCHAR(255) NOT NULL PRIMARY KEY,
    incidencias TEXT,
    CONSTRAINT fk_realizacion_cita
        FOREIGN KEY (id_cita) REFERENCES cita(id)
);
-- CdU17 Crear imagen / CdU19 Consultar imagen
CREATE TABLE IF NOT EXISTS imagen (
    id VARCHAR(20) NOT NULL PRIMARY KEY,
    id_informe VARCHAR(255) NOT NULL,
    dni_paciente VARCHAR(255) NOT NULL,
    id_medico VARCHAR(255) NOT NULL,
    tipo_prueba VARCHAR(255) NOT NULL,
    nombre_fichero VARCHAR(255) NOT NULL,
    contenido LONGBLOB NOT NULL,
    fecha_creacion DATETIME(6) NOT NULL,
    referencia_pacs VARCHAR(255),
    INDEX idx_imagen_paciente (dni_paciente),
    INDEX idx_imagen_informe (id_informe)
);

-- CdU9: una encuesta de satisfacción como mucho por cita realizada.
CREATE TABLE IF NOT EXISTS encuesta (
    id VARCHAR(20) NOT NULL PRIMARY KEY,
    id_cita VARCHAR(255) NOT NULL UNIQUE,
    dni_paciente VARCHAR(255) NOT NULL,
    atencion TINYINT NOT NULL,
    puntualidad TINYINT NOT NULL,
    instalaciones TINYINT NOT NULL,
    informacion TINYINT NOT NULL,
    comentario VARCHAR(500),
    fecha_respuesta DATETIME(6) NOT NULL,
    CONSTRAINT fk_encuesta_cita FOREIGN KEY (id_cita) REFERENCES cita(id),
    CONSTRAINT chk_encuesta_valoraciones CHECK (atencion BETWEEN 1 AND 5 AND puntualidad BETWEEN 1 AND 5
        AND instalaciones BETWEEN 1 AND 5 AND informacion BETWEEN 1 AND 5)
);

-- CdU33 Configurar parámetros (D-026): horario de citación. Como mucho una fila (id = 1); si no hay
-- ninguna, se usa el horario por defecto (08:00-20:00, citas de 30 minutos).
CREATE TABLE IF NOT EXISTS parametro_horario (
    id TINYINT NOT NULL PRIMARY KEY,
    hora_apertura TIME NOT NULL,
    hora_cierre TIME NOT NULL,
    duracion_minutos INT NOT NULL
);

-- CdU33: catálogo único de tipos de prueba, que leen el CdU12 y el CdU13. Los tipos no se borran,
-- se desactivan. "orden" conserva el orden de alta.
CREATE TABLE IF NOT EXISTS tipo_prueba (
    nombre VARCHAR(100) NOT NULL PRIMARY KEY,
    admite_seguimiento BOOLEAN NOT NULL,
    disponible BOOLEAN NOT NULL,
    orden INT NOT NULL AUTO_INCREMENT UNIQUE
);

INSERT IGNORE INTO tipo_prueba (nombre, admite_seguimiento, disponible) VALUES
    ('Radiografía', FALSE, TRUE),
    ('Ecografía', TRUE, TRUE),
    ('Mamografía', TRUE, TRUE),
    ('TAC', TRUE, TRUE),
    ('Resonancia magnética', TRUE, TRUE);

-- CdU35: eventos append-only de actividades y accesos (D-025).
CREATE TABLE IF NOT EXISTS evento_auditoria (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    id_operacion VARCHAR(36) NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    actor VARCHAR(255) NULL,
    rol_actor VARCHAR(80) NULL,
    accion VARCHAR(100) NOT NULL,
    recurso VARCHAR(100) NOT NULL,
    id_recurso VARCHAR(255) NULL,
    resultado VARCHAR(20) NOT NULL,
    detalle VARCHAR(500) NULL,
    INDEX idx_auditoria_instante (instante_utc, id),
    INDEX idx_auditoria_operacion (id_operacion),
    INDEX idx_auditoria_actor (actor),
    INDEX idx_auditoria_accion_recurso (accion, recurso)
);
