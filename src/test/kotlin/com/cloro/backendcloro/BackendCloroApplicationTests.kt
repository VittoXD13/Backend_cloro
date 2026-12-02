package com.cloro.backendcloro

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@SpringBootTest(properties = ["spring.datasource.url=jdbc:h2:mem:clorotest;DB_CLOSE_DELAY=-1"])
@AutoConfigureMockMvc
class BackendCloroApplicationTests {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun autenticaYPermiteLeerYCrearMedicionesDeLaGranjaAsignada() {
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

        mockMvc.perform(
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
