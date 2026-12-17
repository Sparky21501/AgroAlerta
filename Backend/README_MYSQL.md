# AgroAlerta — backend independiente (Spring Boot + MySQL)

Este proyecto es únicamente la API REST Java/Spring Boot. La aplicación Android vive en otro proyecto y la consume mediante HTTP/Retrofit.

## Requisitos

- Java 17.
- IntelliJ IDEA con soporte Maven.
- MySQL 8.x o MariaDB compatible (por ejemplo, MySQL de XAMPP).

## 1. Crear la base de datos

1. Inicia MySQL desde XAMPP (o tu servicio MySQL).
2. Abre `http://localhost/phpmyadmin`.
3. Importa el archivo `database/agroalerta.sql`.

El script crea la base `agroalerta`. Al iniciar, Spring Data JPA crea/actualiza la tabla `usuarios` automáticamente mediante `spring.jpa.hibernate.ddl-auto=update`.

## 2. Configurar credenciales MySQL

La configuración está correctamente ubicada en:

`src/main/resources/application.properties`

Por defecto está preparada para XAMPP:

- Host: `localhost`
- Puerto: `3306`
- Base: `agroalerta`
- Usuario: `root`
- Contraseña: vacía

Si tu usuario MySQL tiene contraseña, puedes cambiar los valores del archivo o definir variables de entorno en IntelliJ:

```text
DB_URL=jdbc:mysql://localhost:3306/agroalerta?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago&characterEncoding=UTF-8
DB_USERNAME=root
DB_PASSWORD=TU_CONTRASEÑA
```

En IntelliJ: **Run → Edit Configurations → Environment variables**.

## 3. Abrir el backend en IntelliJ

1. Abre IntelliJ.
2. Selecciona **Open** y elige la carpeta `backend` (la que contiene `pom.xml`).
3. Importa el proyecto como Maven si IntelliJ lo solicita.
4. Configura un JDK 17.
5. Ejecuta `cl.asti.AgroAlertaApplication`.

También puedes iniciar desde una terminal en esta carpeta con `mvn spring-boot:run` si Maven está instalado.

Spring Boot escucha en `0.0.0.0:8080`, para permitir conexiones desde el emulador o desde un teléfono de la misma red.

## 4. Comprobar MySQL

Abre en el navegador del computador:

`http://localhost:8080/api/health`

Respuesta esperada:

```json
{
  "status": "UP",
  "servicio": "agroalerta-backend",
  "version": "1.0.0",
  "database": "MySQL",
  "databaseStatus": "CONNECTED"
}
```

Si devuelve HTTP 503 o `databaseStatus=DISCONNECTED`, revisa que MySQL esté iniciado y que `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` sean correctos. Si Spring Boot no arranca, revisa la consola de IntelliJ: Hibernate necesita poder conectarse a MySQL al iniciar.

## 5. Cuentas de demostración

En una base de datos nueva, `DataInitializer` crea estas cuentas si la tabla `usuarios` está vacía:

| Perfil | Correo | Contraseña |
|---|---|---|
| Administrador | admin@frutis.cl | Admin123 |
| Supervisor | supervisor@frutis.cl | Supervisor123 |
| Mantención | mantencion@frutis.cl | Mantencion123 |
| Gerencia | gerencia@frutis.cl | Gerencia123 |
| ASTI | asti@frutis.cl | Asti123 |

Las contraseñas se almacenan con BCrypt, no en texto plano.

## Qué se guarda en MySQL (versión 1.1)

Hibernate crea las tablas solas al iniciar (`ddl-auto=update`). Toda la información que ve la app sale de la base de datos:

| Tabla | Contenido |
|---|---|
| `usuarios` | Cuentas, rol, activo, hash BCrypt |
| `sesiones` | Tokens de sesión (sobreviven a un reinicio del backend) |
| `cuarteles` | Última lectura de cada cuartel |
| `sensores` | Conexión, batería, señal y estado técnico (OK, En mantención, Error) |
| `actuadores` | Electroválvula, bomba y antiheladas: encendido y modo manual |
| `lecturas_sensor` | Histórico de lecturas (una fila cada 5 s por cuartel; alimenta el gráfico) |
| `alertas` | Alertas activas y resueltas |
| `eventos` | Bitácora y auditoría |
| `preferencias_alerta` | Teléfono, canal y tipos de alerta de cada usuario |
| `avisos_enviados` | Cada SMS o llamada enviada (o simulada) |

Los datos de los sensores siguen siendo **simulados** por `SimulatorService`, pero el simulador los escribe en MySQL y la API solo lee de MySQL. En producción se reemplazaría el simulador por la lectura real del SCADA.

Al reiniciar el backend los datos se conservan. Si quieres empezar de cero: `DROP DATABASE agroalerta;` y vuelve a importar `database/agroalerta.sql`.

## Estados de sensor y actuadores

```http
PATCH /api/cuarteles/{cuartelId}/sensores/{sensorNombre}/estado        (rol MAINTENANCE)
{ "estadoMantenimiento": "FUNCIONANDO" | "NECESITA_MANTENIMIENTO" | "ERROR" }

PATCH /api/cuarteles/{cuartelId}/actuadores/{nombre}/estado            (rol SUPERVISOR)
{ "activo": true | false }          // fija el actuador a mano
{ "automatico": true }              // lo devuelve al control automático
```

Ambas responden `204`. En la app: FUNCIONANDO = OK, NECESITA_MANTENIMIENTO = En mantención, ERROR = Error.

## Avisos por SMS o llamada

```http
GET  /api/notificaciones/preferencias     (cualquier usuario autenticado)
PUT  /api/notificaciones/preferencias
POST /api/notificaciones/prueba           envía un aviso de prueba al teléfono guardado
```

Cuando se abre una alerta, el backend avisa a todos los usuarios que guardaron un teléfono y activaron ese tipo de alerta (el técnico solo recibe fallas de equipos).

- **Con Twilio**: define las variables de entorno `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN` y `TWILIO_FROM` (número Twilio en formato +1...). El SMS o la llamada es real.
- **Sin Twilio** (por defecto): el envío queda **simulado**; igual se guarda en `avisos_enviados` y aparece en la auditoría del administrador.

Aviso: con una cuenta de prueba de Twilio solo se puede enviar a números verificados.
