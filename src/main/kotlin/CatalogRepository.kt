package com.srgrsj

import com.zaxxer.hikari.HikariDataSource
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.sql.ResultSet
import java.time.OffsetDateTime

internal interface CatalogRepository {
    fun listProducts(): List<ProductRecord>
    fun getProduct(id: String): ProductRecord?
    fun saveProduct(record: ProductRecord)
    fun deleteProduct(id: String): Boolean

    fun listDishes(): List<DishRecord>
    fun getDish(id: String): DishRecord?
    fun saveDish(record: DishRecord)
    fun deleteDish(id: String): Boolean
}

internal class PostgresCatalogRepository(
    private val dataSource: HikariDataSource,
) : CatalogRepository, AutoCloseable {
    private val json = Json { ignoreUnknownKeys = true }

    init {
        migrate()
    }

    override fun listProducts(): List<ProductRecord> {
        val sql = """
            SELECT id, name, photos, calories, proteins, fats, carbs, composition, category, preparation, flags, created_at, updated_at
            FROM products
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.executeQuery().use { rs ->
                    val products = mutableListOf<ProductRecord>()
                    while (rs.next()) {
                        products += rs.toProductRecord()
                    }
                    return products
                }
            }
        }
    }

    override fun getProduct(id: String): ProductRecord? {
        val sql = """
            SELECT id, name, photos, calories, proteins, fats, carbs, composition, category, preparation, flags, created_at, updated_at
            FROM products
            WHERE id = ?
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, id)
                statement.executeQuery().use { rs ->
                    return if (rs.next()) rs.toProductRecord() else null
                }
            }
        }
    }

    override fun saveProduct(record: ProductRecord) {
        val sql = """
            INSERT INTO products (
                id, name, photos, calories, proteins, fats, carbs, composition, category, preparation, flags, created_at, updated_at
            ) VALUES (
                ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::timestamptz, ?::timestamptz
            )
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                photos = EXCLUDED.photos,
                calories = EXCLUDED.calories,
                proteins = EXCLUDED.proteins,
                fats = EXCLUDED.fats,
                carbs = EXCLUDED.carbs,
                composition = EXCLUDED.composition,
                category = EXCLUDED.category,
                preparation = EXCLUDED.preparation,
                flags = EXCLUDED.flags,
                created_at = EXCLUDED.created_at,
                updated_at = EXCLUDED.updated_at
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, record.id)
                statement.setString(2, record.name)
                statement.setString(3, json.encodeToString(record.photos))
                statement.setDouble(4, record.calories)
                statement.setDouble(5, record.proteins)
                statement.setDouble(6, record.fats)
                statement.setDouble(7, record.carbs)
                statement.setString(8, record.composition)
                statement.setString(9, record.category.name)
                statement.setString(10, record.preparation.name)
                statement.setString(11, encodeFlags(record.flags))
                statement.setString(12, record.createdAt)
                statement.setString(13, record.updatedAt)
                statement.executeUpdate()
            }
        }
    }

    override fun deleteProduct(id: String): Boolean {
        val sql = "DELETE FROM products WHERE id = ?"
        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, id)
                return statement.executeUpdate() > 0
            }
        }
    }

    override fun listDishes(): List<DishRecord> {
        val sql = """
            SELECT id, name, photos, calories, proteins, fats, carbs, ingredients, portion_size, category, flags, created_at, updated_at
            FROM dishes
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.executeQuery().use { rs ->
                    val dishes = mutableListOf<DishRecord>()
                    while (rs.next()) {
                        dishes += rs.toDishRecord()
                    }
                    return dishes
                }
            }
        }
    }

    override fun getDish(id: String): DishRecord? {
        val sql = """
            SELECT id, name, photos, calories, proteins, fats, carbs, ingredients, portion_size, category, flags, created_at, updated_at
            FROM dishes
            WHERE id = ?
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, id)
                statement.executeQuery().use { rs ->
                    return if (rs.next()) rs.toDishRecord() else null
                }
            }
        }
    }

    override fun saveDish(record: DishRecord) {
        val sql = """
            INSERT INTO dishes (
                id, name, photos, calories, proteins, fats, carbs, ingredients, portion_size, category, flags, created_at, updated_at
            ) VALUES (
                ?, ?, ?::jsonb, ?, ?, ?, ?, ?::jsonb, ?, ?, ?::jsonb, ?::timestamptz, ?::timestamptz
            )
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                photos = EXCLUDED.photos,
                calories = EXCLUDED.calories,
                proteins = EXCLUDED.proteins,
                fats = EXCLUDED.fats,
                carbs = EXCLUDED.carbs,
                ingredients = EXCLUDED.ingredients,
                portion_size = EXCLUDED.portion_size,
                category = EXCLUDED.category,
                flags = EXCLUDED.flags,
                created_at = EXCLUDED.created_at,
                updated_at = EXCLUDED.updated_at
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, record.id)
                statement.setString(2, record.name)
                statement.setString(3, json.encodeToString(record.photos))
                statement.setDouble(4, record.calories)
                statement.setDouble(5, record.proteins)
                statement.setDouble(6, record.fats)
                statement.setDouble(7, record.carbs)
                statement.setString(8, encodeIngredients(record.ingredients))
                statement.setDouble(9, record.portionSize)
                statement.setString(10, record.category.name)
                statement.setString(11, encodeFlags(record.flags))
                statement.setString(12, record.createdAt)
                statement.setString(13, record.updatedAt)
                statement.executeUpdate()
            }
        }
    }

    override fun deleteDish(id: String): Boolean {
        val sql = "DELETE FROM dishes WHERE id = ?"
        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, id)
                return statement.executeUpdate() > 0
            }
        }
    }

    private fun migrate() {
        val createProducts = """
            CREATE TABLE IF NOT EXISTS products (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                photos JSONB NOT NULL DEFAULT '[]'::jsonb,
                calories DOUBLE PRECISION NOT NULL,
                proteins DOUBLE PRECISION NOT NULL,
                fats DOUBLE PRECISION NOT NULL,
                carbs DOUBLE PRECISION NOT NULL,
                composition TEXT,
                category TEXT NOT NULL,
                preparation TEXT NOT NULL,
                flags JSONB NOT NULL DEFAULT '[]'::jsonb,
                created_at TIMESTAMPTZ NOT NULL,
                updated_at TIMESTAMPTZ
            )
        """.trimIndent()

        val createDishes = """
            CREATE TABLE IF NOT EXISTS dishes (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                photos JSONB NOT NULL DEFAULT '[]'::jsonb,
                calories DOUBLE PRECISION NOT NULL,
                proteins DOUBLE PRECISION NOT NULL,
                fats DOUBLE PRECISION NOT NULL,
                carbs DOUBLE PRECISION NOT NULL,
                ingredients JSONB NOT NULL DEFAULT '[]'::jsonb,
                portion_size DOUBLE PRECISION NOT NULL,
                category TEXT NOT NULL,
                flags JSONB NOT NULL DEFAULT '[]'::jsonb,
                created_at TIMESTAMPTZ NOT NULL,
                updated_at TIMESTAMPTZ
            )
        """.trimIndent()

        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.execute(createProducts)
                statement.execute(createDishes)
            }
        }
    }

    private fun encodeFlags(flags: Set<FeatureFlag>): String {
        val values = flags.map { it.name }.sorted()
        return json.encodeToString(values)
    }

    private fun decodeFlags(raw: String): Set<FeatureFlag> {
        val values: List<String> = json.decodeFromString(raw)
        return values.mapNotNull { value ->
            FeatureFlag.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }.toSet()
    }

    private fun encodeIngredients(ingredients: List<DishIngredientRecord>): String {
        val stored = ingredients.map { StoredIngredient(productId = it.productId, quantity = it.quantity) }
        return json.encodeToString(stored)
    }

    private fun decodeIngredients(raw: String): List<DishIngredientRecord> {
        val stored: List<StoredIngredient> = json.decodeFromString(raw)
        return stored.map { DishIngredientRecord(productId = it.productId, quantity = it.quantity) }
    }

    private fun ResultSet.toProductRecord(): ProductRecord {
        return ProductRecord(
            id = getString("id"),
            name = getString("name"),
            photos = json.decodeFromString(getString("photos")),
            calories = getDouble("calories"),
            proteins = getDouble("proteins"),
            fats = getDouble("fats"),
            carbs = getDouble("carbs"),
            composition = getString("composition"),
            category = ProductCategory.valueOf(getString("category")),
            preparation = PreparationStatus.valueOf(getString("preparation")),
            flags = decodeFlags(getString("flags")),
            createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
            updatedAt = getObject("updated_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
        )
    }

    private fun ResultSet.toDishRecord(): DishRecord {
        return DishRecord(
            id = getString("id"),
            name = getString("name"),
            photos = json.decodeFromString(getString("photos")),
            calories = getDouble("calories"),
            proteins = getDouble("proteins"),
            fats = getDouble("fats"),
            carbs = getDouble("carbs"),
            ingredients = decodeIngredients(getString("ingredients")),
            portionSize = getDouble("portion_size"),
            category = DishCategory.valueOf(getString("category")),
            flags = decodeFlags(getString("flags")),
            createdAt = getObject("created_at", OffsetDateTime::class.java).toInstant().toString(),
            updatedAt = getObject("updated_at", OffsetDateTime::class.java)?.toInstant()?.toString(),
        )
    }

    override fun close() {
        dataSource.close()
    }

    @Serializable
    private data class StoredIngredient(
        val productId: String,
        val quantity: Double,
    )
}
