-- Sprint 2 · HU-07, HU-08, HU-09 · RF-13 a RF-19 · RNF-09, RNF-10
CREATE TABLE generacion_cuotas (
    id           BIGSERIAL     PRIMARY KEY,
    periodo      DATE          NOT NULL,
    presupuesto  NUMERIC(14,2) NOT NULL,
    generada_por VARCHAR(255)  NOT NULL,
    generada_en  TIMESTAMPTZ   NOT NULL,
    -- RF-14: una sola generacion de cuotas ordinarias por mes
    CONSTRAINT uk_generacion_periodo UNIQUE (periodo),
    CONSTRAINT ck_generacion_presupuesto CHECK (presupuesto > 0),
    CONSTRAINT ck_generacion_primer_dia CHECK (EXTRACT(DAY FROM periodo) = 1)
);

CREATE TABLE cuota (
    id            BIGSERIAL     PRIMARY KEY,
    generacion_id BIGINT        NOT NULL REFERENCES generacion_cuotas (id),
    unidad_id     BIGINT        NOT NULL REFERENCES unidad (id),
    periodo       DATE          NOT NULL,
    valor         NUMERIC(14,2) NOT NULL,
    saldo         NUMERIC(14,2) NOT NULL,
    vence         DATE          NOT NULL,
    CONSTRAINT uk_cuota_unidad_periodo UNIQUE (unidad_id, periodo),
    CONSTRAINT ck_cuota_valor CHECK (valor > 0),
    CONSTRAINT ck_cuota_saldo CHECK (saldo >= 0 AND saldo <= valor)
);
CREATE INDEX ix_cuota_unidad ON cuota (unidad_id);
CREATE INDEX ix_cuota_generacion ON cuota (generacion_id);

-- Los intereses de mora se causan desde el Sprint 3; la tabla queda lista para que el pago
-- ya los aplique primero (RF-15).
CREATE TABLE interes_mora (
    id          BIGSERIAL     PRIMARY KEY,
    cuota_id    BIGINT        NOT NULL REFERENCES cuota (id),
    valor       NUMERIC(14,2) NOT NULL,
    saldo       NUMERIC(14,2) NOT NULL,
    causado_en  DATE          NOT NULL,
    CONSTRAINT ck_interes_valor CHECK (valor > 0),
    CONSTRAINT ck_interes_saldo CHECK (saldo >= 0 AND saldo <= valor)
);
CREATE INDEX ix_interes_cuota ON interes_mora (cuota_id);

-- RNF-10: el numero de recibo sale de una secuencia, asi que nunca se repite
CREATE SEQUENCE recibo_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE pago (
    id             BIGSERIAL     PRIMARY KEY,
    unidad_id      BIGINT        NOT NULL REFERENCES unidad (id),
    valor          NUMERIC(14,2) NOT NULL,
    fecha          TIMESTAMPTZ   NOT NULL,
    registrado_por VARCHAR(255)  NOT NULL,
    recibo_numero  BIGINT        NOT NULL,
    CONSTRAINT uk_pago_recibo UNIQUE (recibo_numero),
    CONSTRAINT ck_pago_valor CHECK (valor > 0)
);
CREATE INDEX ix_pago_unidad ON pago (unidad_id);

CREATE TABLE aplicacion_pago (
    id        BIGSERIAL     PRIMARY KEY,
    pago_id   BIGINT        NOT NULL REFERENCES pago (id),
    cuota_id  BIGINT        REFERENCES cuota (id),
    interes_id BIGINT       REFERENCES interes_mora (id),
    valor     NUMERIC(14,2) NOT NULL,
    CONSTRAINT ck_aplicacion_valor CHECK (valor > 0),
    CONSTRAINT ck_aplicacion_destino CHECK ((cuota_id IS NULL) <> (interes_id IS NULL))
);
CREATE INDEX ix_aplicacion_pago ON aplicacion_pago (pago_id);
