package ru.targo.wms.core.domain.model

data class Product(
    val sku: String,
    val name: String,
    val unit: String,
    val barcode: String
)
