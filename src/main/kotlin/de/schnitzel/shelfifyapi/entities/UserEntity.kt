package de.schnitzel.shelfifyapi.entities

import jakarta.persistence.*
import org.hibernate.annotations.DynamicUpdate
import java.sql.Timestamp
import java.time.DayOfWeek

@Entity
@Table(name = "users")
@DynamicUpdate
class UserEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int = 0,

    @Column(unique = true)
    var email: String? = null,

    var notify: Boolean = false,

    var notificationDay: Int = DayOfWeek.MONDAY.value,

    var datagroup: String = "",

    @Column(nullable = true)
    var lastCodeRequest: Timestamp? = null,

    var verified: Boolean = false,

    @Column(length = 1024)
    var refreshToken: String? = null,

    var ownDatagroup: String = ""
)