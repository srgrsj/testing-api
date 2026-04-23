package com.srgrsj

import com.asyncapi.kotlinasyncapi.context.service.AsyncApiExtension
import com.asyncapi.kotlinasyncapi.ktor.AsyncApiPlugin
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*

fun Application.configureHTTP() {
    install(AsyncApiPlugin) {
        extension = AsyncApiExtension.builder {
            info {
                title("Catalog API")
                version("1.0.0")
            }
        }
    }

    install(StatusPages) {
        exception<ApiValidationException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Некорректный запрос"))
        }
        exception<ApiNotFoundException> { call, cause ->
            call.respond(HttpStatusCode.NotFound, ErrorResponse(cause.message ?: "Не найдено"))
        }
        exception<ProductInUseException> { call, cause ->
            call.respond(
                HttpStatusCode.Conflict,
                ProductDeleteConflictResponse(
                    message = cause.message ?: "Продукт используется в блюдах и не может быть удалён",
                    dishes = cause.dishes
                )
            )
        }
    }
}
