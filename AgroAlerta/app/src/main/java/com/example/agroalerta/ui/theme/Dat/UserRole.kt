package com.example.agroalerta.ui.theme.Dat

/** Roles entregados por el backend (columna usuarios.role en MySQL). */
enum class UserRole(val dbValue: String, val displayName: String) {
    ADMIN("ADMIN", "Administrador"),
    SUPERVISOR("SUPERVISOR", "Supervisor agrícola"),
    MAINTENANCE("MAINTENANCE", "Técnico de mantenimiento"),
    MANAGEMENT("MANAGEMENT", "Gerencia de la explotación"),
    ASTI("ASTI", "Equipo técnico ASTI");

    companion object {
        fun fromDatabase(value: String?): UserRole =
            values().firstOrNull { it.dbValue == value } ?: SUPERVISOR
    }
}
