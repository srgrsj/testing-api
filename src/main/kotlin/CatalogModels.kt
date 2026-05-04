package com.srgrsj

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiInfoResponse(
    val name: String,
    val version: String,
)

@Serializable
data class ErrorResponse(
    val message: String,
)

@Serializable
data class ProductDeleteConflictResponse(
    val message: String,
    val dishes: List<RelatedDishResponse>,
)

@Serializable
data class RelatedDishResponse(
    val id: String,
    val name: String,
)

@Serializable
enum class ProductCategory(val displayName: String) {
    @SerialName("Замороженный")
    FROZEN("Замороженный"),

    @SerialName("Мясной")
    MEAT("Мясной"),

    @SerialName("Овощи")
    VEGETABLES("Овощи"),

    @SerialName("Зелень")
    GREENS("Зелень"),

    @SerialName("Специи")
    SPICES("Специи"),

    @SerialName("Крупы")
    GRAINS("Крупы"),

    @SerialName("Консервы")
    CANNED("Консервы"),

    @SerialName("Жидкость")
    LIQUID("Жидкость"),

    @SerialName("Сладости")
    SWEETS("Сладости");

    companion object {
        fun parse(value: String): ProductCategory? = entries.firstOrNull {
            it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
        }
    }
}

@Serializable
enum class PreparationStatus(val displayName: String) {
    @SerialName("Готовый к употреблению")
    READY_TO_EAT("Готовый к употреблению"),

    @SerialName("Полуфабрикат")
    SEMI_FINISHED("Полуфабрикат"),

    @SerialName("Требует приготовления")
    NEEDS_COOKING("Требует приготовления");

    companion object {
        fun parse(value: String): PreparationStatus? = entries.firstOrNull {
            it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
        }
    }
}

@Serializable
enum class DishCategory(val displayName: String) {
    @SerialName("Десерт")
    DESSERT("Десерт"),

    @SerialName("Первое")
    FIRST("Первое"),

    @SerialName("Второе")
    SECOND("Второе"),

    @SerialName("Напиток")
    DRINK("Напиток"),

    @SerialName("Салат")
    SALAD("Салат"),

    @SerialName("Суп")
    SOUP("Суп"),

    @SerialName("Перекус")
    SNACK("Перекус");

    companion object {
        fun parse(value: String): DishCategory? = entries.firstOrNull {
            it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
        }
    }
}

@Serializable
enum class FeatureFlag(val displayName: String) {
    @SerialName("Веган")
    VEGAN("Веган"),

    @SerialName("Без глютена")
    GLUTEN_FREE("Без глютена"),

    @SerialName("Без сахара")
    SUGAR_FREE("Без сахара");

    companion object {
        fun parse(value: String): FeatureFlag? = entries.firstOrNull {
            it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
        }
    }
}

@Serializable
enum class ProductSortField {
    NAME,
    CALORIES,
    PROTEINS,
    FATS,
    CARBS;

    companion object {
        fun parse(value: String): ProductSortField? = entries.firstOrNull {
            it.name.equals(value, ignoreCase = true)
        }
    }
}

@Serializable
enum class SortOrder {
    ASC,
    DESC;

    companion object {
        fun parse(value: String): SortOrder? = entries.firstOrNull {
            it.name.equals(value, ignoreCase = true)
        }
    }
}

@Serializable
data class ProductUpsertRequest(
    val name: String? = null,
    val photos: List<String>? = null,
    val calories: Double? = null,
    val proteins: Double? = null,
    val fats: Double? = null,
    val carbs: Double? = null,
    val composition: String? = null,
    val category: ProductCategory? = null,
    val preparation: PreparationStatus? = null,
    val flags: Set<FeatureFlag>? = null,
)

@Serializable
data class ProductResponse(
    val id: String,
    val name: String,
    val photos: List<String>,
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbs: Double,
    val composition: String? = null,
    val category: ProductCategory,
    val preparation: PreparationStatus,
    val flags: Set<FeatureFlag>,
    val createdAt: String,
    val updatedAt: String? = null,
)

@Serializable
data class DishIngredientRequest(
    val productId: String,
    val quantity: Double,
)

@Serializable
data class DishIngredientResponse(
    val productId: String,
    val productName: String,
    val quantity: Double,
)

@Serializable
data class DishUpsertRequest(
    val name: String? = null,
    val photos: List<String>? = null,
    val calories: Double? = null,
    val proteins: Double? = null,
    val fats: Double? = null,
    val carbs: Double? = null,
    val ingredients: List<DishIngredientRequest>? = null,
    val portionSize: Double? = null,
    val category: DishCategory? = null,
    val flags: Set<FeatureFlag>? = null,
)

@Serializable
data class DishResponse(
    val id: String,
    val name: String,
    val photos: List<String>,
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbs: Double,
    val ingredients: List<DishIngredientResponse>,
    val portionSize: Double,
    val category: DishCategory,
    val flags: Set<FeatureFlag>,
    val createdAt: String,
    val updatedAt: String? = null,
)

data class ProductListFilters(
    val category: ProductCategory? = null,
    val preparation: PreparationStatus? = null,
    val flags: Set<FeatureFlag> = emptySet(),
    val search: String? = null,
    val sortBy: ProductSortField = ProductSortField.NAME,
    val sortOrder: SortOrder = SortOrder.ASC,
)

data class DishListFilters(
    val category: DishCategory? = null,
    val flags: Set<FeatureFlag> = emptySet(),
    val search: String? = null,
)

internal data class ProductRecord(
    val id: String,
    val name: String,
    val photos: List<String>,
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbs: Double,
    val composition: String?,
    val category: ProductCategory,
    val preparation: PreparationStatus,
    val flags: Set<FeatureFlag>,
    val createdAt: String,
    val updatedAt: String? = null,
) {
    fun toResponse(): ProductResponse = ProductResponse(
        id = id,
        name = name,
        photos = photos,
        calories = calories,
        proteins = proteins,
        fats = fats,
        carbs = carbs,
        composition = composition,
        category = category,
        preparation = preparation,
        flags = flags,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

@Serializable
internal data class DishIngredientRecord(
    val productId: String,
    val quantity: Double,
)

internal data class DishRecord(
    val id: String,
    val name: String,
    val photos: List<String>,
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbs: Double,
    val ingredients: List<DishIngredientRecord>,
    val portionSize: Double,
    val category: DishCategory,
    val flags: Set<FeatureFlag>,
    val createdAt: String,
    val updatedAt: String? = null,
) {
    fun toResponse(productsById: Map<String, ProductRecord>): DishResponse = DishResponse(
        id = id,
        name = name,
        photos = photos,
        calories = calories,
        proteins = proteins,
        fats = fats,
        carbs = carbs,
        ingredients = ingredients.mapNotNull { ingredient ->
            val product = productsById[ingredient.productId] ?: return@mapNotNull null
            DishIngredientResponse(
                productId = ingredient.productId,
                productName = product.name,
                quantity = ingredient.quantity,
            )
        },
        portionSize = portionSize,
        category = category,
        flags = flags,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

internal data class MacroResolution(
    val title: String,
    val category: DishCategory?,
)

internal fun String.isBlankOrTooShort(): Boolean = trim().length < 2

internal fun String.extractDishMacro(): MacroResolution {
    val macroMatches = Regex("!(десерт|первое|второе|напиток|салат|суп|перекус)", RegexOption.IGNORE_CASE).findAll(this).toList()
    val firstMatch = macroMatches.minByOrNull { it.range.first }

    if (firstMatch == null) {
        return MacroResolution(title = trim(), category = null)
    }

    val macroCategory = when (firstMatch.value.lowercase()) {
        "!десерт" -> DishCategory.DESSERT
        "!первое" -> DishCategory.FIRST
        "!второе" -> DishCategory.SECOND
        "!напиток" -> DishCategory.DRINK
        "!салат" -> DishCategory.SALAD
        "!суп" -> DishCategory.SOUP
        "!перекус" -> DishCategory.SNACK
        else -> null
    }

    val cleanedTitle = Regex("!(десерт|первое|второе|напиток|салат|суп|перекус)", RegexOption.IGNORE_CASE)
        .replace(this, "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

    return MacroResolution(title = cleanedTitle, category = macroCategory)
}

internal fun Collection<FeatureFlag>.toSortedSet(): Set<FeatureFlag> = toSet()
