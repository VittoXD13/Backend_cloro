package com.cloro.backendcloro.infrastructure.persistence.seed

import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.UsuarioEntity
import com.cloro.backendcloro.infrastructure.persistence.repository.MedicionRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.PuntoControlRepository
import com.cloro.backendcloro.infrastructure.persistence.repository.UsuarioRepository
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.password.PasswordEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Configuration
class InicializadorDatos {
    @Bean
    fun cargarDatos(
        usuarios: UsuarioRepository,
        puntos: PuntoControlRepository,
        mediciones: MedicionRepository,
        passwordEncoder: PasswordEncoder
    ) = CommandLineRunner {
        if (usuarios.count() == 0L) {
            repeat(5) { indice ->
                val granja = "Granja ${(indice % 3) + 1}"
                listOf("OPERARIO" to "operario", "SUPERVISOR" to "supervisor")
                    .forEach { (rol, prefijo) ->
                        crearUsuario(
                            usuarios,
                            passwordEncoder,
                            "$prefijo${indice + 1}@demo.cloro",
                            rol,
                            setOf(granja)
                        )
                    }
                crearUsuario(
                    usuarios,
                    passwordEncoder,
                    "jefatura${indice + 1}@demo.cloro",
                    "JEFATURA",
                    setOf("Granja 1", "Granja 2", "Granja 3")
                )
            }
        }
        if (puntos.count() == 0L) {
            (1..3).forEach { granja ->
                (1..4).forEach { numero ->
                    puntos.save(
                        PuntoControlEntity(
                            granja = "Granja $granja",
                            galpon = "Galpón ${'A' + (numero - 1) / 2}",
                            codigo = "G$granja-P${numero.toString().padStart(2, '0')}",
                            ubicacion = "Bebedero Línea $numero",
                            tipo = "Bebedero",
                            nombre = "Línea ${if (numero % 2 == 0) "Final" else "Inicial"}"
                        )
                    )
                }
            }
        }
        if (mediciones.count() == 0L) {
            val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            puntos.findAll().forEachIndexed { index, punto ->
                mediciones.save(
                    MedicionEntity(
                        granja = punto.granja,
                        galpon = punto.galpon,
                        codigoPunto = punto.codigo,
                        ubicacion = punto.ubicacion,
                        tipoPunto = punto.tipo,
                        punto = punto.nombre,
                        cloro = if (index % 7 == 0) 2.5 else 4.0,
                        fecha = fecha
                    )
                )
            }
        }
    }

    private fun crearUsuario(
        usuarios: UsuarioRepository,
        passwordEncoder: PasswordEncoder,
        correo: String,
        rol: String,
        granjas: Set<String>
    ) {
        usuarios.save(
            UsuarioEntity(
                correo = correo,
                claveHash = requireNotNull(passwordEncoder.encode("cloro1234")),
                rol = rol,
                granjasCsv = granjas.joinToString(",")
            )
        )
    }
}
