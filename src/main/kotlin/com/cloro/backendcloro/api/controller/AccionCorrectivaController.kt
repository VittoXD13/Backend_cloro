package com.cloro.backendcloro.api.controller

import com.cloro.backendcloro.api.dto.AccionCorrectivaRequest
import com.cloro.backendcloro.api.dto.AccionCorrectivaResponse
import com.cloro.backendcloro.api.dto.CierreAccionRequest
import com.cloro.backendcloro.api.mapper.toResponse
import com.cloro.backendcloro.api.security.usuarioAutenticado
import com.cloro.backendcloro.application.acciones.AccionCorrectivaCommand
import com.cloro.backendcloro.application.acciones.AccionCorrectivaService
import com.cloro.backendcloro.application.acciones.CierreAccionCommand
import com.cloro.backendcloro.infrastructure.persistence.entity.AccionCorrectivaEntity
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/acciones")
@Tag(name = "Acciones correctivas")
@SecurityRequirement(name = "bearerAuth")
class AccionCorrectivaController(
    private val acciones: AccionCorrectivaService
) {
    @GetMapping
    fun listar(request: HttpServletRequest): List<AccionCorrectivaResponse> =
        acciones.listar(request.usuarioAutenticado())
            .map { accion: AccionCorrectivaEntity -> accion.toResponse() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @Valid @RequestBody body: AccionCorrectivaRequest,
        request: HttpServletRequest
    ): AccionCorrectivaResponse = acciones.crear(
        body.toCommand(),
        body.medicionId,
        request.usuarioAutenticado()
    ).toResponse()

    @PutMapping("/{medicionId}")
    fun actualizar(
        @PathVariable medicionId: Int,
        @Valid @RequestBody body: AccionCorrectivaRequest,
        request: HttpServletRequest
    ): AccionCorrectivaResponse = acciones.actualizar(
        medicionId,
        body.toCommand(),
        request.usuarioAutenticado()
    ).toResponse()

    @DeleteMapping("/{medicionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun eliminar(@PathVariable medicionId: Int, request: HttpServletRequest) {
        acciones.eliminar(medicionId, request.usuarioAutenticado())
    }

    @PatchMapping("/{medicionId}/cierre")
    fun cerrar(
        @PathVariable medicionId: Int,
        @Valid @RequestBody body: CierreAccionRequest,
        request: HttpServletRequest
    ): AccionCorrectivaResponse = acciones.cerrar(
        medicionId,
        CierreAccionCommand(body.fechaCierre),
        request.usuarioAutenticado()
    ).toResponse()

    private fun AccionCorrectivaRequest.toCommand() = AccionCorrectivaCommand(
        descripcion = descripcion,
        fecha = fecha,
        fotoUri = fotoUri
    )
}
