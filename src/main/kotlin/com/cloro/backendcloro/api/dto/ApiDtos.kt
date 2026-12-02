package com.cloro.backendcloro.api.dto

import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class InicioSesionRequest(
    @field:Email @field:NotBlank val correo: String,
    @field:NotBlank val clave: String
)

data class InicioSesionResponse(
    val token: String,
    val correo: String,
    val rol: String,
    val granjas: Set<String>
)

data class PuntoControlRequest(
    @field:NotBlank val granja: String,
    @field:NotBlank val galpon: String,
    @field:NotBlank val codigo: String,
    @field:NotBlank val ubicacion: String,
    @field:NotBlank val tipo: String,
    @field:NotBlank val nombre: String
)

data class PuntoControlResponse(
    val id: Int,
    val granja: String,
    val galpon: String,
    val codigo: String,
    val ubicacion: String,
    val tipo: String,
    val nombre: String
)

data class MedicionRequest(
    @field:NotBlank val granja: String,
    @field:NotBlank val galpon: String,
    @field:NotBlank val codigoPunto: String,
    @field:NotBlank val ubicacion: String,
    @field:NotBlank val tipoPunto: String,
    @field:NotBlank val punto: String,
    @field:DecimalMin("0.0") @field:DecimalMax("10.0") val cloro: Double,
    @field:DecimalMin("0.0") @field:DecimalMax("14.0") val ph: Double?,
    @field:DecimalMin("-50.0") @field:DecimalMax("100.0") val temperatura: Double?,
    @field:DecimalMin("0.0") val turbidez: Double?,
    @field:NotBlank val fecha: String
)

data class ActualizarMedicionRequest(
    @field:DecimalMin("0.0") @field:DecimalMax("10.0") val cloro: Double,
    @field:DecimalMin("0.0") @field:DecimalMax("14.0") val ph: Double?,
    @field:DecimalMin("-50.0") @field:DecimalMax("100.0") val temperatura: Double?,
    @field:DecimalMin("0.0") val turbidez: Double?,
    @field:NotBlank val fecha: String
)

data class MedicionResponse(
    val id: Int,
    val granja: String,
    val galpon: String,
    val codigoPunto: String,
    val ubicacion: String,
    val tipoPunto: String,
    val punto: String,
    val cloro: Double,
    val ph: Double?,
    val temperatura: Double?,
    val turbidez: Double?,
    val fecha: String,
    val sincronizacionPendiente: Boolean = false
)

data class AccionCorrectivaRequest(
    val medicionId: Int,
    @field:NotBlank val descripcion: String,
    @field:NotBlank val responsable: String,
    @field:NotBlank val fecha: String,
    val fotoUri: String?,
    val cerrada: Boolean = false,
    val fechaCierre: String?,
    val medicionBaseId: Int,
    val validador: String?
)

data class CierreAccionRequest(
    @field:NotBlank val fechaCierre: String,
    @field:NotBlank val validador: String
)

data class AccionCorrectivaResponse(
    val medicionId: Int,
    val descripcion: String,
    val responsable: String,
    val fecha: String,
    val fotoUri: String?,
    val cerrada: Boolean,
    val fechaCierre: String?,
    val medicionBaseId: Int,
    val validador: String?
)

data class ApiError(val mensaje: String)

