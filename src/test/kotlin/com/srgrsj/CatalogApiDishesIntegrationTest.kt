package com.srgrsj

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource

/**
 * API интеграционные тесты для эндпоинта /api/dishes.
 *
 * Тесты покрывают создание, получение, обновление и удаление блюд
 * с использованием техник тест-дизайна:
 * - Эквивалентное разбиение (EP): валидные/невалидные классы данных
 * - Анализ граничных значений (BVA): проверка граничных случаев (размер порции, кол-во ингредиентов)
 * - Параметризация: разные комбинации категорий, флагов, ингредиентов
 * - Setup/Teardown: для подготовки и очистки данных перед каждым тестом
 *
 */
@DisplayName("Dishes API integration tests")
class CatalogApiDishesIntegrationTest {

    private lateinit var httpClient: ApiTestHelper.SyncHttpClient
    private val apiBaseUrl = ApiTestHelper.DEFAULT_API_BASE_URL
    private val dishesEndpoint = "$apiBaseUrl/api/dishes"
    private val productsEndpoint = "$apiBaseUrl/api/products"
    
    private val createdDishIds = mutableListOf<String>()
    private val createdProductIds = mutableListOf<String>()

    @BeforeEach
    fun setUp() {
        httpClient = ApiTestHelper.createSyncClient()
    }

    @AfterEach
    fun tearDown() {
        createdDishIds.forEach { dishId ->
            try {
                httpClient.delete("$dishesEndpoint/$dishId")
            } catch (e: Exception) {
            }
        }
        createdProductIds.forEach { productId ->
            try {
                httpClient.delete("$productsEndpoint/$productId")
            } catch (e: Exception) {
            }
        }
        createdDishIds.clear()
        createdProductIds.clear()
        httpClient.close()
    }


    // проверяет: создание блюда с валидными данными и одним ингредиентом
    @Test
    @DisplayName("EP: Create dish with valid data and single ingredient")
    fun shouldCreateDishWithValidData() {
        val product = createAndReturnProduct("Chicken")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 150.0))
        val request = DishUpsertRequest(
            name = "Chicken dish",
            photos = listOf("http://example.com/dish.jpg"),
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.SECOND,
            flags = setOf(FeatureFlag.GLUTEN_FREE)
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        
        assertEquals("Chicken dish", created.name)
        assertEquals(1, created.ingredients.size)
        assertEquals(DishCategory.SECOND, created.category)
        assertNotNull(created.createdAt)
    }

    // проверяет: граничные значения длины имени блюда
    @ParameterizedTest(name = "name={0} characters")
    @ValueSource(strings = ["ab", "Very long dish name that is still valid", "Блюдо на русском"])
    @DisplayName("BVA: Dish names at different length boundaries are valid")
    fun shouldAcceptDishNamesAtLengthBoundaries(name: String) {
        val product = createAndReturnProduct("Ingredient")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = name,
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertEquals(name, created.name)
    }

    // проверяет: создание блюда для каждой доступной категории
    @ParameterizedTest(name = "category={0}")
    @MethodSource("allDishCategories")
    @DisplayName("EP: Create dishes in all available categories")
    fun shouldCreateDishInAllCategories(category: DishCategory) {
        val product = createAndReturnProduct("Product")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = "Dish in ${category.displayName}",
            ingredients = ingredients,
            portionSize = 250.0,
            category = category
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertEquals(category, created.category)
    }

    // проверяет: создание блюда с каждым доступным флагом
    @ParameterizedTest(name = "flags={0}")
    @MethodSource("allFeatureFlags")
    @DisplayName("EP: Create dishes with all feature flags")
    fun shouldCreateDishWithFeatureFlags(flag: FeatureFlag) {
        val product = createAndReturnProduct("Product", flags = setOf(flag))
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = "Dish with $flag flag",
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.SALAD,
            flags = setOf(flag)
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertTrue(created.flags.contains(flag))
    }

    // проверяет: создание блюда с несколькими флагами одновременно
    @Test
    @DisplayName("EP: Create dish with multiple feature flags")
    fun shouldCreateDishWithMultipleFlags() {
        val flags = setOf(FeatureFlag.VEGAN, FeatureFlag.GLUTEN_FREE)
        val product = createAndReturnProduct("Vegan product", flags = flags)
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = "Vegan gluten-free dish",
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.SALAD,
            flags = flags
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertEquals(flags, created.flags)
    }

    // проверяет: создание блюда с разным количеством ингредиентов
    @ParameterizedTest(name = "ingredientCount={0}")
    @MethodSource("ingredientCountVariations")
    @DisplayName("EP: Create dishes with different ingredient counts (1, multiple, many)")
    fun shouldHandleIngredientCountVariations(ingredientCount: Int) {
        val products = (1..ingredientCount).map { i ->
            createAndReturnProduct("Product $i", calories = 100.0 * i)
        }
        val ingredients = products.mapIndexed { index, product ->
            DishIngredientRequest(productId = product.id, quantity = 50.0 + index * 10)
        }
        val request = DishUpsertRequest(
            name = "Dish with $ingredientCount ingredients",
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.SECOND
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertEquals(ingredientCount, created.ingredients.size)
    }

    // проверяет: граничные значения размера порции блюда
    @ParameterizedTest(name = "portionSize={0}")
    @MethodSource("portionSizeBoundaryValues")
    @DisplayName("BVA: Dish portion sizes at boundaries (small, medium, large)")
    fun shouldAcceptPortionSizesAtBoundaries(portionSize: Double) {
        val product = createAndReturnProduct("Product")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = "Dish with portion $portionSize",
            ingredients = ingredients,
            portionSize = portionSize,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertEquals(portionSize, created.portionSize, 1e-9)
    }

    // проверяет: граничные значения количества ингредиента в блюде
    @ParameterizedTest(name = "quantity={0}")
    @MethodSource("ingredientQuantityBoundaryValues")
    @DisplayName("BVA: Ingredient quantities at boundaries (small, medium, large)")
    fun shouldAcceptIngredientQuantitiesAtBoundaries(quantity: Double) {
        val product = createAndReturnProduct("Product")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = quantity))
        val request = DishUpsertRequest(
            name = "Dish with ingredient quantity $quantity",
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        assertEquals(quantity, created.ingredients.first().quantity, 1e-9)
    }

    // негативные BVA: неверные (негативные/нулевые) значения размера порции
    @ParameterizedTest(name = "portionSize={0}")
    @MethodSource("invalidPortionSizeValues")
    @DisplayName("BVA Negative: Dish portion sizes invalid (negative/zero)")
    fun shouldRejectInvalidPortionSizes(portionSize: Double) {
        val product = createAndReturnProduct("Product")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = "Dish with invalid portion $portionSize",
            ingredients = ingredients,
            portionSize = portionSize,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    // негативные BVA: неверные (негативные/нулевые) значения количества ингредиента
    @ParameterizedTest(name = "quantity={0}")
    @MethodSource("invalidIngredientQuantityValues")
    @DisplayName("BVA Negative: Ingredient quantities invalid (negative/zero)")
    fun shouldRejectInvalidIngredientQuantities(quantity: Double) {
        val product = createAndReturnProduct("Product")
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = quantity))
        val request = DishUpsertRequest(
            name = "Dish with invalid ingredient quantity $quantity",
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    // проверяет: отклонение блюда с несуществующим продуктом в составе
    @Test
    @DisplayName("EP: Reject dish with non-existent ingredient product")
    fun shouldRejectDishWithNonExistentProduct() {
        val ingredients = listOf(DishIngredientRequest(productId = "non-existent-id", quantity = 100.0))
        val request = DishUpsertRequest(
            name = "Invalid dish",
            ingredients = ingredients,
            portionSize = 250.0,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.message.contains("продукт", ignoreCase = true) || error.message.contains("не найден", ignoreCase = true))
    }

    // проверяет: отклонение блюда с пустым списком ингредиентов
    @Test
    @DisplayName("EP: Reject dish with empty ingredients list")
    fun shouldRejectDishWithEmptyIngredients() {
        val request = DishUpsertRequest(
            name = "Empty dish",
            ingredients = emptyList(),
            portionSize = 250.0,
            category = DishCategory.FIRST
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    // проверяет: расчет КБЖУ блюда по ингредиентам
    @Test
    @DisplayName("EP: Nutrition is calculated from ingredients correctly")
    fun shouldCalculateNutritionFromIngredients() {
        val chicken = createAndReturnProduct("Chicken", calories = 165.0, proteins = 31.0, fats = 3.6, carbs = 0.0)
        val rice = createAndReturnProduct("Rice", calories = 330.0, proteins = 7.0, fats = 1.0, carbs = 71.0)
        
        val ingredients = listOf(
            DishIngredientRequest(productId = chicken.id, quantity = 150.0),
            DishIngredientRequest(productId = rice.id, quantity = 50.0)
        )
        val request = DishUpsertRequest(
            name = "Chicken and rice",
            ingredients = ingredients,
            portionSize = 400.0,
            category = DishCategory.SECOND
        )

        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        
        assertEquals(412.5, created.calories, 1e-9)
        assertEquals(50.0, created.proteins, 1e-9)
    }


    // проверяет: получение существующего блюда по id
    @Test
    @DisplayName("EP: Get existing dish returns 200 with full data")
    fun shouldGetExistingDish() {
        val created = createAndReturnDish("Test dish")

        val response = httpClient.get("$dishesEndpoint/${created.id}")

        assertEquals(HttpStatusCode.OK, response.status)
        val retrieved = response.body<DishResponse>()
        assertEquals(created.id, retrieved.id)
        assertEquals("Test dish", retrieved.name)
    }

    // проверяет: получение несуществующего блюда возвращает 404
    @Test
    @DisplayName("EP: Get non-existent dish returns 404")
    fun shouldReturn404ForNonExistentDish() {
        val response = httpClient.get("$dishesEndpoint/non-existent-id")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }



    // проверяет: список блюд без фильтров возвращает все записи
    @Test
    @DisplayName("EP: List dishes without filters returns all dishes")
    fun shouldListAllDishes() {
        createAndReturnDish("Dish 1")
        createAndReturnDish("Dish 2")
        createAndReturnDish("Dish 3")

        val response = httpClient.get(dishesEndpoint)

        assertEquals(HttpStatusCode.OK, response.status)
        val dishes = response.body<List<DishResponse>>()
        assertTrue(dishes.size >= 3)
    }

    // проверяет: фильтрацию блюд по категории
    @Test
    @DisplayName("EP: Filter dishes by category")
    fun shouldFilterDishesByCategory() {
        createAndReturnDish("First course", DishCategory.FIRST)
        createAndReturnDish("Second 1", DishCategory.SECOND)
        createAndReturnDish("Second 2", DishCategory.SECOND)

        val response = httpClient.get(dishesEndpoint) {
            parameter("category", DishCategory.SECOND.displayName)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val dishes = response.body<List<DishResponse>>()
        assertTrue(dishes.all { it.category == DishCategory.SECOND })
        assertTrue(dishes.size >= 2)
    }

    // проверяет: фильтрацию блюд по флагам
    @Test
    @DisplayName("EP: Filter dishes by feature flags")
    fun shouldFilterDishesByFeatureFlags() {
        createAndReturnDish(
            "Vegan salad",
            flags = setOf(FeatureFlag.VEGAN),
            ingredientFlags = setOf(FeatureFlag.VEGAN)
        )
        createAndReturnDish("Regular salad")

        val response = httpClient.get(dishesEndpoint) {
            parameter("flags", FeatureFlag.VEGAN.displayName)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val dishes = response.body<List<DishResponse>>()
        assertTrue(dishes.all { FeatureFlag.VEGAN in it.flags })
    }

    // проверяет: поиск блюд по подстроке в названии
    @Test
    @DisplayName("EP: Search dishes by name substring")
    fun shouldSearchDishesByName() {
        createAndReturnDish("Chicken soup")
        createAndReturnDish("Chicken steak")
        createAndReturnDish("Beef steak")

        val response = httpClient.get("$dishesEndpoint?search=Chicken")

        assertEquals(HttpStatusCode.OK, response.status)
        val dishes = response.body<List<DishResponse>>()
        assertTrue(dishes.all { "Chicken" in it.name })
    }


    // проверяет: частичное обновление блюда только по имени
    @Test
    @DisplayName("EP: Update dish name only")
    fun shouldUpdateDishNameOnly() {
        val created = createAndReturnDish("Original name")

        val updateRequest = DishUpsertRequest(
            name = "Updated name"
        )
        val response = httpClient.put("$dishesEndpoint/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(updateRequest)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<DishResponse>()
        assertEquals("Updated name", updated.name)
    }

    // проверяет: обновление блюда с новым составом
    @Test
    @DisplayName("EP: Update dish with new ingredients")
    fun shouldUpdateDishWithNewIngredients() {
        val created = createAndReturnDish("Original")
        
        val newProduct = createAndReturnProduct("New ingredient")
        val newIngredients = listOf(
            DishIngredientRequest(productId = newProduct.id, quantity = 200.0)
        )

        val updateRequest = DishUpsertRequest(
            ingredients = newIngredients
        )
        val response = httpClient.put("$dishesEndpoint/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(updateRequest)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<DishResponse>()
        assertEquals(1, updated.ingredients.size)
        assertEquals(200.0, updated.ingredients.first().quantity)
    }

    // проверяет: обновление несуществующего блюда возвращает 404
    @Test
    @DisplayName("EP: Update non-existent dish returns 404")
    fun shouldReturn404WhenUpdatingNonExistent() {
        val product = createAndReturnProduct("Product")
        val updateRequest = DishUpsertRequest(
            name = "Updated name",
            ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        )
        val response = httpClient.put("$dishesEndpoint/non-existent") {
            contentType(ContentType.Application.Json)
            setBody(updateRequest)
        }

        assertEquals(HttpStatusCode.NotFound, response.status)
    }



    // проверяет: удаление существующего блюда
    @Test
    @DisplayName("EP: Delete existing dish returns 204")
    fun shouldDeleteExistingDish() {
        val created = createAndReturnDish("To delete")

        val response = httpClient.delete("$dishesEndpoint/${created.id}")

        assertEquals(HttpStatusCode.NoContent, response.status)
    }

    // проверяет: удаление несуществующего блюда возвращает 404
    @Test
    @DisplayName("EP: Delete non-existent dish returns 404")
    fun shouldReturn404WhenDeletingNonExistent() {
        val response = httpClient.delete("$dishesEndpoint/non-existent")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }



    private fun createAndReturnProduct(
        name: String,
        calories: Double = 100.0,
        proteins: Double = 10.0,
        fats: Double = 5.0,
        carbs: Double = 20.0,
        flags: Set<FeatureFlag> = emptySet()
    ): ProductResponse {
        val request = ProductUpsertRequest(
            name = name,
            calories = calories,
            proteins = proteins,
            fats = fats,
            carbs = carbs,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT,
            flags = flags
        )
        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        return created
    }

    private fun createAndReturnDish(
        name: String,
        category: DishCategory = DishCategory.SECOND,
        flags: Set<FeatureFlag> = emptySet(),
        ingredientFlags: Set<FeatureFlag> = emptySet()
    ): DishResponse {
        val product = createAndReturnProduct("Default ingredient", flags = ingredientFlags)
        val ingredients = listOf(DishIngredientRequest(productId = product.id, quantity = 100.0))
        val request = DishUpsertRequest(
            name = name,
            ingredients = ingredients,
            portionSize = 250.0,
            category = category,
            flags = flags
        )
        val response = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        val created = response.body<DishResponse>()
        createdDishIds.add(created.id)
        return created
    }

    companion object {
        @JvmStatic
        fun allDishCategories() = DishCategory.entries

        @JvmStatic
        fun allFeatureFlags() = FeatureFlag.entries

        @JvmStatic
        fun ingredientCountVariations() = listOf(1, 2, 3, 5)

        @JvmStatic
        fun portionSizeBoundaryValues() = listOf(
            10.0,
            100.0,
            250.0,
            1000.0
        )

        @JvmStatic
        fun ingredientQuantityBoundaryValues() = listOf(
            0.1,
            1.0,
            50.0,
            200.0,
            1000.0
        )

        @JvmStatic
        fun invalidPortionSizeValues() = listOf(
            -10.0,
            0.0,
            -0.1,
            -1000.0
        )

        @JvmStatic
        fun invalidIngredientQuantityValues() = listOf(
            -1.0,
            0.0,
            -0.001,
            -100.0
        )
    }
}