package com.cloro.backendcloro.application.error

sealed class ExcepcionAplicacion(message: String) : RuntimeException(message)

class SesionInvalidaException(message: String) : ExcepcionAplicacion(message)
class AccesoDenegadoException(message: String) : ExcepcionAplicacion(message)
class RecursoNoEncontradoException(message: String) : ExcepcionAplicacion(message)
class ConflictoAplicacionException(message: String) : ExcepcionAplicacion(message)
