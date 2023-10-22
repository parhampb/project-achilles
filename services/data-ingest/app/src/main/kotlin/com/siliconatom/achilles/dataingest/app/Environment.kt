package com.siliconatom.achilles.dataingest.app

object Environment {
    val servicePort = getIntEnv("SERVICE_PORT")

    val databaseConnection = PostgresConnection(
        getStringEnv("DB_HOST"),
        getStringEnv("DB_NAME"),
        getIntEnv("DB_PORT"),
        getStringEnv("DB_USER"),
        getStringEnv("DB_PASSWORD"),
        getOptionalStringEnv("DB_SSL_MODE"),
    )
}

private fun getStringEnv(key: String): String {
    val value = System.getenv(key)
    if (value.isNullOrBlank()) throw RuntimeException("$key must be a non blank value")
    return value
}

private fun getOptionalStringEnv(key: String): String? {
    val value = System.getenv(key) ?: return null
    if (value.isBlank()) throw RuntimeException("$key must be a non blank value")
    return value
}

private fun getIntEnv(key: String): Int {
    val value = getStringEnv(key)
    return value.toIntOrNull() ?: throw RuntimeException("$key must be a numeric integer")
}

data class PostgresConnection(
    val host: String,
    val name: String,
    val port: Int,
    val user: String,
    val password: String,
    val sslMode: String?,
)
