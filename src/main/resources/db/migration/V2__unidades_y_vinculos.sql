-- Sprint 1 · HU-04, HU-05 · RF-07 a RF-10
CREATE TABLE unidad (
    id          BIGSERIAL PRIMARY KEY,
    torre       VARCHAR(20)  NOT NULL,
    numero      VARCHAR(20)  NOT NULL,
    coeficiente NUMERIC(7,4) NOT NULL,
    activa      BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_unidad_torre_numero UNIQUE (torre, numero),
    CONSTRAINT ck_unidad_coeficiente CHECK (coeficiente > 0 AND coeficiente <= 100)
);

CREATE TABLE vinculo (
    id         BIGSERIAL PRIMARY KEY,
    unidad_id  BIGINT      NOT NULL REFERENCES unidad (id),
    usuario_id BIGINT      NOT NULL REFERENCES usuario (id),
    tipo       VARCHAR(12) NOT NULL,
    desde      DATE        NOT NULL,
    hasta      DATE,
    CONSTRAINT ck_vinculo_tipo CHECK (tipo IN ('PROPIETARIO', 'RESIDENTE')),
    CONSTRAINT ck_vinculo_fechas CHECK (hasta IS NULL OR hasta >= desde)
);

CREATE INDEX ix_vinculo_unidad ON vinculo (unidad_id);
CREATE INDEX ix_vinculo_usuario ON vinculo (usuario_id);
