package de.schnitzel.shelfifyapi.entities

import jakarta.persistence.*
import org.springframework.data.domain.Persistable
import java.time.Instant
import kotlin.jvm.Transient


@Entity
@Table(name = "invitationCodes")
class InvitationCodeEntity(
    @Id
    var code: String = "",

    var datagroup: String = "",

    var invitedEmail: String? = null,

    var createdAt: Instant = Instant.now()
) : Persistable<String> {
    @Transient
    private var newEntity: Boolean = true

    override fun getId(): String = code

    override fun isNew(): Boolean = newEntity

    @PostPersist
    @PostLoad
    fun markNotNew() {
        newEntity = false
    }
}