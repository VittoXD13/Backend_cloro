package com.cloro.backendcloro.api.security

import com.cloro.backendcloro.application.auth.AutenticacionService
import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.SesionInvalidaException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Component
class AutenticacionInterceptor(
    private val autenticacion: AutenticacionService
) : HandlerInterceptor {
    override fun preHandle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any
    ): Boolean {
        val token = request.getHeader("Authorization")
            ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
            ?.substringAfter(' ')
        return try {
            request.setAttribute(
                AutenticacionService.ATRIBUTO_USUARIO,
                autenticacion.obtenerSesion(token)
            )
            true
        } catch (_: SesionInvalidaException) {
            response.status = HttpStatus.UNAUTHORIZED.value()
            response.contentType = "application/json"
            response.writer.write("""{"mensaje":"Token ausente o inválido"}""")
            false
        }
    }
}

@Configuration
class ApiWebConfiguration(
    private val autenticacionInterceptor: AutenticacionInterceptor
) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(autenticacionInterceptor)
            .addPathPatterns("/api/v1/**")
            .excludePathPatterns("/api/v1/auth/login", "/api/v1/health")
    }
}

fun HttpServletRequest.usuarioAutenticado(): UsuarioSesion =
    getAttribute(AutenticacionService.ATRIBUTO_USUARIO) as? UsuarioSesion
        ?: throw SesionInvalidaException("Se requiere iniciar sesión")
