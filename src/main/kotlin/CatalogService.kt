package com.srgrsj

import java.time.Instant
import java.util.UUID

internal class CatalogService(
    private val repository: CatalogRepository,
) {

    @Synchronized
    fun listProducts(filters: ProductListFilters): List<ProductResponse> {
        return repository.listProducts()
            .asSequence()
            .filter { filters.category == null || it.category == filters.category }
            .filter { filters.preparation == null || it.preparation == filters.preparation }
            .filter { filters.flags.all { flag -> flag in it.flags } }
            .filter { filters.search?.let { query -> it.name.contains(query, ignoreCase = true) } ?: true }
            .sortedWith(productComparator(filters.sortBy, filters.sortOrder))
            .map { it.toResponse() }
            .toList()
    }

    @Synchronized
    fun createProduct(request: ProductUpsertRequest): ProductResponse {
        val resolved = resolveProductRequest(existing = null, request = request, requireAllFields = true)
        val id = UUID.randomUUID().toString()
        val now = Instant.now().toString()
        val record = ProductRecord(
            id = id,
            name = resolved.name,
            photos = resolved.photos,
            calories = resolved.calories,
            proteins = resolved.proteins,
            fats = resolved.fats,
            carbs = resolved.carbs,
            composition = resolved.composition,
            category = resolved.category,
            preparation = resolved.preparation,
            flags = resolved.flags,
            createdAt = now,
            updatedAt = null,
        )
        repository.saveProduct(record)
        return record.toResponse()
    }

    @Synchronized
    fun getProduct(id: String): ProductResponse {
        return repository.getProduct(id)?.toResponse() ?: throw ApiNotFoundException("Продукт не найден")
    }

    @Synchronized
    fun updateProduct(id: String, request: ProductUpsertRequest): ProductResponse {
        val existing = repository.getProduct(id) ?: throw ApiNotFoundException("Продукт не найден")
        val resolved = resolveProductRequest(existing = existing, request = request, requireAllFields = false)
        val now = Instant.now().toString()
        val updated = existing.copy(
            name = resolved.name,
            photos = resolved.photos,
            calories = resolved.calories,
            proteins = resolved.proteins,
            fats = resolved.fats,
            carbs = resolved.carbs,
            composition = resolved.composition,
            category = resolved.category,
            preparation = resolved.preparation,
            flags = resolved.flags,
            updatedAt = now,
        )
        repository.saveProduct(updated)
        return updated.toResponse()
    }

    @Synchronized
    fun deleteProduct(id: String) {
        val existing = repository.getProduct(id) ?: throw ApiNotFoundException("Продукт не найден")
        val usedInDishes = repository.listDishes().filter { dish -> dish.ingredients.any { ingredient -> ingredient.productId == id } }
        if (usedInDishes.isNotEmpty()) {
            throw ProductInUseException(
                message = "Продукт используется в блюдах и не может быть удалён",
                dishes = usedInDishes.map { RelatedDishResponse(id = it.id, name = it.name) }
            )
        }
        repository.deleteProduct(existing.id)
    }

    @Synchronized
    fun listDishes(filters: DishListFilters): List<DishResponse> {
        val productsById = repository.listProducts().associateBy { it.id }
        return repository.listDishes()
            .asSequence()
            .filter { filters.category == null || it.category == filters.category }
            .filter { filters.flags.all { flag -> flag in it.flags } }
            .filter { filters.search?.let { query -> it.name.contains(query, ignoreCase = true) } ?: true }
            .map { it.toResponse(productsById) }
            .toList()
    }

    @Synchronized
    fun createDish(request: DishUpsertRequest): DishResponse {
        val resolved = resolveDishRequest(existing = null, request = request)
        val id = UUID.randomUUID().toString()
        val now = Instant.now().toString()
        val record = DishRecord(
            id = id,
            name = resolved.name,
            photos = resolved.photos,
            calories = resolved.calories,
            proteins = resolved.proteins,
            fats = resolved.fats,
            carbs = resolved.carbs,
            ingredients = resolved.ingredients,
            portionSize = resolved.portionSize,
            category = resolved.category,
            flags = resolved.flags,
            createdAt = now,
            updatedAt = null,
        )
        repository.saveDish(record)
        val productsById = repository.listProducts().associateBy { it.id }
        return record.toResponse(productsById)
    }

    @Synchronized
    fun getDish(id: String): DishResponse {
        val dish = repository.getDish(id) ?: throw ApiNotFoundException("Блюдо не найдено")
        val productsById = repository.listProducts().associateBy { it.id }
        return dish.toResponse(productsById)
    }

    @Synchronized
    fun updateDish(id: String, request: DishUpsertRequest): DishResponse {
        val existing = repository.getDish(id) ?: throw ApiNotFoundException("Блюдо не найдено")
        val resolved = resolveDishRequest(existing = existing, request = request)
        val now = Instant.now().toString()
        val updated = existing.copy(
            name = resolved.name,
            photos = resolved.photos,
            calories = resolved.calories,
            proteins = resolved.proteins,
            fats = resolved.fats,
            carbs = resolved.carbs,
            ingredients = resolved.ingredients,
            portionSize = resolved.portionSize,
            category = resolved.category,
            flags = resolved.flags,
            updatedAt = now,
        )
        repository.saveDish(updated)
        val productsById = repository.listProducts().associateBy { it.id }
        return updated.toResponse(productsById)
    }

    @Synchronized
    fun deleteDish(id: String) {
        if (!repository.deleteDish(id)) {
            throw ApiNotFoundException("Блюдо не найдено")
        }
    }

    private data class ResolvedProductRequest(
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
    )

    private data class ResolvedDishRequest(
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
    )

    private fun resolveProductRequest(
        existing: ProductRecord?,
        request: ProductUpsertRequest,
        requireAllFields: Boolean,
    ): ResolvedProductRequest {
        val name = when {
            request.name != null -> request.name.takeIf { it.trim().length >= 2 }
                ?: throw ApiValidationException("Название продукта должно содержать минимум 2 символа")
            existing != null -> existing.name
            else -> throw ApiValidationException("Название продукта должно содержать минимум 2 символа")
        }

        val photos = request.photos?.let {
            validatePhotos(it)
            it
        } ?: existing?.photos ?: emptyList()

        val calories = request.calories ?: existing?.calories
        val proteins = request.proteins ?: existing?.proteins
        val fats = request.fats ?: existing?.fats
        val carbs = request.carbs ?: existing?.carbs

        if (requireAllFields && (calories == null || proteins == null || fats == null || carbs == null)) {
            throw ApiValidationException("Для продукта нужно указать калорийность, белки, жиры и углеводы")
        }

        val finalCalories = calories ?: 0.0
        val finalProteins = proteins ?: 0.0
        val finalFats = fats ?: 0.0
        val finalCarbs = carbs ?: 0.0
        validateProductNutrition(finalCalories, finalProteins, finalFats, finalCarbs)

        val category = request.category ?: existing?.category
            ?: throw ApiValidationException("Категория продукта обязательна")
        val preparation = request.preparation ?: existing?.preparation
            ?: throw ApiValidationException("Необходимость готовки обязательна")
        val flags = request.flags ?: existing?.flags ?: emptySet()
        val composition = request.composition ?: existing?.composition

        return ResolvedProductRequest(
            name = name.trim(),
            photos = photos,
            calories = finalCalories,
            proteins = finalProteins,
            fats = finalFats,
            carbs = finalCarbs,
            composition = composition,
            category = category,
            preparation = preparation,
            flags = flags,
        )
    }

    private fun resolveDishRequest(
        existing: DishRecord?,
        request: DishUpsertRequest,
    ): ResolvedDishRequest {
        val rawName = when {
            request.name != null -> request.name.takeIf { it.trim().length >= 2 }
                ?: throw ApiValidationException("Название блюда должно содержать минимум 2 символа")
            existing != null -> existing.name
            else -> throw ApiValidationException("Название блюда обязательно")
        }
        val macroResolution = if (request.name != null) rawName.extractDishMacro() else MacroResolution(title = rawName.trim(), category = null)
        val name = macroResolution.title
        if (name.trim().length < 2) {
            throw ApiValidationException("Название блюда должно содержать минимум 2 символа")
        }

        val photos = request.photos?.let {
            validatePhotos(it)
            it
        } ?: existing?.photos ?: emptyList()

        val productsById = repository.listProducts().associateBy { it.id }

        val ingredients = request.ingredients?.let {
            validateDishIngredients(it, productsById)
            it.map { ingredient -> DishIngredientRecord(productId = ingredient.productId, quantity = ingredient.quantity) }
        } ?: existing?.ingredients ?: throw ApiValidationException("Состав блюда обязателен")

        val portionSize = request.portionSize ?: existing?.portionSize
            ?: throw ApiValidationException("Размер порции обязателен")
        if (!portionSize.isFinite() || portionSize <= 0.0) {
            throw ApiValidationException("Размер порции должен быть больше 0")
        }

        val calculatedNutrition = calculateDishNutrition(ingredients, productsById, portionSize)
        val calories = request.calories ?: calculatedNutrition.calories
        val proteins = request.proteins ?: calculatedNutrition.proteins
        val fats = request.fats ?: calculatedNutrition.fats
        val carbs = request.carbs ?: calculatedNutrition.carbs
        validateDishNutrition(calories, proteins, fats, carbs, portionSize)

        val category = request.category ?: macroResolution.category ?: existing?.category
            ?: throw ApiValidationException("Категория блюда обязательна")

        val allowedFlags = allowedDishFlags(ingredients, productsById)
        val requestedFlags = request.flags ?: existing?.flags ?: emptySet()
        val flags = requestedFlags.intersect(allowedFlags)

        return ResolvedDishRequest(
            name = name.trim(),
            photos = photos,
            calories = calories,
            proteins = proteins,
            fats = fats,
            carbs = carbs,
            ingredients = ingredients,
            portionSize = portionSize,
            category = category,
            flags = flags,
        )
    }

    private fun validatePhotos(photos: List<String>) {
        if (photos.size > 5) {
            throw ApiValidationException("Фотографий может быть не больше 5")
        }
    }

    private fun validateDishIngredients(ingredients: List<DishIngredientRequest>, productsById: Map<String, ProductRecord>) {
        if (ingredients.isEmpty()) {
            throw ApiValidationException("Состав блюда должен содержать хотя бы один продукт")
        }
        ingredients.forEach { ingredient ->
            if (ingredient.productId.isBlank()) {
                throw ApiValidationException("Идентификатор продукта обязателен")
            }
            if (!ingredient.quantity.isFinite() || ingredient.quantity <= 0.0) {
                throw ApiValidationException("Количество продукта должно быть больше 0")
            }
            if (!productsById.containsKey(ingredient.productId)) {
                throw ApiValidationException("Продукт ${ingredient.productId} не найден")
            }
        }
    }

    private fun validateProductNutrition(calories: Double, proteins: Double, fats: Double, carbs: Double) {
        val values = listOf(calories, proteins, fats, carbs)
        if (values.any { !it.isFinite() || it < 0.0 }) {
            throw ApiValidationException("Пищевая ценность продукта не может быть отрицательной")
        }
        if (proteins + fats + carbs > 100.0) {
            throw ApiValidationException("Сумма БЖУ продукта не может превышать 100")
        }
    }

    private fun validateDishNutrition(calories: Double, proteins: Double, fats: Double, carbs: Double, portionSize: Double) {
        val values = listOf(calories, proteins, fats, carbs)
        if (values.any { !it.isFinite() || it < 0.0 }) {
            throw ApiValidationException("Пищевая ценность блюда не может быть отрицательной")
        }
    }

    private data class Nutrition(
        val calories: Double,
        val proteins: Double,
        val fats: Double,
        val carbs: Double,
    )

    private fun calculateDishNutrition(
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

    private fun allowedDishFlags(
        ingredients: List<DishIngredientRecord>,
        productsById: Map<String, ProductRecord>,
    ): Set<FeatureFlag> {
        val productFlags = ingredients.mapNotNull { productsById[it.productId] }
        if (productFlags.isEmpty()) return emptySet()

        return FeatureFlag.entries.filter { flag -> productFlags.all { flag in it.flags } }.toSet()
    }

    private fun productComparator(sortBy: ProductSortField, sortOrder: SortOrder): Comparator<ProductRecord> {
        val comparator = when (sortBy) {
            ProductSortField.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            ProductSortField.CALORIES -> compareBy<ProductRecord> { it.calories }
            ProductSortField.PROTEINS -> compareBy<ProductRecord> { it.proteins }
            ProductSortField.FATS -> compareBy<ProductRecord> { it.fats }
            ProductSortField.CARBS -> compareBy<ProductRecord> { it.carbs }
        }

        return if (sortOrder == SortOrder.ASC) comparator else comparator.reversed()
    }
}
