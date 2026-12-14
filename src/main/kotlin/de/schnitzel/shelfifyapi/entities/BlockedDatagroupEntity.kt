package de.schnitzel.shelfifyapi.entities

import jakarta.persistence.*

@Entity
@Table(name = "blockedDatagroups")
class BlockedDatagroupEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int = 0,

    var datagroup: String = "",

    var blockedEmail: String = ""
)