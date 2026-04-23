package com.srgrsj

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.*
import io.ktor.server.config.*

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    val dataSource = buildDataSource(environment.config)
    val repository = PostgresCatalogRepository(dataSource)
    monitor.subscribe(ApplicationStopped) {
        repository.close()
    }

    val catalogService = CatalogService(repository)
    configureSerialization()
    configureHTTP()
    configureRouting(catalogService)
}

private fun buildDataSource(config: ApplicationConfig): HikariDataSource {
    val hikariConfig = HikariConfig().apply {
        jdbcUrl = config.property("storage.postgres.jdbcUrl").getString()
        username = config.property("storage.postgres.username").getString()
        password = config.property("storage.postgres.password").getString()
        maximumPoolSize = config.propertyOrNull("storage.postgres.maximumPoolSize")?.getString()?.toIntOrNull() ?: 10
        driverClassName = "org.postgresql.Driver"
    }

    return HikariDataSource(hikariConfig)
}
