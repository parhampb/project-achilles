package com.siliconatom.achilles.dataingest.http.auth

import com.siliconatom.achilles.dataingest.http.UnauthenticatedException

class ApiAuthHandler(
    private val acceptedKeys: List<String>,
): Auth {

    override fun authenticate(authorisationHeader: String) {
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

        if (!acceptedKeys.contains(tokenParts[1].lowercase())) {
            throw UnauthenticatedException("authorizationHeader does not contain correct key")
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
        if (tokenParts[0] != "Bearer") {
            throw UnauthenticatedException("authorizationHeader must start with 'Bearer', received[${tokenParts[0]}]")
        }

        TODO("add something here")
    }
}