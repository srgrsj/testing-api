package com.srgrsj

import io.mockk.Runs
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlin.test.assertEquals
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Тесты поведения CatalogService для авторасчета КБЖУ при create/update блюда.
 *
 * Используются моки репозитория (test doubles), чтобы проверить бизнес-логику
 * независимо от БД и транспортного слоя.
 */
@DisplayName("CatalogService auto nutrition")
class CatalogServiceDishAutoNutritionTest {

    private lateinit var repository: CatalogRepository
    private lateinit var service: CatalogService

    @BeforeEach
    fun setUp() {
        repository = mockk()
        service = CatalogService(repository)
    }

    @AfterEach
    fun tearDown() {
        clearAllMocks()
    }

    @Test
    @DisplayName("Create dish: calculates nutrition automatically when request macros are absent")
    fun shouldCalculateNutritionAutomaticallyOnCreate() {
        val chicken = productRecord(
            id = "p1",
            name = "Chicken",
            calories = 220.0,
            proteins = 18.0,
            fats = 12.0,
            carbs = 0.0,
        )
        val rice = productRecord(
            id = "p2",
            name = "Rice",
            calories = 330.0,
            proteins = 7.0,
            fats = 1.0,
            carbs = 71.0,
        )

        every { repository.listProducts() } returns listOf(chicken, rice)
        every { repository.saveDish(any()) } just Runs

        val savedDish = slot<DishRecord>()
        every { repository.saveDish(capture(savedDish)) } just Runs

        val request = DishUpsertRequest(
            name = "Chicken with rice",
            ingredients = listOf(
                DishIngredientRequest(productId = chicken.id, quantity = 150.0),
                DishIngredientRequest(productId = rice.id, quantity = 50.0),
            ),
            portionSize = 400.0,
            category = DishCategory.SECOND,
        )

        val response = service.createDish(request)

        assertEquals(495.0, savedDish.captured.calories, 1e-9)
        assertEquals(30.5, savedDish.captured.proteins, 1e-9)
        assertEquals(18.5, savedDish.captured.fats, 1e-9)
        assertEquals(35.5, savedDish.captured.carbs, 1e-9)

        assertEquals(495.0, response.calories, 1e-9)
        assertEquals(30.5, response.proteins, 1e-9)
        assertEquals(18.5, response.fats, 1e-9)
        assertEquals(35.5, response.carbs, 1e-9)
    }

    @Test
    @DisplayName("Create dish: keeps explicit request macros instead of auto values")
    fun shouldUseManualMacrosWhenOverridesProvidedOnCreate() {
        val chicken = productRecord(
            id = "p1",
            name = "Chicken",
            calories = 220.0,
            proteins = 18.0,
            fats = 12.0,
            carbs = 0.0,
        )

        every { repository.listProducts() } returns listOf(chicken)

        val savedDish = slot<DishRecord>()
        every { repository.saveDish(capture(savedDish)) } just Runs

        val request = DishUpsertRequest(
            name = "Manual macros dish",
            calories = 123.0,
            proteins = 10.0,
            fats = 11.0,
            carbs = 12.0,
            ingredients = listOf(DishIngredientRequest(productId = chicken.id, quantity = 100.0)),
            portionSize = 250.0,
            category = DishCategory.SECOND,
        )

        val response = service.createDish(request)

        assertEquals(123.0, savedDish.captured.calories, 1e-9)
        assertEquals(10.0, savedDish.captured.proteins, 1e-9)
        assertEquals(11.0, savedDish.captured.fats, 1e-9)
        assertEquals(12.0, savedDish.captured.carbs, 1e-9)

        assertEquals(123.0, response.calories, 1e-9)
        assertEquals(10.0, response.proteins, 1e-9)
        assertEquals(11.0, response.fats, 1e-9)
        assertEquals(12.0, response.carbs, 1e-9)
    }

    @Test
    @DisplayName("Update dish: recalculates nutrition from new ingredients when macros are absent")
    fun shouldRecalculateNutritionOnUpdate() {
        val chicken = productRecord(
            id = "p1",
            name = "Chicken",
            calories = 220.0,
            proteins = 18.0,
            fats = 12.0,
            carbs = 0.0,
        )
        val rice = productRecord(
            id = "p2",
            name = "Rice",
            calories = 330.0,
            proteins = 7.0,
            fats = 1.0,
            carbs = 71.0,
        )

        val existingDish = dishRecord(
            id = "d1",
            name = "Old dish",
            calories = 999.0,
            proteins = 99.0,
            fats = 99.0,
            carbs = 99.0,
            ingredients = listOf(DishIngredientRecord(productId = chicken.id, quantity = 100.0)),
            portionSize = 300.0,
        )

        every { repository.getDish(existingDish.id) } returns existingDish
        every { repository.listProducts() } returns listOf(chicken, rice)

        val savedDish = slot<DishRecord>()
        every { repository.saveDish(capture(savedDish)) } just Runs

        val request = DishUpsertRequest(
            ingredients = listOf(
                DishIngredientRequest(productId = chicken.id, quantity = 100.0),
                DishIngredientRequest(productId = rice.id, quantity = 100.0),
            ),
            portionSize = 300.0,
        )

        val response = service.updateDish(existingDish.id, request)

        assertEquals(550.0, savedDish.captured.calories, 1e-9)
        assertEquals(25.0, savedDish.captured.proteins, 1e-9)
        assertEquals(13.0, savedDish.captured.fats, 1e-9)
        assertEquals(71.0, savedDish.captured.carbs, 1e-9)

        assertEquals(550.0, response.calories, 1e-9)
        assertEquals(25.0, response.proteins, 1e-9)
        assertEquals(13.0, response.fats, 1e-9)
        assertEquals(71.0, response.carbs, 1e-9)
    }

    private fun productRecord(
        id: String,
        name: String,
        calories: Double,
        proteins: Double,
        fats: Double,
        carbs: Double,
    ): ProductRecord = ProductRecord(
        id = id,
        name = name,
        photos = emptyList(),
        calories = calories,
        proteins = proteins,
        fats = fats,
        carbs = carbs,
        composition = null,
        category = ProductCategory.MEAT,
        preparation = PreparationStatus.READY_TO_EAT,
        flags = emptySet(),
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = null,
    )

    private fun dishRecord(
        id: String,
        name: String,
        calories: Double,
        proteins: Double,
        fats: Double,
        carbs: Double,
        ingredients: List<DishIngredientRecord>,
        portionSize: Double,
    ): DishRecord = DishRecord(
        id = id,
        name = name,
        photos = emptyList(),
        calories = calories,
        proteins = proteins,
        fats = fats,
        carbs = carbs,
        ingredients = ingredients,
        portionSize = portionSize,
        category = DishCategory.SECOND,
        flags = emptySet(),
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = null,
    )
}
