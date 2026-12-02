# Tienda Rincón Sur — Conteo y clasificación de flujo de personas

Aplicación Android (Kotlin + Jetpack Compose) que registra y analiza el flujo de personas que entra a la tienda por sus distintos accesos. Separa a quienes **solo transitan** de quienes **compran**, y muestra el perfil etario de quienes transitan.

La app tiene dos tipos de usuario:

- **Administrador:** consulta el resumen por acceso, la segmentación por rango etario y registra o elimina clasificaciones de flujo, con foto de evidencia opcional.
- **Cliente:** marca su **ingreso** y su **salida** de la tienda indicando el motivo de la visita. Cada ingreso se refleja automáticamente en el Dashboard del administrador.

Los datos se guardan en base de datos **H2**. También se sincronizan con una **API REST en Spring Boot** desplegada en Render.

---

## Índice

1. [Funcionalidades](#funcionalidades)
2. [Tecnologías](#tecnologías)
3. [Arquitectura](#arquitectura)
4. [Estructura del proyecto](#estructura-del-proyecto)
5. [Modelo de datos](#modelo-de-datos)
6. [API REST (Render)](#api-rest-render)
7. [Requisitos e instalación](#requisitos-e-instalación)
8. [Usuarios de prueba](#usuarios-de-prueba)
9. [Pruebas unitarias](#pruebas-unitarias)
10. [Solución de problemas](#solución-de-problemas)
11. [Notas y limitaciones](#notas-y-limitaciones)

---

## Funcionalidades

### Comunes
| Pantalla | Descripción |
|---|---|
| **Login** | Inicio de sesión con email y contraseña. Primero consulta la API y, si no hay conexión, usa la copia local en Room. El rol decide qué interfaz se muestra. |
| **Registro de cliente** | Crea cuentas de tipo `CLIENTE` con validación de nombre, email, contraseña y confirmación. Se registra en la API |
| **Mi perfil** | Datos básicos y foto de perfil tomada con la cámara (CameraX). Al cambiar la foto se borra el archivo anterior. El cliente también puede editar su tipo de cliente y su rango etario. |

### Administrador
| Pantalla | Descripción |
|---|---|
| **Resumen por acceso** (Dashboard) | Total de ingresos de la tienda y, por cada acceso, cuántos transitan, cuántos compran y cuántos están *sin clasificar*. Incluye un bloque **"Clientes vía app"** con ingresos por motivo, salidas y clientes dentro en este momento. Se puede filtrar por periodo (Hoy, 7 días, 30 días, Todo) y regenerar los datos de ejemplo. |
| **Perfil de tránsito** (Segmentación) | Distribución por rango etario de quienes **solo transitan**, filtrable por acceso y por periodo, con el rango predominante destacado. |
| **Registros** | Lista de las clasificaciones de flujo de los últimos 30 días (crear y eliminar). |
| **Nuevo registro** | Formulario con acceso, tipo de flujo, rango etario, cantidad (1 a 100.000) y foto de evidencia opcional. Se guarda en H2 y se envía a la API. |

### Cliente
| Pantalla | Descripción |
|---|---|
| **Ingreso / Salida** | Muestra si el cliente está *dentro* o *fuera* de la tienda y permite marcar ingreso o salida eligiendo acceso y motivo ("Solo transita" o "Compra"). Incluye el historial de sus últimos movimientos. |

**Reglas de negocio de los movimientos:**
- No se puede registrar un ingreso si ya hay uno abierto, ni una salida sin un ingreso previo.
- Solo los usuarios con rol `CLIENTE` registran movimientos.
- Un **ingreso** suma 1 al conteo del acceso y crea un registro de flujo ya clasificado con el motivo y el rango etario del cliente. Todo ocurre en una sola transacción.
- Una **salida** solo cierra la visita y no suma ingresos.

---

## Tecnologías

| Área | Librería / versión |
|---|---|
| Lenguaje | Kotlin 2.0.21 (JVM 17) |
| Build | Android Gradle Plugin 8.8.0, KSP 2.0.21-1.0.28, catálogo de versiones (`libs.versions.toml`) |
| SDK | `minSdk 26`, `targetSdk 34`, `compileSdk 35` |
| UI | Jetpack Compose (BOM 2025.02.00), Material 3, Material Icons Extended, animaciones de navegación |
| Navegación | Navigation Compose 2.8.7 |
| Arquitectura | MVVM: `AndroidViewModel` + `StateFlow` (Lifecycle 2.8.7) |
| Persistencia | Room 2.6.1 (runtime, ktx y compiler vía KSP) |
| Concurrencia | Kotlin Coroutines 1.10.1 |
| Red | Retrofit 2.11.0 + Gson, OkHttp 4.12.0 |
| Cámara e imágenes | CameraX 1.3.4, Coil 2.7.0 |
| Pruebas | JUnit 4, kotlinx-coroutines-test, MockK 1.13.13, Robolectric 4.14.1, AndroidX Test Core, Room Testing |

---

## Arquitectura

El proyecto sigue el patrón **MVVM con repositorios**:

```
┌──────────────────────┐   observa StateFlow    ┌───────────────────────┐
│  View (Compose)      │ ◀──────────────────── │  ViewModel            │
│  view/ui/*Screen.kt  │ ───── eventos ───────▶ │  viewmodels/*         │
└──────────────────────┘                        └──────────┬────────────┘
                                                           │
                                                ┌──────────▼────────────┐
                                                │  Repository           │
                                                │  ConteoRepository     │
                                                │  UsuarioRepository    │
                                                └─────┬───────────┬─────┘
                                                      │           │
                                       ┌──────────────▼──┐   ┌────▼──────────────┐
                                       │ Room (SQLite)   │   │ Retrofit → API     │
                                       │ DAOs + Flow     │   │ Spring Boot Render │
                                       └─────────────────┘   └────────────────────┘
```

- **Room es la fuente local de verdad.** Las lecturas devuelven `Flow`, así que la UI se actualiza sola cuando cambian las tablas. Por ejemplo, un ingreso de un cliente aparece de inmediato en el Dashboard.
- **La API es la fuente principal para usuarios.** Login y registro intentan primero el servidor y guardan la cuenta en Room con el **mismo id del servidor**. Si no hay conexión, se usa Room.
- **Los envíos a la API no bloquean la UI.** Los flujos y movimientos se guardan primero en Room y luego se envían en segundo plano. Si el servidor falla, el registro local se conserva.
- **Navegación protegida por rol.** `AppNavigation` redirige al login si no hay sesión y a la pantalla de inicio correspondiente si el rol no tiene permiso para la ruta.

---

## Estructura del proyecto

```
Prueba2/
├── build.gradle.kts                 # Plugins a nivel raíz
├── settings.gradle.kts              # Repositorios y módulo :app
├── gradle/libs.versions.toml        # Catálogo de versiones de dependencias
└── app/
    ├── build.gradle.kts             # Configuración Android, dependencias y testOptions
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml          # Permisos CAMERA e INTERNET
        │   └── java/com/example/
        │       ├── MainActivity.kt          # Punto de entrada; crea los ViewModels
        │       ├── navegations/
        │       │   └── AppNavegation.kt     # Rutas, menú lateral por rol, NavHost
        │       ├── viewmodels/
        │       │   ├── LoginViewModel.kt
        │       │   ├── UsuarioViewModel.kt        # Registro de clientes
        │       │   ├── PerfilViewModel.kt
        │       │   ├── DashboardViewModel.kt      # (archivo DashyboardViewModel.kt)
        │       │   ├── SegmentacionViewModel.kt
        │       │   ├── FlujoViewModel.kt
        │       │   ├── MovimientoViewModel.kt
        │       │   ├── Periodo.kt                 # Hoy / 7 días / 30 días / Todo
        │       │   └── Validaciones.kt            # Reglas de los formularios
        │       ├── repository/
        │       │   ├── models/                    # Entidades Room, enums y resúmenes
        │       │   └── data/
        │       │       ├── AppDatabase.kt         # Room v3 + datos semilla
        │       │       ├── *Dao.kt                # Consultas SQL
        │       │       ├── ConteoRepository.kt
        │       │       ├── UsuarioRepository.kt
        │       │       └── DatosIniciales.kt      # Generador de datos ficticios
        │       ├── Retrofit/
        │       │   ├── ApiService.kt              # Endpoints REST
        │       │   ├── RetrofitClient.kt          # URL base y timeouts
        │       │   └── Dto.kt                     # Objetos que viajan por la API
        │       └── view/
        │           ├── ui/                        # Pantallas Compose
        │           ├── utils/                     # Cámara, foto, componentes, animaciones
        │           └── theme/Theme.kt
        ├── test/java/com/example/         # Pruebas unitarias locales (JVM)
        └── androidTest/                   # Pruebas instrumentadas (dispositivo)
```

---

## Modelo de datos

Base de datos Room `rincon_sur_database` (versión 3). Al cambiar la versión se usa `fallbackToDestructiveMigration()`, es decir, la base se recrea.

| Tabla | Entidad | Descripción |
|---|---|---|
| `accesos` | `Acceso` | Las 4 entradas de la tienda: Mall principal, Mall lateral, Tienda vecina y Estacionamiento. |
| `registro_conteo` | `RegistroConteo` | Total de personas contadas en un acceso y momento (equivale al sensor de conteo). |
| `registro_flujo` | `RegistroFlujo` | Personas clasificadas por tipo (`TRANSITO` / `COMPRA`) y rango etario, con foto opcional. |
| `usuarios` | `Usuario` | Cuentas con rol, tipo de cliente, rango etario y foto. El email es único. |
| `movimiento_cliente` | `MovimientoCliente` | Bitácora de ingresos y salidas de cada cliente. |

En `registro_conteo` y `registro_flujo`, `usuarioId == null` indica un **dato ficticio**, y un valor no nulo indica que lo generó un cliente desde la app. Al regenerar los datos de ejemplo solo se reemplazan los ficticios.

**Enums:**
- `TipoFlujo`: `TRANSITO` ("Solo transita"), `COMPRA` ("Compra")
- `RangoEtario`: `MENOR_18`, `ADULTO_18_29`, `ADULTO_30_44`, `ADULTO_45_59`, `MAYOR_60`, `SIN_DATO`
- `RolUsuario`: `ADMINISTRADOR`, `CLIENTE`
- `TipoMovimiento`: `INGRESO`, `SALIDA`

**Datos ficticios:** `DatosIniciales` genera 30 días de lecturas (13:00 y 19:00) para los 4 accesos con una semilla fija, así que siempre produce el mismo resultado. Se cargan automáticamente la primera vez que se abre el Dashboard.

---

## API REST (Render)

URL base: `https://vscproyectoprueba3.onrender.com/` (definida en `RetrofitClient.kt`).

| Método | Endpoint | Uso en la app |
|---|---|---|
| `POST` | `/api/usuarios/login` | Login (401 = credenciales inválidas) |
| `POST` | `/api/usuarios/registro` | Registro de cliente (201 = creado, 409 = email duplicado) |
| `GET` | `/api/usuarios`, `/api/usuarios/{id}` | Consulta de usuarios |
| `GET` | `/api/accesos` | Sincroniza los accesos con Room al abrir Dashboard / Ingreso-Salida |
| `GET/POST/PUT/DELETE` | `/api/accesos/{id}` | CRUD de accesos |
| `GET` | `/api/flujos?desde=` | Lista de flujos |
| `POST` | `/api/flujos` | Envío de un registro de flujo del administrador |
| `DELETE` | `/api/flujos/{id}` | Eliminación remota (la app solo elimina localmente) |
| `POST` | `/api/movimientos` | Envío de ingreso o salida del cliente (un ingreso crea además un flujo en el servidor) |
| `GET` | `/api/movimientos?desde=&usuarioId=` | Lista de movimientos |

> El plan gratuito de Render "duerme" el servidor cuando no se usa, y la primera petición puede tardar hasta un minuto. Por eso los timeouts están en 60 s y los envíos se hacen en segundo plano.

---

## Requisitos e instalación

**Requisitos**
- Android Studio (versión reciente compatible con AGP 8.8)
- JDK 17
- Un emulador o dispositivo con Android 8.0 (API 26) o superior. Para tomar fotos se necesita cámara.

**Pasos**
1. Clona o descomprime el proyecto.
2. En Android Studio usa **File → Open** y selecciona la carpeta **`Prueba2`**, la que contiene `settings.gradle.kts`. Si abres la carpeta que la contiene, Android Studio no reconoce el proyecto y no aparece la vista *Android*.
3. Acepta **Trust Project** y espera a que termine el **Gradle Sync**.
4. Elige un dispositivo y ejecuta la configuración **app** (▶).

Desde la terminal:

```bash
./gradlew assembleDebug        # Genera el APK en app/build/outputs/apk/debug/
./gradlew installDebug         # Instala en el dispositivo conectado
```

(En Windows usa `gradlew.bat`.)

---

## Usuarios de prueba

Se crean automáticamente en la base local al abrir la app:

| Rol | Email | Contraseña |
|---|---|---|
| Administrador | `admin@rinconsur.cl` | `admin123` |
| Cliente | `cliente@rinconsur.cl` | `cliente123` |

También puedes crear clientes nuevos desde **"¿Eres cliente y no tienes cuenta? Regístrate"** en el login.

---

## Pruebas unitarias

Las pruebas están en `app/src/test/java/com/example/` y se ejecutan en la JVM, sin emulador.

| Archivo | Qué prueba |
|---|---|
| `viewmodels/ValidacionesTest` | Reglas de nombre, email, contraseña y cantidad |
| `viewmodels/PeriodoTest` | Fecha de inicio de cada periodo |
| `viewmodels/UiStateTest` | Valores calculados de los estados de pantalla (totales, porcentajes, dentro/fuera, rango predominante) |
| `repository/data/DatosInicialesTest` | Generador de datos ficticios: cantidad, sumas exactas, determinismo, sin fechas futuras |
| `Retrofit/DtoTest` | Conversión `UsuarioRemoto → Usuario` y valores por defecto de los DTO |
| `repository/data/ConteoRepositoryTest` | Reglas de ingreso/salida, totales, segmentación, regeneración de datos y sincronización de accesos (Room en memoria + API simulada) |
| `repository/data/UsuarioRepositoryTest` | Login con API y sin conexión, registro (incluido 409 y duplicados) y actualización de perfil |
| `viewmodels/LoginViewModelTest` | Validación, carga, login exitoso o fallido y logout |
| `viewmodels/UsuarioViewModelTest` | Validaciones del registro, registro exitoso y email duplicado |
| `viewmodels/MovimientoViewModelTest` | Avisos, registro de movimientos, envío al servidor e historial |
| `viewmodels/FlujoViewModelTest` | Validación del formulario, guardado local, envío a la API y eliminación |
| `viewmodels/DashboardViewModelTest` | Cálculo del resumen por acceso, clientes vía app, cambio de periodo y regeneración |
| `viewmodels/SegmentacionViewModelTest` | Porcentajes por rango, rango predominante y filtros |
| `viewmodels/PerfilViewModelTest` | Foto de perfil (y borrado seguro de la anterior) y edición del perfil de cliente |

Utilidades de prueba en `testutil/`: `MainDispatcherRule` (reemplaza `Dispatchers.Main`), `ViewModelTestBase` (simula `AppDatabase` y `RetrofitClient`) y `Fixtures` (datos de ejemplo).

**Ejecutar:**

```bash
./gradlew testDebugUnitTest
```

Otra opción es hacer clic derecho sobre la carpeta `test` → **Run 'Tests in ...'**. El informe HTML queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

> La primera ejecución de las pruebas con Robolectric descarga el sistema Android 34, así que requiere internet.

Las pruebas instrumentadas (`app/src/androidTest`) se ejecutan con `./gradlew connectedAndroidTest` y necesitan un emulador o dispositivo.

---

## Solución de problemas

| Problema | Solución |
|---|---|
| En el panel izquierdo aparece **Project** y no **Android** | Abriste la carpeta equivocada. Cierra el proyecto y abre la carpeta que contiene `settings.gradle.kts`. |
| Error de versión de Gradle al sincronizar (AGP 8.8 con Gradle 9.x) | En `gradle/wrapper/gradle-wrapper.properties` usa `distributionUrl=https\://services.gradle.org/distributions/gradle-8.11.1-bin.zip`, borra la línea `distributionSha256Sum` y vuelve a sincronizar. |
| El login o el registro tardan mucho la primera vez | El servidor de Render está despertando. Espera o vuelve a intentar; sin conexión se usa la base local. |
| La cámara no abre | Acepta el permiso de cámara. En el emulador, configura una cámara en *AVD Manager → Advanced Settings*. |
| Los datos del Dashboard no aparecen | Cambia el periodo a **Todo** o usa **Regenerar datos de ejemplo**. |

---

## Notas y limitaciones

- **Proyecto académico (MVP).** Las contraseñas se guardan sin hash y la base se recrea al cambiar de versión.
- Los datos de conteo son **ficticios**. La guía del proyecto prohíbe usar datos reales del sistema de conteo.
- Las fotos se guardan en el almacenamiento interno del teléfono y su ruta **no** se envía al servidor.
- Eliminar un registro de flujo solo lo borra localmente, porque el id de Room no coincide con el del servidor.
- Los nombres y ubicaciones de los accesos son de ejemplo.
