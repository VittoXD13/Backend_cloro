package com.cloro.backendcloro.api.controller

import com.cloro.backendcloro.api.dto.InicioSesionRequest
import com.cloro.backendcloro.api.dto.InicioSesionResponse
import com.cloro.backendcloro.application.auth.AutenticacionService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Sistema y autenticación")
class SistemaController(
    private val autenticacion: AutenticacionService
) {
    @GetMapping("/health")
    fun health() = mapOf("status" to "ok")

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody request: InicioSesionRequest): InicioSesionResponse {
        val sesion = autenticacion.iniciarSesion(request.correo, request.clave)
        return InicioSesionResponse(sesion.token, sesion.correo, sesion.rol, sesion.granjas)
    }
}
