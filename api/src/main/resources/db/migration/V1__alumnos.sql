create table alumnos (
    id bigint identity(1,1) primary key,
    nombre nvarchar(100) not null,
    apellido nvarchar(100) not null
);
