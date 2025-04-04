package com.siliconatom.achilles.authentication.fakeauth

import com.siliconatom.achilles.authentication.common.Auth
import com.siliconatom.achilles.authentication.common.Claims
import com.siliconatom.achilles.authentication.common.UnauthenticatedException

class FakeAuthHandler: Auth {

    private var lastAuthRequest: Pair<String, List<String>>? = null

    override fun authenticate(authorisationHeader: String, additionalArgs: List<String>) {
        lastAuthRequest = Pair(authorisationHeader, additionalArgs)

        if (authorisationHeader.isBlank()) {
            throw UnauthenticatedException("authorizationHeader cannot be blank")
        }
        val tokenParts = authorisationHeader.split(" ")
        if (tokenParts.size != 2) {
            throw UnauthenticatedException("authorizationHeader must be a 2 part space separated string, received parts[${tokenParts.size}]")
        }
        if (tokenParts[0] != "Fake") {
            throw UnauthenticatedException("authorizationHeader must start with 'Fake', received[${tokenParts[0]}]")
        }
    }

    override fun getClaims(authorisationHeader: String): Claims {
        if (authorisationHeader.isBlank()) {
            throw UnauthenticatedException("authorizationHeader cannot be blank")
        }
        val tokenParts = authorisationHeader.split(" ")
        if (tokenParts.size != 2) {
            throw UnauthenticatedException("authorizationHeader must be a 2 part space separated string, received parts[${tokenParts.size}]")
        }
        if (tokenParts[0] != "Fake") {
            throw UnauthenticatedException("authorizationHeader must start with 'Fake', received[${tokenParts[0]}]")
        }
        return Claims(tokenParts[1])
    }

    fun lastAuthenticationRequest(): Pair<String, List<String>> {
        return lastAuthRequest!!
    }
}