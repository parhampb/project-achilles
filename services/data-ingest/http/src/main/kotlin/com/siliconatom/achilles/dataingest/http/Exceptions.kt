package com.siliconatom.achilles.dataingest.http

class UnauthenticatedException(message: String, e: Throwable? = null): IllegalArgumentException(message, e)
