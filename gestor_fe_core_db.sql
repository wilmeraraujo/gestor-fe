-- =========================================================================
-- SCRIPT DE CREACIÓN DE TABLAS DE METADATA PARA SPRING BATCH 5 (POSTGRESQL)
-- =========================================================================

CREATE TABLE BATCH_JOB_INSTANCE  (
    JOB_INSTANCE_ID BIGINT  NOT NULL PRIMARY KEY ,
    VERSION BIGINT ,
    JOB_NAME VARCHAR(100) NOT NULL,
    JOB_KEY VARCHAR(32) NOT NULL,
    constraint JOB_INST_UN unique (JOB_NAME, JOB_KEY)
);

CREATE TABLE BATCH_JOB_EXECUTION  (
    JOB_EXECUTION_ID BIGINT  NOT NULL PRIMARY KEY ,
    VERSION BIGINT ,
    JOB_INSTANCE_ID BIGINT NOT NULL,
    CREATE_TIME TIMESTAMP NOT NULL,
    START_TIME TIMESTAMP DEFAULT NULL ,
    END_TIME TIMESTAMP DEFAULT NULL ,
    STATUS VARCHAR(10) ,
    EXIT_CODE VARCHAR(2500) ,
    EXIT_MESSAGE VARCHAR(2500) ,
    LAST_UPDATED TIMESTAMP,
    constraint JOB_INST_EXEC_FK foreign key (JOB_INSTANCE_ID)
    references BATCH_JOB_INSTANCE(JOB_INSTANCE_ID)
);

CREATE TABLE BATCH_JOB_EXECUTION_PARAMS  (
    JOB_EXECUTION_ID BIGINT NOT NULL ,
    PARAMETER_NAME VARCHAR(100) NOT NULL ,
    PARAMETER_TYPE VARCHAR(100) NOT NULL ,
    PARAMETER_VALUE VARCHAR(2500) ,
    IDENTIFYING CHAR(1) NOT NULL ,
    constraint JOB_EXEC_PARAMS_FK foreign key (JOB_EXECUTION_ID)
    references BATCH_JOB_EXECUTION(JOB_EXECUTION_ID)
);

CREATE TABLE BATCH_STEP_EXECUTION  (
    STEP_EXECUTION_ID BIGINT  NOT NULL PRIMARY KEY ,
    VERSION BIGINT NOT NULL,
    STEP_NAME VARCHAR(100) NOT NULL,
    JOB_EXECUTION_ID BIGINT NOT NULL,
    CREATE_TIME TIMESTAMP NOT NULL,
    START_TIME TIMESTAMP DEFAULT NULL ,
    END_TIME TIMESTAMP DEFAULT NULL ,
    STATUS VARCHAR(10) ,
    COMMIT_COUNT BIGINT ,
    READ_COUNT BIGINT ,
    FILTER_COUNT BIGINT ,
    WRITE_COUNT BIGINT ,
    READ_SKIP_COUNT BIGINT ,
    WRITE_SKIP_COUNT BIGINT ,
    PROCESS_SKIP_COUNT BIGINT ,
    ROLLBACK_COUNT BIGINT ,
    EXIT_CODE VARCHAR(2500) ,
    EXIT_MESSAGE VARCHAR(2500) ,
    LAST_UPDATED TIMESTAMP,
    constraint JOB_EXEC_STEP_FK foreign key (JOB_EXECUTION_ID)
    references BATCH_JOB_EXECUTION(JOB_EXECUTION_ID)
);

CREATE TABLE BATCH_STEP_EXECUTION_CONTEXT  (
    STEP_EXECUTION_ID BIGINT NOT NULL PRIMARY KEY,
    SHORT_CONTEXT VARCHAR(2500) NOT NULL,
    SERIALIZED_CONTEXT TEXT ,
    constraint STEP_EXEC_CTX_FK foreign key (STEP_EXECUTION_ID)
    references BATCH_STEP_EXECUTION(STEP_EXECUTION_ID)
);

CREATE TABLE BATCH_JOB_EXECUTION_CONTEXT  (
    JOB_EXECUTION_ID BIGINT NOT NULL PRIMARY KEY,
    SHORT_CONTEXT VARCHAR(2500) NOT NULL,
    SERIALIZED_CONTEXT TEXT ,
    constraint JOB_EXEC_CTX_FK foreign key (JOB_EXECUTION_ID)
    references BATCH_JOB_EXECUTION(JOB_EXECUTION_ID)
);

-- Secuencias obligatorias para el incremento automático de IDs en Spring Batch 5
CREATE SEQUENCE BATCH_STEP_EXECUTION_SEQ MAXVALUE 9223372036854775807 NO CYCLE;
CREATE SEQUENCE BATCH_JOB_EXECUTION_SEQ MAXVALUE 9223372036854775807 NO CYCLE;
CREATE SEQUENCE BATCH_JOB_INSTANCE_SEQ MAXVALUE 9223372036854775807 NO CYCLE;


--=====================================================================================================
--consultas admin
select * from admin.departamento d order by id desc limit 10;
select * from admin.municipio m order by id desc limit 10;
select * from admin.causal_devolucion cd order by id desc limit 10;
select * from admin.clasificacion c order by id desc limit 10;
select * from admin.estado e order by id desc limit 10;
select * from admin.observacion o order by id desc limit 10;
select * from admin.tipo t order by id desc limit 10;
select * from admin."extension" e order by id desc limit 10;
select * from admin.fase f order by id desc limit 10;
select * from admin.concepto c order by id desc limit 10;

select * from admin.configuracion_sistema cs order by id desc limit 10;
select * from admin.configuracion_fase_extension cfe order by id desc limit 10;

select * from admin.responsabilidad_fiscal rf order by id desc limit 10;
select * from admin.tipo_documento_dian tdd order by id desc limit 10;
select * from admin.unidad_medida um order by id desc limit 10;
select * from admin.medio_pago mp order by id desc limit 10;

select * from logs.log_acciones order by id desc limit 10;
--
TRUNCATE TABLE logs.log_acciones RESTART IDENTITY CASCADE;
-- Reinicio masivo de tablas del esquema 'admin'
TRUNCATE TABLE admin.departamento RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.municipio RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.causal_devolucion RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.clasificacion RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.estado RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.observacion RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.tipo RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin."extension" RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.fase RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.proceso RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.configuracion_sistema RESTART IDENTITY CASCADE;
TRUNCATE TABLE admin.configuracion_fase_extension RESTART IDENTITY CASCADE;

TRUNCATE TABLE 
    --admin.departamento,
    --admin.municipio,
    admin.causal_devolucion,
    admin.clasificacion,
    admin.estado,
    admin.observacion,
    admin.tipo,
    admin."extension",
    admin.fase
RESTART IDENTITY CASCADE;

--consultas
--
select * from gestor.cargue c order by id desc limit 10;
select * from gestor.correo_procesado cp order by id desc limit 10;
select * from gestor.documento d order by id desc limit 20;
select * from gestor.prestador p order by id desc limit 10;
select * from gestor.factura f order by id desc limit 10;
select * from gestor.factura_item fi order by id desc limit 10;
select * from gestor.asignacion_centro_costo acc order by id desc limit 10;
select * from gestor.error_cargue ec order by id desc limit 10;

select * from public.batch_job_execution bje order by bje.job_execution_id desc limit 10; 
select * from public.batch_job_execution_context bjec; 
select * from public.batch_job_execution_params bjep;--ver 
select * from public.batch_job_instance bji; 
select * from public.batch_step_execution bse;--ver 
select * from public.batch_step_execution_context bsec;

--insertar prestador
insert into gestor.prestador (created_at,direccion,email,identificador_cargue,nit,razon_social,telefono)
values ('2026-07-24 15:10:19.336','Calle 15 # 24-50','facturacion@clinicasoluciones.com',0,123,'CLINICA SOLUCIONES SALUD S.A.S','3001234567');

insert into gestor.prestador (created_at,direccion,email,identificador_cargue,nit,razon_social,telefono)
values ('2026-07-24 15:10:19.336','Calle 15 # 24-50','facturacion@clinicasoluciones.com',0,901323081,'CLINICA SOLUCIONES SALUD S.A.S','3001234567');

insert into gestor.prestador (created_at,direccion,email,identificador_cargue,nit,razon_social,telefono)
values ('2026-07-24 15:10:19.336','Calle 15 # 24-50','facturacion@clinicasoluciones.com',0,900077584,'CLINICA SOLUCIONES SALUD S.A.S','3001234567');

insert into gestor.prestador (created_at,direccion,email,identificador_cargue,nit,razon_social,telefono)
values ('2026-07-24 15:10:19.336','CALLE 11A N 33 ESQUINA','facturacion@clinicasoluciones.com',0,814000337,'ASOCIACION MUTUAL ASSOLIDARIA','3009999999');

insert into gestor.prestador (created_at,direccion,email,identificador_cargue,nit,razon_social,telefono)
values ('2026-07-24 15:10:19.336','CALLE 11A N 33 ESQUINA','facturacion@clinicasoluciones.com',0,12749190,'MIDEROS CAICEDO RAMON','3009999999');

--pasar a fase 1
update gestor.factura 
set estado = 'RADICADO' ,observacion = null , fase_id = 1 , 
causal_devolucion_id = null, numero_causacion=null,tipo_registro_contable=null 
where id in (1);

truncate table gestor.cargue restart identity CASCADE;
truncate table gestor.error_cargue restart identity CASCADE;
truncate table gestor.documento restart identity CASCADE;
truncate table gestor.factura restart identity CASCADE;
truncate table gestor.factura_item restart identity CASCADE;
truncate table gestor.asignacion_centro_costo restart identity CASCADE;

truncate table public.batch_job_execution restart identity CASCADE;
truncate table public.batch_job_execution_context restart identity CASCADE; 
truncate table public.batch_job_execution_params restart identity CASCADE; 
truncate table public.batch_job_instance restart identity CASCADE; 
truncate table public.batch_step_execution restart identity CASCADE; 
truncate table public.batch_step_execution_context restart identity CASCADE;

ALTER TABLE gestor.documento ADD COLUMN created_at TIMESTAMP(6) NOT NULL;
ALTER TABLE gestor.factura ADD COLUMN created_at TIMESTAMP(6) NOT NULL;


select * from gestor.cargue car
inner join gestor.factura fac on car.id = fac.identificador_cargue 
inner join gestor.documento doc on fac.id = doc.factura_id;

select * from departamento d order by id desc;
select * from municipio m order by id desc;
select * from municipio m where descripcion  ilike '%pasto%'order by id desc;


INSERT INTO admin.departamento (codigo, descripcion, created_at) VALUES
('05', 'ANTIOQUIA', NOW()),
('08', 'ATLÁNTICO', NOW()),
('11', 'BOGOTÁ, D.C.', NOW()),
('13', 'BOLÍVAR', NOW()),
('15', 'BOYACÁ', NOW()),
('17', 'CALDAS', NOW()),
('18', 'CAQUETÁ', NOW()),
('19', 'CAUCA', NOW()),
('20', 'CESAR', NOW()),
('23', 'CÓRDOBA', NOW()),
('25', 'CUNDINAMARCA', NOW()),
('27', 'CHOCO', NOW()),
('41', 'HUILA', NOW()),
('44', 'LA GUAJIRA', NOW()),
('47', 'MAGDALENA', NOW()),
('50', 'META', NOW()),
('52', 'NARIÑO', NOW()),
('54', 'NORTE DE SANTANDER', NOW()),
('63', 'QUINDÍO', NOW()),
('66', 'RISARALDA', NOW()),
('68', 'SANTANDER', NOW()),
('70', 'SUCRE', NOW()),
('73', 'TOLIMA', NOW()),
('76', 'VALLE DEL CAUCA', NOW()),
('81', 'ARAUCA', NOW()),
('85', 'CASANARE', NOW()),
('86', 'PUTUMAYO', NOW()),
('88', 'SAN ANDRÉS Y PROVIDENCIA', NOW()),
('91', 'AMAZONAS', NOW()),
('94', 'GUAINÍA', NOW()),
('97', 'VAUPÉS', NOW()),
('99', 'VICHADA', NOW());



INSERT INTO admin.municipio (codigo, descripcion, departamento_id, created_at) VALUES
-- Antioquia
('05001', 'MEDELLÍN', (SELECT id FROM admin.departamento WHERE codigo = '05'), NOW()),
('05088', 'BELLO', (SELECT id FROM admin.departamento WHERE codigo = '05'), NOW()),
('05266', 'ENVIGADO', (SELECT id FROM admin.departamento WHERE codigo = '05'), NOW()),
('05360', 'ITAGÜÍ', (SELECT id FROM admin.departamento WHERE codigo = '05'), NOW()),
('05615', 'RIONEGRO', (SELECT id FROM admin.departamento WHERE codigo = '05'), NOW()),

-- Atlántico
('08001', 'BARRANQUILLA', (SELECT id FROM admin.departamento WHERE codigo = '08'), NOW()),
('08758', 'SOLEDAD', (SELECT id FROM admin.departamento WHERE codigo = '08'), NOW()),
('08520', 'PUERTO COLOMBIA', (SELECT id FROM admin.departamento WHERE codigo = '08'), NOW()),

-- Bogotá D.C.
('11001', 'BOGOTÁ, D.C.', (SELECT id FROM admin.departamento WHERE codigo = '11'), NOW()),

-- Bolívar
('13001', 'CARTAGENA DE INDIAS', (SELECT id FROM admin.departamento WHERE codigo = '13'), NOW()),
('13430', 'MAGANGUÉ', (SELECT id FROM admin.departamento WHERE codigo = '13'), NOW()),

-- Boyacá
('15001', 'TUNJA', (SELECT id FROM admin.departamento WHERE codigo = '15'), NOW()),
('15238', 'DUITAMA', (SELECT id FROM admin.departamento WHERE codigo = '15'), NOW()),
('15759', 'SOGAMOSO', (SELECT id FROM admin.departamento WHERE codigo = '15'), NOW()),

-- Caldas
('17001', 'MANIZALES', (SELECT id FROM admin.departamento WHERE codigo = '17'), NOW()),
('17380', 'LA DORADA', (SELECT id FROM admin.departamento WHERE codigo = '17'), NOW()),

-- Caquetá
('18001', 'FLORENCIA', (SELECT id FROM admin.departamento WHERE codigo = '18'), NOW()),

-- Cauca
('19001', 'POPAYÁN', (SELECT id FROM admin.departamento WHERE codigo = '19'), NOW()),
('19698', 'SANTANDER DE QUILICHAO', (SELECT id FROM admin.departamento WHERE codigo = '19'), NOW()),

-- Cesar
('20001', 'VALLEDUPAR', (SELECT id FROM admin.departamento WHERE codigo = '20'), NOW()),
('20011', 'AGUACHICA', (SELECT id FROM admin.departamento WHERE codigo = '20'), NOW()),

-- Córdoba
('23001', 'MONTERÍA', (SELECT id FROM admin.departamento WHERE codigo = '23'), NOW()),

-- Cundinamarca
('25175', 'CHÍA', (SELECT id FROM admin.departamento WHERE codigo = '25'), NOW()),
('25269', 'FACATATIVÁ', (SELECT id FROM admin.departamento WHERE codigo = '25'), NOW()),
('25290', 'FUSAGASUGÁ', (SELECT id FROM admin.departamento WHERE codigo = '25'), NOW()),
('25754', 'SOACHA', (SELECT id FROM admin.departamento WHERE codigo = '25'), NOW()),
('25899', 'ZIPAQUIRÁ', (SELECT id FROM admin.departamento WHERE codigo = '25'), NOW()),

-- Chocó
('27001', 'QUIBDÓ', (SELECT id FROM admin.departamento WHERE codigo = '27'), NOW()),

-- Huila
('41001', 'NEIVA', (SELECT id FROM admin.departamento WHERE codigo = '41'), NOW()),
('41551', 'PITALITO', (SELECT id FROM admin.departamento WHERE codigo = '41'), NOW()),

-- La Guajira
('44001', 'RIOHACHA', (SELECT id FROM admin.departamento WHERE codigo = '44'), NOW()),
('44430', 'MAICAO', (SELECT id FROM admin.departamento WHERE codigo = '44'), NOW()),

-- Magdalena
('47001', 'SANTA MARTA', (SELECT id FROM admin.departamento WHERE codigo = '47'), NOW()),

-- Meta
('50001', 'VILLAVICENCIO', (SELECT id FROM admin.departamento WHERE codigo = '50'), NOW()),

-- Nariño
('52001', 'PASTO', (SELECT id FROM admin.departamento WHERE codigo = '52'), NOW()),
('52356', 'IPIALES', (SELECT id FROM admin.departamento WHERE codigo = '52'), NOW()),
('52838', 'TÚQUERRES', (SELECT id FROM admin.departamento WHERE codigo = '52'), NOW()),
('52835', 'TUMACO', (SELECT id FROM admin.departamento WHERE codigo = '52'), NOW()),

-- Norte de Santander
('54001', 'CÚCUTA', (SELECT id FROM admin.departamento WHERE codigo = '54'), NOW()),
('54498', 'OCAÑA', (SELECT id FROM admin.departamento WHERE codigo = '54'), NOW()),
('54518', 'PAMPLONA', (SELECT id FROM admin.departamento WHERE codigo = '54'), NOW()),

-- Quindío
('63001', 'ARMENIA', (SELECT id FROM admin.departamento WHERE codigo = '63'), NOW()),

-- Risaralda
('66001', 'PEREIRA', (SELECT id FROM admin.departamento WHERE codigo = '66'), NOW()),
('66170', 'DOSQUEBRADAS', (SELECT id FROM admin.departamento WHERE codigo = '66'), NOW()),

-- Santander
('68001', 'BUCARAMANGA', (SELECT id FROM admin.departamento WHERE codigo = '68'), NOW()),
('68081', 'BARRANCABERMEJA', (SELECT id FROM admin.departamento WHERE codigo = '68'), NOW()),
('68276', 'FLORIDABLANCA', (SELECT id FROM admin.departamento WHERE codigo = '68'), NOW()),
('68307', 'GIRÓN', (SELECT id FROM admin.departamento WHERE codigo = '68'), NOW()),
('68547', 'PIEDECUESTA', (SELECT id FROM admin.departamento WHERE codigo = '68'), NOW()),

-- Sucre
('70001', 'SINCELEJO', (SELECT id FROM admin.departamento WHERE codigo = '70'), NOW()),

-- Tolima
('73001', 'IBAGUÉ', (SELECT id FROM admin.departamento WHERE codigo = '73'), NOW()),
('73268', 'ESPINAL', (SELECT id FROM admin.departamento WHERE codigo = '73'), NOW()),

-- Valle del Cauca
('76001', 'CALI', (SELECT id FROM admin.departamento WHERE codigo = '76'), NOW()),
('76109', 'BUENAVENTURA', (SELECT id FROM admin.departamento WHERE codigo = '76'), NOW()),
('76111', 'GUADALAJARA DE BUGA', (SELECT id FROM admin.departamento WHERE codigo = '76'), NOW()),
('76520', 'PALMIRA', (SELECT id FROM admin.departamento WHERE codigo = '76'), NOW()),
('76834', 'TULUÁ', (SELECT id FROM admin.departamento WHERE codigo = '76'), NOW()),

-- Arauca
('81001', 'ARAUCA', (SELECT id FROM admin.departamento WHERE codigo = '81'), NOW()),

-- Casanare
('85001', 'YOPAL', (SELECT id FROM admin.departamento WHERE codigo = '85'), NOW()),

-- Putumayo
('86001', 'MOCOA', (SELECT id FROM admin.departamento WHERE codigo = '86'), NOW()),
('86568', 'PUERTO ASÍS', (SELECT id FROM admin.departamento WHERE codigo = '86'), NOW()),

-- San Andrés y Providencia
('88001', 'SAN ANDRÉS', (SELECT id FROM admin.departamento WHERE codigo = '88'), NOW()),

-- Amazonas
('91001', 'LETICIA', (SELECT id FROM admin.departamento WHERE codigo = '91'), NOW()),

-- Guainía
('94001', 'INÍRIDA', (SELECT id FROM admin.departamento WHERE codigo = '94'), NOW()),

-- Vaupés
('97001', 'MITÚ', (SELECT id FROM admin.departamento WHERE codigo = '97'), NOW()),

-- Vichada
('99001', 'PUERTO CARREÑO', (SELECT id FROM admin.departamento WHERE codigo = '99'), NOW());


select * from "admin".estado d;
insert into admin.estado (id,codigo,created_at,deleted_at,descripcion,updated_at) values
(1,'01','2026-07-30 20:57:10.592',null,'Activo',null),
(2,'02','2026-07-30 20:57:10.592',null,'Inactivo',null);


INSERT INTO admin.causal_devolucion (id, codigo, created_at, deleted_at, descripcion, updated_at) VALUES
(1, '01', '2026-07-30 20:57:10.592', NULL, 'Errores en la factura como identificación', NULL),
(2, '02', '2026-07-30 21:01:31.247', NULL, 'Devolución del producto', NULL),
(3, '03', '2026-07-30 21:01:43.240', NULL, 'Garantía del producto', NULL),
(4, '04', '2026-07-30 21:01:55.919', NULL, 'Desacuerdo en el precio o acuerdos comerciales', NULL),
(5, '05', '2026-07-30 21:02:10.446', NULL, 'Por diferencias en la cantidad de productos facturados o recibidos', NULL);

INSERT INTO admin.clasificacion (id, codigo, created_at, deleted_at, descripcion, updated_at) VALUES
(1, 'FC', '2026-07-20 23:23:42.614', NULL, 'FACTURA DE COMPRA', NULL),
(2, 'GV', '2026-07-20 23:23:59.774', NULL, 'GASTOS DE VIATICOS', NULL),
(3, 'ORC', '2026-07-20 23:24:13.637', NULL, 'OTROS REGISTROS', NULL),
(4, 'NI', '2026-07-20 23:24:23.837', NULL, 'NOTA INTERNA', NULL);

INSERT INTO admin.fase (id, codigo, created_at, deleted_at, descripcion, updated_at) VALUES
(1, '01', '2026-07-06 23:06:44.958', NULL, 'RADICACION', NULL),
(2, '02', '2026-07-06 23:17:39.347', NULL, 'RECONOCIMIENTO CONTABLE', NULL),
(3, '03', '2026-07-20 23:05:56.335', NULL, 'IMPUESTOS', NULL),
(4, '04', '2026-07-20 23:06:14.287', NULL, 'PENDIENTE PAGO - TESORERIA', NULL),
(5, '05', '2026-07-20 23:06:28.470', NULL, 'SEGUIMIENTO DE FACTURAS', NULL),
(6, '06', '2026-07-20 23:06:43.631', NULL, 'REPORTES', NULL);

INSERT INTO admin.tipo (id, codigo, created_at, deleted_at, descripcion, updated_at) VALUES
(1, '01', '2026-07-06 23:15:58.093', NULL, 'RUT', NULL),
(2, '02', '2026-07-15 19:52:23.496', NULL, 'CAMARA DE COMERCIO', NULL),
(3, '03', '2026-07-20 23:04:34.782', NULL, 'CERTIFICACION BANCARIA', NULL),
(4, '04', '2026-07-20 23:22:38.135', NULL, 'CONTRATO', NULL),
(5, '05', '2026-07-20 23:22:57.469', NULL, 'PDF DE FACTURA', NULL),
(6, '06', '2026-07-20 23:23:09.334', NULL, 'XML DE FACTURA', NULL),
(7, '07', '2026-07-28 17:49:34.669', NULL, 'OTROS', NULL),
(8, '08', '2026-08-02 18:47:30.036', NULL, 'PDF Soporte de Causación', NULL);

INSERT INTO admin.observacion (id, codigo, created_at, deleted_at, descripcion, updated_at) VALUES
(1, '01', '2026-07-30 21:08:11.099', NULL, 'Factura no conforme', NULL),
(2, '02', '2026-07-30 21:09:18.399', NULL, 'Devolver factura electrónica', NULL),
(3, '03', '2026-07-30 21:09:58.560', NULL, 'Devolución', NULL),
(4, '04', '2026-07-30 21:11:10.132', NUll, 'Otro', NULL);

INSERT INTO admin."extension" (id, codigo, created_at, deleted_at, descripcion, updated_at) VALUES
(1, '01', '2026-07-30 21:08:11.099', NULL, 'xml', NULL),
(2, '02', '2026-07-30 21:09:18.399', NULL, 'pdf', NULL),
(3, '02', '2026-07-30 21:09:18.399', NULL, 'zip', NULL);


-- 🛠️ Tabla Proceso para catálogo maestro de la administración
CREATE TABLE IF NOT EXISTS admin.proceso (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

select * from admin.configuracion_sistema;
TRUNCATE table admin.configuracion_sistema restart identity;



INSERT INTO admin.proceso (id, codigo, descripcion) VALUES
(1, '01', 'Proceso de Cargue Soportes'),
(2, '02', 'Proceso de Gestión de Facturas'),
(3, '03', 'Parámetros de Seguridad y Permisos');

select * from admin.configuracion_sistema;
INSERT INTO admin.configuracion_sistema (id, codigo, descripcion, valor, proceso_id) VALUES
(1, '01', 'Tamaño máximo permitido para el archivo .ZIP masivo en MB', '100', 1),
(2, '02', 'Cantidad máxima de facturas procesables en un solo ZIP', '500', 1),
(3, '03', 'Roles autorizados para el borrado en cascada', 'admin,gestor-fe-admin', 3);

--
select * from admin.configuracion_fase_extension cfe order by id desc limit 10;

-- 3. Inserción de los registros exactos de la vista
INSERT INTO admin.configuracion_fase_extension (id,codigo,fase_id,extension_id,descripcion,tamano_maximo_mb,obligatorio,permite_multiple,created_at,updated_at,deleted_at) VALUES 
(
    1, 
    '1-3', 
    1, -- Fase 1: RADICACION
    3, -- Extensión 3: zip
    'Cargar un archivo zip por cargue', 
    50, 
    TRUE, 
    FALSE, 
    NOW(), 
    NOW(), 
    NOW() -- deleted_at con valor => Estado: INACTIVO
),
(
    2, 
    '1-2', 
    1, -- Fase 1: RADICACION
    2, -- Extensión 2: pdf
    'Extensión pdf para fase 1', 
    10, 
    TRUE, 
    FALSE, 
    NOW(), 
    NOW(), 
    NULL  -- deleted_at NULL => Estado: ACTIVO
);

-- =========================================================================
-- 🏛️ ACTUALIZACIÓN DE CAMPOS NORMATIVOS DIAN (UBL 2.1)
-- =========================================================================
ALTER TABLE gestor.factura 
    ADD COLUMN IF NOT EXISTS tipo_documento VARCHAR(10),
    ADD COLUMN IF NOT EXISTS tipo_operacion VARCHAR(10),
    ADD COLUMN IF NOT EXISTS ambiente_ejecucion VARCHAR(10),
    ADD COLUMN IF NOT EXISTS moneda VARCHAR(10) DEFAULT 'COP',
    ADD COLUMN IF NOT EXISTS tasa_cambio NUMERIC(18, 4),
    ADD COLUMN IF NOT EXISTS fecha_tasa_cambio DATE,
    ADD COLUMN IF NOT EXISTS tipo_identificacion_emisor VARCHAR(10),
    ADD COLUMN IF NOT EXISTS tipo_persona_emisor VARCHAR(10),
    ADD COLUMN IF NOT EXISTS responsabilidad_fiscal_emisor VARCHAR(150),
    ADD COLUMN IF NOT EXISTS hora_emision VARCHAR(30),
    ADD COLUMN IF NOT EXISTS valor_bruto NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS total_descuentos NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS total_cargos NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS total_anticipos NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS valor_impoconsumo NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS otros_impuestos NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS tipo_identificacion_cliente VARCHAR(10),
    ADD COLUMN IF NOT EXISTS tipo_persona_cliente VARCHAR(10),
    ADD COLUMN IF NOT EXISTS responsabilidad_fiscal_cliente VARCHAR(150);

ALTER TABLE gestor.factura_item
    ADD COLUMN IF NOT EXISTS codigo_unspsc VARCHAR(50),
    ADD COLUMN IF NOT EXISTS precio_referencia NUMERIC(18, 4),
    ADD COLUMN IF NOT EXISTS porcentaje_descuento NUMERIC(10, 4),
    ADD COLUMN IF NOT EXISTS valor_descuento NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS porcentaje_iva NUMERIC(10, 4),
    ADD COLUMN IF NOT EXISTS valor_iva NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS porcentaje_impoconsumo NUMERIC(10, 4),
    ADD COLUMN IF NOT EXISTS valor_impoconsumo NUMERIC(18, 2),
    ADD COLUMN IF NOT EXISTS valor_subtotal NUMERIC(18, 2);

-- =========================================================================
-- 🏛️ TABLAS Y MAESTROS DE CATÁLOGOS DIAN (ADMIN)
-- =========================================================================

-- 1. Medios de Pago
CREATE TABLE IF NOT EXISTS admin.medio_pago (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

INSERT INTO admin.medio_pago (codigo, descripcion) VALUES
('1', 'Instrumento no definido / Acuerdo mutuo'),
('10', 'Efectivo'),
('20', 'Cheque'),
('31', 'Pago por compensación'),
('41', 'Transferencia Crédito bancaria'),
('42', 'Consignación bancaria'),
('47', 'Transferencia Débito bancaria'),
('48', 'Tarjeta Crédito'),
('49', 'Tarjeta Débito'),
('71', 'Bonos'),
('72', 'Vales'),
('ZZZ', 'Otro / Mutuo acuerdo')
ON CONFLICT DO NOTHING;

-- 2. Tipos de Documento DIAN
CREATE TABLE IF NOT EXISTS admin.tipo_documento_dian (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

INSERT INTO admin.tipo_documento_dian (codigo, descripcion) VALUES
('01', 'Factura electrónica de Venta'),
('02', 'Factura electrónica de Exportación'),
('03', 'Factura por Contingencia Facturador'),
('04', 'Factura por Contingencia DIAN'),
('05', 'Factura de Talonario o de Papel'),
('40', 'Documento Soporte en adquisiciones a no obligados a facturar'),
('91', 'Nota Crédito'),
('92', 'Nota Débito'),
('93', 'Nota de Ajuste al Documento Soporte (Crédito)'),
('94', 'Nota de Ajuste al Documento Soporte (Débito)')
ON CONFLICT DO NOTHING;

-- 3. Unidades de Medida
CREATE TABLE IF NOT EXISTS admin.unidad_medida (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

INSERT INTO admin.unidad_medida (codigo, descripcion) VALUES
('EA', 'Unidad (Each)'),
('94', 'Unidad de Servicio / Fracción'),
('HUR', 'Hora'),
('KGM', 'Kilogramo'),
('MTR', 'Metro'),
('LTR', 'Litro'),
('GLI', 'Galón'),
('DAY', 'Día'),
('MON', 'Mes'),
('XUN', 'Unidad internacional')
ON CONFLICT DO NOTHING;

-- 4. Responsabilidades Fiscales
CREATE TABLE IF NOT EXISTS admin.responsabilidad_fiscal (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

INSERT INTO admin.responsabilidad_fiscal (codigo, descripcion) VALUES
('O-13', 'Gran Contribuyente'),
('O-15', 'Autorretenedor'),
('O-23', 'Agente de Retención IVA'),
('O-47', 'Régimen Simple de Tributación (SIMPLE)'),
('R-99-PN', 'No responsable de IVA')
ON CONFLICT DO NOTHING;

-- 5. Tipos de Identificación DIAN
CREATE TABLE IF NOT EXISTS admin.tipo_identificacion (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

INSERT INTO admin.tipo_identificacion (codigo, descripcion) VALUES
('11', 'Registro civil'),
('12', 'Tarjeta de identidad'),
('13', 'Cédula de ciudadanía'),
('21', 'Tarjeta de extranjería'),
('22', 'Cédula de extranjería'),
('31', 'NIT (Número de Identificación Tributaria)'),
('41', 'Pasaporte'),
('42', 'Documento de identificación extranjero'),
('47', 'PEP (Permiso Especial de Permanencia)'),
('48', 'PPT (Permiso por Protección Temporal)'),
('50', 'NIT de otro país'),
('91', 'NUIP (Número Único de Identificación Personal)')
ON CONFLICT DO NOTHING;

-- 6. Tipos de Operación DIAN
CREATE TABLE IF NOT EXISTS admin.tipo_operacion (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    usuario_creacion VARCHAR(100),
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);

INSERT INTO admin.tipo_operacion (codigo, descripcion) VALUES
('10', 'Estándar (Operación estándar de compra/venta)'),
('09', 'AIU (Administración, Imprevistos y Utilidades)'),
('11', 'Mandatos bienes'),
('12', 'Mandatos servicios'),
('20', 'Nota Crédito / Débito que referencia una factura electrónica'),
('22', 'Nota Crédito / Débito sin referencia a facturas'),
('30', 'Factura electrónica del Sector Salud (RIPS)'),
('32', 'Sector Salud - Cuotas moderadoras y copagos')
ON CONFLICT DO NOTHING;

-- =========================================================================
-- SCRIPT DE CREACIÓN Y POBLADO: CONCEPTOS NORMATIVOS DIAN (RES. 000162/2023)
-- ESQUEMA: admin | TABLA: concepto
-- =========================================================================
-- 1. Crear la tabla en caso de que no exista
CREATE TABLE IF NOT EXISTS admin.concepto (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_at TIMESTAMP WITHOUT TIME ZONE
);
-- 2. Inserción de conceptos normativos DIAN (Formato 1001)
INSERT INTO admin.concepto (codigo, descripcion, created_at) VALUES
('5001', 'Salarios, prestaciones sociales y demás pagos laborales', CURRENT_TIMESTAMP),
('5002', 'Honorarios: Valor acumulado pagado o abonado en cuenta', CURRENT_TIMESTAMP),
('5003', 'Comisiones: Valor acumulado pagado o abonado en cuenta', CURRENT_TIMESTAMP),
('5004', 'Servicios: Valor acumulado pagado o abonado en cuenta', CURRENT_TIMESTAMP),
('5005', 'Arrendamientos: Valor acumulado pagado o abonado en cuenta', CURRENT_TIMESTAMP),
('5006', 'Intereses y rendimientos financieros causados', CURRENT_TIMESTAMP),
('5007', 'Compra de activos movibles', CURRENT_TIMESTAMP),
('5008', 'Compra de activos fijos', CURRENT_TIMESTAMP),
('5010', 'Pagos por regalías y explotación de propiedad industrial', CURRENT_TIMESTAMP),
('5011', 'Pagos o abonos en cuenta por concepto de primas de cesión', CURRENT_TIMESTAMP),
('5012', 'Contratos de cuentas en participación', CURRENT_TIMESTAMP),
('5013', 'Donaciones', CURRENT_TIMESTAMP),
('5014', 'Pérdidas por siniestros', CURRENT_TIMESTAMP),
('5015', 'Contribuciones y afiliaciones', CURRENT_TIMESTAMP),
('5016', 'Impuestos deducibles', CURRENT_TIMESTAMP),
('5017', 'Pérdidas en enajenación de activos', CURRENT_TIMESTAMP),
('5018', 'Gastos en el exterior', CURRENT_TIMESTAMP),
('5019', 'Pagos o abonos en cuenta por fletes, acarreos y transporte', CURRENT_TIMESTAMP),
('5020', 'Indemnizaciones', CURRENT_TIMESTAMP),
('5023', 'Pagos no solicitados fiscalmente como costo o deducción', CURRENT_TIMESTAMP),
('5024', 'Amortizaciones', CURRENT_TIMESTAMP),
('5025', 'Depreciaciones', CURRENT_TIMESTAMP),
('5026', 'Costos y deducciones por operaciones de crédito público', CURRENT_TIMESTAMP),
('5027', 'Devolución de pagos o abonos en cuenta', CURRENT_TIMESTAMP),
('5028', 'Reembolso de gastos', CURRENT_TIMESTAMP),
('5029', 'Descuentos comerciales condicionados', CURRENT_TIMESTAMP),
('5030', 'Otros pagos o abonos en cuenta deducibles', CURRENT_TIMESTAMP),
('5031', 'Pagos por compensaciones por servicios personales', CURRENT_TIMESTAMP),
('5034', 'Cuotas de fomento', CURRENT_TIMESTAMP),
('5035', 'Gastos médicos y de salud', CURRENT_TIMESTAMP),
('5038', 'Rendimientos financieros de títulos y bonos', CURRENT_TIMESTAMP),
('5040', 'Fondos de inversión', CURRENT_TIMESTAMP),
('5041', 'Compra de títulos valores', CURRENT_TIMESTAMP),
('5042', 'Pagos o abonos en cuenta por servicios de salud y hospitalarios', CURRENT_TIMESTAMP),
('5043', 'Pagos o abonos en cuenta por compra de medicamentos e insumos médicos', CURRENT_TIMESTAMP),
('5055', 'Viáticos: Valor que no constituye ingreso para el trabajador', CURRENT_TIMESTAMP),
('5056', 'Gastos de representación: Valor que no constituye ingreso para el trabajador', CURRENT_TIMESTAMP),
('5058', 'Aportes a seguridad social (Salud, Pensión, ARL) a cargo del empleador', CURRENT_TIMESTAMP),
('5059', 'Aportes parafiscales (SENA, ICBF, Cajas de Compensación)', CURRENT_TIMESTAMP),
('5060', 'Cesantías e intereses sobre cesantías pagadas directamente o al fondo', CURRENT_TIMESTAMP),
('5061', 'Bonificaciones, horas extras, recargos y comisiones laborales', CURRENT_TIMESTAMP),
('5062', 'Indemnizaciones de carácter laboral', CURRENT_TIMESTAMP),
('5063', 'Intereses y rendimientos financieros efectivamente pagados', CURRENT_TIMESTAMP),
('5064', 'Retiros de fondos de cesantías', CURRENT_TIMESTAMP),
('5065', 'Apoyos económicos no reembolsables', CURRENT_TIMESTAMP),
('5066', 'Servicios técnicos', CURRENT_TIMESTAMP),
('5067', 'Asistencia técnica', CURRENT_TIMESTAMP),
('5068', 'Consultoría', CURRENT_TIMESTAMP),
('5070', 'Pagos o abonos en cuenta por convenios de cooperación', CURRENT_TIMESTAMP),
('5071', 'Pagos o abonos en cuenta por contratos fiduciarios', CURRENT_TIMESTAMP),
('5072', 'Recompra de activos / Contratos de leasing', CURRENT_TIMESTAMP),
('5073', 'Subsidios y ayudas gubernamentales o sectoriales', CURRENT_TIMESTAMP),
('5074', 'Costos y gastos financieros diferentes de intereses', CURRENT_TIMESTAMP),
('5075', 'Mantenimiento y reparaciones', CURRENT_TIMESTAMP),
('5076', 'Seguros y reaseguros', CURRENT_TIMESTAMP),
('5077', 'Publicidad, propaganda y promoción comercial', CURRENT_TIMESTAMP),
('5078', 'Servicios públicos domiciliarios', CURRENT_TIMESTAMP),
('5079', 'Adecuación e instalación de oficinas y sedes', CURRENT_TIMESTAMP),
('5080', 'Gastos de viaje y transporte de personal', CURRENT_TIMESTAMP),
('5081', 'Elementos de aseo, cafetería y suministros generales', CURRENT_TIMESTAMP),
('5082', 'Papelería, útiles de escritorio y fotocopias', CURRENT_TIMESTAMP),
('5083', 'Combustibles, lubricantes y derivados', CURRENT_TIMESTAMP),
('5084', 'Software, licencias y tecnologías de la información', CURRENT_TIMESTAMP),
('5085', 'Capacitación, formación y entrenamiento de personal', CURRENT_TIMESTAMP),
('5086', 'Aportes voluntarios a fondos de pensiones y cuentas AFC', CURRENT_TIMESTAMP),
('5087', 'Gastos legales, notariales, judiciales y de registro', CURRENT_TIMESTAMP),
('5088', 'Multas, sanciones, penalidades y litigios', CURRENT_TIMESTAMP);

-- =========================================================================
-- 🔗 INTEGRIDAD REFERENCIAL Y RELACIONES DEL ESQUEMA GESTOR
-- =========================================================================

-- 1. Relación: cargue (1) <---> (N) factura
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.table_constraints 
        WHERE constraint_name = 'fk_factura_cargue' AND table_schema = 'gestor'
    ) THEN
        ALTER TABLE gestor.factura 
        ADD CONSTRAINT fk_factura_cargue 
        FOREIGN KEY (identificador_cargue) 
        REFERENCES gestor.cargue (id);
    END IF;
END $$;

-- 2. Relación: cargue (1) <---> (N) error_cargue
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.table_constraints 
        WHERE constraint_name = 'fk_error_cargue_cargue' AND table_schema = 'gestor'
    ) THEN
        ALTER TABLE gestor.error_cargue 
        ADD CONSTRAINT fk_error_cargue_cargue 
        FOREIGN KEY (cargue_id) 
        REFERENCES gestor.cargue (id) 
        ON DELETE CASCADE;
    END IF;
END $$;

-- =========================================================================
-- 🔄 MIGRACIÓN DE CAMPOS: REEMPLAZO DE IDS POR CÓDIGOS (PREFIJO codigo_)
-- =========================================================================

-- 1. Tabla gestor.factura
ALTER TABLE IF EXISTS gestor.factura 
    ADD COLUMN IF NOT EXISTS codigo_tipo_documento VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo_operacion VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_ambiente_ejecucion VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo_identificacion_emisor VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo_persona_emisor VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_responsabilidad_fiscal_emisor VARCHAR(150),
    ADD COLUMN IF NOT EXISTS codigo_tipo_identificacion_cliente VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo_persona_cliente VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_responsabilidad_fiscal_cliente VARCHAR(150),
    ADD COLUMN IF NOT EXISTS codigo_forma_pago VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_medio_pago VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_causal_devolucion VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo_registro_contable VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_movimiento VARCHAR(50);

-- 2. Tabla gestor.gestion
ALTER TABLE IF EXISTS gestor.gestion 
    ADD COLUMN IF NOT EXISTS codigo_causal_devolucion VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo_registro_contable VARCHAR(50);

-- 3. Tabla gestor.documento
ALTER TABLE IF EXISTS gestor.documento 
    ADD COLUMN IF NOT EXISTS codigo_estado VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_extension VARCHAR(50),
    ADD COLUMN IF NOT EXISTS codigo_tipo VARCHAR(50);

-- 4. Tabla gestor.cargue
ALTER TABLE IF EXISTS gestor.cargue 
    ADD COLUMN IF NOT EXISTS codigo_movimiento VARCHAR(50);




/*
 * codigo_ambiente_ejecucion
 
1 = Ambiente de Producción
2 = Ambiente de Pruebas / Habilitación

codigo_forma_pago

1 = Contado
2 = Crédito

 codigo_tipo_persona_cliente
 
1 = Persona Jurídica y asimiladas
2 = Persona Natural y asimiladas

 * 
 * */
   
   
   /**

📋 Estructura oficial DIAN
Segmento	Longitud	Descripción	Ejemplos
pp	2 caracteres	Prefijo del tipo de documento o contenedor (ver tabla abajo)	ds, de, ad, fv, nc, nd, as, ne
ffffffffff	10 dígitos	NIT del Facturador / Emisor (rellenado con ceros a la izquierda)	0814000337 (NIT 814000337)
aa	2 dígitos	Dos últimos dígitos del año de generación	26 (2026), 25 (2025)
nnnnnnnnnn	10 caracteres	Consecutivo del documento (rellenado con ceros a la izquierda)	0000000055



  Catálogo de Prefijos DIAN (pp):
ds: Documento Soporte en adquisiciones a no obligados a facturar.
as: Nota de Ajuste al Documento Soporte.
ad: AttachedDocument (Contenedor electrónico XML: Factura + ApplicationResponse).
de: Documento Electrónico (utilizado comúnmente para la Representación Gráfica PDF o Documento Electrónico).
fv / fe: Factura de Venta / Factura Electrónica.
nc: Nota Crédito.
nd: Nota Débito.
ne / ni: Documento soporte de Pago de Nómina Electrónica.
aj: Nota de Ajuste de Nómina Electrónica.
ar: ApplicationResponse (Validación DIAN / Acuse de recibo / Eventos).
cr / ev / rd: Contenedor / Eventos / Registro RADIAN.
rg: Representación Gráfica (utilizado por algunos proveedores tecnológicos).
    */
   */