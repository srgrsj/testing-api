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
 * API интеграционные тесты для эндпоинта /api/products.
 *
 * Тесты покрывают создание, получение, обновление и удаление продуктов
 * с использованием техник тест-дизайна:
 * - Эквивалентное разбиение (EP): валидные/невалидные классы данных
 * - Анализ граничных значений (BVA): проверка граничных случаев
 * - Параметризация: разные комбинации категорий, статусов, флагов
 * - Setup/Teardown: для подготовки и очистки данных перед каждым тестом
 */
@DisplayName("Products API integration tests")
class CatalogApiProductsIntegrationTest {

    private lateinit var httpClient: ApiTestHelper.SyncHttpClient
    private val apiBaseUrl = ApiTestHelper.DEFAULT_API_BASE_URL
    private val productsEndpoint = "$apiBaseUrl/api/products"
    private val dishesEndpoint = "$apiBaseUrl/api/dishes"
    
    private val createdProductIds = mutableListOf<String>()

    @BeforeEach
    fun setUp() {
        httpClient = ApiTestHelper.createSyncClient()
    }

    @AfterEach
    fun tearDown() {
        createdProductIds.forEach { productId ->
            try {
                httpClient.delete("$productsEndpoint/$productId")
            } catch (e: Exception) {
            }
        }
        createdProductIds.clear()
        httpClient.close()
    }


    // проверяет: создание продукта с валидными данными во всех основных полях
    @Test
    @DisplayName("EP: Create product with valid data in all categories")
    fun shouldCreateProductWithValidData() {
        val request = ProductUpsertRequest(
            name = "Chicken breast",
            photos = listOf("http://example.com/chicken.jpg"),
            calories = 165.0,
            proteins = 31.0,
            fats = 3.6,
            carbs = 0.0,
            composition = "100% chicken",
            category = ProductCategory.MEAT,
            preparation = PreparationStatus.NEEDS_COOKING,
            flags = setOf(FeatureFlag.GLUTEN_FREE)
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        
        assertEquals("Chicken breast", created.name)
        assertEquals(165.0, created.calories, 1e-9)
        assertEquals(ProductCategory.MEAT, created.category)
        assertNotNull(created.createdAt)
    }

    // проверяет: граничные значения длины имени продукта
    @ParameterizedTest(name = "name={0} characters")
    @ValueSource(strings = ["ab", "Très court", "A very long product name with many characters that still should be valid and acceptable for the system"])
    @DisplayName("BVA: Product names at different length boundaries are valid")
    fun shouldAcceptProductNamesAtLengthBoundaries(name: String) {
        val request = ProductUpsertRequest(
            name = name,
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertEquals(name, created.name)
    }

    // проверяет: невалидные имена продукта по классам эквивалентности и границам
    @ParameterizedTest(name = "name={0}")
    @MethodSource("invalidProductNames")
    @DisplayName("EP+BVA: Reject products with invalid names (too short, blank, null)")
    fun shouldRejectProductWithInvalidName(name: String?) {
        val request = ProductUpsertRequest(
            name = name,
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.message.contains("Название продукта"))
    }

    // проверяет: создание продукта для каждой доступной категории
    @ParameterizedTest(name = "category={0}")
    @MethodSource("allProductCategories")
    @DisplayName("EP: Create products in all available categories")
    fun shouldCreateProductInAllCategories(category: ProductCategory) {
        val request = ProductUpsertRequest(
            name = "Product in ${category.displayName}",
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = category,
            preparation = PreparationStatus.READY_TO_EAT
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertEquals(category, created.category)
    }

    // проверяет: создание продукта для каждого статуса готовки
    @ParameterizedTest(name = "prep={0}")
    @MethodSource("allPreparationStatuses")
    @DisplayName("EP: Create products with all preparation statuses")
    fun shouldCreateProductWithAllPreparationStatuses(prep: PreparationStatus) {
        val request = ProductUpsertRequest(
            name = "Product with $prep",
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = prep
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertEquals(prep, created.preparation)
    }

    // проверяет: создание продукта с каждым доступным флагом
    @ParameterizedTest(name = "flags={0}")
    @MethodSource("allFeatureFlags")
    @DisplayName("EP: Create products with all feature flags")
    fun shouldCreateProductWithFeatureFlags(flag: FeatureFlag) {
        val request = ProductUpsertRequest(
            name = "Product with $flag flag",
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT,
            flags = setOf(flag)
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertTrue(created.flags.contains(flag))
    }

    // проверяет: создание продукта с несколькими флагами одновременно
    @Test
    @DisplayName("EP: Create product with multiple feature flags")
    fun shouldCreateProductWithMultipleFlags() {
        val flags = setOf(FeatureFlag.VEGAN, FeatureFlag.GLUTEN_FREE)
        val request = ProductUpsertRequest(
            name = "Vegan gluten-free product",
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT,
            flags = flags
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertEquals(flags, created.flags)
    }

    // проверяет: граничные значения питательности продукта
    @ParameterizedTest(name = "calories={0}")
    @MethodSource("nutritionBoundaryValues")
    @DisplayName("BVA: Product nutrition values at boundaries (0, small, large)")
    fun shouldAcceptNutritionValuesAtBoundaries(calories: Double) {
        val request = ProductUpsertRequest(
            name = "Product with $calories cal",
            calories = calories,
            proteins = 0.1,
            fats = 0.1,
            carbs = 0.1,
            category = ProductCategory.LIQUID,
            preparation = PreparationStatus.READY_TO_EAT
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertEquals(calories, created.calories, 1e-9)
    }

    // проверяет: допустимое количество фотографий продукта на границах
    @ParameterizedTest(name = "photos count={0}")
    @MethodSource("photoCountVariations")
    @DisplayName("EP: Products with different photo list sizes (0, 1, many)")
    fun shouldHandlePhotosVariations(photoCount: Int) {
        val photos = (1..photoCount).map { "http://example.com/photo$it.jpg" }
        val request = ProductUpsertRequest(
            name = "Product with $photoCount photos",
            photos = photos,
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val created = response.body<ProductResponse>()
        createdProductIds.add(created.id)
        assertEquals(photoCount, created.photos.size)
    }

    // проверяет: отклонение продукта при превышении лимита фотографий
    @Test
    @DisplayName("EP+BVA: Reject product with more than five photos")
    fun shouldRejectProductWithTooManyPhotos() {
        val request = ProductUpsertRequest(
            name = "Too many photos",
            photos = listOf(
                "http://example.com/1.jpg",
                "http://example.com/2.jpg",
                "http://example.com/3.jpg",
                "http://example.com/4.jpg",
                "http://example.com/5.jpg",
                "http://example.com/6.jpg",
            ),
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbs = 20.0,
            category = ProductCategory.VEGETABLES,
            preparation = PreparationStatus.READY_TO_EAT
        )

        val response = httpClient.post(productsEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        val error = response.body<ErrorResponse>()
        assertTrue(error.message.contains("не больше 5"))
    }



    // проверяет: получение существующего продукта по id
    @Test
    @DisplayName("EP: Get existing product returns 200 with full data")
    fun shouldGetExistingProduct() {
        val created = createAndReturnProduct("Test product")

        val response = httpClient.get("$productsEndpoint/${created.id}")

        assertEquals(HttpStatusCode.OK, response.status)
        val retrieved = response.body<ProductResponse>()
        assertEquals(created.id, retrieved.id)
        assertEquals("Test product", retrieved.name)
    }

    // проверяет: получение несуществующего продукта возвращает 404
    @Test
    @DisplayName("EP: Get non-existent product returns 404")
    fun shouldReturn404ForNonExistentProduct() {
        val response = httpClient.get("$productsEndpoint/non-existent-id")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }



    // проверяет: список продуктов без фильтров возвращает все записи
    @Test
    @DisplayName("EP: List products without filters returns all products")
    fun shouldListAllProducts() {
        createAndReturnProduct("Product 1")
        createAndReturnProduct("Product 2")
        createAndReturnProduct("Product 3")

        val response = httpClient.get(productsEndpoint)

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        assertTrue(products.size >= 3)
    }

    // проверяет: фильтрацию продуктов по категории
    @Test
    @DisplayName("EP+BVA: Filter products by category")
    fun shouldFilterProductsByCategory() {
        createAndReturnProduct("Chicken", ProductCategory.MEAT)
        createAndReturnProduct("Tomato", ProductCategory.VEGETABLES)
        createAndReturnProduct("Carrot", ProductCategory.VEGETABLES)

        val response = httpClient.get(productsEndpoint) {
            parameter("category", ProductCategory.VEGETABLES.displayName)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        assertTrue(products.all { it.category == ProductCategory.VEGETABLES })
        assertTrue(products.size >= 2)
    }

    // проверяет: фильтрацию продуктов по статусу готовки
    @Test
    @DisplayName("EP: Filter products by preparation status")
    fun shouldFilterProductsByPreparationStatus() {
        createAndReturnProduct("Ready dish", ProductCategory.VEGETABLES, PreparationStatus.READY_TO_EAT)
        createAndReturnProduct("Raw ingredient", ProductCategory.VEGETABLES, PreparationStatus.NEEDS_COOKING)

        val response = httpClient.get(productsEndpoint) {
            parameter("preparation", PreparationStatus.READY_TO_EAT.displayName)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        assertTrue(products.all { it.preparation == PreparationStatus.READY_TO_EAT })
    }

    // проверяет: фильтрацию продуктов по флагам
    @Test
    @DisplayName("EP: Filter products by feature flags")
    fun shouldFilterProductsByFeatureFlags() {
        createAndReturnProduct("Vegan salad", flags = setOf(FeatureFlag.VEGAN))
        createAndReturnProduct("Regular salad")

        val response = httpClient.get(productsEndpoint) {
            parameter("flags", FeatureFlag.VEGAN.displayName)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        assertTrue(products.all { FeatureFlag.VEGAN in it.flags })
    }

    // проверяет: поиск продуктов по подстроке в названии
    @Test
    @DisplayName("EP: Search products by name substring")
    fun shouldSearchProductsByName() {
        createAndReturnProduct("Chicken breast")
        createAndReturnProduct("Chicken legs")
        createAndReturnProduct("Beef steak")

        val response = httpClient.get(productsEndpoint) {
            parameter("search", "Chicken")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        assertTrue(products.all { "Chicken" in it.name })
    }

    // проверяет: сортировку продуктов по имени по возрастанию
    @Test
    @DisplayName("EP: Sort products by name ascending")
    fun shouldSortProductsByNameAsc() {
        createAndReturnProduct("Zebra product")
        createAndReturnProduct("Apple product")
        createAndReturnProduct("Monkey product")

        val response = httpClient.get("$productsEndpoint?sortBy=NAME&order=ASC")

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        val names = products.map { it.name }
        assertEquals(names.sorted(), names)
    }

    // проверяет: сортировку продуктов по имени по убыванию
    @Test
    @DisplayName("EP: Sort products by name descending")
    fun shouldSortProductsByNameDesc() {
        createAndReturnProduct("Zebra product")
        createAndReturnProduct("Apple product")
        createAndReturnProduct("Monkey product")

        val response = httpClient.get("$productsEndpoint?sortBy=NAME&order=DESC")

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        val names = products.map { it.name }
        assertEquals(names.sortedDescending(), names)
    }

    // проверяет: сортировку продуктов по каждому доступному полю
    @ParameterizedTest(name = "sortBy={0}")
    @MethodSource("productSortFields")
    @DisplayName("EP: Sort products by all available fields")
    fun shouldSortByAllAvailableFields(sortField: String) {
        createAndReturnProduct("Product A", calories = 100.0, proteins = 10.0)
        createAndReturnProduct("Product B", calories = 200.0, proteins = 20.0)
        createAndReturnProduct("Product C", calories = 150.0, proteins = 15.0)

        val response = httpClient.get("$productsEndpoint?sortBy=$sortField&order=ASC")

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<ProductResponse>>()
        assertTrue(products.isNotEmpty())
    }



    // проверяет: частичное обновление продукта только по имени
    @Test
    @DisplayName("EP: Update product name only")
    fun shouldUpdateProductNameOnly() {
        val created = createAndReturnProduct("Original name")

        val updateRequest = ProductUpsertRequest(
            name = "Updated name"
        )
        val response = httpClient.put("$productsEndpoint/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(updateRequest)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<ProductResponse>()
        assertEquals("Updated name", updated.name)
        assertEquals(created.calories, updated.calories)
    }

    // проверяет: полное обновление продукта
    @Test
    @DisplayName("EP: Update product all fields")
    fun shouldUpdateProductAllFields() {
        val created = createAndReturnProduct("Original")

        val updateRequest = ProductUpsertRequest(
            name = "Updated",
            calories = 250.0,
            proteins = 25.0,
            fats = 15.0,
            carbs = 30.0,
            category = ProductCategory.SPICES
        )
        val response = httpClient.put("$productsEndpoint/${created.id}") {
            contentType(ContentType.Application.Json)
            setBody(updateRequest)
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val updated = response.body<ProductResponse>()
        assertEquals("Updated", updated.name)
        assertEquals(250.0, updated.calories)
        assertEquals(ProductCategory.SPICES, updated.category)
    }

    // проверяет: обновление несуществующего продукта возвращает 404
    @Test
    @DisplayName("EP: Update non-existent product returns 404")
    fun shouldReturn404WhenUpdatingNonExistent() {
        val updateRequest = ProductUpsertRequest(name = "New name")
        val response = httpClient.put("$productsEndpoint/non-existent") {
            contentType(ContentType.Application.Json)
            setBody(updateRequest)
        }

        assertEquals(HttpStatusCode.NotFound, response.status)
    }



    // проверяет: удаление существующего продукта
    @Test
    @DisplayName("EP: Delete existing product returns 204")
    fun shouldDeleteExistingProduct() {
        val created = createAndReturnProduct("To delete")

        val response = httpClient.delete("$productsEndpoint/${created.id}")

        assertEquals(HttpStatusCode.NoContent, response.status)
    }

    // проверяет: удаление продукта, который уже используется в блюде, возвращает 409
    @Test
    @DisplayName("EP: Delete product used in dish returns 409")
    fun shouldRejectDeletingProductUsedInDish() {
        val ingredientProduct = createAndReturnProduct("Product in dish")
        val dishResponse = httpClient.post(dishesEndpoint) {
            contentType(ContentType.Application.Json)
            setBody(
                DishUpsertRequest(
                    name = "Dish with protected product",
                    ingredients = listOf(DishIngredientRequest(productId = ingredientProduct.id, quantity = 100.0)),
                    portionSize = 250.0,
                    category = DishCategory.SECOND,
                )
            )
        }
        assertEquals(HttpStatusCode.Created, dishResponse.status)
        val createdDish = dishResponse.body<DishResponse>()

        try {
            val response = httpClient.delete("$productsEndpoint/${ingredientProduct.id}")

            assertEquals(HttpStatusCode.Conflict, response.status)
            val error = response.body<ProductDeleteConflictResponse>()
            assertTrue(error.message.contains("используется"))
            assertTrue(error.dishes.any { it.id == createdDish.id && it.name == createdDish.name })
        } finally {
            httpClient.delete("$dishesEndpoint/${createdDish.id}")
        }
    }

    // проверяет: удаление несуществующего продукта возвращает 404
    @Test
    @DisplayName("EP: Delete non-existent product returns 404")
    fun shouldReturn404WhenDeletingNonExistent() {
        val response = httpClient.delete("$productsEndpoint/non-existent")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }



    private fun createAndReturnProduct(
        name: String,
        category: ProductCategory = ProductCategory.VEGETABLES,
        prep: PreparationStatus = PreparationStatus.READY_TO_EAT,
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
            category = category,
            preparation = prep,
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

    companion object {
        @JvmStatic
        fun invalidProductNames() = listOf(
            null,
            "",
            " ",
            "a",
            "  x  "
        )

        @JvmStatic
        fun allProductCategories() = ProductCategory.entries

        @JvmStatic
        fun allPreparationStatuses() = PreparationStatus.entries

        @JvmStatic
        fun allFeatureFlags() = FeatureFlag.entries

        @JvmStatic
        fun nutritionBoundaryValues() = listOf(
            0.1,
            1.0,
            100.0,
            1000.0,
            9999.99
        )

        @JvmStatic
        fun photoCountVariations() = listOf(0, 1, 3, 5)

        @JvmStatic
        fun productSortFields() = listOf("NAME", "CALORIES", "PROTEINS", "FATS", "CARBS")
    }
}