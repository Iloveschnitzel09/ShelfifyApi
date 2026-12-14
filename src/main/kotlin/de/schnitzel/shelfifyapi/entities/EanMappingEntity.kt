package de.schnitzel.shelfifyapi.entities

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "eanMapping")
class EanMappingEntity(
    @Id
    var ean: String = "",

    var productName: String = "",

    var datagroup: String? = null
)