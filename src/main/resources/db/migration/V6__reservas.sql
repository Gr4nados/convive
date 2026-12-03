-- Sprint 2 · HU-10, HU-11 · RF-20 a RF-25
CREATE SEQUENCE reserva_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE reserva (
    id            BIGSERIAL     PRIMARY KEY,
    codigo        VARCHAR(20)   NOT NULL,
    zona_id       BIGINT        NOT NULL REFERENCES zona_comun (id),
    unidad_id     BIGINT        NOT NULL REFERENCES unidad (id),
    reservada_por VARCHAR(255)  NOT NULL,
    fecha         DATE          NOT NULL,
    hora_inicio   TIME          NOT NULL,
    hora_fin      TIME          NOT NULL,
    tarifa        NUMERIC(12,2),
    estado        VARCHAR(12)   NOT NULL,
    creada_en     TIMESTAMPTZ   NOT NULL,
    cancelada_en  TIMESTAMPTZ,
    CONSTRAINT uk_reserva_codigo UNIQUE (codigo),
    CONSTRAINT ck_reserva_horas CHECK (hora_inicio < hora_fin),
    CONSTRAINT ck_reserva_estado CHECK (estado IN ('CONFIRMADA', 'CANCELADA'))
);
CREATE INDEX ix_reserva_zona_fecha ON reserva (zona_id, fecha);
CREATE INDEX ix_reserva_unidad ON reserva (unidad_id);
