package com.cloro.backendcloro.application.puntos

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.application.error.RecursoNoEncontradoException
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.PuntoControlRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class PuntoControlCommand(
    val granja: String,
    val galpon: String,
    val codigo: String,
    val ubicacion: String,
    val tipo: String,
    val nombre: String
)

@Service
class PuntoControlService(
    private val puntos: PuntoControlRepository,
    private val mediciones: MedicionRepository
) {
    @Transactional(readOnly = true)
    fun listar(usuario: UsuarioSesion): List<PuntoControlEntity> =
        puntos.findAllByOrderByGranjaAscGalponAscCodigoAsc()
            .filter { it.granja in usuario.granjas }

    @Transactional
    fun crear(command: PuntoControlCommand, usuario: UsuarioSesion): PuntoControlEntity {
        usuario.exigirRol("SUPERVISOR")
        usuario.exigirGranja(command.granja)
        if (puntos.existsByCodigo(command.codigo)) {
            throw ConflictoAplicacionException("El código del punto ya existe")
        }
        return puntos.save(
            PuntoControlEntity(
                granja = command.granja,
                galpon = command.galpon,
                codigo = command.codigo,
                ubicacion = command.ubicacion,
                tipo = command.tipo,
                nombre = command.nombre
            )
        )
    }

    @Transactional
    fun actualizar(id: Int, command: PuntoControlCommand, usuario: UsuarioSesion): PuntoControlEntity {
        usuario.exigirRol("SUPERVISOR")
        usuario.exigirGranja(command.granja)
        val punto = puntos.findById(id).orElseThrow {
            RecursoNoEncontradoException("El punto de control no existe")
        }
        usuario.exigirGranja(punto.granja)
        if (command.codigo != punto.codigo && puntos.existsByCodigo(command.codigo)) {
            throw ConflictoAplicacionException("El código del punto ya existe")
        }
        punto.granja = command.granja
        punto.galpon = command.galpon
        punto.codigo = command.codigo
        punto.ubicacion = command.ubicacion
        punto.tipo = command.tipo
        punto.nombre = command.nombre
        return puntos.save(punto)
    }

    @Transactional
    fun eliminar(id: Int, usuario: UsuarioSesion) {
        usuario.exigirRol("SUPERVISOR")
        val punto = puntos.findById(id).orElseThrow {
            RecursoNoEncontradoException("El punto de control no existe")
        }
        usuario.exigirGranja(punto.granja)
        if (mediciones.existsByCodigoPuntoAndGranja(punto.codigo, punto.granja)) {
            throw ConflictoAplicacionException(
                "No se puede eliminar un punto que ya tiene mediciones"
            )
        }
        puntos.delete(punto)
    }
}
