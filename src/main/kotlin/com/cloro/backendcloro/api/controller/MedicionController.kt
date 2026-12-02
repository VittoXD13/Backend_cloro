package com.cloro.backendcloro.api.controller

import com.cloro.backendcloro.api.dto.MedicionRequest
import com.cloro.backendcloro.api.mapper.toResponse
import com.cloro.backendcloro.api.security.usuarioAutenticado
import com.cloro.backendcloro.application.mediciones.MedicionCommand
import com.cloro.backendcloro.application.mediciones.MedicionService
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/mediciones")
class MedicionController(
    private val mediciones: MedicionService
) {
    @GetMapping
    fun listar(request: HttpServletRequest) =
        mediciones.listar(request.usuarioAutenticado()).map { it.toResponse() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @Valid @RequestBody body: MedicionRequest,
        request: HttpServletRequest
    ) = mediciones.crear(
        MedicionCommand(
            granja = body.granja,
            codigoPunto = body.codigoPunto,
            cloro = body.cloro,
            ph = body.ph,
            temperatura = body.temperatura,
            turbidez = body.turbidez,
            fecha = body.fecha
        ),
        request.usuarioAutenticado()
    ).toResponse()
}
