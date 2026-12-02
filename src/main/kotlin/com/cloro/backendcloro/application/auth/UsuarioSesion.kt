package com.cloro.backendcloro.application.auth

import com.cloro.backendcloro.application.error.AccesoDenegadoException

data class UsuarioSesion(
    val correo: String,
    val rol: String,
    val granjas: Set<String>
) {
    fun exigirRol(vararg roles: String) {
        if (rol !in roles) throw AccesoDenegadoException("Rol sin permiso")
    }

    fun exigirGranja(granja: String) {
        if (granja !in granjas) {
            throw AccesoDenegadoException("Granja fuera de la asignación del usuario")
        }
    }
}
