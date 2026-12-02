package com.cloro.backendcloro.api.error

import com.cloro.backendcloro.api.dto.ApiError
import com.cloro.backendcloro.application.error.AccesoDenegadoException
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.application.error.RecursoNoEncontradoException
import com.cloro.backendcloro.application.error.SesionInvalidaException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ErroresApi {
    @ExceptionHandler(SesionInvalidaException::class)
    fun responderSesionInvalida(error: SesionInvalidaException) =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiError(error.message ?: "Sesión inválida"))

    @ExceptionHandler(RecursoNoEncontradoException::class)
    fun responderNoEncontrado(error: RecursoNoEncontradoException) =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError(error.message ?: "Recurso no encontrado"))

    @ExceptionHandler(ConflictoAplicacionException::class)
    fun responderConflicto(error: ConflictoAplicacionException) =
        ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError(error.message ?: "Conflicto"))

    @ExceptionHandler(AccesoDenegadoException::class)
    fun responderAccesoDenegado(error: AccesoDenegadoException) =
        ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError(error.message ?: "Acceso denegado"))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun responderValidacion(error: MethodArgumentNotValidException) =
        ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ApiError("La solicitud contiene campos inválidos"))
}
