package com.cloro.backendcloro.api

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ResponseStatusException

@RestControllerAdvice
class ErroresApi {
    @ExceptionHandler(ResponseStatusException::class)
    fun responderEstado(error: ResponseStatusException) =
        ResponseEntity.status(error.statusCode)
            .body(ApiError(error.reason ?: "La solicitud no pudo completarse"))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun responderValidacion(error: MethodArgumentNotValidException) =
        ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ApiError("La solicitud contiene campos inválidos"))
}
