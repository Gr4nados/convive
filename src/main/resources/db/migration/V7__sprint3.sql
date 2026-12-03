-- Sprint 3 · HU-12 a HU-18 · RF-26 a RF-40 · RNF-17 a RNF-21
CREATE TABLE parametro (
    clave VARCHAR(60)  PRIMARY KEY,
    valor VARCHAR(200) NOT NULL
);
-- D-18: tasa de mora inicial, 2,00 % mensual
INSERT INTO parametro (clave, valor) VALUES ('tasa_mora_mensual', '2.00');

-- RNF-17: un interes por cuota y por dia
ALTER TABLE interes_mora ADD CONSTRAINT uk_interes_cuota_dia UNIQUE (cuota_id, causado_en);

CREATE TABLE condonacion (
    id           BIGSERIAL     PRIMARY KEY,
    unidad_id    BIGINT        NOT NULL REFERENCES unidad (id),
    valor        NUMERIC(14,2) NOT NULL,
    motivo       VARCHAR(500)  NOT NULL,
    aprobada_por VARCHAR(255)  NOT NULL,
    fecha        TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_condonacion_valor CHECK (valor > 0)
);

CREATE TABLE pase_visitante (
    id          BIGSERIAL    PRIMARY KEY,
    codigo      VARCHAR(40)  NOT NULL,
    unidad_id   BIGINT       NOT NULL REFERENCES unidad (id),
    visitante   VARCHAR(120) NOT NULL,
    fecha_visita DATE        NOT NULL,
    creado_por  VARCHAR(255) NOT NULL,
    creado_en   TIMESTAMPTZ  NOT NULL,
    ingreso_en  TIMESTAMPTZ,
    CONSTRAINT uk_pase_codigo UNIQUE (codigo)
);
CREATE INDEX ix_pase_unidad ON pase_visitante (unidad_id);
CREATE INDEX ix_pase_fecha ON pase_visitante (fecha_visita);

CREATE TABLE paquete (
    id                   BIGSERIAL    PRIMARY KEY,
    unidad_id            BIGINT       NOT NULL REFERENCES unidad (id),
    descripcion          VARCHAR(200) NOT NULL,
    registrado_por       VARCHAR(255) NOT NULL,
    recibido_en          TIMESTAMPTZ  NOT NULL,
    entregado_en         TIMESTAMPTZ,
    recibido_por_nombre  VARCHAR(120)
);
CREATE INDEX ix_paquete_unidad ON paquete (unidad_id);

CREATE SEQUENCE pqrs_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE pqrs (
    id            BIGSERIAL    PRIMARY KEY,
    numero        BIGINT       NOT NULL,
    tipo          VARCHAR(12)  NOT NULL,
    asunto        VARCHAR(120) NOT NULL,
    descripcion   VARCHAR(2000) NOT NULL,
    estado        VARCHAR(12)  NOT NULL,
    usuario_id    BIGINT       NOT NULL REFERENCES usuario (id),
    creada_en     TIMESTAMPTZ  NOT NULL,
    respuesta     VARCHAR(2000),
    respondida_por VARCHAR(255),
    respondida_en TIMESTAMPTZ,
    CONSTRAINT uk_pqrs_numero UNIQUE (numero),
    CONSTRAINT ck_pqrs_tipo CHECK (tipo IN ('PETICION', 'QUEJA', 'RECLAMO', 'SUGERENCIA')),
    CONSTRAINT ck_pqrs_estado CHECK (estado IN ('RADICADA', 'RESUELTA'))
);
CREATE INDEX ix_pqrs_usuario ON pqrs (usuario_id);
