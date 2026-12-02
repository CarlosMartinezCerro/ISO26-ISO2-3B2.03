CREATE TABLE IF NOT EXISTS paciente (
    dni VARCHAR(255) NOT NULL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    apellidos VARCHAR(255) NOT NULL,
    fecha_nacimiento DATE NOT NULL,
    telefono VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS solicitud (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    dni_paciente VARCHAR(255) NOT NULL,
    tipo_prueba VARCHAR(255) NOT NULL,
    prioridad VARCHAR(50) NOT NULL,
    estado VARCHAR(50) NOT NULL,

    CONSTRAINT fk_solicitud_paciente
        FOREIGN KEY (dni_paciente) REFERENCES paciente(dni)
);

CREATE TABLE IF NOT EXISTS cita (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    id_solicitud VARCHAR(255) NOT NULL UNIQUE,
    dni_paciente VARCHAR(255) NOT NULL,
    tipo_prueba VARCHAR(255) NOT NULL,
    fecha_hora DATETIME NOT NULL,
    sala VARCHAR(255) NOT NULL,
    estado VARCHAR(50) NOT NULL,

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
