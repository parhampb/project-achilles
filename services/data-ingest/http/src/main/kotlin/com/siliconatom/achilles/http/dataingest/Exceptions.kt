package com.siliconatom.achilles.http.dataingest

class UnauthenticatedException(message: String, e: Throwable? = null): IllegalArgumentException(message, e)
