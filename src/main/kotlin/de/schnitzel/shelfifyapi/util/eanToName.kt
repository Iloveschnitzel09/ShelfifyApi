package de.schnitzel.shelfifyapi.util

import de.schnitzel.shelfifyapi.controller.ProductResponseDto
import de.schnitzel.shelfifyapi.entities.ProductEntity
import de.schnitzel.shelfifyapi.repositories.EanMappingRepository


fun eanToName(datagroup: String, products: List<ProductEntity>, eanMappingRepository: EanMappingRepository): List<ProductResponseDto> {
    val eanDataMap = HashMap<String, String>()
    eanMappingRepository.findAllByDatagroupIsNull().forEach { eanDataMap[it.ean] = it.productName }
    eanMappingRepository.findAllByDatagroup(datagroup).forEach { eanDataMap[it.ean] = it.productName }

    return products.map { product ->
        val productName = eanDataMap[product.ean] ?: "Unbekanntes Produkt"
        ProductResponseDto(
            name = productName,
            menge = product.menge,
            ablaufdatum = product.ablaufdatum,
        )
    }.sortedWith(compareBy<ProductResponseDto> { it.name }.thenBy { it.ablaufdatum })
}
