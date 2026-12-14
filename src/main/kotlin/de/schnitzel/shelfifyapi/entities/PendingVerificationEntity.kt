package de.schnitzel.shelfifyapi.entities

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "pendingVerifications")
class PendingVerificationEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int = 0,

    @Column(unique = true, nullable = false)
    var userId: Int = 0,

    @Column(nullable = false)
    var email: String = "",

    @Column(nullable = false)
    var code: String = "",

    @Column(nullable = false)
    var createdAt: Instant = Instant.now(),

    @Column(nullable = false)
    var attempts: Int = 0
)