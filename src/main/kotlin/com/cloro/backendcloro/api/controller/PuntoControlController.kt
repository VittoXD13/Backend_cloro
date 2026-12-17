package com.cloro.backendcloro.api.controller

import com.cloro.backendcloro.api.dto.PuntoControlRequest
import com.cloro.backendcloro.api.dto.PuntoControlResponse
import com.cloro.backendcloro.api.mapper.toResponse
import com.cloro.backendcloro.api.security.usuarioAutenticado
import com.cloro.backendcloro.application.puntos.PuntoControlCommand
import com.cloro.backendcloro.application.puntos.PuntoControlService
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/puntos")
@Tag(name = "Puntos de control")
@SecurityRequirement(name = "bearerAuth")
class PuntoControlController(
    private val puntos: PuntoControlService
) {
    @GetMapping
    fun listar(request: HttpServletRequest): List<PuntoControlResponse> =
        puntos.listar(request.usuarioAutenticado())
            .map { punto: PuntoControlEntity -> punto.toResponse() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @Valid @RequestBody body: PuntoControlRequest,
        request: HttpServletRequest
    ): PuntoControlResponse =
        puntos.crear(body.toCommand(), request.usuarioAutenticado()).toResponse()

    @PutMapping("/{id}")
    fun actualizar(
        @PathVariable id: Int,
        @Valid @RequestBody body: PuntoControlRequest,
        request: HttpServletRequest
    ): PuntoControlResponse =
        puntos.actualizar(id, body.toCommand(), request.usuarioAutenticado()).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun eliminar(@PathVariable id: Int, request: HttpServletRequest) {
        puntos.eliminar(id, request.usuarioAutenticado())
    }

    private fun PuntoControlRequest.toCommand() = PuntoControlCommand(
        granja = granja,
        galpon = galpon,
        codigo = codigo,
        ubicacion = ubicacion,
        tipo = tipo,
        nombre = nombre
    )
}
