package com.siliconatom.achilles.http.dataingest.auth

interface Auth {
    fun getClaims(authorisationHeader: String): Claims
    fun authenticate(authorisationHeader: String)
}

data class Claims(
    val userId: String,
)
