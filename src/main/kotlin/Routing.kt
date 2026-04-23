package com.srgrsj

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.request.*
import io.ktor.server.routing.*

internal fun Application.configureRouting(catalogService: CatalogService) {
    routing {
        get("/") {
            call.respond(ApiInfoResponse("Catalog API", "1.0.0"))
        }

        get("/openapi.json") {
            call.respondText(catalogOpenApiSpec(), ContentType.Application.Json)
        }

        get("/swagger") {
            call.respondText(swaggerUiPage(), ContentType.Text.Html)
        }

        route("/api") {
            route("/products") {
                get {
                    call.respond(catalogService.listProducts(call.productListFilters()))
                }
                post {
                    val request = call.receive<ProductUpsertRequest>()
                    call.respond(HttpStatusCode.Created, catalogService.createProduct(request))
                }
                get("{id}") {
                    call.respond(catalogService.getProduct(call.requirePathParameter("id")))
                }
                put("{id}") {
                    val request = call.receive<ProductUpsertRequest>()
                    call.respond(catalogService.updateProduct(call.requirePathParameter("id"), request))
                }
                delete("{id}") {
                    catalogService.deleteProduct(call.requirePathParameter("id"))
                    call.respond(HttpStatusCode.NoContent)
                }
            }

            route("/dishes") {
                get {
                    call.respond(catalogService.listDishes(call.dishListFilters()))
                }
                post {
                    val request = call.receive<DishUpsertRequest>()
                    call.respond(HttpStatusCode.Created, catalogService.createDish(request))
                }
                get("{id}") {
                    call.respond(catalogService.getDish(call.requirePathParameter("id")))
                }
                put("{id}") {
                    val request = call.receive<DishUpsertRequest>()
                    call.respond(catalogService.updateDish(call.requirePathParameter("id"), request))
                }
                delete("{id}") {
                    catalogService.deleteDish(call.requirePathParameter("id"))
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }
    }
}

private fun ApplicationCall.requirePathParameter(name: String): String =
    parameters[name]?.takeIf { it.isNotBlank() } ?: throw ApiValidationException("Отсутствует параметр пути $name")

private fun ApplicationCall.productListFilters(): ProductListFilters {
    return ProductListFilters(
        category = request.queryParameters["category"]?.let(ProductCategory::parse),
        preparation = request.queryParameters["preparation"]?.let(PreparationStatus::parse),
        flags = request.queryParameters["flags"].parseFeatureFlags(),
        search = request.queryParameters["search"]?.takeIf { it.isNotBlank() },
        sortBy = request.queryParameters["sortBy"]?.let(ProductSortField::parse) ?: ProductSortField.NAME,
        sortOrder = request.queryParameters["order"]?.let(SortOrder::parse) ?: SortOrder.ASC
    )
}

private fun ApplicationCall.dishListFilters(): DishListFilters {
    return DishListFilters(
        category = request.queryParameters["category"]?.let(DishCategory::parse),
        flags = request.queryParameters["flags"].parseFeatureFlags(),
        search = request.queryParameters["search"]?.takeIf { it.isNotBlank() }
    )
}

private fun String?.parseFeatureFlags(): Set<FeatureFlag> {
    if (this.isNullOrBlank()) return emptySet()

    return split(',')
        .mapNotNull { FeatureFlag.parse(it.trim()) }
        .toSet()
}
