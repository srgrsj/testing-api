package com.srgrsj

class ApiValidationException(message: String) : RuntimeException(message)

class ApiNotFoundException(message: String) : RuntimeException(message)

class ProductInUseException(
    message: String,
    val dishes: List<RelatedDishResponse>,
) : RuntimeException(message)
