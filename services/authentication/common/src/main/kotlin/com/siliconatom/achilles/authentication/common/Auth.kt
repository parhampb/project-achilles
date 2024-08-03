package com.siliconatom.achilles.authentication.common

interface Auth {
    fun getClaims(authorisationHeader: String): Claims
    fun authenticate(authorisationHeader: String)
}

data class Claims(
    val userId: String,
)
