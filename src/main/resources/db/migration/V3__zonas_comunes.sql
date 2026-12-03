-- Sprint 1 · HU-06 · RF-11, RF-12
CREATE TABLE zona_comun (
    id                  BIGSERIAL PRIMARY KEY,
    nombre              VARCHAR(80)   NOT NULL,
    hora_apertura       TIME          NOT NULL,
    hora_cierre         TIME          NOT NULL,
    aforo               INTEGER       NOT NULL,
    duracion_maxima_min INTEGER       NOT NULL,
    tarifa              NUMERIC(12,2),
    CONSTRAINT uk_zona_comun_nombre UNIQUE (nombre),
    CONSTRAINT ck_zona_horario CHECK (hora_apertura < hora_cierre),
    CONSTRAINT ck_zona_aforo CHECK (aforo > 0),
    CONSTRAINT ck_zona_duracion CHECK (duracion_maxima_min > 0),
    CONSTRAINT ck_zona_tarifa CHECK (tarifa IS NULL OR tarifa >= 0)
);
