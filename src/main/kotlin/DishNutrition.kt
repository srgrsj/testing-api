package com.srgrsj

internal data class Nutrition(
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbs: Double,
)

internal fun calculateDishNutrition(
    ingredients: List<DishIngredientRecord>,
    productsById: Map<String, ProductRecord>,
    portionSize: Double,
): Nutrition {
    var calories = 0.0
    var proteins = 0.0
    var fats = 0.0
    var carbs = 0.0

    ingredients.forEach { ingredient ->
        val product = productsById[ingredient.productId] ?: throw ApiValidationException("Продукт ${ingredient.productId} не найден")
        val factor = ingredient.quantity / 100.0
        calories += product.calories * factor
        proteins += product.proteins * factor
        fats += product.fats * factor
        carbs += product.carbs * factor
    }

    return Nutrition(
        calories = calories,
        proteins = proteins,
        fats = fats,
        carbs = carbs,
    )
}
