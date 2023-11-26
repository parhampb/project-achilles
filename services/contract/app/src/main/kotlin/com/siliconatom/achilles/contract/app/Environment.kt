package com.siliconatom.achilles.contract.app

object Environment {
    val servicePort = getIntEnv("SERVICE_PORT")

    val eventStoreDatabaseConnection = PostgresConnection(
        getStringEnv("DB_EVENT_STORE_HOST"),
        getStringEnv("DB_EVENT_STORE_NAME"),
        getIntEnv("DB_EVENT_STORE_PORT"),
        getStringEnv("DB_EVENT_STORE_USER"),
        getStringEnv("DB_EVENT_STORE_PASSWORD"),
        getOptionalStringEnv("DB_EVENT_STORE_SSL_MODE"),
    )

    val contractDatabaseConnection = PostgresConnection(
        getStringEnv("DB_CONTRACT_HOST"),
        getStringEnv("DB_CONTRACT_NAME"),
        getIntEnv("DB_CONTRACT_PORT"),
        getStringEnv("DB_CONTRACT_USER"),
        getStringEnv("DB_CONTRACT_PASSWORD"),
        getOptionalStringEnv("DB_CONTRACT_SSL_MODE"),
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
