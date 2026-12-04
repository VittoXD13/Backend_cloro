package com.cloro.backendcloro.infrastructure.security

import com.cloro.backendcloro.application.auth.UsuarioSesion
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Component
class JwtTokenService(
    @Value("\${security.jwt.secret:}") secret: String,
    @Value("\${security.jwt.expiration-seconds:3600}") private val expirationSeconds: Long,
    private val objectMapper: ObjectMapper
) {
    private val secretBytes = secret.toByteArray(UTF_8)

    init {
        require(secretBytes.size >= MIN_SECRET_BYTES) {
            "JWT_SECRET debe contener al menos $MIN_SECRET_BYTES bytes"
        }
        require(expirationSeconds in 1..MAX_EXPIRATION_SECONDS) {
            "security.jwt.expiration-seconds debe estar entre 1 y $MAX_EXPIRATION_SECONDS"
        }
    }

    fun crear(usuario: UsuarioSesion): String {
        val issuedAt = System.currentTimeMillis() / 1000
        val header = codificarJson(mapOf("alg" to ALGORITHM, "typ" to "JWT"))
        val payload = codificarJson(
            mapOf(
                "iss" to ISSUER,
                "sub" to usuario.correo,
                "rol" to usuario.rol,
                "granjas" to usuario.granjas,
                "iat" to issuedAt,
                "exp" to issuedAt + expirationSeconds
            )
        )
        val contenido = "$header.$payload"
        return "$contenido.${Base64.getUrlEncoder().withoutPadding().encodeToString(firmar(contenido))}"
    }

    fun verificar(token: String): UsuarioSesion? {
        if (token.length > MAX_TOKEN_LENGTH) return null
        val partes = token.split('.')
        if (partes.size != 3 || partes.any(String::isEmpty)) return null

        val encabezado = decodificarJson(partes[0]) ?: return null
        if (encabezado["alg"]?.stringValue() != ALGORITHM ||
            encabezado["typ"]?.stringValue() != "JWT"
        ) {
            return null
        }

        val firmaRecibida = try {
            Base64.getUrlDecoder().decode(partes[2])
        } catch (_: IllegalArgumentException) {
            return null
        }
        val firmaEsperada = firmar("${partes[0]}.${partes[1]}")
        if (!MessageDigest.isEqual(firmaEsperada, firmaRecibida)) return null

        val claims = decodificarJson(partes[1]) ?: return null
        val correo = claims["sub"]?.takeIf(JsonNode::isString)?.stringValue()
            ?.takeIf(String::isNotBlank) ?: return null
        val rol = claims["rol"]?.takeIf(JsonNode::isString)?.stringValue()
            ?.takeIf(String::isNotBlank) ?: return null
        val granjasNode = claims["granjas"]?.takeIf(JsonNode::isArray) ?: return null
        val granjas = linkedSetOf<String>()
        for (index in 0 until granjasNode.size()) {
            val nodo = granjasNode[index]
            if (!nodo.isString) return null
            granjas.add(nodo.stringValue())
        }
        val issuedAt = claims["iat"]?.takeIf(JsonNode::isIntegralNumber)
            ?.takeIf(JsonNode::canConvertToLong)?.asLong() ?: return null
        val expiresAt = claims["exp"]?.takeIf(JsonNode::isIntegralNumber)
            ?.takeIf(JsonNode::canConvertToLong)?.asLong() ?: return null
        val now = System.currentTimeMillis() / 1000

        if (claims["iss"]?.stringValue() != ISSUER ||
            issuedAt > now ||
            expiresAt <= now ||
            expiresAt <= issuedAt
        ) {
            return null
        }
        return UsuarioSesion(correo, rol, granjas)
    }

    private fun codificarJson(value: Any): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(objectMapper.writeValueAsBytes(value))

    private fun decodificarJson(value: String): JsonNode? {
        val bytes = try {
            Base64.getUrlDecoder().decode(value)
        } catch (_: IllegalArgumentException) {
            return null
        }
        return try {
            objectMapper.readTree(bytes)
        } catch (_: JacksonException) {
            null
        }
    }

    private fun firmar(value: String): ByteArray {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(SecretKeySpec(secretBytes, ALGORITHM))
        return mac.doFinal(value.toByteArray(UTF_8))
    }

    companion object {
        private const val ALGORITHM = "HmacSHA256"
        private const val ISSUER = "backend-cloro"
        private const val MIN_SECRET_BYTES = 32
        private const val MAX_EXPIRATION_SECONDS = 86_400L
        private const val MAX_TOKEN_LENGTH = 8_192
    }
}
