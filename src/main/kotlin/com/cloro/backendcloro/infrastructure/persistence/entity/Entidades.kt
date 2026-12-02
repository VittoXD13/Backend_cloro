package com.cloro.backendcloro.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "usuarios")
class UsuarioEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int? = null,
    @Column(unique = true, nullable = false)
    var correo: String = "",
    @Column(nullable = false)
    var claveHash: String = "",
    @Column(nullable = false)
    var rol: String = "",
    @Column(nullable = false, length = 500)
    var granjasCsv: String = ""
)

@Entity
@Table(name = "puntos_control")
class PuntoControlEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int? = null,
    @Column(nullable = false)
    var granja: String = "",
    @Column(nullable = false)
    var galpon: String = "",
    @Column(unique = true, nullable = false)
    var codigo: String = "",
    @Column(nullable = false)
    var ubicacion: String = "",
    @Column(nullable = false)
    var tipo: String = "",
    @Column(nullable = false)
    var nombre: String = ""
)

@Entity
@Table(name = "mediciones")
class MedicionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int? = null,
    @Column(nullable = false)
    var granja: String = "",
    @Column(nullable = false)
    var galpon: String = "",
    @Column(nullable = false)
    var codigoPunto: String = "",
    @Column(nullable = false)
    var ubicacion: String = "",
    @Column(nullable = false)
    var tipoPunto: String = "",
    @Column(nullable = false)
    var punto: String = "",
    @Column(nullable = false)
    var cloro: Double = 0.0,
    var ph: Double? = null,
    var temperatura: Double? = null,
    var turbidez: Double? = null,
    @Column(nullable = false)
    var fecha: String = ""
)

@Entity
@Table(name = "acciones_correctivas")
class AccionCorrectivaEntity(
    @Id
    var medicionId: Int = 0,
    @Column(nullable = false, length = 2000)
    var descripcion: String = "",
    @Column(nullable = false)
    var responsable: String = "",
    @Column(nullable = false)
    var fecha: String = "",
    var fotoUri: String? = null,
    @Column(nullable = false)
    var cerrada: Boolean = false,
    var fechaCierre: String? = null,
    @Column(nullable = false)
    var medicionBaseId: Int = 0,
    var validador: String? = null
)
