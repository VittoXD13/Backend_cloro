package com.cloro.backendcloro.application.auth

import com.cloro.backendcloro.application.error.SesionInvalidaException
import com.cloro.backendcloro.infrastructure.persistence.repository.UsuarioRepository
import com.cloro.backendcloro.infrastructure.security.JwtTokenService
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

data class SesionAutenticada(
    val token: String,
    val correo: String,
    val rol: String,
    val granjas: Set<String>
)

@Service
class AutenticacionService(
    private val usuarios: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    private val tokens: JwtTokenService
) {
    fun iniciarSesion(correo: String, clave: String): SesionAutenticada {
        val usuario = usuarios.findByCorreoIgnoreCase(correo.trim())
        if (usuario == null || !passwordEncoder.matches(clave, usuario.claveHash)) {
            throw SesionInvalidaException("Correo o clave incorrectos")
        }
        val sesion = UsuarioSesion(
            correo = usuario.correo,
            rol = usuario.rol,
            granjas = usuario.granjasCsv.split(",").filter(String::isNotBlank).toSet()
        )
        return SesionAutenticada(
            token = tokens.crear(sesion),
            correo = sesion.correo,
            rol = sesion.rol,
            granjas = sesion.granjas
        )
    }

    fun obtenerSesion(token: String?): UsuarioSesion =
        token?.let(tokens::verificar)
            ?: throw SesionInvalidaException("Token ausente o inválido")

    companion object {
        const val ATRIBUTO_USUARIO = "usuarioAutenticado"
    }
}
