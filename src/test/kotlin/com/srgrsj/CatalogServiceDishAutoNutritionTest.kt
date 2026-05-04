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

    private data class NutritionSnapshot(
        val savedDish: DishRecord,
        val response: DishResponse,
    )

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
    @DisplayName("Create dish auto: saves calculated calories")
    fun shouldSaveCalculatedCaloriesOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(495.0, snapshot.savedDish.calories, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: saves calculated proteins")
    fun shouldSaveCalculatedProteinsOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(30.5, snapshot.savedDish.proteins, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: saves calculated fats")
    fun shouldSaveCalculatedFatsOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(18.5, snapshot.savedDish.fats, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: saves calculated carbs")
    fun shouldSaveCalculatedCarbsOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(35.5, snapshot.savedDish.carbs, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: returns calculated calories")
    fun shouldReturnCalculatedCaloriesOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(495.0, snapshot.response.calories, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: returns calculated proteins")
    fun shouldReturnCalculatedProteinsOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(30.5, snapshot.response.proteins, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: returns calculated fats")
    fun shouldReturnCalculatedFatsOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(18.5, snapshot.response.fats, 1e-9)
    }

    @Test
    @DisplayName("Create dish auto: returns calculated carbs")
    fun shouldReturnCalculatedCarbsOnCreate() {
        val snapshot = createDishAutoNutritionSnapshot()

        assertEquals(35.5, snapshot.response.carbs, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit calories in saved dish")
    fun shouldKeepExplicitCaloriesInSavedDishOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(123.0, snapshot.savedDish.calories, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit proteins in saved dish")
    fun shouldKeepExplicitProteinsInSavedDishOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(10.0, snapshot.savedDish.proteins, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit fats in saved dish")
    fun shouldKeepExplicitFatsInSavedDishOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(11.0, snapshot.savedDish.fats, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit carbs in saved dish")
    fun shouldKeepExplicitCarbsInSavedDishOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(12.0, snapshot.savedDish.carbs, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit calories in response")
    fun shouldKeepExplicitCaloriesInResponseOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(123.0, snapshot.response.calories, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit proteins in response")
    fun shouldKeepExplicitProteinsInResponseOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(10.0, snapshot.response.proteins, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit fats in response")
    fun shouldKeepExplicitFatsInResponseOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(11.0, snapshot.response.fats, 1e-9)
    }

    @Test
    @DisplayName("Create dish manual: keeps explicit carbs in response")
    fun shouldKeepExplicitCarbsInResponseOnCreate() {
        val snapshot = createDishManualNutritionSnapshot()

        assertEquals(12.0, snapshot.response.carbs, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: saves recalculated calories")
    fun shouldSaveRecalculatedCaloriesOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(550.0, snapshot.savedDish.calories, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: saves recalculated proteins")
    fun shouldSaveRecalculatedProteinsOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(25.0, snapshot.savedDish.proteins, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: saves recalculated fats")
    fun shouldSaveRecalculatedFatsOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(13.0, snapshot.savedDish.fats, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: saves recalculated carbs")
    fun shouldSaveRecalculatedCarbsOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(71.0, snapshot.savedDish.carbs, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: returns recalculated calories")
    fun shouldReturnRecalculatedCaloriesOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(550.0, snapshot.response.calories, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: returns recalculated proteins")
    fun shouldReturnRecalculatedProteinsOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(25.0, snapshot.response.proteins, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: returns recalculated fats")
    fun shouldReturnRecalculatedFatsOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(13.0, snapshot.response.fats, 1e-9)
    }

    @Test
    @DisplayName("Update dish auto: returns recalculated carbs")
    fun shouldReturnRecalculatedCarbsOnUpdate() {
        val snapshot = updateDishAutoNutritionSnapshot()

        assertEquals(71.0, snapshot.response.carbs, 1e-9)
    }

    private fun createDishAutoNutritionSnapshot(): NutritionSnapshot {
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
        return NutritionSnapshot(savedDish = savedDish.captured, response = response)
    }

    private fun createDishManualNutritionSnapshot(): NutritionSnapshot {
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
        return NutritionSnapshot(savedDish = savedDish.captured, response = response)
    }

    private fun updateDishAutoNutritionSnapshot(): NutritionSnapshot {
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
        return NutritionSnapshot(savedDish = savedDish.captured, response = response)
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
