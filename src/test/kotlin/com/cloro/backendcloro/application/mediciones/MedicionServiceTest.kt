package com.cloro.backendcloro.application.mediciones

import com.cloro.backendcloro.application.auth.UsuarioSesion
import com.cloro.backendcloro.application.error.AccesoDenegadoException
import com.cloro.backendcloro.application.error.ConflictoAplicacionException
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.AccionCorrectivaRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.PuntoControlRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import java.util.Optional
import kotlin.test.assertFailsWith

class MedicionServiceTest {
    @Test
    fun crearMedicionUsaLosDatosDelPuntoDeControl() {
        val mediciones = mock<MedicionRepository>()
        val puntos = mock<PuntoControlRepository>()
        val acciones = mock<AccionCorrectivaRepository>()
        val punto = PuntoControlEntity(
            granja = "Granja 1",
            galpon = "Galpón A",
            codigo = "P-01",
            ubicacion = "Bebedero",
            tipo = "Bebedero",
            nombre = "Línea 1"
        )
        Mockito.`when`(puntos.findByCodigoAndGranja("P-01", "Granja 1")).thenReturn(punto)
        Mockito.`when`(mediciones.save(Mockito.any(MedicionEntity::class.java)))
            .thenAnswer { it.getArgument<MedicionEntity>(0) }

        val resultado = MedicionService(mediciones, puntos, acciones).crear(
            MedicionCommand("Granja 1", "P-01", 4.0, 7.1, 20.0, 0.5, "01/12/2026 12:00"),
            operario()
        )

        assertEquals("Granja 1", resultado.granja)
        assertEquals("Galpón A", resultado.galpon)
        assertEquals("P-01", resultado.codigoPunto)
        assertEquals("Línea 1", resultado.punto)
        assertEquals(4.0, resultado.cloro)
    }

    @Test
    fun crearMedicionRechazaGranjaFueraDeLaAsignacionAntesDeConsultarPuntos() {
        val mediciones = mock<MedicionRepository>()
        val puntos = mock<PuntoControlRepository>()
        val acciones = mock<AccionCorrectivaRepository>()

        assertFailsWith<AccesoDenegadoException> {
            MedicionService(mediciones, puntos, acciones).crear(
                MedicionCommand("Granja 2", "P-01", 4.0, null, null, null, "hoy"),
                operario()
            )
        }

        verifyNoInteractions(puntos, mediciones, acciones)
    }

    @Test
    fun eliminarMedicionVinculadaAAccionProduceConflictoYNoLaBorra() {
        val mediciones = mock<MedicionRepository>()
        val puntos = mock<PuntoControlRepository>()
        val acciones = mock<AccionCorrectivaRepository>()
        val medicion = MedicionEntity(id = 9, granja = "Granja 1")
        Mockito.`when`(mediciones.findById(9)).thenReturn(Optional.of(medicion))
        Mockito.`when`(acciones.existsById(9)).thenReturn(true)

        assertFailsWith<ConflictoAplicacionException> {
            MedicionService(mediciones, puntos, acciones).eliminar(9, operario())
        }

        verify(mediciones, never()).delete(medicion)
    }

    private fun operario() = UsuarioSesion(
        correo = "operario@demo.cloro",
        rol = "OPERARIO",
        granjas = setOf("Granja 1")
    )

    private inline fun <reified T : Any> mock(): T = Mockito.mock(T::class.java)
}
