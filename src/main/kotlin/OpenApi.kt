package com.srgrsj

fun swaggerUiPage(): String =
    """
    <!doctype html>
    <html lang="ru">
      <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>Catalog API Swagger</title>
        <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css">
      </head>
      <body>
        <div id="swagger-ui"></div>
        <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
        <script>
          window.ui = SwaggerUIBundle({
            url: '/openapi.json',
            dom_id: '#swagger-ui',
            deepLinking: true,
            displayRequestDuration: true,
            docExpansion: 'list',
            presets: [SwaggerUIBundle.presets.apis],
            layout: 'BaseLayout'
          });
        </script>
      </body>
    </html>
    """.trimIndent()

fun catalogOpenApiSpec(): String =
    """
    {
      "openapi": "3.0.3",
      "info": {
        "title": "Catalog API",
        "version": "1.0.0",
        "description": "API для управления продуктами и блюдами с расчётом КБЖУ, фильтрацией и валидацией связей"
      },
      "servers": [
        {
          "url": "http://localhost:8080",
          "description": "Local"
        }
      ],
      "tags": [
        { "name": "Products", "description": "Управление продуктами" },
        { "name": "Dishes", "description": "Управление блюдами" }
      ],
      "paths": {
        "/api/products": {
          "get": {
            "tags": ["Products"],
            "summary": "Список продуктов",
            "description": "Поиск по названию, фильтрация по категории/степени готовности/флагам и сортировка",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/ProductCategoryQuery" },
              { "${'$'}ref": "#/components/parameters/ProductPreparationQuery" },
              { "${'$'}ref": "#/components/parameters/FlagsQuery" },
              { "${'$'}ref": "#/components/parameters/SearchQuery" },
              { "${'$'}ref": "#/components/parameters/ProductSortByQuery" },
              { "${'$'}ref": "#/components/parameters/SortOrderQuery" }
            ],
            "responses": {
              "200": {
                "description": "Список продуктов",
                "content": {
                  "application/json": {
                    "schema": {
                      "type": "array",
                      "items": { "${'$'}ref": "#/components/schemas/ProductResponse" }
                    }
                  }
                }
              }
            }
          },
          "post": {
            "tags": ["Products"],
            "summary": "Создать продукт",
            "requestBody": {
              "required": true,
              "content": {
                "application/json": {
                  "schema": { "${'$'}ref": "#/components/schemas/ProductCreateRequest" }
                }
              }
            },
            "responses": {
              "201": {
                "description": "Продукт создан",
                "content": {
                  "application/json": {
                    "schema": { "${'$'}ref": "#/components/schemas/ProductResponse" }
                  }
                }
              },
              "400": { "${'$'}ref": "#/components/responses/ValidationError" }
            }
          }
        },
        "/api/products/{id}": {
          "get": {
            "tags": ["Products"],
            "summary": "Просмотр продукта",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/IdPath" }
            ],
            "responses": {
              "200": {
                "description": "Карточка продукта",
                "content": {
                  "application/json": {
                    "schema": { "${'$'}ref": "#/components/schemas/ProductResponse" }
                  }
                }
              },
              "404": { "${'$'}ref": "#/components/responses/NotFoundError" }
            }
          },
          "put": {
            "tags": ["Products"],
            "summary": "Редактировать продукт",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/IdPath" }
            ],
            "requestBody": {
              "required": true,
              "content": {
                "application/json": {
                  "schema": { "${'$'}ref": "#/components/schemas/ProductUpsertRequest" }
                }
              }
            },
            "responses": {
              "200": {
                "description": "Продукт обновлён",
                "content": {
                  "application/json": {
                    "schema": { "${'$'}ref": "#/components/schemas/ProductResponse" }
                  }
                }
              },
              "400": { "${'$'}ref": "#/components/responses/ValidationError" },
              "404": { "${'$'}ref": "#/components/responses/NotFoundError" }
            }
          },
          "delete": {
            "tags": ["Products"],
            "summary": "Удалить продукт",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/IdPath" }
            ],
            "responses": {
              "204": { "description": "Продукт удалён" },
              "404": { "${'$'}ref": "#/components/responses/NotFoundError" },
              "409": { "${'$'}ref": "#/components/responses/ProductInUseError" }
            }
          }
        },
        "/api/dishes": {
          "get": {
            "tags": ["Dishes"],
            "summary": "Список блюд",
            "description": "Поиск по названию и фильтрация по категории и флагам",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/DishCategoryQuery" },
              { "${'$'}ref": "#/components/parameters/FlagsQuery" },
              { "${'$'}ref": "#/components/parameters/SearchQuery" }
            ],
            "responses": {
              "200": {
                "description": "Список блюд",
                "content": {
                  "application/json": {
                    "schema": {
                      "type": "array",
                      "items": { "${'$'}ref": "#/components/schemas/DishResponse" }
                    }
                  }
                }
              }
            }
          },
          "post": {
            "tags": ["Dishes"],
            "summary": "Создать блюдо",
            "description": "КБЖУ рассчитываются автоматически из состава; при передаче calories/proteins/fats/carbs можно скорректировать вручную",
            "requestBody": {
              "required": true,
              "content": {
                "application/json": {
                  "schema": { "${'$'}ref": "#/components/schemas/DishCreateRequest" }
                }
              }
            },
            "responses": {
              "201": {
                "description": "Блюдо создано",
                "content": {
                  "application/json": {
                    "schema": { "${'$'}ref": "#/components/schemas/DishResponse" }
                  }
                }
              },
              "400": { "${'$'}ref": "#/components/responses/ValidationError" }
            }
          }
        },
        "/api/dishes/{id}": {
          "get": {
            "tags": ["Dishes"],
            "summary": "Просмотр блюда",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/IdPath" }
            ],
            "responses": {
              "200": {
                "description": "Карточка блюда",
                "content": {
                  "application/json": {
                    "schema": { "${'$'}ref": "#/components/schemas/DishResponse" }
                  }
                }
              },
              "404": { "${'$'}ref": "#/components/responses/NotFoundError" }
            }
          },
          "put": {
            "tags": ["Dishes"],
            "summary": "Редактировать блюдо",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/IdPath" }
            ],
            "requestBody": {
              "required": true,
              "content": {
                "application/json": {
                  "schema": { "${'$'}ref": "#/components/schemas/DishUpsertRequest" }
                }
              }
            },
            "responses": {
              "200": {
                "description": "Блюдо обновлено",
                "content": {
                  "application/json": {
                    "schema": { "${'$'}ref": "#/components/schemas/DishResponse" }
                  }
                }
              },
              "400": { "${'$'}ref": "#/components/responses/ValidationError" },
              "404": { "${'$'}ref": "#/components/responses/NotFoundError" }
            }
          },
          "delete": {
            "tags": ["Dishes"],
            "summary": "Удалить блюдо",
            "parameters": [
              { "${'$'}ref": "#/components/parameters/IdPath" }
            ],
            "responses": {
              "204": { "description": "Блюдо удалено" },
              "404": { "${'$'}ref": "#/components/responses/NotFoundError" }
            }
          }
        }
      },
      "components": {
        "parameters": {
          "IdPath": {
            "name": "id",
            "in": "path",
            "required": true,
            "schema": { "type": "string" },
            "description": "Идентификатор сущности"
          },
          "SearchQuery": {
            "name": "search",
            "in": "query",
            "required": false,
            "schema": { "type": "string" },
            "description": "Поиск по подстроке названия (без учета регистра)"
          },
          "FlagsQuery": {
            "name": "flags",
            "in": "query",
            "required": false,
            "schema": { "type": "string" },
            "description": "Флаги через запятую: Веган,Без глютена,Без сахара"
          },
          "ProductCategoryQuery": {
            "name": "category",
            "in": "query",
            "required": false,
            "schema": { "${'$'}ref": "#/components/schemas/ProductCategory" },
            "description": "Категория продукта"
          },
          "DishCategoryQuery": {
            "name": "category",
            "in": "query",
            "required": false,
            "schema": { "${'$'}ref": "#/components/schemas/DishCategory" },
            "description": "Категория блюда"
          },
          "ProductPreparationQuery": {
            "name": "preparation",
            "in": "query",
            "required": false,
            "schema": { "${'$'}ref": "#/components/schemas/PreparationStatus" },
            "description": "Степень готовности продукта"
          },
          "ProductSortByQuery": {
            "name": "sortBy",
            "in": "query",
            "required": false,
            "schema": { "${'$'}ref": "#/components/schemas/ProductSortField" },
            "description": "Поле сортировки продуктов"
          },
          "SortOrderQuery": {
            "name": "order",
            "in": "query",
            "required": false,
            "schema": { "${'$'}ref": "#/components/schemas/SortOrder" },
            "description": "Направление сортировки"
          }
        },
        "responses": {
          "ValidationError": {
            "description": "Ошибка валидации",
            "content": {
              "application/json": {
                "schema": { "${'$'}ref": "#/components/schemas/ErrorResponse" }
              }
            }
          },
          "NotFoundError": {
            "description": "Сущность не найдена",
            "content": {
              "application/json": {
                "schema": { "${'$'}ref": "#/components/schemas/ErrorResponse" }
              }
            }
          },
          "ProductInUseError": {
            "description": "Продукт нельзя удалить, он используется в блюдах",
            "content": {
              "application/json": {
                "schema": { "${'$'}ref": "#/components/schemas/ProductDeleteConflictResponse" }
              }
            }
          }
        },
        "schemas": {
          "ProductCategory": {
            "type": "string",
            "enum": ["Замороженный", "Мясной", "Овощи", "Зелень", "Специи", "Крупы", "Консервы", "Жидкость", "Сладости"]
          },
          "PreparationStatus": {
            "type": "string",
            "enum": ["Готовый к употреблению", "Полуфабрикат", "Требует приготовления"]
          },
          "DishCategory": {
            "type": "string",
            "enum": ["Десерт", "Первое", "Второе", "Напиток", "Салат", "Суп", "Перекус"]
          },
          "FeatureFlag": {
            "type": "string",
            "enum": ["Веган", "Без глютена", "Без сахара"]
          },
          "ProductSortField": {
            "type": "string",
            "enum": ["NAME", "CALORIES", "PROTEINS", "FATS", "CARBS"]
          },
          "SortOrder": {
            "type": "string",
            "enum": ["ASC", "DESC"]
          },
          "ProductUpsertRequest": {
            "type": "object",
            "properties": {
              "name": { "type": "string", "minLength": 2 },
              "photos": {
                "type": "array",
                "minItems": 0,
                "maxItems": 5,
                "items": { "type": "string" }
              },
              "calories": { "type": "number", "minimum": 0 },
              "proteins": { "type": "number", "minimum": 0, "maximum": 100 },
              "fats": { "type": "number", "minimum": 0, "maximum": 100 },
              "carbs": { "type": "number", "minimum": 0, "maximum": 100 },
              "composition": { "type": "string", "nullable": true },
              "category": { "${'$'}ref": "#/components/schemas/ProductCategory" },
              "preparation": { "${'$'}ref": "#/components/schemas/PreparationStatus" },
              "flags": {
                "type": "array",
                "items": { "${'$'}ref": "#/components/schemas/FeatureFlag" },
                "uniqueItems": true
              }
            },
            "additionalProperties": false
          },
          "ProductCreateRequest": {
            "allOf": [
              { "${'$'}ref": "#/components/schemas/ProductUpsertRequest" },
              {
                "type": "object",
                "required": ["name", "calories", "proteins", "fats", "carbs", "category", "preparation"]
              }
            ]
          },
          "ProductResponse": {
            "type": "object",
            "required": ["id", "name", "photos", "calories", "proteins", "fats", "carbs", "category", "preparation", "flags", "createdAt"],
            "properties": {
              "id": { "type": "string" },
              "name": { "type": "string" },
              "photos": {
                "type": "array",
                "items": { "type": "string" }
              },
              "calories": { "type": "number" },
              "proteins": { "type": "number" },
              "fats": { "type": "number" },
              "carbs": { "type": "number" },
              "composition": { "type": "string", "nullable": true },
              "category": { "${'$'}ref": "#/components/schemas/ProductCategory" },
              "preparation": { "${'$'}ref": "#/components/schemas/PreparationStatus" },
              "flags": {
                "type": "array",
                "items": { "${'$'}ref": "#/components/schemas/FeatureFlag" },
                "uniqueItems": true
              },
              "createdAt": { "type": "string", "format": "date-time" },
              "updatedAt": { "type": "string", "format": "date-time", "nullable": true }
            },
            "additionalProperties": false
          },
          "DishIngredientRequest": {
            "type": "object",
            "required": ["productId", "quantity"],
            "properties": {
              "productId": { "type": "string" },
              "quantity": { "type": "number", "exclusiveMinimum": 0 }
            },
            "additionalProperties": false
          },
          "DishIngredientResponse": {
            "type": "object",
            "required": ["productId", "productName", "quantity"],
            "properties": {
              "productId": { "type": "string" },
              "productName": { "type": "string" },
              "quantity": { "type": "number" }
            },
            "additionalProperties": false
          },
          "DishUpsertRequest": {
            "type": "object",
            "properties": {
              "name": { "type": "string", "minLength": 2 },
              "photos": {
                "type": "array",
                "minItems": 0,
                "maxItems": 5,
                "items": { "type": "string" }
              },
              "calories": { "type": "number", "minimum": 0 },
              "proteins": { "type": "number", "minimum": 0 },
              "fats": { "type": "number", "minimum": 0 },
              "carbs": { "type": "number", "minimum": 0 },
              "ingredients": {
                "type": "array",
                "minItems": 1,
                "items": { "${'$'}ref": "#/components/schemas/DishIngredientRequest" }
              },
              "portionSize": { "type": "number", "exclusiveMinimum": 0 },
              "category": { "${'$'}ref": "#/components/schemas/DishCategory" },
              "flags": {
                "type": "array",
                "items": { "${'$'}ref": "#/components/schemas/FeatureFlag" },
                "uniqueItems": true
              }
            },
            "additionalProperties": false
          },
          "DishCreateRequest": {
            "allOf": [
              { "${'$'}ref": "#/components/schemas/DishUpsertRequest" },
              {
                "type": "object",
                "required": ["name", "ingredients", "portionSize"]
              }
            ]
          },
          "DishResponse": {
            "type": "object",
            "required": ["id", "name", "photos", "calories", "proteins", "fats", "carbs", "ingredients", "portionSize", "category", "flags", "createdAt"],
            "properties": {
              "id": { "type": "string" },
              "name": { "type": "string" },
              "photos": {
                "type": "array",
                "items": { "type": "string" }
              },
              "calories": { "type": "number" },
              "proteins": { "type": "number" },
              "fats": { "type": "number" },
              "carbs": { "type": "number" },
              "ingredients": {
                "type": "array",
                "items": { "${'$'}ref": "#/components/schemas/DishIngredientResponse" }
              },
              "portionSize": { "type": "number" },
              "category": { "${'$'}ref": "#/components/schemas/DishCategory" },
              "flags": {
                "type": "array",
                "items": { "${'$'}ref": "#/components/schemas/FeatureFlag" },
                "uniqueItems": true
              },
              "createdAt": { "type": "string", "format": "date-time" },
              "updatedAt": { "type": "string", "format": "date-time", "nullable": true }
            },
            "additionalProperties": false
          },
          "ErrorResponse": {
            "type": "object",
            "required": ["message"],
            "properties": {
              "message": { "type": "string" }
            },
            "additionalProperties": false
          },
          "RelatedDishResponse": {
            "type": "object",
            "required": ["id", "name"],
            "properties": {
              "id": { "type": "string" },
              "name": { "type": "string" }
            },
            "additionalProperties": false
          },
          "ProductDeleteConflictResponse": {
            "type": "object",
            "required": ["message", "dishes"],
            "properties": {
              "message": { "type": "string" },
              "dishes": {
                "type": "array",
                "items": { "${'$'}ref": "#/components/schemas/RelatedDishResponse" }
              }
            },
            "additionalProperties": false
          }
        }
      }
    }
    """.trimIndent()
