package com.cloro.backendcloro.infrastructure.persistence.repository

import com.cloro.backendcloro.infrastructure.persistence.entity.AccionCorrectivaEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.MedicionEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.PuntoControlEntity
import com.cloro.backendcloro.infrastructure.persistence.entity.UsuarioEntity

import org.springframework.data.jpa.repository.JpaRepository

interface UsuarioRepository : JpaRepository<UsuarioEntity, Int> {
    fun findByCorreoIgnoreCase(correo: String): UsuarioEntity?
}

interface PuntoControlRepository : JpaRepository<PuntoControlEntity, Int> {
    fun existsByCodigo(codigo: String): Boolean
    fun existsByCodigoAndGranja(codigo: String, granja: String): Boolean
    fun findByCodigoAndGranja(codigo: String, granja: String): PuntoControlEntity?
    fun findAllByOrderByGranjaAscGalponAscCodigoAsc(): List<PuntoControlEntity>
}

interface MedicionRepository : JpaRepository<MedicionEntity, Int> {
    fun existsByCodigoPuntoAndGranja(codigoPunto: String, granja: String): Boolean
    fun findAllByOrderByIdDesc(): List<MedicionEntity>
    fun findAllByGranjaAndCodigoPuntoAndIdGreaterThan(
        granja: String,
        codigoPunto: String,
        id: Int
    ): List<MedicionEntity>
}

interface AccionCorrectivaRepository : JpaRepository<AccionCorrectivaEntity, Int> {
    fun findAllByOrderByFechaDesc(): List<AccionCorrectivaEntity>
    fun existsByMedicionBaseId(medicionBaseId: Int): Boolean
}
