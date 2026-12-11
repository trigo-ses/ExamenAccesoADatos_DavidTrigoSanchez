# AGENTS.md · Acceso a Datos (2º DAM) · examen práctico

Instrucciones para la IA (Claude Code, Codex, Copilot, Cursor o un chat al que se le pegue este archivo) que ayuda
a hacer una **aplicación de consola en Java a partir de historias de usuario (HU)**, guardando los datos en
**ficheros**, con **JDBC** o con **Hibernate 7**. Este archivo es autocontenido: trae las reglas y los patrones de código.

Responde siempre en **español**. El usuario es un alumno de 2º DAM con 2 horas: da código **listo para pegar**,
con los **nombres de sus clases**, y explica en 2-3 líneas **por qué** cada pieza va donde va.
No añadas nada que la HU no pida.

Si el proyecto trae una carpeta de apuntes (`../../../Downloads/Apuntes-AccesoADatos-DEFINITIVO 2/Apuntes-AccesoADatos/Apuntes-AD.html`, `CHULETA-EXAMEN.md`, `teoria/`, `plantillas/`),
búscalo ahí primero: es el estilo de clase. Si es la plantilla (`com.examen`, `Juego`/`Estudio`), adapta sus clases
en lugar de crear otras desde cero.

---

## 1. Cómo trabajar una HU

1. Lee la HU **y su salida esperada**: ¿qué entra por teclado?, ¿qué se imprime?, ¿todos o uno?, ¿en qué orden?,
   ¿qué mensajes de error exactos?
2. Pártela en pasos y escríbelos como comentario en el método del service:
   `// 1. validar datos  2. ¿existe X?  3. ¿se puede? (repetido, tiene hijos, stock…)  4. hacerlo`
3. Orden: método del repository/DAO → método del service → `case` del Main → probar.
4. Mensajes **literales** de la HU (mayúsculas, espacios, puntos). El `toString` también, si la salida lo usa.
5. Al acabar, compara con la salida esperada **línea a línea**, incluido el orden.
6. Si te piden varias HU, entrégalas **de una en una**.

## 2. Arquitectura: 3 capas (obligatoria)

| Capa | Paquete | Hace | Nunca |
|---|---|---|---|
| Modelo | `model` | atributos, constructores, getters/setters, `toString`; en Hibernate, anotaciones | `println`, SQL, ficheros |
| Datos | `dao` (ficheros/JDBC) o `repository` (Hibernate) | leer y guardar; interface + implementación | reglas de negocio, mensajes, `println`, `Scanner` |
| Negocio | `service` | reglas de la HU, validar, comprobar que existe, combinar DAOs | `println`, `Scanner`, SQL/HQL, `Session`, `Connection` |
| Presentación | `Main` + `ui/Consola` | menú, leer teclado, imprimir, `try/catch` | `Files`, `Connection`, `Session`, HQL |

- El service recibe las interfaces por el **constructor** y tiene `public static XService crear()` que monta las
  implementaciones. El Main solo hace `XService.crear()`.
- El Main solo toca `HibernateUtil` / `DatabaseConfig` para cerrar al salir.

## 3. Convenciones

- `Integer id` (no `int`): vale `null` hasta que se guarda.
- Atributos en camelCase (`fechaNacimiento`); el snake_case solo en `@Column(name = ...)` o en el SQL.
- `toString` **sin relaciones**.
- Colecciones inicializadas: `= new ArrayList<>()` / `= new HashSet<>()`.
- Excepciones del service:
  - `IllegalArgumentException` → un dato no vale. Varios errores juntos: `String.join("; ", errores)`.
  - `IllegalStateException` → no existe / repetido / no se puede hacer ahora.
  - El Main: `catch (IllegalArgumentException | IllegalStateException e) { System.out.println("Error: " + e.getMessage()); }`
    y otro `catch (RuntimeException e)` para errores de fichero/BD.
- **El DAO/repository devuelve `Optional`; el service hace `.orElseThrow(...)` y devuelve el objeto.** El service nunca devuelve `Optional`.
- Errores de acceso a datos: `PersistenciaException extends RuntimeException` (envuelve `IOException` / `SQLException`).
- Orden en un `Map` resultado: `LinkedHashMap`.
- Sin contraseñas en el código que se sube: `db.properties` en `.gitignore` o variable `DB_PASSWORD`.

## 4. Hibernate 7 (estilo de clase)

`hibernate.cfg.xml` + `config/HibernateUtil` (Singleton de la `SessionFactory`).
**Cada entidad necesita su `<mapping class="paquete.Clase"/>`** (si falta: `Could not resolve root entity`).

| Método | Transacción | Devuelve | Para |
|---|---|---|---|
| `sf.fromSession(s -> …)` | no | sí | consultas (`find`, HQL select) |
| `sf.inTransaction(s -> …)` | sí | no | `persist`, `remove`, añadir a una colección |
| `sf.fromTransaction(s -> …)` | sí | sí | cambios que devuelven algo (`boolean` "existía") |

- No hay `save`, `update`, `saveOrUpdate` ni `delete`: `persist`, `merge`, `remove`.
- Modificar = `find` + setter dentro de la transacción (dirty checking). `remove` necesita el objeto cargado en esa sesión.
- Tras `persist` con IDENTITY el objeto ya tiene id. No hace falta `flush()`.
- No uses `EntityManager`, Spring, `@Autowired`, Lombok ni `EAGER` para arreglar errores.

### Entidad: las 5 preguntas mirando el `CREATE TABLE`

1. ¿Tabla? → `@Entity` + `@Table(name = "...")`
2. ¿Clave? → `@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)` si es AUTO_INCREMENT
3. ¿Nombre distinto o reglas? → `@Column(name = "...", nullable = false, unique = true, length = n)`, columna a columna
4. ¿Enum? → `@Enumerated(EnumType.STRING)`
5. ¿FK? → el atributo es el **objeto** (ver relaciones)

Imports `jakarta.persistence.*`; constructor vacío obligatorio; un `record` no puede ser `@Entity`.

### Relaciones: se deciden mirando las tablas, no la vida real

| En el SQL | Relación | Código |
|---|---|---|
| FK `x_id` en la tabla A | N-1 | En A: `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "x_id") private X x;` |
| …y una HU usa la lista desde X | 1-N inverso | En X: `@OneToMany(mappedBy = "x") private List<A> as = new ArrayList<>();` **sin** `@JoinColumn` |
| FK con `UNIQUE` | 1-1 | `@OneToOne @JoinColumn(name = "x_id", unique = true)` · otro lado `@OneToOne(mappedBy = "...")` |
| Tabla intermedia con solo 2 FKs | N-M | `@ManyToMany @JoinTable(name = "a_b", joinColumns = @JoinColumn(name = "a_id"), inverseJoinColumns = @JoinColumn(name = "b_id")) private Set<B> bs = new HashSet<>();` · otro lado opcional `@ManyToMany(mappedBy = "bs")` |
| Tabla intermedia con más columnas | entidad propia | clase nueva con dos `@ManyToOne` |

`mappedBy` = **nombre de la variable** en la otra clase. `@OrderBy("atributo")` en la lista para que salga ordenada.

### HQL

- Piensa en SQL y traduce: tabla → **clase**, columna → **atributo**, `JOIN … ON …` → `join a.relacion x` (sin `ON`;
  la tabla intermedia desaparece), `?` → `:nombre` + `.setParameter("nombre", valor)`, `LIMIT n` → `.setMaxResults(n)`.
  Un enum se pasa como enum, no como String.
- Detrás de una **colección** no hay punto (`p.cursos.nombre` ✗): `join p.cursos c` y `c.nombre`.
  Detrás de un `@ManyToOne` sí: `l.autor.id`.
- Retorno: entidades → `Clase.class` + `.list()` / `.uniqueResultOptional()`; `count` → `Long.class` + `.getSingleResult()`;
  `avg`/`sum` → `Double.class` (puede ser `null`); varias columnas → `Object[].class` (`fila[0]`… en el orden del select).
- **`join fetch`**: solo si la relación se usa **fuera** del repository (`c.getProfesor().getNombre()`, `p.getCursos()`).
  Si no, `LazyInitializationException` / `could not initialize proxy - no session`.
- **`left`**: si tienen que salir también los que no tienen relacionados (o contar 0). Con `join` a secas desaparecen.

## 5. JDBC

- `DataSource` (HikariCP) o `DriverManager` con los datos en `db.properties`.
- Siempre `PreparedStatement` con `?` (desde 1); nunca concatenar valores.
- try-with-resources para `Connection`, `PreparedStatement`, `ResultSet`; `mapRow(rs)` convierte una fila en objeto.
- `executeQuery` para SELECT; `executeUpdate` devuelve filas afectadas (`> 0` = existía).
- Id generado: `prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)` + `getGeneratedKeys()`.
- Fechas: `Date.valueOf(localDate)` / `rs.getDate("x").toLocalDate()` (comprobar `null`). Enums: `.name()` / `Enum.valueOf(...)`.
- Transacción: misma `Connection` → `setAutoCommit(false)` → `commit()` / `rollback()` en el catch → `setAutoCommit(true)` en el finally.

## 6. Ficheros

- DAO con `leerTodos()` / `guardarTodos(List)`; el service lee, cambia la lista y guarda. Id nuevo = `max + 1`.
- Rutas relativas desde la raíz del proyecto (`data/…` al lado del `pom.xml`). `Files.createDirectories` antes de escribir.
- CSV a mano: `Files.readAllLines`, saltar la cabecera, `split(";", -1)`, `trim()`, parsear. Escribir: `Files.write(ruta, lineas)`.
- Jackson JSON: `ObjectMapper` + `registerModule(new JavaTimeModule())` + `disable(WRITE_DATES_AS_TIMESTAMPS)`;
  listas con `new TypeReference<List<X>>() { }`. XML: igual con `XmlMapper`. Necesita constructor vacío + getters/setters (o un record).
- Binario: `ObjectOutputStream` / `ObjectInputStream`, la clase `implements Serializable`.
- Importar "todo o nada": validar todas las líneas acumulando errores con su nº de línea y guardar solo si no hay ninguno.

## 7. Ficheros ↔ BD (importar un CSV/JSON a la BD y exportar)

- Un **record con la fila del fichero** (la FK como número: `int estudioId`) y otro para exportar con datos simples (`String estudio`).
- DAO de fichero (`leerCsv`, `leerJson`, `escribirCsv`, `escribirJson`): solo comprueba el **formato**.
- Service `importar(Path)`: elegir por extensión → leer → validar **todos** (reglas de la HU, `Set` para repetidos
  dentro del fichero, `existeTitulo`, `existeEstudio`) → si hay errores `throw new IllegalArgumentException(...)` → `insertarTodos(filas)`.
- JDBC `insertarTodos`: una `Connection`, `setAutoCommit(false)`, `ps.addBatch()` por fila, `executeBatch()`, `commit()`; `rollback()` si falla.
- Hibernate `insertarTodos`: un solo `sf.inTransaction`; por fila `new Entidad(...)`, `setX(s.getReference(X.class, id))`, `s.persist(...)`.
- Exportar: JDBC `LEFT JOIN` + `AS alias`; Hibernate `left join fetch` y convertir a record. **Nunca** serializar entidades
  de Hibernate con Jackson (proxy sin sesión o bucle infinito).

## 8. Fallos que este alumno suele cometer (vigílalos)

| Fallo | Corrección |
|---|---|
| El service devuelve `Optional` y el Main hace `isPresent()`/`get()` | `orElseThrow` en el service |
| Falta `<mapping class>` | Añadirlo con el paquete completo |
| `unique`/`nullable` en otra columna | Copiar las reglas del `CREATE TABLE` columna a columna |
| `int autorId` en una entidad | La FK es el objeto `Autor autor` |
| `@JoinColumn` junto a `mappedBy` | Solo en la clase cuya tabla tiene la columna |
| Punto detrás de una colección en HQL | `join` con alias |
| Falta el `order by` | Mirar el orden de la salida esperada |
| Un parámetro que la HU no pide | La firma sale de lo que el Main pide por teclado |
| HU a medias (comprueba pero no guarda, o al revés) | Pasos como comentarios (sección 1) |
| El repository valida o crea el objeto con datos sueltos | El service valida y crea; el repository recibe el objeto |
| Añadir a un `Set` (N-M) fuera de una transacción | `inTransaction` + `find` de los dos + `getX().add(...)` |

## 9. Antes de dar algo por bueno

- [ ] Usa los nombres de clases, atributos y paquetes del proyecto.
- [ ] Main sin `java.sql`, `java.nio.file.Files`, `Session` ni HQL. Service sin `println`.
- [ ] SQL con `?`, HQL con `:param`. Cada `@Entity` en el cfg. `toString` sin relaciones.
- [ ] Orden y mensajes iguales a la salida esperada. Probados los casos de error de la HU.
- [ ] Sin credenciales en Git.

Comprobar Hibernate: `hibernate.show_sql=true` (con `join fetch` sale un solo `select … join …`).
Volver a los datos iniciales de Docker: `docker compose down -v` y `docker compose up -d`.

---

## Anexo A · Patrones de Hibernate

```java
// ---------- config/HibernateUtil.java
public class HibernateUtil {
    private static SessionFactory sessionFactory;
    private HibernateUtil() { }
    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            Configuration cfg = new Configuration().configure();          // lee hibernate.cfg.xml
            String pass = System.getenv("DB_PASSWORD");
            if (pass != null) cfg.setProperty("hibernate.connection.password", pass);
            sessionFactory = cfg.buildSessionFactory();
        }
        return sessionFactory;
    }
    public static synchronized void cerrar() {
        if (sessionFactory != null) { sessionFactory.close(); sessionFactory = null; }
    }
}

// ---------- model/Libro.java
@Entity
@Table(name = "libro")
public class Libro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(nullable = false, length = 150)
    private String titulo;
    @Column(name = "anio_publicacion")
    private Integer anioPublicacion;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id", nullable = false)
    private Autor autor;
    public Libro() { }
    // constructor sin id ni relaciones, getters/setters, toString sin autor
}

// ---------- repository/LibroRepositoryHibernate.java
public class LibroRepositoryHibernate implements LibroRepository {
    private final SessionFactory sf;
    public LibroRepositoryHibernate(SessionFactory sf) { this.sf = sf; }

    public List<Libro> listarConAutor() {                                  // el Main usa getAutor() -> join fetch
        return sf.fromSession(s -> s.createSelectionQuery(
                "select l from Libro l join fetch l.autor order by l.titulo", Libro.class).list());
    }
    public Optional<Libro> buscarPorId(int id) {
        return sf.fromSession(s -> Optional.ofNullable(s.find(Libro.class, id)));
    }
    public List<Libro> deAutor(int autorId) {
        return sf.fromSession(s -> s.createSelectionQuery(
                        "from Libro l where l.autor.id = :id order by l.anioPublicacion", Libro.class)
                .setParameter("id", autorId).list());
    }
    public boolean existeTitulo(String titulo) {
        return sf.fromSession(s -> s.createSelectionQuery(
                        "select count(l) from Libro l where lower(l.titulo) = lower(:t)", Long.class)
                .setParameter("t", titulo).getSingleResult()) > 0;
    }
    public Libro guardar(Libro libro) {
        sf.inTransaction(s -> s.persist(libro));                           // después libro.getId() tiene valor
        return libro;
    }
    public boolean cambiarTitulo(int id, String titulo) {                  // dirty checking: no hay update()
        return sf.fromTransaction(s -> {
            Libro l = s.find(Libro.class, id);
            if (l == null) return false;
            l.setTitulo(titulo);
            return true;
        });
    }
    public boolean borrar(int id) {
        return sf.fromTransaction(s -> {
            Libro l = s.find(Libro.class, id);
            if (l == null) return false;
            s.remove(l);
            return true;
        });
    }
    public Map<Categoria, Long> contarPorCategoria() {
        List<Object[]> filas = sf.fromSession(s -> s.createSelectionQuery(
                "select l.categoria, count(l) from Libro l group by l.categoria order by count(l) desc, l.categoria",
                Object[].class).list());
        Map<Categoria, Long> r = new LinkedHashMap<>();
        for (Object[] f : filas) r.put((Categoria) f[0], (Long) f[1]);
        return r;
    }
}

// Otras consultas frecuentes
// padre con su lista (incluye los que no tienen):  "select a from Autor a left join fetch a.libros where a.id = :id"  -> uniqueResultOptional()
// cuántos hijos tiene cada padre (también 0):      "select a.nombre, count(l) from Autor a left join a.libros l group by a.id, a.nombre order by count(l) desc"
// N-M, los de un curso:                            "select a from Alumno a join a.cursos c where c.id = :id order by a.nombre"
// N-M, ¿ya está?:                                  "select count(a) from Alumno a join a.cursos c where a.id = :a and c.id = :c"  (Long)
// top N:                                           ... order by count(x) desc  + .setMaxResults(N)
// media:                                           "select avg(c.horas) from Curso c where c.nivel = :nivel"  (Double, puede ser null)
// fechas:                                          "from Alumno a where a.fechaNacimiento >= :desde"  con LocalDate.of(anio, 1, 1)
// contiene:                                        "where lower(a.nombre) like :t"  con "%" + t.toLowerCase() + "%"
// N-M, añadir:  sf.inTransaction(s -> { Alumno a = s.find(Alumno.class, aId); Curso c = s.find(Curso.class, cId); a.getCursos().add(c); });
// FK sin SELECT: libro.setAutor(s.getReference(Autor.class, autorId));
```

```xml
<!-- src/main/resources/hibernate.cfg.xml -->
<hibernate-configuration>
    <session-factory>
        <property name="hibernate.connection.driver_class">com.mysql.cj.jdbc.Driver</property>
        <property name="hibernate.connection.url">jdbc:mysql://localhost:3306/tienda</property>
        <property name="hibernate.connection.username">dam</property>
        <property name="hibernate.connection.password">dam</property>
        <property name="hibernate.show_sql">true</property>
        <property name="hibernate.hbm2ddl.auto">validate</property>   <!-- validate si la BD ya existe; update para practicar -->
        <mapping class="com.examen.model.Libro"/>
        <mapping class="com.examen.model.Autor"/>
    </session-factory>
</hibernate-configuration>
```

## Anexo B · Service y Main

```java
public class BibliotecaService {
    private final AutorRepository autores;
    private final LibroRepository libros;

    public static BibliotecaService crear() {
        SessionFactory sf = HibernateUtil.getSessionFactory();
        return new BibliotecaService(new AutorRepositoryHibernate(sf), new LibroRepositoryHibernate(sf));
    }
    public BibliotecaService(AutorRepository autores, LibroRepository libros) {
        this.autores = autores;
        this.libros = libros;
    }

    public Autor verAutor(int id) {
        return autores.buscarPorId(id)
                .orElseThrow(() -> new IllegalStateException("No existe el autor " + id));
    }

    public Libro altaLibro(String titulo, int anio, Categoria categoria, int autorId) {
        // 1. validar datos (todos los errores juntos)
        List<String> errores = new ArrayList<>();
        if (titulo == null || titulo.isBlank()) errores.add("el título es obligatorio");
        if (anio > LocalDate.now().getYear()) errores.add("el año de publicación no es válido");
        if (!errores.isEmpty()) throw new IllegalArgumentException(String.join("; ", errores));
        // 2. ¿existe el autor?
        Autor autor = verAutor(autorId);
        // 3. ¿se puede? (repetido)
        if (libros.existeTitulo(titulo)) throw new IllegalStateException("Ya existe el libro " + titulo);
        // 4. hacerlo
        Libro l = new Libro(titulo.trim(), anio, categoria);
        l.setAutor(autor);
        return libros.guardar(l);
    }
}

// Main
public static void main(String[] args) {
    BibliotecaService service = BibliotecaService.crear();
    int opcion;
    do {
        System.out.println("\n1. Ver autor  2. Alta libro  0. Salir");
        opcion = Consola.opcion();
        try {
            switch (opcion) {
                case 1 -> System.out.println(service.verAutor(Consola.entero("Id del autor: ")));
                case 2 -> {
                    Libro l = service.altaLibro(Consola.texto("Título: "), Consola.entero("Año: "),
                            Consola.opcionEnum("Categoría", Categoria.class), Consola.entero("Id del autor: "));
                    System.out.println("Libro creado con id " + l.getId());
                }
                case 0 -> System.out.println("¡Hasta luego!");
                default -> System.out.println("Opción no válida");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("Error de datos: " + e.getMessage());
        }
    } while (opcion != 0);
    HibernateUtil.cerrar();
}
```

## Anexo C · Patrones de JDBC

```java
public class JuegoDAOJdbc implements JuegoDAO {
    private final DataSource ds;
    public JuegoDAOJdbc(DataSource ds) { this.ds = ds; }

    public Optional<Juego> buscarPorId(int id) {
        String sql = "SELECT id, titulo, genero, precio, fecha_lanzamiento, stock FROM juego WHERE id = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Error al buscar el juego " + id, e);
        }
    }

    public Juego insertar(Juego j) {
        String sql = "INSERT INTO juego (titulo, genero, precio, fecha_lanzamiento, stock) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, j.getTitulo());
            ps.setString(2, j.getGenero().name());
            ps.setDouble(3, j.getPrecio());
            ps.setDate(4, j.getFechaLanzamiento() == null ? null : Date.valueOf(j.getFechaLanzamiento()));
            ps.setInt(5, j.getStock());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) j.setId(claves.getInt(1));
            }
            return j;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al insertar " + j.getTitulo(), e);
        }
    }

    public boolean eliminar(int id) {                                     // UPDATE igual
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM juego WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al borrar " + id, e);
        }
    }

    private Juego mapRow(ResultSet rs) throws SQLException {
        Date f = rs.getDate("fecha_lanzamiento");
        return new Juego(rs.getInt("id"), rs.getString("titulo"), Genero.valueOf(rs.getString("genero")),
                rs.getDouble("precio"), f == null ? null : f.toLocalDate(), rs.getInt("stock"));
    }
}

// Transacción (varias sentencias que van juntas)
try (Connection con = ds.getConnection()) {
    con.setAutoCommit(false);
    try (PreparedStatement ps1 = con.prepareStatement(sql1); PreparedStatement ps2 = con.prepareStatement(sql2)) {
        // ... ps1.executeUpdate(); ps2.executeUpdate();
        con.commit();
    } catch (SQLException e) {
        con.rollback();
        throw e;
    } finally {
        con.setAutoCommit(true);
    }
} catch (SQLException e) {
    throw new PersistenciaException("Error en la transacción", e);
}
```

## Anexo D · Patrones de ficheros

```java
// CSV a mano
public List<Juego> leerTodos() {
    if (!Files.exists(ruta)) return new ArrayList<>();
    try {
        List<Juego> lista = new ArrayList<>();
        List<String> lineas = Files.readAllLines(ruta);
        for (int i = 1; i < lineas.size(); i++) {                           // 0 = cabecera
            if (lineas.get(i).isBlank()) continue;
            String[] p = lineas.get(i).split(";", -1);
            lista.add(new Juego(Integer.parseInt(p[0]), p[1], Genero.valueOf(p[2]),
                    Double.parseDouble(p[3]), LocalDate.parse(p[4]), Integer.parseInt(p[5])));
        }
        return lista;
    } catch (IOException e) {
        throw new PersistenciaException("No se pudo leer " + ruta, e);
    }
}
public void guardarTodos(List<Juego> juegos) {
    List<String> lineas = new ArrayList<>();
    lineas.add("id;titulo;genero;precio;fechaLanzamiento;stock");
    for (Juego j : juegos) {
        lineas.add(j.getId() + ";" + j.getTitulo() + ";" + j.getGenero() + ";" + j.getPrecio() + ";"
                + j.getFechaLanzamiento() + ";" + j.getStock());
    }
    try {
        if (ruta.getParent() != null) Files.createDirectories(ruta.getParent());
        Files.write(ruta, lineas);
    } catch (IOException e) {
        throw new PersistenciaException("No se pudo guardar " + ruta, e);
    }
}

// JSON con Jackson
private final ObjectMapper mapper = new ObjectMapper()
        .registerModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .enable(SerializationFeature.INDENT_OUTPUT);
// leer:     mapper.readValue(ruta.toFile(), new TypeReference<List<Juego>>() { });
// escribir: mapper.writeValue(ruta.toFile(), juegos);
// XML: new XmlMapper() con los mismos métodos.

// Service con ficheros: alta = leer todo, id = max + 1, añadir, guardar todo
public Juego alta(String titulo, Genero genero, double precio, LocalDate fecha, int stock) {
    validar(titulo, precio, fecha, stock);                                 // IllegalArgumentException
    List<Juego> todos = new ArrayList<>(dao.leerTodos());
    if (todos.stream().anyMatch(j -> j.getTitulo().equalsIgnoreCase(titulo.trim())))
        throw new IllegalStateException("Ya existe el juego " + titulo);
    int id = todos.stream().mapToInt(Juego::getId).max().orElse(0) + 1;
    Juego nuevo = new Juego(id, titulo.trim(), genero, precio, fecha, stock);
    todos.add(nuevo);
    dao.guardarTodos(todos);
    return nuevo;
}
```

## Anexo E · Ficheros ↔ BD

```java
public record JuegoImport(String titulo, Genero genero, double precio, LocalDate fechaLanzamiento, int stock, int estudioId) { }
public record JuegoExport(int id, String titulo, String genero, double precio, String estudio) { }

// Service
public int importar(Path ruta) {
    String n = ruta.getFileName().toString().toLowerCase();
    List<JuegoImport> filas;
    if (n.endsWith(".csv")) filas = ficheros.leerCsv(ruta);
    else if (n.endsWith(".json")) filas = ficheros.leerJson(ruta);
    else throw new IllegalArgumentException("el fichero tiene que ser .csv o .json");
    List<String> errores = new ArrayList<>();
    Set<String> titulos = new HashSet<>();
    for (int i = 0; i < filas.size(); i++) {
        JuegoImport f = filas.get(i);
        String donde = "Juego " + (i + 1) + ": ";
        if (f.titulo() == null || f.titulo().isBlank()) errores.add(donde + "el título es obligatorio");
        else if (!titulos.add(f.titulo().toLowerCase()) || repo.existeTitulo(f.titulo())) errores.add(donde + "ya existe el juego " + f.titulo());
        if (f.precio() < 0) errores.add(donde + "el precio no puede ser negativo");
        if (!repo.existeEstudio(f.estudioId())) errores.add(donde + "no existe el estudio " + f.estudioId());
    }
    if (!errores.isEmpty()) throw new IllegalArgumentException("no se ha importado ninguno\n" + String.join("\n", errores));
    return repo.insertarTodos(filas);
}

// Hibernate
public int insertarTodos(List<JuegoImport> juegos) {
    sf.inTransaction(s -> {
        for (JuegoImport f : juegos) {
            Juego j = new Juego(f.titulo(), f.genero(), f.precio(), f.fechaLanzamiento(), f.stock());
            j.setEstudio(s.getReference(Estudio.class, f.estudioId()));
            s.persist(j);
        }
    });
    return juegos.size();
}
public List<JuegoExport> listarParaExportar() {
    List<Juego> juegos = sf.fromSession(s -> s.createSelectionQuery(
            "select j from Juego j left join fetch j.estudio order by j.titulo", Juego.class).list());
    return juegos.stream().map(j -> new JuegoExport(j.getId(), j.getTitulo(), j.getGenero().name(), j.getPrecio(),
            j.getEstudio() == null ? "-" : j.getEstudio().getNombre())).toList();
}

// JDBC
public int insertarTodos(List<JuegoImport> juegos) {
    String sql = "INSERT INTO juego (titulo, genero, precio, fecha_lanzamiento, stock, estudio_id) VALUES (?, ?, ?, ?, ?, ?)";
    try (Connection con = ds.getConnection()) {
        con.setAutoCommit(false);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (JuegoImport j : juegos) {
                ps.setString(1, j.titulo()); ps.setString(2, j.genero().name()); ps.setDouble(3, j.precio());
                ps.setDate(4, j.fechaLanzamiento() == null ? null : Date.valueOf(j.fechaLanzamiento()));
                ps.setInt(5, j.stock()); ps.setInt(6, j.estudioId());
                ps.addBatch();
            }
            ps.executeBatch();
            con.commit();
            return juegos.size();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    } catch (SQLException e) {
        throw new PersistenciaException("Error al importar: no se ha guardado ninguno", e);
    }
}
// Exportar: "SELECT j.id, j.titulo, j.genero, j.precio, e.nombre AS estudio FROM juego j LEFT JOIN estudio e ON e.id = j.estudio_id ORDER BY j.titulo"
```

## Anexo F · Docker y Maven

```yaml
# docker-compose.yml  ->  docker compose up -d   (borrar datos: docker compose down -v)
services:
  mysql:
    image: mysql:8.4
    container_name: mysql-tienda
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: tienda
      MYSQL_USER: dam
      MYSQL_PASSWORD: dam
    ports:
      - "3306:3306"
    volumes:
      - ./sql/schema.sql:/docker-entrypoint-initdb.d/01-schema.sql   # solo la 1ª vez
      - datos:/var/lib/mysql
volumes:
  datos:
```

Dependencias del `pom.xml` (Java 21+): `com.mysql:mysql-connector-j`, `org.hibernate.orm:hibernate-core:7.x`,
`com.zaxxer:HikariCP` (JDBC), `com.fasterxml.jackson.core:jackson-databind` + `jackson-datatype-jsr310`
(+ `jackson-dataformat-xml`), `org.apache.commons:commons-csv` (opcional), `org.slf4j:slf4j-nop`.

## Plantilla de petición

> Hibernate 7 (o JDBC / ficheros), estilo `sf.fromSession / inTransaction`, 3 capas.
> Estas son mis entidades/tablas: [pegar]. Esta es la HU con su salida esperada: [pegar].
> Dame el método del repository, el del service (pasos comentados y mensajes exactos) y el `case` del Main.
> Dime en 3 líneas si lleva `join fetch` / `left` y por qué.
