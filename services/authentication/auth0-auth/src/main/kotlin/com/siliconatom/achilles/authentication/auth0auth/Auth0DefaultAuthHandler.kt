package com.siliconatom.achilles.authentication.auth0auth

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.authentication.common.Claims
import com.siliconatom.achilles.authentication.common.UnauthenticatedException
import java.security.cert.CertificateFactory
import java.security.interfaces.RSAPublicKey
import java.util.*

class Auth0DefaultAuthHandler(
    signingCertificate: String,
    issuer: String
): Auth {

    private val jwtVerifier: JWTVerifier

    init {
        val formattedSigningCertificate = signingCertificate
            .replace("-----BEGIN CERTIFICATE-----", "")
            .replace("-----END CERTIFICATE-----", "")
            .filterNot { it.isWhitespace() }

        println(formattedSigningCertificate)
        val encodedSigningCertificate = Base64.getDecoder().decode(formattedSigningCertificate)

        val key = CertificateFactory.getInstance("X.509")
            .generateCertificate(encodedSigningCertificate.inputStream())
            .publicKey as RSAPublicKey

        val algorithm = Algorithm.RSA256(key)

        jwtVerifier = JWT.require(algorithm)
            .withIssuer(issuer)
            .build()
    }

    override fun getClaims(authorisationHeader: String): Claims {
        TODO("Not yet implemented")
    }

    override fun authenticate(authorisationHeader: String, additionalArgs: List<String>) {
        if (authorisationHeader.isBlank()) {
            throw UnauthenticatedException("authorizationHeader cannot be blank")
        }
        val tokenParts = authorisationHeader.split(" ")
        if (tokenParts.size != 2) {
            throw UnauthenticatedException("authorizationHeader must be a 2 part space separated string, received parts[${tokenParts.size}]")
        }
        if (tokenParts[0] != "Bearer") {
            throw UnauthenticatedException("authorizationHeader must start with 'Bearer', received[${tokenParts[0]}]")
        }

        jwtVerifier.verify(tokenParts[1])
    }
}
