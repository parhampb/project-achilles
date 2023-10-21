package com.siliconatom.achilles.dataingest.http.auth

interface Auth {
    fun getClaims(authorisationHeader: String): Claims
    fun authenticate(authorisationHeader: String)
}

data class Claims(
    val userId: String,
)
