# Incidentia · Sistema de reportes de incidencias

Proyecto académico completo de Android en español, diseñado de forma original. Usa **Java**, **SQLite** (SQLiteOpenHelper), Android Gradle Plugin 8.7.3 y Gradle 8.9. Sin Firebase, MySQL ni dependencias externas de interfaz. Funciona sin Internet después de instalarse y no requiere servidor.

## 1. Abrir en Android Studio (Windows)

1. Extrae el ZIP completo (no trabajes dentro del ZIP). Por ejemplo, en `C:\Proyectos\Incidentia`.
2. Instala o abre Android Studio. En **SDK Manager**, instala Android SDK Platform 35 y Android SDK Build-Tools. Verifica que el Gradle JDK seleccionado sea **Java 17** (JDK 17), o un JDK compatible con Gradle 8.9.
3. Abre Android Studio > **Open** y selecciona la carpeta **Incidentia** que contiene `settings.gradle`, no la carpeta app.
4. Espera la sincronización de Gradle. Acepta descargar los componentes requeridos si aparecen.
5. En caso de que Android Studio no reconozca el wrapper, cierra el proyecto, configura JAVA_HOME a un JDK 17 (o la ruta del JBR de Android Studio si es compatible), abre una terminal en la carpeta y ejecuta `PREPARAR_GRADLE.bat`. El script descarga Gradle 8.9, verifica su SHA-256 y genera el wrapper oficial. Reabre y sincroniza. La primera sincronización requiere conexión a Internet para Gradle, AGP y SDK. En Linux/macOS, ejecuta `./gradlew wrapper --gradle-version 8.9 --distribution-type bin`.
6. En **Device Manager**, crea un dispositivo virtual Android (API 26 o superior) o conecta un teléfono con depuración USB habilitada.
7. Presiona el botón **Run ▶**, selecciona el dispositivo y espera la instalación.

**Nota:** no se incluye un APK ya compilado. La carpeta incluye un bootstrap de Gradle y sus propiedades, no el JAR binario del wrapper oficial; el paso 5 lo genera. El sistema de desarrollo necesita SDK 35. El programa requiere Android 8.0 (API 26) o superior.

Para obtener el APK de depuración: **Build > Build Bundle(s) / APK(s) > Build APK(s)** (el nombre del menú puede variar según la versión del IDE). Ruta de salida: `app/build/outputs/apk/debug/app-debug.apk`.

## 2. Iniciar sesión

| Rol | Correo | Clave inicial |
| --- | --- | --- |
| Administrador | admin@incidentia.local | Admin2026! |
| Reportante de prueba | usuario@incidentia.local | Usuario2026! |

Ambas cuentas y tres reportes de demostración se crean automáticamente al instalar y abrir por primera vez. Las claves son de prueba: se pueden cambiar en Perfil. Un usuario nuevo se registra desde la pantalla de inicio y tiene rol REPORTANTE.

## 3. Módulos

- **Inicio de sesión / registro:** registra usuarios, valida campos y protege las contraseñas con PBKDF2-HMAC-SHA256, sal aleatoria y 120 000 iteraciones. Conserva la sesión local hasta cerrar sesión.
- **Panel:** indicadores de total, pendientes, en atención y resueltas. Acceso rápido a nuevas incidencias y últimas registradas.
- **Reportes:** alta de título, descripción, ubicación, categoría, prioridad y evidencia opcional; búsqueda y filtro de estados.
- **Detalle:** muestra la información, fotografía y el historial cronológico. Un reportante edita o elimina sus reportes pendientes; el administrador puede gestionar todos los registros, cambiar estado y dejar observaciones.
- **Perfil:** cambio de contraseña, cierre de sesión y exportación a CSV de los reportes accesibles al usuario.
- **Fotografía:** galería con imagen reducida a una dimensión máxima de 1280 píxeles y cámara utilizando la miniatura devuelta por la aplicación de cámara. Se almacena en el espacio privado de la app.
- **Estados:** Pendiente, En atención, Resuelta. Cada alta y cambio de estado genera un registro en el historial.

## 4. Base de datos

El archivo SQLite real se crea en el dispositivo con nombre **incidentia.db**. No necesita importar un SQL ni configurar XAMPP. Incluye además una copia de ejemplo portable `database/incidentia.db` con las mismas cuatro tablas, usuarios de demostración y reportes de prueba, y el script `database/schema.sql` con la estructura y categorías. La aplicación usa su propia base e inicializa esos datos desde Java en el primer arranque.

| Tabla | Clave principal | Qué guarda |
| --- | --- | --- |
| usuarios | id | Nombre, correo único, sal, hash de clave, rol y fecha |
| categorias | id | Catálogo de tipos de incidencia |
| incidencias | id | Reporte, usuario, categoría, ubicación, prioridad, estado, foto y fechas |
| historial_estados | id | Cada registro inicial o cambio de estado, responsable, observación y fecha |

Relaciones:
- usuarios (1) —— (N) incidencias, por `usuario_id`.
- categorias (1) —— (N) incidencias, por `categoria_id`.
- incidencias (1) —— (N) historial_estados, por `incidencia_id`.
- usuarios (1) —— (N) historial_estados, por `usuario_id`.

La foto se guarda como archivo JPEG en el directorio privado `files/evidencias`; la columna `foto` registra el nombre del archivo.
La aplicación guarda las claves solo como hash y sal, no como texto plano. Las claves iniciales de demostración están documentadas y se generan en el código de inicio.

### Consultar las tablas desde Android Studio

1. Ejecuta la app en un emulador o dispositivo con una versión compatible.
2. Abre **View > Tool Windows > App Inspection** (o App Inspection desde la barra).
3. Selecciona el proceso `com.incidentia.app`; abre **Database Inspector**.
4. Expande `incidentia.db` y las cuatro tablas. Database Inspector requiere dispositivo API 26+ y app depurable.
5. Ejecuta, por ejemplo:

```sql
SELECT estado, COUNT(*) AS total
FROM incidencias
GROUP BY estado;
```

```sql
SELECT i.id, i.titulo, c.nombre AS categoria, u.nombre AS reportante, i.estado
FROM incidencias i
JOIN categorias c ON c.id = i.categoria_id
JOIN usuarios u ON u.id = i.usuario_id
ORDER BY i.id;
```

La base de ejemplo del ZIP también se puede abrir en DB Browser for SQLite.

## 5. Prueba para exposición

1. Ingresa como reportante de prueba.
2. Registra una incidencia (ejemplo: “Impresora sin conexión”, ubicación “Oficina administrativa”, prioridad Alta, categoría Tecnología).
3. Adjunta una foto desde Galería (opcional), guarda y observa el código INC-XXXX y su estado Pendiente.
4. Edita el título y consulta el historial inicial.
5. Cierra sesión. Ingresa como administrador, abre el reporte, cambia su estado a En atención y añade una observación.
6. Cambia el estado a Resuelta. Revisa el historial del detalle y los totales del panel.
7. Regresa como reportante: comprueba que puedes revisar el seguimiento y que ya no se puede editar ni eliminar un reporte resuelto.
8. En Perfil, exporta los reportes a CSV y guárdalos en una carpeta elegida.

## 6. Archivos principales

- `app/src/main/java/com/incidentia/app/MainActivity.java`: pantallas, navegación, formularios, cámara, galería y exportación.
- `app/src/main/java/com/incidentia/app/Database.java`: creación de tablas desde SQL, usuarios, validación de credenciales, CRUD, consultas y cambios de estado.
- `app/src/main/assets/schema.sql`: creación de la base de datos en el móvil.
- `app/src/main/AndroidManifest.xml`: configuración de la aplicación.
- `app/src/main/res/`: tema, textos e icono.
- `database/`: SQL y base demostrativa.
- `gradlew.bat`, `gradlew`, `PREPARAR_GRADLE.bat`: preparación de Gradle.

## 7. Alcance y consideraciones

Es un proyecto local, no multiusuario en red. Los usuarios, fotografías y reportes quedan en cada teléfono; el administrador solo ve registros de ese mismo dispositivo. Desinstalar la aplicación o borrar los datos elimina la base y evidencias locales. Para trabajar entre varios dispositivos se necesitaría un servidor y autenticación remota. No utilices datos sensibles en las cuentas de demostración; cámbialas antes de trabajar con información real. La cámara usa vista previa/miniatura para evitar permisos y dependencias adicionales. La exportación CSV incluye la información tabular, no los archivos de fotos. Las categorías vienen precargadas y no tienen mantenimiento por pantalla.

Se verificaron la sintaxis Java/XML y la integridad de la base SQL de ejemplo, pero no se ejecutó una compilación Android ni una prueba en emulador en el entorno de entrega porque no dispone del SDK Android ni de Gradle. La primera ejecución debe verificarse en Android Studio.
