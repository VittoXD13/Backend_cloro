package com.cloro.backendcloro.application.puntos

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.PuntoControlRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import java.util.Optional
import kotlin.test.assertFailsWith

class PuntoControlServiceTest {
    @Test
    fun listarPuntosSoloIncluyeGranjasAsignadas() {
        val puntos = mock<PuntoControlRepository>()
        val mediciones = mock<MedicionRepository>()
        val asignado = PuntoControlEntity(id = 1, granja = "Granja 1")
        val noAsignado = PuntoControlEntity(id = 2, granja = "Granja 2")
        Mockito.`when`(puntos.findAllByOrderByGranjaAscGalponAscCodigoAsc())
            .thenReturn(listOf(asignado, noAsignado))

        val resultado = PuntoControlService(puntos, mediciones).listar(operario())

        assertEquals(listOf(asignado), resultado)
    }

    @Test
    fun eliminarPuntoConMedicionesProduceConflictoYNoLoBorra() {
        val puntos = mock<PuntoControlRepository>()
        val mediciones = mock<MedicionRepository>()
        val punto = PuntoControlEntity(id = 3, granja = "Granja 1", codigo = "P-03")
        Mockito.`when`(puntos.findById(3)).thenReturn(Optional.of(punto))
        Mockito.`when`(mediciones.existsByCodigoPuntoAndGranja("P-03", "Granja 1"))
            .thenReturn(true)

        assertFailsWith<ConflictoAplicacionException> {
            PuntoControlService(puntos, mediciones).eliminar(3, supervisor())
        }

        verify(puntos, never()).delete(punto)
    }

    private fun operario() = UsuarioSesion(
        correo = "operario@demo.cloro",
        rol = "OPERARIO",
        granjas = setOf("Granja 1")
    )

    private fun supervisor() = UsuarioSesion(
        correo = "supervisor@demo.cloro",
        rol = "SUPERVISOR",
        granjas = setOf("Granja 1")
    )

    private inline fun <reified T : Any> mock(): T = Mockito.mock(T::class.java)
}
