package com.siliconatom.achilles.common.http.auth

class UnauthenticatedException(message: String, e: Throwable? = null): IllegalArgumentException(message, e)
