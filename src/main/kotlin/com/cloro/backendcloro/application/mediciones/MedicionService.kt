package com.cloro.backendcloro.application.mediciones

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.RecursoNoEncontradoException
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.PuntoControlRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class MedicionCommand(
    val granja: String,
    val codigoPunto: String,
    val cloro: Double,
    val ph: Double?,
    val temperatura: Double?,
    val turbidez: Double?,
    val fecha: String
)

@Service
class MedicionService(
    private val mediciones: MedicionRepository,
    private val puntos: PuntoControlRepository
) {
    @Transactional(readOnly = true)
    fun listar(usuario: UsuarioSesion): List<MedicionEntity> =
        mediciones.findAllByOrderByIdDesc()
            .filter { it.granja in usuario.granjas }

    @Transactional
    fun crear(command: MedicionCommand, usuario: UsuarioSesion): MedicionEntity {
        usuario.exigirRol("OPERARIO")
        usuario.exigirGranja(command.granja)
        val punto = puntos.findByCodigoAndGranja(command.codigoPunto, command.granja)
            ?: throw RecursoNoEncontradoException("El punto de control no existe")
        return mediciones.save(
            MedicionEntity(
                granja = punto.granja,
                galpon = punto.galpon,
                codigoPunto = punto.codigo,
                ubicacion = punto.ubicacion,
                tipoPunto = punto.tipo,
                punto = punto.nombre,
                cloro = command.cloro,
                ph = command.ph,
                temperatura = command.temperatura,
                turbidez = command.turbidez,
                fecha = command.fecha
            )
        )
    }
}
