package com.srgrsj

import io.mockk.every
import io.mockk.mockk
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

/**
 * Тесты валидации входных данных для расчета КБЖУ блюда.
 *
 * Здесь явно применены техники тест-дизайна:
 * - Эквивалентное разбиение: валидные и невалидные классы quantity/portion.
 * - Анализ граничных значений: проверки вблизи 0 (главная граница для quantity и portion).
 */
@DisplayName("CatalogService dish validation")
class CatalogServiceDishValidationTest {

    @Test
    @DisplayName("Boundary: quantity just above zero is valid")
    fun shouldAcceptQuantitySlightlyAboveZero() {
        val repository = mockk<CatalogRepository>()
        val service = CatalogService(repository)
        val product = productRecord(id = "p1", name = "Chicken")

        every { repository.listProducts() } returns listOf(product)
        every { repository.saveDish(any()) } returns Unit

        val response = service.createDish(
            DishUpsertRequest(
                name = "Valid tiny quantity",
                ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 0.0001)),
                portionSize = 250.0,
                category = DishCategory.SECOND,
            )
        )

        assertEquals(0.00022, response.calories, 1e-12)
    }

    @ParameterizedTest(name = "quantity={0} -> invalid")
    @MethodSource("invalidQuantities")
    @DisplayName("EP+BVA: rejects invalid ingredient quantity values")
    fun shouldRejectInvalidIngredientQuantity(quantity: Double) {
        val repository = mockk<CatalogRepository>()
        val service = CatalogService(repository)
        val product = productRecord(id = "p1", name = "Chicken")

        every { repository.listProducts() } returns listOf(product)

        val message = validationMessage {
            service.createDish(
                DishUpsertRequest(
                    name = "Invalid quantity dish",
                    ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = quantity)),
                    portionSize = 250.0,
                    category = DishCategory.SECOND,
                )
            )
        }

        assertEquals("Количество продукта должно быть больше 0", message)
    }

    @ParameterizedTest(name = "portionSize={0} -> invalid")
    @MethodSource("invalidPortionSizes")
    @DisplayName("EP+BVA: rejects invalid portion size values")
    fun shouldRejectInvalidPortionSize(portionSize: Double) {
        val repository = mockk<CatalogRepository>()
        val service = CatalogService(repository)
        val product = productRecord(id = "p1", name = "Chicken")

        every { repository.listProducts() } returns listOf(product)

        val message = validationMessage {
            service.createDish(
                DishUpsertRequest(
                    name = "Invalid portion dish",
                    ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0)),
                    portionSize = portionSize,
                    category = DishCategory.SECOND,
                )
            )
        }

        assertEquals("Размер порции должен быть больше 0", message)
    }

    @Test
    @DisplayName("EP: rejects empty ingredients list")
    fun shouldRejectEmptyIngredients() {
        val repository = mockk<CatalogRepository>()
        val service = CatalogService(repository)
        val product = productRecord(id = "p1", name = "Chicken")

        every { repository.listProducts() } returns listOf(product)

        val message = validationMessage {
            service.createDish(
                DishUpsertRequest(
                    name = "Empty ingredients dish",
                    ingredients = emptyList(),
                    portionSize = 250.0,
                    category = DishCategory.SECOND,
                )
            )
        }

        assertEquals("Состав блюда должен содержать хотя бы один продукт", message)
    }

    @Test
    @DisplayName("EP: rejects unknown ingredient product id")
    fun shouldRejectUnknownProductId() {
        val repository = mockk<CatalogRepository>()
        val service = CatalogService(repository)

        every { repository.listProducts() } returns emptyList()

        val message = validationMessage {
            service.createDish(
                DishUpsertRequest(
                    name = "Unknown product dish",
                    ingredients = listOf(DishIngredientRequest(productId = "missing", quantity = 100.0)),
                    portionSize = 250.0,
                    category = DishCategory.SECOND,
                )
            )
        }

        assertEquals("Продукт missing не найден", message)
    }

    private fun validationMessage(block: () -> Unit): String? {
        return try {
            block()
            null
        } catch (ex: ApiValidationException) {
            ex.message
        }
    }

    private fun productRecord(id: String, name: String): ProductRecord = ProductRecord(
        id = id,
        name = name,
        photos = emptyList(),
        calories = 220.0,
        proteins = 18.0,
        fats = 12.0,
        carbs = 0.0,
        composition = null,
        category = ProductCategory.MEAT,
        preparation = PreparationStatus.READY_TO_EAT,
        flags = emptySet(),
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = null,
    )

    companion object {
        @JvmStatic
        fun invalidQuantities(): List<Double> = listOf(
            -0.0001,
            0.0,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
        )

        @JvmStatic
        fun invalidPortionSizes(): List<Double> = listOf(
            -0.0001,
            0.0,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
        )
    }
}
