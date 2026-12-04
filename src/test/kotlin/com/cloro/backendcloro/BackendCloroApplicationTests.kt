package com.cloro.backendcloro

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertFalse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:h2:mem:clorotest;DB_CLOSE_DELAY=-1",
        "security.jwt.secret=test-secret-for-jwt-signing-at-least-32-bytes"
    ]
)
@AutoConfigureMockMvc
class BackendCloroApplicationTests {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun publicaOpenApiConEsquemaBearerEnRutasProtegidas() {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.info.title").value("Backend Cloro API"))
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
            .andExpect(jsonPath("$.paths['/api/v1/mediciones'].get.security[0].bearerAuth").exists())
            .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").doesNotExist())

        mockMvc.perform(get("/swagger-ui/index.html"))
            .andExpect(status().isOk)
    }

    @Test
    fun autenticaYPermiteCRUDMedicionesDeLaGranjaAsignada() {
        mockMvc.perform(get("/api/v1/mediciones"))
            .andExpect(status().isUnauthorized)

        val respuestaLogin = mockMvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"correo":"operario1@demo.cloro","clave":"cloro1234"}""")
        )
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString
        val token = checkNotNull(Regex("\"token\":\"([^\"]+)\"")
            .find(respuestaLogin)
            ?.groupValues
            ?.get(1))

        mockMvc.perform(
            get("/api/v1/puntos")
                .header("Authorization", "Bearer $token")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(4))

        val firmaAlterada = token.substringAfterLast('.').let { firma ->
            if (firma.first() == 'A') "B" + firma.drop(1) else "A" + firma.drop(1)
        }
        val tokenAlterado = token.substringBeforeLast('.') + "." + firmaAlterada
        mockMvc.perform(
            get("/api/v1/puntos")
                .header("Authorization", "Bearer $tokenAlterado")
        )
            .andExpect(status().isUnauthorized)

        mockMvc.perform(
            post("/api/v1/puntos")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"granja":"Granja 1","galpon":"Galpón C","codigo":"G1-P99","ubicacion":"Bebedero","tipo":"Bebedero","nombre":"Línea nueva"}"""
                )
        )
            .andExpect(status().isForbidden)

        val supervisorToken = iniciarSesion("supervisor1@demo.cloro")
        val puntoCreado = mockMvc.perform(
            post("/api/v1/puntos")
                .header("Authorization", "Bearer $supervisorToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"granja":"Granja 1","galpon":"Galpón C","codigo":"G1-P98","ubicacion":"Bebedero norte","tipo":"Bebedero","nombre":"Línea nueva"}"""
                )
        )
            .andExpect(status().isCreated)
            .andReturn()
            .response
            .contentAsString
        val puntoId = Regex("\"id\":(\\d+)")
            .find(puntoCreado)
            ?.groupValues
            ?.get(1)
            ?: error("No se devolvió el id del punto")

        mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                "/api/v1/puntos/$puntoId"
            )
                .header("Authorization", "Bearer $supervisorToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"granja":"Granja 1","galpon":"Galpón C","codigo":"G1-P98","ubicacion":"Bebedero sur","tipo":"Bebedero","nombre":"Línea actualizada"}"""
                )
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.nombre").value("Línea actualizada"))

        mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                "/api/v1/puntos/$puntoId"
            )
                .header("Authorization", "Bearer $supervisorToken")
        )
            .andExpect(status().isNoContent)

        mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                "/api/v1/puntos/1"
            )
                .header("Authorization", "Bearer $supervisorToken")
        )
            .andExpect(status().isConflict)

        val medicionCreada = mockMvc.perform(
            post("/api/v1/mediciones")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"granja":"Granja 1","galpon":"Galpón A","codigoPunto":"G1-P01","ubicacion":"Bebedero Línea 1","tipoPunto":"Bebedero","punto":"Línea Inicial","cloro":4.2,"ph":7.1,"temperatura":20.0,"turbidez":0.5,"fecha":"01/12/2026 12:00"}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").isNumber)
            .andExpect(jsonPath("$.sincronizacionPendiente").value(false))
            .andReturn()
            .response
            .contentAsString
        val medicionId = Regex("\"id\":(\\d+)")
            .find(medicionCreada)
            ?.groupValues
            ?.get(1)
            ?: error("No se devolvió el id de la medición")

        mockMvc.perform(
            put("/api/v1/mediciones/$medicionId")
                .header("Authorization", "Bearer $supervisorToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"cloro":4.8,"ph":7.2,"temperatura":21.0,"turbidez":0.4,"fecha":"01/12/2026 12:10"}"""
                )
        )
            .andExpect(status().isForbidden)

        mockMvc.perform(
            delete("/api/v1/mediciones/$medicionId")
                .header("Authorization", "Bearer $supervisorToken")
        )
            .andExpect(status().isForbidden)

        mockMvc.perform(
            put("/api/v1/mediciones/$medicionId")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"cloro":4.8,"ph":7.2,"temperatura":21.0,"turbidez":0.4,"fecha":"01/12/2026 12:10"}"""
                )
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cloro").value(4.8))
            .andExpect(jsonPath("$.fecha").value("01/12/2026 12:10"))

        mockMvc.perform(
            delete("/api/v1/mediciones/$medicionId")
                .header("Authorization", "Bearer $token")
        )
            .andExpect(status().isNoContent)

        val medicionesRestantes = mockMvc.perform(
            get("/api/v1/mediciones")
                .header("Authorization", "Bearer $token")
        )
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString
        assertFalse(Regex("\"id\":$medicionId([,}])").containsMatchIn(medicionesRestantes))
    }

    @Test
    fun noPermiteEliminarMedicionVinculadaAAccionCorrectiva() {
        val token = iniciarSesion("operario1@demo.cloro")
        val medicionCreada = mockMvc.perform(
            post("/api/v1/mediciones")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"granja":"Granja 1","galpon":"Galpón A","codigoPunto":"G1-P01","ubicacion":"Bebedero Línea 1","tipoPunto":"Bebedero","punto":"Línea Inicial","cloro":2.5,"ph":7.1,"temperatura":20.0,"turbidez":0.5,"fecha":"01/12/2026 12:00"}"""
                )
        )
            .andExpect(status().isCreated)
            .andReturn()
            .response
            .contentAsString
        val medicionId = Regex("\"id\":(\\d+)")
            .find(medicionCreada)
            ?.groupValues
            ?.get(1)
            ?: error("No se devolvió el id de la medición")

        mockMvc.perform(
            post("/api/v1/acciones")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"medicionId":$medicionId,"descripcion":"Ajustar dosificador","responsable":"falso","fecha":"01/12/2026 12:00","fotoUri":null,"cerrada":false,"fechaCierre":null,"medicionBaseId":0,"validador":null}"""
                )
        )
            .andExpect(status().isCreated)

        mockMvc.perform(
            delete("/api/v1/mediciones/$medicionId")
                .header("Authorization", "Bearer $token")
        )
            .andExpect(status().isConflict)
    }

    @Test
    fun soloCierraUnaAccionCuandoLaLecturaMasRecienteEsNormal() {
        val operarioToken = iniciarSesion("operario1@demo.cloro")
        val respuestaAccion = mockMvc.perform(
            post("/api/v1/acciones")
                .header("Authorization", "Bearer $operarioToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"medicionId":1,"descripcion":"Ajustar dosificador","responsable":"falso","fecha":"01/12/2026 12:00","fotoUri":null,"cerrada":false,"fechaCierre":null,"medicionBaseId":0,"validador":null}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.responsable").value("operario1@demo.cloro"))
            .andReturn()
            .response
            .contentAsString
        val baseId = Regex("\"medicionBaseId\":(\\d+)")
            .find(respuestaAccion)
            ?.groupValues
            ?.get(1)
            ?.toInt()
            ?: error("No se devolvió la medición base")
        val supervisorToken = iniciarSesion("supervisor1@demo.cloro")
        mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                "/api/v1/acciones/1"
            )
                .header("Authorization", "Bearer $supervisorToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"medicionId":1,"descripcion":"Dosificador ajustado","responsable":"falso","fecha":"01/12/2026 12:15","fotoUri":null,"cerrada":false,"fechaCierre":null,"medicionBaseId":0,"validador":null}"""
                )
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.descripcion").value("Dosificador ajustado"))
            .andExpect(jsonPath("$.responsable").value("operario1@demo.cloro"))

        registrarMedicion(operarioToken, cloro = 2.5)
        val solicitudCierre =
            """{"fechaCierre":"01/12/2026 13:00","validador":"falso"}"""
        mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                "/api/v1/acciones/1/cierre"
            )
                .header("Authorization", "Bearer $supervisorToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(solicitudCierre)
        )
            .andExpect(status().isConflict)

        registrarMedicion(operarioToken, cloro = 4.2)
        mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                "/api/v1/acciones/1/cierre"
            )
                .header("Authorization", "Bearer $supervisorToken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(solicitudCierre)
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.cerrada").value(true))
            .andExpect(jsonPath("$.validador").value("supervisor1@demo.cloro"))
        check(baseId >= 1)
    }

    private fun iniciarSesion(correo: String): String {
        val response = mockMvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"correo":"$correo","clave":"cloro1234"}""")
        )
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString
        return Regex("\"token\":\"([^\"]+)\"")
            .find(response)
            ?.groupValues
            ?.get(1)
            ?: error("No se recibió token de sesión")
    }

    private fun registrarMedicion(token: String, cloro: Double) {
        mockMvc.perform(
            post("/api/v1/mediciones")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"granja":"Granja 1","galpon":"Galpón A","codigoPunto":"G1-P01","ubicacion":"Bebedero Línea 1","tipoPunto":"Bebedero","punto":"Línea Inicial","cloro":$cloro,"ph":null,"temperatura":null,"turbidez":null,"fecha":"01/12/2026 12:30"}"""
                )
        )
            .andExpect(status().isCreated)
    }
}
