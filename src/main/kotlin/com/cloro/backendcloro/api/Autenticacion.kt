package com.cloro.backendcloro.api

import com.cloro.backendcloro.data.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class AutenticacionService(
    private val usuarios: UsuarioRepository
) {
    private val sesiones = ConcurrentHashMap<String, UsuarioSesion>()

    fun iniciarSesion(correo: String, clave: String): InicioSesionResponse {
        val usuario = usuarios.findByCorreoIgnoreCase(correo.trim())
        if (usuario == null || !encoder.matches(clave, usuario.claveHash)) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos")
        }
        val sesion = UsuarioSesion(
            correo = usuario.correo,
            rol = usuario.rol,
            granjas = usuario.granjasCsv.split(",").filter(String::isNotBlank).toSet()
        )
        val token = UUID.randomUUID().toString()
        sesiones[token] = sesion
        return InicioSesionResponse(token, sesion.correo, sesion.rol, sesion.granjas)
    }

    fun obtenerSesion(token: String?): UsuarioSesion {
        val sesion = token?.let(sesiones::get)
        return sesion ?: throw ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "Token ausente o inválido"
        )
    }

    companion object {
        val encoder = org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
        const val ATRIBUTO_USUARIO = "usuarioAutenticado"
    }
}

class AutenticacionInterceptor(
    private val autenticacion: AutenticacionService
) : org.springframework.web.servlet.HandlerInterceptor {
    override fun preHandle(
        request: jakarta.servlet.http.HttpServletRequest,
        response: jakarta.servlet.http.HttpServletResponse,
        handler: Any
    ): Boolean {
        val header = request.getHeader("Authorization")
        val token = header?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
            ?.substringAfter(' ')
        return try {
            request.setAttribute(
                AutenticacionService.ATRIBUTO_USUARIO,
                autenticacion.obtenerSesion(token)
            )
            true
        } catch (error: org.springframework.web.server.ResponseStatusException) {
            response.status = HttpStatus.UNAUTHORIZED.value()
            response.contentType = "application/json"
            response.writer.write("""{"mensaje":"${error.reason}"}""")
            false
        }
    }
}

@org.springframework.context.annotation.Configuration
class ApiWebConfiguration(
    private val autenticacion: AutenticacionService
) : org.springframework.web.servlet.config.annotation.WebMvcConfigurer {
    override fun addInterceptors(
        registry: org.springframework.web.servlet.config.annotation.InterceptorRegistry
    ) {
        registry.addInterceptor(AutenticacionInterceptor(autenticacion))
            .addPathPatterns("/api/v1/**")
            .excludePathPatterns("/api/v1/auth/login", "/api/v1/health")
    }
}
