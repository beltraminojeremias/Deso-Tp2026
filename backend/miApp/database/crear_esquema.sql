-- =====================================================================
-- Esquema completo de la base diseno_1 (tablas, identities, índices,
-- claves foráneas y restricciones CHECK de los enums).
-- ---------------------------------------------------------------------
-- * Permite crear las tablas SIN levantar el backend antes.
-- * Equivale a lo que generan Hibernate (ddl-auto=update) y
--   src/main/resources/schema.sql al arrancar la aplicación: se obtuvo
--   con pg_dump --schema-only de una base recién creada por el backend.
--   Si se cambian entidades JPA, regenerarlo igual (ver README).
-- * Ejecutar sobre una base VACÍA. Lo más simple es usar el script
--   database/levantar_bd.ps1 (Windows) o database/levantar_bd.sh.
-- * Compatible con PostgreSQL 14 o superior.
-- =====================================================================

BEGIN;

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: candidato; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.candidato (
    id bigint NOT NULL,
    apellido character varying(255),
    contrasenia character varying(255),
    created_at timestamp(6) without time zone,
    email character varying(255),
    escolaridad character varying(255),
    esta_activo boolean,
    fecha_nacimiento date,
    genero character varying(255),
    nacionalidad character varying(2),
    nombre character varying(255),
    numero_candidato character varying(50) NOT NULL,
    numero_documento character varying(255),
    tipo_documento character varying(255),
    updated_at timestamp(6) without time zone,
    CONSTRAINT candidato_genero_check CHECK (((genero)::text = ANY ((ARRAY['H'::character varying, 'M'::character varying])::text[]))),
    CONSTRAINT candidato_nacionalidad_check CHECK (((nacionalidad)::text = ANY ((ARRAY['AD'::character varying, 'AE'::character varying, 'AF'::character varying, 'AG'::character varying, 'AL'::character varying, 'AM'::character varying, 'AO'::character varying, 'AR'::character varying, 'AT'::character varying, 'AU'::character varying, 'AZ'::character varying, 'BA'::character varying, 'BB'::character varying, 'BD'::character varying, 'BE'::character varying, 'BF'::character varying, 'BG'::character varying, 'BH'::character varying, 'BI'::character varying, 'BJ'::character varying, 'BN'::character varying, 'BO'::character varying, 'BR'::character varying, 'BS'::character varying, 'BT'::character varying, 'BW'::character varying, 'BY'::character varying, 'BZ'::character varying, 'CA'::character varying, 'CD'::character varying, 'CF'::character varying, 'CG'::character varying, 'CH'::character varying, 'CI'::character varying, 'CL'::character varying, 'CM'::character varying, 'CN'::character varying, 'CO'::character varying, 'CR'::character varying, 'CU'::character varying, 'CV'::character varying, 'CY'::character varying, 'CZ'::character varying, 'DE'::character varying, 'DJ'::character varying, 'DK'::character varying, 'DM'::character varying, 'DO'::character varying, 'DZ'::character varying, 'EC'::character varying, 'EE'::character varying, 'EG'::character varying, 'ER'::character varying, 'ES'::character varying, 'ET'::character varying, 'FI'::character varying, 'FJ'::character varying, 'FM'::character varying, 'FR'::character varying, 'GA'::character varying, 'GB'::character varying, 'GD'::character varying, 'GE'::character varying, 'GH'::character varying, 'GM'::character varying, 'GN'::character varying, 'GQ'::character varying, 'GR'::character varying, 'GT'::character varying, 'GW'::character varying, 'GY'::character varying, 'HN'::character varying, 'HR'::character varying, 'HT'::character varying, 'HU'::character varying, 'ID'::character varying, 'IE'::character varying, 'IL'::character varying, 'IN'::character varying, 'IQ'::character varying, 'IR'::character varying, 'IS'::character varying, 'IT'::character varying, 'JM'::character varying, 'JO'::character varying, 'JP'::character varying, 'KE'::character varying, 'KG'::character varying, 'KH'::character varying, 'KI'::character varying, 'KM'::character varying, 'KN'::character varying, 'KP'::character varying, 'KR'::character varying, 'KW'::character varying, 'KZ'::character varying, 'LA'::character varying, 'LB'::character varying, 'LC'::character varying, 'LI'::character varying, 'LK'::character varying, 'LR'::character varying, 'LS'::character varying, 'LT'::character varying, 'LU'::character varying, 'LV'::character varying, 'LY'::character varying, 'MA'::character varying, 'MC'::character varying, 'MD'::character varying, 'ME'::character varying, 'MG'::character varying, 'MH'::character varying, 'MK'::character varying, 'ML'::character varying, 'MM'::character varying, 'MN'::character varying, 'MR'::character varying, 'MT'::character varying, 'MU'::character varying, 'MV'::character varying, 'MW'::character varying, 'MX'::character varying, 'MY'::character varying, 'MZ'::character varying, 'NA'::character varying, 'NE'::character varying, 'NG'::character varying, 'NI'::character varying, 'NL'::character varying, 'NO'::character varying, 'NP'::character varying, 'NR'::character varying, 'NZ'::character varying, 'OM'::character varying, 'PA'::character varying, 'PE'::character varying, 'PG'::character varying, 'PH'::character varying, 'PK'::character varying, 'PL'::character varying, 'PS'::character varying, 'PT'::character varying, 'PW'::character varying, 'PY'::character varying, 'QA'::character varying, 'RO'::character varying, 'RS'::character varying, 'RU'::character varying, 'RW'::character varying, 'SA'::character varying, 'SB'::character varying, 'SC'::character varying, 'SD'::character varying, 'SE'::character varying, 'SG'::character varying, 'SI'::character varying, 'SK'::character varying, 'SL'::character varying, 'SM'::character varying, 'SN'::character varying, 'SO'::character varying, 'SR'::character varying, 'SS'::character varying, 'ST'::character varying, 'SV'::character varying, 'SY'::character varying, 'SZ'::character varying, 'TD'::character varying, 'TG'::character varying, 'TH'::character varying, 'TJ'::character varying, 'TL'::character varying, 'TM'::character varying, 'TN'::character varying, 'TO'::character varying, 'TR'::character varying, 'TT'::character varying, 'TV'::character varying, 'TZ'::character varying, 'UA'::character varying, 'UG'::character varying, 'US'::character varying, 'UY'::character varying, 'UZ'::character varying, 'VA'::character varying, 'VC'::character varying, 'VE'::character varying, 'VN'::character varying, 'VU'::character varying, 'WS'::character varying, 'YE'::character varying, 'ZA'::character varying, 'ZM'::character varying, 'ZW'::character varying])::text[]))),
    CONSTRAINT candidato_tipo_documento_check CHECK (((tipo_documento)::text = ANY ((ARRAY['DNI'::character varying, 'LE'::character varying, 'LC'::character varying, 'PP'::character varying])::text[])))
);


--
-- Name: candidato_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.candidato ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.candidato_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: caracteristicas_puesto; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.caracteristicas_puesto (
    id bigint NOT NULL,
    ponderacion integer,
    competencia_id bigint,
    puesto_id bigint
);


--
-- Name: caracteristicas_puesto_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.caracteristicas_puesto ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.caracteristicas_puesto_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: competencia; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.competencia (
    id bigint NOT NULL,
    descripcion character varying(255),
    codigo character varying(255),
    esta_activo boolean,
    nombre character varying(255)
);


--
-- Name: competencia_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.competencia ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.competencia_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: consultor; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.consultor (
    id bigint NOT NULL,
    contrasenia character varying(255) NOT NULL,
    nombre character varying(100) NOT NULL,
    usuario character varying(15) NOT NULL
);


--
-- Name: consultor_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.consultor ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.consultor_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cuestionario; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.cuestionario (
    id bigint NOT NULL,
    cantidad_accesos integer,
    clave_ingreso character varying(255),
    estado_cuestionario character varying(255),
    fecha_cambio_estado timestamp(6) without time zone,
    fecha_creacion timestamp(6) without time zone,
    fecha_inicio timestamp(6) without time zone,
    fecha_limite_activo timestamp(6) without time zone,
    fecha_limite_finalizacion timestamp(6) without time zone,
    fecha_realizacion timestamp(6) without time zone,
    ultimo_ingreso timestamp(6) without time zone,
    candidato_id bigint,
    modelo_cuestionario_id bigint,
    puesto_id bigint,
    CONSTRAINT cuestionario_estado_cuestionario_check CHECK (((estado_cuestionario)::text = ANY ((ARRAY['ACTIVO'::character varying, 'EN_PROCESO'::character varying, 'COMPLETO'::character varying, 'INCOMPLETO'::character varying, 'SIN_CONTESTAR'::character varying])::text[])))
);


--
-- Name: cuestionario_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.cuestionario ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.cuestionario_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: detalle_opcion_respuesta; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.detalle_opcion_respuesta (
    id bigint NOT NULL,
    descrpicion character varying(255),
    orden_visualizacion integer,
    opcion_respuesta_id bigint
);


--
-- Name: detalle_opcion_respuesta_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.detalle_opcion_respuesta ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.detalle_opcion_respuesta_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: empresa; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.empresa (
    id bigint NOT NULL,
    nombre character varying(255)
);


--
-- Name: empresa_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.empresa ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.empresa_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: factor; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.factor (
    id bigint NOT NULL,
    codigo character varying(255),
    descripcion character varying(255),
    esta_actvivo boolean NOT NULL,
    nombre character varying(255),
    nro_orden integer,
    compentencia_id bigint
);


--
-- Name: factor_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.factor ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.factor_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: modelo_competencia; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.modelo_competencia (
    id bigint NOT NULL,
    codigo_competencia character varying(50),
    id_competencia_original bigint,
    nombre_competencia character varying(255),
    ponderacion_minima integer,
    modelo_cuestionario_id bigint NOT NULL
);


--
-- Name: modelo_competencia_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.modelo_competencia ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.modelo_competencia_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: modelo_cuestionario; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.modelo_cuestionario (
    id bigint NOT NULL,
    fecha_creacion timestamp(6) without time zone,
    id_puesto_original bigint,
    nombre_puesto character varying(255)
);


--
-- Name: modelo_cuestionario_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.modelo_cuestionario ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.modelo_cuestionario_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: modelo_opcion; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.modelo_opcion (
    id bigint NOT NULL,
    descripcion character varying(1000),
    id_detalle_original bigint,
    orden_visualizacion integer,
    ponderacion integer,
    modelo_pregunta_id bigint NOT NULL
);


--
-- Name: modelo_opcion_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.modelo_opcion ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.modelo_opcion_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: modelo_pregunta; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.modelo_pregunta (
    id bigint NOT NULL,
    bloque integer,
    descripcion character varying(2000),
    id_competencia_original bigint,
    id_factor_original bigint,
    id_pregunta_original bigint,
    nombre_competencia character varying(255),
    nombre_factor character varying(255),
    nombre_pregunta character varying(255),
    orden integer,
    texto character varying(4000),
    modelo_cuestionario_id bigint NOT NULL
);


--
-- Name: modelo_pregunta_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.modelo_pregunta ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.modelo_pregunta_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: opcion_respuesta; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.opcion_respuesta (
    id bigint NOT NULL,
    descripcion character varying(255),
    esta_activo boolean,
    nombre character varying(255)
);


--
-- Name: opcion_respuesta_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.opcion_respuesta ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.opcion_respuesta_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: pregunta; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pregunta (
    id bigint NOT NULL,
    descripcion character varying(500),
    esta_activo boolean,
    name character varying(100),
    texto_pregunta character varying(1000),
    factor_id bigint,
    opcion_respuesta_id bigint
);


--
-- Name: pregunta_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.pregunta ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.pregunta_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: pregunta_opcion_ponderacion; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pregunta_opcion_ponderacion (
    id bigint NOT NULL,
    ponderacion integer,
    detalle_opcion_respuesta_id bigint CONSTRAINT pregunta_opcion_ponderacion_detalle_opcion_respuesta_i_not_null NOT NULL,
    pregunta_id bigint
);


--
-- Name: pregunta_opcion_ponderacion_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.pregunta_opcion_ponderacion ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.pregunta_opcion_ponderacion_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: puesto; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.puesto (
    id bigint NOT NULL,
    codigo character varying(255),
    descripcion character varying(255),
    esta_activa boolean,
    nombre character varying(255),
    empresa_id bigint
);


--
-- Name: puesto_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.puesto ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.puesto_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: registro_auditoria; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.registro_auditoria (
    id bigint NOT NULL,
    fecha_hora timestamp(6) without time zone NOT NULL,
    id_entidad bigint NOT NULL,
    nombre_entidad character varying(255) NOT NULL,
    tipo_entidad character varying(30) NOT NULL,
    tipo_operacion character varying(30) NOT NULL,
    consultor_id bigint NOT NULL,
    CONSTRAINT registro_auditoria_tipo_entidad_check CHECK (((tipo_entidad)::text = ANY ((ARRAY['PUESTO'::character varying, 'COMPETENCIA'::character varying, 'FACTOR'::character varying, 'PREGUNTA'::character varying])::text[]))),
    CONSTRAINT registro_auditoria_tipo_operacion_check CHECK (((tipo_operacion)::text = 'BAJA_LOGICA'::text))
);


--
-- Name: registro_auditoria_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.registro_auditoria ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.registro_auditoria_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: respuesta_pregunta_cuestionario; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.respuesta_pregunta_cuestionario (
    id bigint NOT NULL,
    fecha_respuesta date,
    cuestionario_id bigint,
    modelo_opcion_id bigint,
    modelo_pregunta_id bigint
);


--
-- Name: respuesta_pregunta_cuestionario_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.respuesta_pregunta_cuestionario ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.respuesta_pregunta_cuestionario_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: candidato candidato_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.candidato
    ADD CONSTRAINT candidato_pkey PRIMARY KEY (id);


--
-- Name: caracteristicas_puesto caracteristicas_puesto_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.caracteristicas_puesto
    ADD CONSTRAINT caracteristicas_puesto_pkey PRIMARY KEY (id);


--
-- Name: competencia competencia_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.competencia
    ADD CONSTRAINT competencia_pkey PRIMARY KEY (id);


--
-- Name: consultor consultor_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.consultor
    ADD CONSTRAINT consultor_pkey PRIMARY KEY (id);


--
-- Name: cuestionario cuestionario_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cuestionario
    ADD CONSTRAINT cuestionario_pkey PRIMARY KEY (id);


--
-- Name: detalle_opcion_respuesta detalle_opcion_respuesta_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_opcion_respuesta
    ADD CONSTRAINT detalle_opcion_respuesta_pkey PRIMARY KEY (id);


--
-- Name: empresa empresa_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.empresa
    ADD CONSTRAINT empresa_pkey PRIMARY KEY (id);


--
-- Name: factor factor_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.factor
    ADD CONSTRAINT factor_pkey PRIMARY KEY (id);


--
-- Name: modelo_competencia modelo_competencia_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_competencia
    ADD CONSTRAINT modelo_competencia_pkey PRIMARY KEY (id);


--
-- Name: modelo_cuestionario modelo_cuestionario_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_cuestionario
    ADD CONSTRAINT modelo_cuestionario_pkey PRIMARY KEY (id);


--
-- Name: modelo_opcion modelo_opcion_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_opcion
    ADD CONSTRAINT modelo_opcion_pkey PRIMARY KEY (id);


--
-- Name: modelo_pregunta modelo_pregunta_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_pregunta
    ADD CONSTRAINT modelo_pregunta_pkey PRIMARY KEY (id);


--
-- Name: opcion_respuesta opcion_respuesta_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.opcion_respuesta
    ADD CONSTRAINT opcion_respuesta_pkey PRIMARY KEY (id);


--
-- Name: pregunta_opcion_ponderacion pregunta_opcion_ponderacion_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pregunta_opcion_ponderacion
    ADD CONSTRAINT pregunta_opcion_ponderacion_pkey PRIMARY KEY (id);


--
-- Name: pregunta pregunta_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pregunta
    ADD CONSTRAINT pregunta_pkey PRIMARY KEY (id);


--
-- Name: puesto puesto_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.puesto
    ADD CONSTRAINT puesto_pkey PRIMARY KEY (id);


--
-- Name: registro_auditoria registro_auditoria_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.registro_auditoria
    ADD CONSTRAINT registro_auditoria_pkey PRIMARY KEY (id);


--
-- Name: respuesta_pregunta_cuestionario respuesta_pregunta_cuestionario_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.respuesta_pregunta_cuestionario
    ADD CONSTRAINT respuesta_pregunta_cuestionario_pkey PRIMARY KEY (id);


--
-- Name: candidato uk_candidato_numero_candidato; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.candidato
    ADD CONSTRAINT uk_candidato_numero_candidato UNIQUE (numero_candidato);


--
-- Name: idx_auditoria_fecha_hora; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_auditoria_fecha_hora ON public.registro_auditoria USING btree (fecha_hora);


--
-- Name: idx_auditoria_tipo_entidad_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_auditoria_tipo_entidad_id ON public.registro_auditoria USING btree (tipo_entidad, id_entidad);


--
-- Name: uk_candidato_nombre_apellido; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_candidato_nombre_apellido ON public.candidato USING btree (nombre, apellido);


--
-- Name: uk_caracteristica_puesto_competencia; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_caracteristica_puesto_competencia ON public.caracteristicas_puesto USING btree (puesto_id, competencia_id);


--
-- Name: uk_competencia_codigo; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_competencia_codigo ON public.competencia USING btree (codigo);


--
-- Name: uk_competencia_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_competencia_nombre ON public.competencia USING btree (nombre);


--
-- Name: uk_consultor_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_consultor_nombre ON public.consultor USING btree (nombre);


--
-- Name: uk_cuestionario_candidato_abierto; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_cuestionario_candidato_abierto ON public.cuestionario USING btree (candidato_id) WHERE ((estado_cuestionario)::text = ANY ((ARRAY['ACTIVO'::character varying, 'EN_PROCESO'::character varying])::text[]));


--
-- Name: uk_empresa_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_empresa_nombre ON public.empresa USING btree (nombre);


--
-- Name: uk_factor_codigo; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_factor_codigo ON public.factor USING btree (codigo);


--
-- Name: uk_factor_competencia_orden; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_factor_competencia_orden ON public.factor USING btree (compentencia_id, nro_orden);


--
-- Name: uk_factor_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_factor_nombre ON public.factor USING btree (nombre);


--
-- Name: uk_modelo_competencia_origen; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_modelo_competencia_origen ON public.modelo_competencia USING btree (modelo_cuestionario_id, id_competencia_original);


--
-- Name: uk_modelo_opcion_origen; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_modelo_opcion_origen ON public.modelo_opcion USING btree (modelo_pregunta_id, id_detalle_original);


--
-- Name: uk_modelo_pregunta_bloque_orden; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_modelo_pregunta_bloque_orden ON public.modelo_pregunta USING btree (modelo_cuestionario_id, bloque, orden);


--
-- Name: uk_modelo_pregunta_origen; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_modelo_pregunta_origen ON public.modelo_pregunta USING btree (modelo_cuestionario_id, id_pregunta_original);


--
-- Name: uk_opcion_respuesta_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_opcion_respuesta_nombre ON public.opcion_respuesta USING btree (nombre);


--
-- Name: uk_ponderacion_pregunta_detalle; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_ponderacion_pregunta_detalle ON public.pregunta_opcion_ponderacion USING btree (pregunta_id, detalle_opcion_respuesta_id);


--
-- Name: uk_pregunta_factor_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_pregunta_factor_nombre ON public.pregunta USING btree (factor_id, name);


--
-- Name: uk_pregunta_factor_texto; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_pregunta_factor_texto ON public.pregunta USING btree (factor_id, texto_pregunta);


--
-- Name: uk_puesto_codigo; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_puesto_codigo ON public.puesto USING btree (codigo);


--
-- Name: uk_puesto_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_puesto_nombre ON public.puesto USING btree (nombre);


--
-- Name: uk_respuesta_cuestionario_modelo_pregunta; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_respuesta_cuestionario_modelo_pregunta ON public.respuesta_pregunta_cuestionario USING btree (cuestionario_id, modelo_pregunta_id);


--
-- Name: pregunta fk1u1rresqd5drxi7i1aww1c4cv; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pregunta
    ADD CONSTRAINT fk1u1rresqd5drxi7i1aww1c4cv FOREIGN KEY (factor_id) REFERENCES public.factor(id);


--
-- Name: detalle_opcion_respuesta fk23r8xb8elks7lgstbl84qsxvr; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_opcion_respuesta
    ADD CONSTRAINT fk23r8xb8elks7lgstbl84qsxvr FOREIGN KEY (opcion_respuesta_id) REFERENCES public.opcion_respuesta(id);


--
-- Name: registro_auditoria fk3pqx1ox16yd6fm9l9xckugith; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.registro_auditoria
    ADD CONSTRAINT fk3pqx1ox16yd6fm9l9xckugith FOREIGN KEY (consultor_id) REFERENCES public.consultor(id);


--
-- Name: caracteristicas_puesto fk5s4bal61u6va2fs87gd39nr0t; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.caracteristicas_puesto
    ADD CONSTRAINT fk5s4bal61u6va2fs87gd39nr0t FOREIGN KEY (competencia_id) REFERENCES public.competencia(id);


--
-- Name: modelo_pregunta fk63lw05mjaya572advrvhrsudu; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_pregunta
    ADD CONSTRAINT fk63lw05mjaya572advrvhrsudu FOREIGN KEY (modelo_cuestionario_id) REFERENCES public.modelo_cuestionario(id);


--
-- Name: pregunta_opcion_ponderacion fk6dekwc15wxkyyoixpg0stirne; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pregunta_opcion_ponderacion
    ADD CONSTRAINT fk6dekwc15wxkyyoixpg0stirne FOREIGN KEY (pregunta_id) REFERENCES public.pregunta(id);


--
-- Name: modelo_opcion fk6kkpt8kx09n9o1fegskmvlaig; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_opcion
    ADD CONSTRAINT fk6kkpt8kx09n9o1fegskmvlaig FOREIGN KEY (modelo_pregunta_id) REFERENCES public.modelo_pregunta(id);


--
-- Name: cuestionario fk8chdi373ix62wghtgy2qtjoh6; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cuestionario
    ADD CONSTRAINT fk8chdi373ix62wghtgy2qtjoh6 FOREIGN KEY (candidato_id) REFERENCES public.candidato(id);


--
-- Name: respuesta_pregunta_cuestionario fkalq13qpc5hfwwj30j5or5ende; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.respuesta_pregunta_cuestionario
    ADD CONSTRAINT fkalq13qpc5hfwwj30j5or5ende FOREIGN KEY (modelo_pregunta_id) REFERENCES public.modelo_pregunta(id);


--
-- Name: respuesta_pregunta_cuestionario fkbe3epivfxxo7a81w8r1djxwrl; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.respuesta_pregunta_cuestionario
    ADD CONSTRAINT fkbe3epivfxxo7a81w8r1djxwrl FOREIGN KEY (cuestionario_id) REFERENCES public.cuestionario(id);


--
-- Name: pregunta_opcion_ponderacion fkbn02xetptituihfww05n5goos; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pregunta_opcion_ponderacion
    ADD CONSTRAINT fkbn02xetptituihfww05n5goos FOREIGN KEY (detalle_opcion_respuesta_id) REFERENCES public.detalle_opcion_respuesta(id);


--
-- Name: pregunta fkfi8qbtm85w43i6yf41vk58ro3; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pregunta
    ADD CONSTRAINT fkfi8qbtm85w43i6yf41vk58ro3 FOREIGN KEY (opcion_respuesta_id) REFERENCES public.opcion_respuesta(id);


--
-- Name: modelo_competencia fkga7wf7unpjp1tfvb2f8hcc56g; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelo_competencia
    ADD CONSTRAINT fkga7wf7unpjp1tfvb2f8hcc56g FOREIGN KEY (modelo_cuestionario_id) REFERENCES public.modelo_cuestionario(id);


--
-- Name: cuestionario fkgv1nvjej9duaq6bxldjnwbycx; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cuestionario
    ADD CONSTRAINT fkgv1nvjej9duaq6bxldjnwbycx FOREIGN KEY (modelo_cuestionario_id) REFERENCES public.modelo_cuestionario(id);


--
-- Name: respuesta_pregunta_cuestionario fkh3fjq9dmx7apkpxxw5noam97o; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.respuesta_pregunta_cuestionario
    ADD CONSTRAINT fkh3fjq9dmx7apkpxxw5noam97o FOREIGN KEY (modelo_opcion_id) REFERENCES public.modelo_opcion(id);


--
-- Name: caracteristicas_puesto fkjy1a6978rq63d9kyhpx2i3jhn; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.caracteristicas_puesto
    ADD CONSTRAINT fkjy1a6978rq63d9kyhpx2i3jhn FOREIGN KEY (puesto_id) REFERENCES public.puesto(id);


--
-- Name: cuestionario fkkno3co5wwv4721wv6g14lkt54; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cuestionario
    ADD CONSTRAINT fkkno3co5wwv4721wv6g14lkt54 FOREIGN KEY (puesto_id) REFERENCES public.puesto(id);


--
-- Name: puesto fkn5jgwg4anw6yj1lrv2ii7es0a; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.puesto
    ADD CONSTRAINT fkn5jgwg4anw6yj1lrv2ii7es0a FOREIGN KEY (empresa_id) REFERENCES public.empresa(id);


--
-- Name: factor fkqn7j6vhssfo420sn09hldcjh1; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.factor
    ADD CONSTRAINT fkqn7j6vhssfo420sn09hldcjh1 FOREIGN KEY (compentencia_id) REFERENCES public.competencia(id);

COMMIT;
