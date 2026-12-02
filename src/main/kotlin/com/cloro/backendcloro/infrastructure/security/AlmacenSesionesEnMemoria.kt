package com.cloro.backendcloro.infrastructure.security

import com.cloro.backendcloro.application.auth.AlmacenSesiones
import com.cloro.backendcloro.application.auth.UsuarioSesion
import org.springframework.stereotype.Component
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Component
class AlmacenSesionesEnMemoria : AlmacenSesiones {
    private val sesiones = ConcurrentHashMap<String, UsuarioSesion>()

    override fun crear(usuario: UsuarioSesion): String {
        val token = UUID.randomUUID().toString()
        sesiones[token] = usuario
        return token
    }

    override fun obtener(token: String): UsuarioSesion? = sesiones[token]
}
