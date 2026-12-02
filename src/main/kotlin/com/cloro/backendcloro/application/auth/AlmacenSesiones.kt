package com.cloro.backendcloro.application.auth

interface AlmacenSesiones {
    fun crear(usuario: UsuarioSesion): String
    fun obtener(token: String): UsuarioSesion?
}
