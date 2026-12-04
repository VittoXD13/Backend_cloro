package com.cloro.backendcloro.application.acciones

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.infrastructure.persistence.entity.AccionCorrectivaEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.AccionCorrectivaRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import java.util.Optional
import kotlin.test.assertFailsWith

class AccionCorrectivaServiceTest {
    @Test
    fun cerrarAccionAceptaLaLecturaPosteriorNormalMasReciente() {
        val acciones = mock<AccionCorrectivaRepository>()
        val mediciones = mock<MedicionRepository>()
        val accion = AccionCorrectivaEntity(medicionId = 9, medicionBaseId = 10)
        val base = MedicionEntity(id = 9, granja = "Granja 1", codigoPunto = "P-01")
        val lecturas = listOf(
            MedicionEntity(id = 11, granja = "Granja 1", codigoPunto = "P-01", cloro = 2.0),
            MedicionEntity(id = 12, granja = "Granja 1", codigoPunto = "P-01", cloro = 3.0)
        )
        Mockito.`when`(acciones.findById(9)).thenReturn(Optional.of(accion))
        Mockito.`when`(mediciones.findById(9)).thenReturn(Optional.of(base))
        Mockito.`when`(
            mediciones.findAllByGranjaAndCodigoPuntoAndIdGreaterThan("Granja 1", "P-01", 10)
        ).thenReturn(lecturas)
        Mockito.`when`(acciones.save(accion)).thenReturn(accion)

        val resultado = AccionCorrectivaService(acciones, mediciones).cerrar(
            9,
            CierreAccionCommand("01/12/2026 13:00"),
            supervisor()
        )

        assertTrue(resultado.cerrada)
        assertEquals("supervisor@demo.cloro", resultado.validador)
        assertEquals("01/12/2026 13:00", resultado.fechaCierre)
        verify(acciones).save(accion)
    }

    @Test
    fun cerrarAccionRechazaSiLaLecturaMasRecienteEstaFueraDelRangoNormal() {
        val acciones = mock<AccionCorrectivaRepository>()
        val mediciones = mock<MedicionRepository>()
        val accion = AccionCorrectivaEntity(medicionId = 9, medicionBaseId = 10)
        val base = MedicionEntity(id = 9, granja = "Granja 1", codigoPunto = "P-01")
        Mockito.`when`(acciones.findById(9)).thenReturn(Optional.of(accion))
        Mockito.`when`(mediciones.findById(9)).thenReturn(Optional.of(base))
        Mockito.`when`(
            mediciones.findAllByGranjaAndCodigoPuntoAndIdGreaterThan("Granja 1", "P-01", 10)
        ).thenReturn(
            listOf(
                MedicionEntity(id = 11, cloro = 4.0),
                MedicionEntity(id = 12, cloro = 5.1)
            )
        )

        assertFailsWith<ConflictoAplicacionException> {
            AccionCorrectivaService(acciones, mediciones).cerrar(
                9,
                CierreAccionCommand("01/12/2026 13:00"),
                supervisor()
            )
        }

        assertFalse(accion.cerrada)
        verify(acciones, never()).save(accion)
    }

    private fun supervisor() = UsuarioSesion(
        correo = "supervisor@demo.cloro",
        rol = "SUPERVISOR",
        granjas = setOf("Granja 1")
    )

    private inline fun <reified T : Any> mock(): T = Mockito.mock(T::class.java)
}
