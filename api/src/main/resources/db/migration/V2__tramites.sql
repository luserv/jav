drop table alumnos;

create table tramites (
    id bigint identity(1,1) primary key,
    codigo_hash char(64) not null unique,
    tipo varchar(20) not null,
    nombre nvarchar(150) not null,
    cedula varbinary(100) not null,
    descripcion nvarchar(2000) not null,
    estado varchar(20) not null,
    creado datetimeoffset not null,
    version int not null
);

create index ix_tramites_estado on tramites (estado, id);

create table cambios (
    id bigint identity(1,1) primary key,
    tramite_id bigint not null references tramites (id),
    estado varchar(20) not null,
    nota nvarchar(500),
    autor nvarchar(200) not null,
    autor_id varchar(64),
    fecha datetimeoffset not null
);

create index ix_cambios_tramite on cambios (tramite_id);
