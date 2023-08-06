package com.siliconatom.achilles.eventstore.api

class DuplicateVersionException(message: String, cause: Throwable): IllegalStateException(message, cause)
