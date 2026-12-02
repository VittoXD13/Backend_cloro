package com.cloro.backendcloro.application.mediciones

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.application.error.RecursoNoEncontradoException
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.AccionCorrectivaRepository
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

data class ActualizarMedicionCommand(
    val cloro: Double,
    val ph: Double?,
    val temperatura: Double?,
    val turbidez: Double?,
    val fecha: String
)

@Service
class MedicionService(
    private val mediciones: MedicionRepository,
    private val puntos: PuntoControlRepository,
    private val acciones: AccionCorrectivaRepository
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

    @Transactional
    fun actualizar(
        id: Int,
        command: ActualizarMedicionCommand,
        usuario: UsuarioSesion
    ): MedicionEntity {
        usuario.exigirRol("OPERARIO")
        val medicion = obtenerMedicion(id)
        usuario.exigirGranja(medicion.granja)
        medicion.cloro = command.cloro
        medicion.ph = command.ph
        medicion.temperatura = command.temperatura
        medicion.turbidez = command.turbidez
        medicion.fecha = command.fecha
        return mediciones.save(medicion)
    }

    @Transactional
    fun eliminar(id: Int, usuario: UsuarioSesion) {
        usuario.exigirRol("OPERARIO")
        val medicion = obtenerMedicion(id)
        usuario.exigirGranja(medicion.granja)
        if (acciones.existsById(id) || acciones.existsByMedicionBaseId(id)) {
            throw ConflictoAplicacionException(
                "No se puede eliminar una medición vinculada a una acción correctiva"
            )
        }
        mediciones.delete(medicion)
    }

    private fun obtenerMedicion(id: Int): MedicionEntity =
        mediciones.findById(id).orElseThrow {
            RecursoNoEncontradoException("La medición no existe")
        }
}
