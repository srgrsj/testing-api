package com.srgrsj

import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Unit-тесты чистой функции расчета КБЖУ блюда.
 *
 * Покрывает:
 * - корректный расчет по формуле суммы вкладов ингредиентов;
 * - ошибку при ссылке на несуществующий продукт.
 */
@DisplayName("Dish nutrition formula")
class DishNutritionCalculationTest {

    @Test
    @DisplayName("Calculates calories as sum(product_per_100g * quantity / 100)")
    fun shouldCalculateCaloriesByFormulaForMultipleIngredients() {
        val nutrition = calculatedNutritionForChickenAndRice()

        assertEquals(495.0, nutrition.calories, 1e-9)
    }

    @Test
    @DisplayName("Calculates proteins as sum(product_per_100g * quantity / 100)")
    fun shouldCalculateProteinsByFormulaForMultipleIngredients() {
        val nutrition = calculatedNutritionForChickenAndRice()

        assertEquals(30.5, nutrition.proteins, 1e-9)
    }

    @Test
    @DisplayName("Calculates fats as sum(product_per_100g * quantity / 100)")
    fun shouldCalculateFatsByFormulaForMultipleIngredients() {
        val nutrition = calculatedNutritionForChickenAndRice()

        assertEquals(18.5, nutrition.fats, 1e-9)
    }

    @Test
    @DisplayName("Calculates carbs as sum(product_per_100g * quantity / 100)")
    fun shouldCalculateCarbsByFormulaForMultipleIngredients() {
        val nutrition = calculatedNutritionForChickenAndRice()

        assertEquals(35.5, nutrition.carbs, 1e-9)
    }

    @Test
    @DisplayName("Throws validation error when ingredient references unknown product")
    fun shouldThrowWhenIngredientProductIsMissing() {
        val message = try {
            calculateDishNutrition(
                ingredients = listOf(DishIngredientRecord(productId = "missing", quantity = 100.0)),
                productsById = emptyMap(),
                portionSize = 250.0,
            )
            null
        } catch (ex: ApiValidationException) {
            ex.message
        }

        assertEquals("Продукт missing не найден", message)
    }

    private fun calculatedNutritionForChickenAndRice(): Nutrition {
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

        return calculateDishNutrition(
            ingredients = listOf(
                DishIngredientRecord(productId = chicken.id, quantity = 150.0),
                DishIngredientRecord(productId = rice.id, quantity = 50.0),
            ),
            productsById = mapOf(chicken.id to chicken, rice.id to rice),
            portionSize = 400.0,
        )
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
}
