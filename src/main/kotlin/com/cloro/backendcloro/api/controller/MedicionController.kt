package com.cloro.backendcloro.api.controller

import com.cloro.backendcloro.api.dto.ActualizarMedicionRequest
import com.cloro.backendcloro.api.dto.MedicionRequest
import com.cloro.backendcloro.api.dto.MedicionResponse
import com.cloro.backendcloro.api.mapper.toResponse
import com.cloro.backendcloro.api.security.usuarioAutenticado
import com.cloro.backendcloro.application.mediciones.ActualizarMedicionCommand
import com.cloro.backendcloro.application.mediciones.MedicionCommand
import com.cloro.backendcloro.application.mediciones.MedicionService
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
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
@RequestMapping("/api/v1/mediciones")
@Tag(name = "Mediciones")
@SecurityRequirement(name = "bearerAuth")
class MedicionController(
    private val mediciones: MedicionService
) {
    @GetMapping
    fun listar(request: HttpServletRequest): List<MedicionResponse> =
        mediciones.listar(request.usuarioAutenticado())
            .map { medicion: MedicionEntity -> medicion.toResponse() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @Valid @RequestBody body: MedicionRequest,
        request: HttpServletRequest
    ): MedicionResponse = mediciones.crear(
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

    @PutMapping("/{id}")
    fun actualizar(
        @PathVariable id: Int,
        @Valid @RequestBody body: ActualizarMedicionRequest,
        request: HttpServletRequest
    ): MedicionResponse = mediciones.actualizar(
        id,
        ActualizarMedicionCommand(
            cloro = body.cloro,
            ph = body.ph,
            temperatura = body.temperatura,
            turbidez = body.turbidez,
            fecha = body.fecha
        ),
        request.usuarioAutenticado()
    ).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun eliminar(@PathVariable id: Int, request: HttpServletRequest) {
        mediciones.eliminar(id, request.usuarioAutenticado())
    }
}
