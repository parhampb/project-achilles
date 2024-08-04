package com.siliconatom.achilles.authentication.auth0auth

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class Auth0DefaultAuthHandlerTest {

    private val signingCertificate = """
        -----BEGIN CERTIFICATE-----
        MIIDADCCAeigAwIBAgIUAZVu0ZI/pl5r6drtIrGpMYCfos8wDQYJKoZIhvcNAQEL
        BQAwIDEeMBwGA1UEAwwVeW91ci10ZW5hbnQuYXV0aDAuY29tMB4XDTI2MTIwODA4
        NTkxOFoXDTQ2MTIwMzA4NTkxOFowIDEeMBwGA1UEAwwVeW91ci10ZW5hbnQuYXV0
        aDAuY29tMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEApBC/IZV4kVs3
        uWmh9OD9HvLV34qIDhOAvDHPWMNnLfLQwRY8AzAQef+cxDrrqRJMtuA9aGUX7w15
        o8wDvaDq0UcCK9TfEFAhJYCNklLxHXW1CizykN1SNMbCnJ/AioHxCW0GoRPnNW3s
        +qwgNKtZxiefjNOd1nLANeIOnCvX91bpoCBj65giDJKOJlo6IOvYNsl906xDBWEm
        KwcbjGKfF1P9jxj6t/FUCba6CTR3mMw7h7tXGN8SFQvXWjd6QaSp198dc04O76xt
        8Hab2+NxpBlk99lTv4Ft+TzDlg2QPVKT2N0T78MnFRQqnt8I7JH8oqVssyNdYXoc
        HxDo0FlSMwIDAQABozIwMDAdBgNVHQ4EFgQUrNjXKHTmrjk6TTWDPfoIr8gf/sUw
        DwYDVR0TAQH/BAUwAwEB/zANBgkqhkiG9w0BAQsFAAOCAQEAbclt6X9ardkGD/w8
        Keyt/hTDP20Ob+hk0zD87QDKKckH1NqLxSyTQlrLdEiFlPRlSaOF7vvfZrIcx4PB
        HEJC8Cm0Ovk2rENxCtrzVWWcIQSMCSZ5Fx+lOSGf/iPEfD0nKWVJK7B8pSDgHvJk
        fLnXMYs26v9gX+3cpHUUOxkmejC90FE3dGP5HmKrR5SIZ2felhnVSuY7kLDIBwdx
        hiLX8AA05CC4x1Ps1IYpiC/XoNnwaMq2xGlsN9hWVJqehiymayqtISAKXVTNGPiK
        urR5yo/ZBVlqFKF6iX113xsYXzrr/1x/nBxXry0hmF0gZul/8w5RzmvD5DeAMnW6
        OxKXdA==
        -----END CERTIFICATE-----
    """.trimIndent()

    private val testJwtToken = "test-jwt-token"

    private lateinit var auth0Handler: Auth0DefaultAuthHandler

    @BeforeEach
    fun setup() {
        auth0Handler = Auth0DefaultAuthHandler(
            signingCertificate,
            issuer = "https://your-tenant.auth0.com/",
        )
    }

    @Test
    fun `given valid jwt token, when authenticate with valid signing certificate, then do not throw`() {
//        auth0Handler.authenticate("Bearer $testJwtToken")
    }

    @Test
    fun `given valid jwt token, when authenticate with bad signing certificate, then throw UnauthenticatedException`() {

    }

}
