package com.siliconatom.achilles.authentication.common

class UnauthenticatedException(message: String, e: Throwable? = null): IllegalArgumentException(message, e)
