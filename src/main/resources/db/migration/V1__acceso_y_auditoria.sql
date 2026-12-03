-- Sprint 1 · HU-01, HU-02, HU-03 · RF-01 a RF-06, RNF-01, RNF-05
CREATE TABLE usuario (
    id                BIGSERIAL PRIMARY KEY,
    nombre            VARCHAR(120) NOT NULL,
    correo            VARCHAR(160) NOT NULL,
    contrasena_hash   VARCHAR(100) NOT NULL,
    rol               VARCHAR(20)  NOT NULL,
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos INTEGER      NOT NULL DEFAULT 0,
    bloqueado_hasta   TIMESTAMPTZ,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_usuario_rol CHECK (rol IN (
        'ADMINISTRADOR', 'CONTADOR', 'PROPIETARIO', 'RESIDENTE',
        'VIGILANTE', 'CONSEJO', 'REVISOR_FISCAL'))
);

CREATE UNIQUE INDEX uk_usuario_correo ON usuario (lower(correo));

CREATE TABLE auditoria (
    id             BIGSERIAL PRIMARY KEY,
    usuario_correo VARCHAR(160),
    accion         VARCHAR(40)  NOT NULL,
    detalle        VARCHAR(500),
    fecha          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_auditoria_fecha ON auditoria (fecha);
