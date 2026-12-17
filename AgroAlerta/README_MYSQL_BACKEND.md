# AgroAlerta — aplicación Android (frontend independiente)

Este proyecto contiene únicamente el frontend Android nativo, desarrollado con Kotlin y Jetpack Compose. No incluye Spring Boot ni accede directamente a MySQL: consume la API REST del backend, que se mantiene como un proyecto separado y se ejecuta desde IntelliJ IDEA.

## Abrir y ejecutar desde Android Studio

1. Descomprime la carpeta `AgroAlerta`.
2. Abre esa carpeta como proyecto en Android Studio.
3. Espera a que finalice Gradle Sync.
4. Inicia el backend Spring Boot desde IntelliJ IDEA.
5. Ejecuta la aplicación en un emulador o dispositivo Android.

## Dirección del backend

Configúrala en:

`app/src/main/java/com/example/agroalerta/data/ApiService.kt`

Actualmente está definida como:

```kotlin
const val BASE_URL = "http://192.168.56.1:8080/"
```

- **Emulador estándar de Android Studio:** normalmente se utiliza `http://10.0.2.2:8080/` para alcanzar el computador anfitrión.
- **Teléfono Android físico:** utiliza la IPv4 LAN del computador donde corre IntelliJ/Spring Boot, por ejemplo `http://192.168.1.81:8080/`. Ambos dispositivos deben estar en la misma red Wi-Fi y el firewall debe permitir el puerto `8080`.

La aplicación solicita permiso `INTERNET` y permite HTTP sin TLS para desarrollo local. Para producción debe utilizarse HTTPS.

## Separación de proyectos y datos

- El frontend Android y el backend Spring Boot son proyectos independientes.
- El backend sigue siendo responsable de autenticación, roles, autorización, reglas de negocio y persistencia MySQL.
- `CacheStore` conserva únicamente la última instantánea por usuario para consulta temporal sin conexión. No reemplaza la base de datos del backend ni almacena las cuentas.
- Los cambios de estado de sensores y las preferencias de notificaciones se envían al backend autenticado; el frontend no los considera guardados si la API responde con error.

## Funcionalidades por perfil

- **Técnico de mantenimiento (`MAINTENANCE`):** consulta estado de conexión, señal, batería y estado técnico de los sensores. Puede cambiar el estado de cada sensor entre `FUNCIONANDO` y `NECESITA_MANTENIMIENTO`.
- **Gerencia (`MANAGEMENT`):** ve un resumen ejecutivo del predio con cantidad de cuarteles, cuarteles con alertas, alertas activas, alertas críticas/altas, sensores y promedios de temperatura, humedad del suelo y nivel de estanques.
- **Todos los perfiles:** tienen acceso permanente a “Cuenta” desde la navegación inferior. Cada usuario puede registrar su propio teléfono, elegir `SMS`, `LLAMADA` o `AMBOS` y habilitar/deshabilitar tipos de alerta. Las preferencias se consultan y guardan usando el token del usuario actual, sin compartir la configuración entre cuentas.

## Rutas REST utilizadas

El frontend consume estas rutas:

- `POST /api/auth/login`
- `POST /api/auth/register`
- `GET /api/snapshot`
- `PATCH /api/cuarteles/{cuartelId}/sensores/{sensorNombre}/estado`
- `POST /api/alertas/{id}/atencion`
- `GET /api/admin/usuarios`
- `PATCH /api/admin/usuarios/{id}`

### Contrato de integración con el backend independiente

El frontend Android y el backend Spring Boot se mantienen como proyectos separados. La versión de backend actualizada incluye `PATCH /api/cuarteles/{cuartelId}/sensores/{sensorNombre}/estado` en `SensorController`; si estás usando una versión anterior del backend, actualiza ese proyecto por separado desde su ZIP.

#### 1. Actualización del estado de sensor

`PATCH /api/cuarteles/{cuartelId}/sensores/{sensorNombre}/estado`

Body JSON:

```json
{
  "estadoMantenimiento": "NECESITA_MANTENIMIENTO"
}
```

Valores admitidos:

- `FUNCIONANDO`
- `NECESITA_MANTENIMIENTO`

El backend actualizado comprueba que el usuario autenticado tenga el rol `MAINTENANCE`, localiza el sensor dentro del cuartel, cambia el valor y registra el evento. La respuesta de `GET /api/snapshot` incluye `estadoMantenimiento` en cada sensor.

Ejemplo de sensor en `GET /api/snapshot`:

```json
{
  "nombre": "Sensor de temperatura",
  "conectado": true,
  "bateria": 93,
  "senal": 87,
  "ultimaLectura": "10:42:00",
  "estadoMantenimiento": "FUNCIONANDO"
}
```

El path usa `cuartelId` más `sensorNombre`; ambos valores se codifican como segmentos de URL desde Retrofit. En el backend incluido, los sensores se mantienen en memoria, por lo que el estado se conserva mientras Spring Boot siga ejecutándose y vuelve a `FUNCIONANDO` al reiniciar. No se almacena en MySQL.

#### 2. Preferencias de avisos por usuario

Consultar preferencias:

`GET /api/notificaciones/preferencias`

Guardar preferencias:

`PUT /api/notificaciones/preferencias`

Body y respuesta JSON:

```json
{
  "telefono": "+56912345678",
  "canal": "AMBOS",
  "helada": true,
  "fuga": true,
  "agua": true,
  "sensores": true,
  "sistema": true
}
```

Valores de `canal`: `SMS`, `LLAMADA` o `AMBOS`.

Todos los roles autenticados deben tener permiso para consultar y actualizar sus propias preferencias. El backend debe asociar la configuración al usuario identificado por el token (no confiar en un ID de usuario enviado por el cliente), guardar las preferencias y utilizarlas al generar alertas. Cada cuenta debe mantener su propio teléfono, canal y selección de tipos de alerta. Para que se envíen mensajes SMS o llamadas reales, el backend debe integrar y configurar un proveedor de mensajería/telefonía y manejar sus credenciales en el entorno del servidor. La aplicación Android no puede enviar por sí sola avisos a los demás usuarios cuando está cerrada.

El backend también debe respetar los tipos de alerta habilitados en las preferencias y controlar los errores/reintentos del proveedor de mensajería.

## Roles y seguridad

La aplicación oculta acciones según el rol para facilitar la experiencia, pero las mismas restricciones deben validarse siempre en Spring Security/controladores del backend. En particular, solo `MAINTENANCE` debe poder modificar el estado de sensores, mientras que todos los usuarios autenticados pueden gestionar sus propias preferencias de aviso.
