package com.cloro.backendcloro.application.acciones

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.AccesoDenegadoException
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.application.error.RecursoNoEncontradoException
import com.cloro.backendcloro.infrastructure.persistence.entity.AccionCorrectivaEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.AccionCorrectivaRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class AccionCorrectivaCommand(
    val descripcion: String,
    val fecha: String,
    val fotoUri: String?
)

data class CierreAccionCommand(val fechaCierre: String)

@Service
class AccionCorrectivaService(
    private val acciones: AccionCorrectivaRepository,
    private val mediciones: MedicionRepository
) {
    @Transactional(readOnly = true)
    fun listar(usuario: UsuarioSesion): List<AccionCorrectivaEntity> {
        val granjas = usuario.granjas
        val medicionesPorId = mediciones.findAll().associateBy { it.id }
        return acciones.findAllByOrderByFechaDesc()
            .filter { medicionesPorId[it.medicionId]?.granja in granjas }
    }

    @Transactional
    fun crear(command: AccionCorrectivaCommand, medicionId: Int, usuario: UsuarioSesion): AccionCorrectivaEntity {
        usuario.exigirRol("OPERARIO", "SUPERVISOR")
        val medicion = mediciones.findById(medicionId).orElseThrow {
            RecursoNoEncontradoException("La medición no existe")
        }
        usuario.exigirGranja(medicion.granja)
        if (acciones.existsById(medicionId)) {
            throw ConflictoAplicacionException("La medición ya tiene una acción")
        }
        val medicionBase = mediciones.findAllByGranjaAndCodigoPuntoAndIdGreaterThan(
            medicion.granja,
            medicion.codigoPunto,
            0
        ).maxByOrNull { it.id ?: 0 }
        return acciones.save(
            AccionCorrectivaEntity(
                medicionId = medicionId,
                descripcion = command.descripcion,
                responsable = usuario.correo,
                fecha = command.fecha,
                fotoUri = command.fotoUri,
                cerrada = false,
                fechaCierre = null,
                medicionBaseId = medicionBase?.id ?: medicion.id ?: medicionId,
                validador = null
            )
        )
    }

    @Transactional
    fun actualizar(
        medicionId: Int,
        command: AccionCorrectivaCommand,
        usuario: UsuarioSesion
    ): AccionCorrectivaEntity {
        usuario.exigirRol("OPERARIO", "SUPERVISOR")
        val accion = obtenerAccion(medicionId)
        val medicion = obtenerMedicion(medicionId)
        usuario.exigirGranja(medicion.granja)
        exigirAccionEditable(accion, usuario)
        accion.descripcion = command.descripcion
        accion.fecha = command.fecha
        accion.fotoUri = command.fotoUri
        return acciones.save(accion)
    }

    @Transactional
    fun eliminar(medicionId: Int, usuario: UsuarioSesion) {
        usuario.exigirRol("OPERARIO", "SUPERVISOR")
        val accion = obtenerAccion(medicionId)
        val medicion = obtenerMedicion(medicionId)
        usuario.exigirGranja(medicion.granja)
        exigirAccionEditable(accion, usuario)
        acciones.delete(accion)
    }

    @Transactional
    fun cerrar(
        medicionId: Int,
        command: CierreAccionCommand,
        usuario: UsuarioSesion
    ): AccionCorrectivaEntity {
        usuario.exigirRol("SUPERVISOR")
        val accion = obtenerAccion(medicionId)
        val medicionBase = obtenerMedicion(medicionId)
        usuario.exigirGranja(medicionBase.granja)
        if (accion.cerrada) {
            throw ConflictoAplicacionException("La acción ya está cerrada")
        }
        val lecturaMasReciente = mediciones.findAllByGranjaAndCodigoPuntoAndIdGreaterThan(
            medicionBase.granja,
            medicionBase.codigoPunto,
            accion.medicionBaseId
        ).maxByOrNull { it.id ?: 0 }
        if (lecturaMasReciente?.cloro?.let { it in 3.0..5.0 } != true) {
            throw ConflictoAplicacionException(
                "Se necesita una medición normal posterior a la acción correctiva"
            )
        }
        accion.cerrada = true
        accion.fechaCierre = command.fechaCierre
        accion.validador = usuario.correo
        return acciones.save(accion)
    }

    private fun obtenerAccion(medicionId: Int): AccionCorrectivaEntity =
        acciones.findById(medicionId).orElseThrow {
            RecursoNoEncontradoException("La acción correctiva no existe")
        }

    private fun obtenerMedicion(medicionId: Int) =
        mediciones.findById(medicionId).orElseThrow {
            RecursoNoEncontradoException("La medición no existe")
        }

    private fun exigirAccionEditable(accion: AccionCorrectivaEntity, usuario: UsuarioSesion) {
        if (accion.cerrada || (usuario.rol != "SUPERVISOR" && accion.responsable != usuario.correo)) {
            throw AccesoDenegadoException("No se puede editar esta acción")
        }
    }
}
