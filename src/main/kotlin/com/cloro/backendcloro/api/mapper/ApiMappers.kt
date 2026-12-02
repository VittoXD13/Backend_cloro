package com.cloro.backendcloro.api.mapper

import com.cloro.backendcloro.api.dto.AccionCorrectivaResponse
import com.cloro.backendcloro.api.dto.MedicionResponse
import com.cloro.backendcloro.api.dto.PuntoControlResponse
import com.cloro.backendcloro.infrastructure.persistence.entity.AccionCorrectivaEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity

fun PuntoControlEntity.toResponse() = PuntoControlResponse(
    id = requireNotNull(id),
    granja = granja,
    galpon = galpon,
    codigo = codigo,
    ubicacion = ubicacion,
    tipo = tipo,
    nombre = nombre
)

fun MedicionEntity.toResponse() = MedicionResponse(
    id = requireNotNull(id),
    granja = granja,
    galpon = galpon,
    codigoPunto = codigoPunto,
    ubicacion = ubicacion,
    tipoPunto = tipoPunto,
    punto = punto,
    cloro = cloro,
    ph = ph,
    temperatura = temperatura,
    turbidez = turbidez,
    fecha = fecha
)

fun AccionCorrectivaEntity.toResponse() = AccionCorrectivaResponse(
    medicionId = medicionId,
    descripcion = descripcion,
    responsable = responsable,
    fecha = fecha,
    fotoUri = fotoUri,
    cerrada = cerrada,
    fechaCierre = fechaCierre,
    medicionBaseId = medicionBaseId,
    validador = validador
)
