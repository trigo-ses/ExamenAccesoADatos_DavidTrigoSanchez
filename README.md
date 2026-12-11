Clínica Veterinaria - Gestión de Mascotas y Visitas

Proyecto de Acceso a Datos desarrollado en Java que combina el tratamiento de ficheros JSON y TXT, acceso relacional mediante JDBC con transacciones y mapeo objeto-relacional (ORM) con Hibernate 6 sobre MySQL.

Funcionalidades

La clase principal (Main.java) ejecuta los siguientes apartados:

H1 - Lectura de datos desde JSON (FicherosService): Lee el listado de mascotas y sus visitas desde mascotas.json usando Jackson hacia los records MascotaRecord y VisitaRecord.

H2 - Generación de agendas en texto (FicherosService): Crea archivos .txt con la agenda e historial de visitas de cada mascota.

H3 - Importación sin duplicados (JdbcService): Inserta mascotas y visitas en MySQL comprobando previamente que no exista una mascota con el mismo nombre y nombre_dueno. Calcula ultima_visita a partir de las visitas si no viene definida.

H4 - Registro atómico de visitas (JdbcService): Inserta una nueva visita y actualiza ultima_visita en la tabla mascota dentro de una misma transacción (commit / rollback).

H5 - Facturación por mascota (JdbcService): Calcula el importe total de las visitas asociadas a una mascota mediante SUM(importe).

H6 - Consultas ORM (HibernateService): Gestiona las entidades Mascota y Visita a través de SessionFactory de Hibernate.

Tecnologías utilizadas

Lenguaje: Java (Records, LocalDate, BigDecimal)

Construcción: Maven

Base de datos: MySQL

Persistencia: JDBC (mysql-connector-j) e Hibernate ORM 6.4.4.Final

Serialización JSON: Jackson (jackson-databind y jackson-datatype-jsr310)

Estructura del proyecto

ExamenAccesoADatos/
├── mascotas.json
├── pom.xml
└── src/
    └── main/
        ├── java/com/davidtrigosanchez/
        │   ├── Main.java
        │   ├── dto/
        │   │   ├── MascotaRecord.java
        │   │   └── VisitaRecord.java
        │   ├── model/
        │   │   ├── Mascota.java
        │   │   └── Visita.java
        │   └── service/
        │       ├── FicherosService.java
        │       ├── JdbcService.java
        │       └── HibernateService.java
        └── resources/
            └── hibernate.cfg.xml


Requisitos y configuración

Base de datos MySQL: Tener activo el servidor MySQL con la base de datos veterinaria y las tablas mascota y visita creadas según el esquema validado por Hibernate (hibernate.hbm2ddl.auto=validate).

Conexión: Asegurar que src/main/resources/hibernate.cfg.xml y JdbcService.java comparten la misma URL, usuario y contraseña:

URL: jdbc:mysql://localhost:32770/veterinaria?useSSL=false&serverTimezone=UTC

Usuario: user

Contraseña: pwd

Fichero de entrada: Colocar mascotas.json en la raíz del proyecto (ExamenAccesoADatos/mascotas.json).

Ejecución

Desde IntelliJ IDEA

Abrir el proyecto Maven ExamenAccesoADatos.

Verificar en Run / Edit Configurations que el Working directory apunta a la raíz del proyecto ($PROJECT_DIR$).

Ejecutar com.davidtrigosanchez.Main.

Desde terminal con Maven

mvn clean compile exec:java -Dexec.mainClass="com.davidtrigosanchez.Main"


Autor

David Trigo Sánchez
