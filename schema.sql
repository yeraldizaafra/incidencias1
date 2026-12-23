PRAGMA foreign_keys = ON;

CREATE TABLE usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL,
    correo TEXT NOT NULL COLLATE NOCASE UNIQUE,
    salt TEXT NOT NULL,
    clave_hash TEXT NOT NULL,
    rol TEXT NOT NULL CHECK (rol IN ('ADMIN', 'REPORTANTE')),
    creado_en TEXT NOT NULL
);

CREATE TABLE categorias (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL UNIQUE
);

CREATE TABLE incidencias (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    categoria_id INTEGER NOT NULL REFERENCES categorias(id) ON DELETE RESTRICT,
    titulo TEXT NOT NULL,
    descripcion TEXT NOT NULL,
    ubicacion TEXT NOT NULL,
    prioridad TEXT NOT NULL CHECK (prioridad IN ('Baja', 'Media', 'Alta', 'Crítica')),
    estado TEXT NOT NULL DEFAULT 'Pendiente' CHECK (estado IN ('Pendiente', 'En atención', 'Resuelta')),
    foto TEXT,
    creado_en TEXT NOT NULL,
    actualizado_en TEXT NOT NULL
);

CREATE TABLE historial_estados (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    incidencia_id INTEGER NOT NULL REFERENCES incidencias(id) ON DELETE CASCADE,
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    estado_anterior TEXT,
    estado_nuevo TEXT NOT NULL CHECK (estado_nuevo IN ('Pendiente', 'En atención', 'Resuelta')),
    observacion TEXT NOT NULL DEFAULT '',
    fecha TEXT NOT NULL
);

CREATE INDEX idx_incidencias_usuario ON incidencias(usuario_id);
CREATE INDEX idx_incidencias_estado ON incidencias(estado);
CREATE INDEX idx_historial_incidencia ON historial_estados(incidencia_id);
INSERT INTO categorias(nombre) VALUES ('Infraestructura'), ('Tecnología'), ('Seguridad'), ('Servicios'), ('Medio ambiente'), ('Otros');
PRAGMA user_version = 1;
