package com.cloro.backendcloro.api

import com.cloro.backendcloro.data.AccionCorrectivaEntity
import com.cloro.backendcloro.data.AccionCorrectivaRepository
import com.cloro.backendcloro.data.MedicionEntity
import com.cloro.backendcloro.data.MedicionRepository
import com.cloro.backendcloro.data.PuntoControlEntity
import com.cloro.backendcloro.data.PuntoControlRepository
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/v1")
class ApiController(
    private val autenticacion: AutenticacionService,
    private val puntos: PuntoControlRepository,
    private val mediciones: MedicionRepository,
    private val acciones: AccionCorrectivaRepository
) {
    @GetMapping("/health")
    fun health() = mapOf("status" to "ok")

    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody request: InicioSesionRequest) =
        autenticacion.iniciarSesion(request.correo, request.clave)

    @GetMapping("/puntos")
    fun listarPuntos(request: HttpServletRequest): List<PuntoControlResponse> {
        val usuario = request.usuario()
        return puntos.findAllByOrderByGranjaAscGalponAscCodigoAsc()
            .filter { it.granja in usuario.granjas }
            .map { it.toResponse() }
    }

    @PostMapping("/puntos")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    fun crearPunto(
        @Valid @RequestBody requestBody: PuntoControlRequest,
        request: HttpServletRequest
    ): PuntoControlResponse {
        val usuario = request.usuario()
        usuario.exigirRol("SUPERVISOR")
        usuario.exigirGranja(requestBody.granja)
        if (puntos.existsByCodigo(requestBody.codigo)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "El código del punto ya existe")
        }
        return puntos.save(
            PuntoControlEntity(
                granja = requestBody.granja,
                galpon = requestBody.galpon,
                codigo = requestBody.codigo,
                ubicacion = requestBody.ubicacion,
                tipo = requestBody.tipo,
                nombre = requestBody.nombre
            )
        ).toResponse()
    }

    @PutMapping("/puntos/{id}")
    fun actualizarPunto(
        @PathVariable id: Int,
        @Valid @RequestBody body: PuntoControlRequest,
        request: HttpServletRequest
    ): PuntoControlResponse {
        val usuario = request.usuario()
        usuario.exigirRol("SUPERVISOR")
        usuario.exigirGranja(body.granja)
        val punto = puntos.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "El punto de control no existe")
        }
        usuario.exigirGranja(punto.granja)
        if (body.codigo != punto.codigo && puntos.existsByCodigo(body.codigo)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "El código del punto ya existe")
        }
        punto.granja = body.granja
        punto.galpon = body.galpon
        punto.codigo = body.codigo
        punto.ubicacion = body.ubicacion
        punto.tipo = body.tipo
        punto.nombre = body.nombre
        return puntos.save(punto).toResponse()
    }

    @DeleteMapping("/puntos/{id}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    fun eliminarPunto(@PathVariable id: Int, request: HttpServletRequest) {
        val usuario = request.usuario()
        usuario.exigirRol("SUPERVISOR")
        val punto = puntos.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "El punto de control no existe")
        }
        usuario.exigirGranja(punto.granja)
        if (mediciones.existsByCodigoPuntoAndGranja(punto.codigo, punto.granja)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "No se puede eliminar un punto que ya tiene mediciones"
            )
        }
        puntos.delete(punto)
    }

    @GetMapping("/mediciones")
    fun listarMediciones(request: HttpServletRequest): List<MedicionResponse> {
        val granjas = request.usuario().granjas
        return mediciones.findAllByOrderByIdDesc()
            .filter { it.granja in granjas }
            .map { it.toResponse() }
    }

    @PostMapping("/mediciones")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    fun crearMedicion(
        @Valid @RequestBody body: MedicionRequest,
        request: HttpServletRequest
    ): MedicionResponse {
        val usuario = request.usuario()
        usuario.exigirRol("OPERARIO")
        usuario.exigirGranja(body.granja)
        val punto = puntos.findByCodigoAndGranja(body.codigoPunto, body.granja)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "El punto de control no existe")
        return mediciones.save(
            MedicionEntity(
                granja = punto.granja,
                galpon = punto.galpon,
                codigoPunto = punto.codigo,
                ubicacion = punto.ubicacion,
                tipoPunto = punto.tipo,
                punto = punto.nombre,
                cloro = body.cloro,
                ph = body.ph,
                temperatura = body.temperatura,
                turbidez = body.turbidez,
                fecha = body.fecha
            )
        ).toResponse()
    }

    @GetMapping("/acciones")
    fun listarAcciones(request: HttpServletRequest): List<AccionCorrectivaResponse> {
        val granjas = request.usuario().granjas
        val medicionesPorId = mediciones.findAll().associateBy { it.id }
        return acciones.findAllByOrderByFechaDesc()
            .filter { medicionesPorId[it.medicionId]?.granja in granjas }
            .map { it.toResponse() }
    }

    @PostMapping("/acciones")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    fun crearAccion(
        @Valid @RequestBody body: AccionCorrectivaRequest,
        request: HttpServletRequest
    ): AccionCorrectivaResponse {
        val usuario = request.usuario()
        usuario.exigirRol("OPERARIO", "SUPERVISOR")
        val medicion = mediciones.findById(body.medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La medición no existe")
        }
        usuario.exigirGranja(medicion.granja)
        if (acciones.existsById(body.medicionId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "La medición ya tiene una acción")
        }
        val medicionBase = mediciones.findAllByGranjaAndCodigoPuntoAndIdGreaterThan(
            medicion.granja,
            medicion.codigoPunto,
            0
        ).maxByOrNull { it.id ?: 0 }
        return acciones.save(
            AccionCorrectivaEntity(
                medicionId = body.medicionId,
                descripcion = body.descripcion,
                responsable = usuario.correo,
                fecha = body.fecha,
                fotoUri = body.fotoUri,
                cerrada = false,
                fechaCierre = null,
                medicionBaseId = medicionBase?.id ?: medicion.id ?: body.medicionBaseId,
                validador = null
            )
        ).toResponse()
    }

    @PutMapping("/acciones/{medicionId}")
    fun actualizarAccion(
        @PathVariable medicionId: Int,
        @Valid @RequestBody body: AccionCorrectivaRequest,
        request: HttpServletRequest
    ): AccionCorrectivaResponse {
        val usuario = request.usuario()
        usuario.exigirRol("OPERARIO", "SUPERVISOR")
        val accion = acciones.findById(medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La acción correctiva no existe")
        }
        val medicion = mediciones.findById(medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La medición no existe")
        }
        usuario.exigirGranja(medicion.granja)
        if (accion.cerrada || (usuario.rol != "SUPERVISOR" && accion.responsable != usuario.correo)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "No se puede editar esta acción")
        }
        accion.descripcion = body.descripcion
        accion.fecha = body.fecha
        accion.fotoUri = body.fotoUri
        return acciones.save(accion).toResponse()
    }

    @DeleteMapping("/acciones/{medicionId}")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    fun eliminarAccion(@PathVariable medicionId: Int, request: HttpServletRequest) {
        val usuario = request.usuario()
        usuario.exigirRol("OPERARIO", "SUPERVISOR")
        val accion = acciones.findById(medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La acción correctiva no existe")
        }
        val medicion = mediciones.findById(medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La medición no existe")
        }
        usuario.exigirGranja(medicion.granja)
        if (accion.cerrada || (usuario.rol != "SUPERVISOR" && accion.responsable != usuario.correo)) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "No se puede eliminar esta acción")
        }
        acciones.delete(accion)
    }

    @PatchMapping("/acciones/{medicionId}/cierre")
    fun cerrarAccion(
        @PathVariable medicionId: Int,
        @Valid @RequestBody body: CierreAccionRequest,
        request: HttpServletRequest
    ): AccionCorrectivaResponse {
        val usuario = request.usuario()
        usuario.exigirRol("SUPERVISOR")
        val accion = acciones.findById(medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La acción correctiva no existe")
        }
        val medicionBase = mediciones.findById(medicionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "La medición no existe")
        }
        usuario.exigirGranja(medicionBase.granja)
        if (accion.cerrada) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "La acción ya está cerrada")
        }
        val lecturaMasReciente = mediciones.findAllByGranjaAndCodigoPuntoAndIdGreaterThan(
            medicionBase.granja,
            medicionBase.codigoPunto,
            accion.medicionBaseId
        ).maxByOrNull { it.id ?: 0 }
        if (lecturaMasReciente?.cloro?.let { it in 3.0..5.0 } != true) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Se necesita una medición normal posterior a la acción correctiva"
            )
        }
        accion.cerrada = true
        accion.fechaCierre = body.fechaCierre
        accion.validador = usuario.correo
        return acciones.save(accion).toResponse()
    }
}

private fun HttpServletRequest.usuario(): UsuarioSesion =
    getAttribute(AutenticacionService.ATRIBUTO_USUARIO) as? UsuarioSesion
        ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Se requiere iniciar sesión")

private fun UsuarioSesion.exigirRol(vararg roles: String) {
    if (rol !in roles) throw ResponseStatusException(HttpStatus.FORBIDDEN, "Rol sin permiso")
}

private fun UsuarioSesion.exigirGranja(granja: String) {
    if (granja !in granjas) {
        throw ResponseStatusException(HttpStatus.FORBIDDEN, "Granja fuera de la asignación del usuario")
    }
}

private fun PuntoControlEntity.toResponse() = PuntoControlResponse(
    id = requireNotNull(id),
    granja = granja,
    galpon = galpon,
    codigo = codigo,
    ubicacion = ubicacion,
    tipo = tipo,
    nombre = nombre
)

private fun MedicionEntity.toResponse() = MedicionResponse(
    id = requireNotNull(id),
    granja = granja,
    galpon = galpon,
    codigoPunto = codigoPunto,
    ubicacion = ubicacion,
    tipoPunto = tipoPunto,
    punto = punto,
    cloro = cloro,
    ph = ph,
    temperatura = temperatura,
    turbidez = turbidez,
    fecha = fecha
)

private fun AccionCorrectivaEntity.toResponse() = AccionCorrectivaResponse(
    medicionId = medicionId,
    descripcion = descripcion,
    responsable = responsable,
    fecha = fecha,
    fotoUri = fotoUri,
    cerrada = cerrada,
    fechaCierre = fechaCierre,
    medicionBaseId = medicionBaseId,
    validador = validador
)
