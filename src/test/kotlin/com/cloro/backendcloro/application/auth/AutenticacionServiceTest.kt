package com.cloro.backendcloro.application.auth

import com.cloro.backendcloro.application.error.SesionInvalidaException
import com.cloro.backendcloro.infrastructure.persistence.entity.UsuarioEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.UsuarioRepository
import com.cloro.backendcloro.infrastructure.security.JwtTokenService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.security.crypto.password.PasswordEncoder
import kotlin.test.assertFailsWith

class AutenticacionServiceTest {
    @Test
    fun iniciarSesionNormalizaElCorreoYConstruyeSesionConGranjasAsignadas() {
        val usuarios = mock<UsuarioRepository>()
        val encoder = mock<PasswordEncoder>()
        val tokens = mock<JwtTokenService>()
        val usuario = UsuarioEntity(
            correo = "operario@demo.cloro",
            claveHash = "hash",
            rol = "OPERARIO",
            granjasCsv = "Granja 1,Granja 2"
        )
        Mockito.`when`(usuarios.findByCorreoIgnoreCase("operario@demo.cloro")).thenReturn(usuario)
        Mockito.`when`(encoder.matches("secreto", "hash")).thenReturn(true)
        Mockito.`when`(
            tokens.crear(
                UsuarioSesion(
                    correo = "operario@demo.cloro",
                    rol = "OPERARIO",
                    granjas = setOf("Granja 1", "Granja 2")
                )
            )
        ).thenReturn("jwt")

        val sesion = AutenticacionService(usuarios, encoder, tokens)
            .iniciarSesion(" operario@demo.cloro ", "secreto")

        assertEquals("jwt", sesion.token)
        assertEquals("operario@demo.cloro", sesion.correo)
        assertEquals("OPERARIO", sesion.rol)
        assertEquals(setOf("Granja 1", "Granja 2"), sesion.granjas)
    }

    @Test
    fun iniciarSesionRechazaClaveIncorrectaSinCrearToken() {
        val usuarios = mock<UsuarioRepository>()
        val encoder = mock<PasswordEncoder>()
        val tokens = mock<JwtTokenService>()
        val usuario = UsuarioEntity(correo = "operario@demo.cloro", claveHash = "hash")
        Mockito.`when`(usuarios.findByCorreoIgnoreCase("operario@demo.cloro")).thenReturn(usuario)
        Mockito.`when`(encoder.matches("incorrecta", "hash")).thenReturn(false)

        assertFailsWith<SesionInvalidaException> {
            AutenticacionService(usuarios, encoder, tokens)
                .iniciarSesion("operario@demo.cloro", "incorrecta")
        }

        verifyNoInteractions(tokens)
    }

    @Test
    fun iniciarSesionRechazaCorreoInexistenteSinValidarClave() {
        val usuarios = mock<UsuarioRepository>()
        val encoder = mock<PasswordEncoder>()
        val tokens = mock<JwtTokenService>()
        Mockito.`when`(usuarios.findByCorreoIgnoreCase("nadie@demo.cloro")).thenReturn(null)

        assertFailsWith<SesionInvalidaException> {
            AutenticacionService(usuarios, encoder, tokens)
                .iniciarSesion("nadie@demo.cloro", "secreto")
        }

        verifyNoInteractions(encoder, tokens)
    }

    private inline fun <reified T : Any> mock(): T = Mockito.mock(T::class.java)
}
