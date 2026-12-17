# AgroAlerta

Sistema de alertas agrícolas.

- `Backend/`: API en Spring Boot + MySQL (ver `README_MYSQL.md`)
- `AgroAlerta/`: app Android (Kotlin)

## Cómo correr el backend
1. Crear la base de datos MySQL `agroalerta`.
2. Configurar variables de entorno: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
3. Ejecutar la clase principal desde IntelliJ o `mvn spring-boot:run`.