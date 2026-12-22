package de.schnitzel.shelfifyapi.controller

import de.schnitzel.shelfifyapi.entities.UserEntity
import de.schnitzel.shelfifyapi.repositories.UserRepository
import de.schnitzel.shelfifyapi.repositories.ProductRepository
import de.schnitzel.shelfifyapi.security.JwtService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID

data class RefreshRequest(val refreshToken: String)
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val id: Int,
    val email: String?,
    val notify: Boolean,
    val notificationDay: Int,
    val verified: Boolean
)

@RestController
class UserAccController(
    private val userRepository: UserRepository,
    private val productRepository: ProductRepository,
    private val jwtService: JwtService
) {

    private fun constantTimeEquals(expected: String?, actual: String?): Boolean {
        if (expected == null || actual == null) return false
        return MessageDigest.isEqual(
            expected.toByteArray(StandardCharsets.UTF_8),
            actual.toByteArray(StandardCharsets.UTF_8)
        )
    }

    @Transactional
    @GetMapping("/appSync")
    fun appSync(
        @RequestParam(required = false) id: Int?,
        @RequestParam(required = false) token: String?
    ): ResponseEntity<AuthResponse> {
        if (id != null || token != null) {
            if (id == null || token.isNullOrBlank() || !jwtService.isValid(token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
            }

            if (jwtService.extractUserId(token) != id) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

            val existingUser = userRepository.findWithLockById(id)
                ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

            if (!constantTimeEquals(existingUser.refreshToken, token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
            }

            val accessToken = jwtService.generateAccessToken(existingUser.id)
            val newRefreshToken = jwtService.generateRefreshToken(existingUser.id)

            existingUser.refreshToken = newRefreshToken

            userRepository.save(existingUser)

            return ResponseEntity.ok(
                AuthResponse(
                    accessToken = accessToken,
                    refreshToken = newRefreshToken,
                    id = existingUser.id,
                    email = existingUser.email,
                    notify = existingUser.notify,
                    notificationDay = existingUser.notificationDay,
                    verified = existingUser.verified
                )
            )
        }

        val datagroup = UUID.randomUUID().toString()
        val newUser = userRepository.save(
            UserEntity(
                datagroup = datagroup,
                ownDatagroup = datagroup
            )
        )

        val accessToken = jwtService.generateAccessToken(newUser.id)
        val refreshToken = jwtService.generateRefreshToken(newUser.id)

        newUser.refreshToken = refreshToken
        userRepository.save(newUser)

        return ResponseEntity.ok(
            AuthResponse(
                accessToken = accessToken,
                refreshToken = refreshToken,
                id = newUser.id,
                email = newUser.email,
                notify = newUser.notify,
                notificationDay = newUser.notificationDay,
                verified = newUser.verified
            )
        )
    }

    @PostMapping("/refreshToken")
    fun refreshToken(
        @RequestBody request: RefreshRequest
    ): ResponseEntity<AuthResponse> {
        val token = request.refreshToken

        if (!jwtService.isValid(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
        }

        val userId = jwtService.extractUserId(token)
        val user = userRepository.findById(userId).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        if (!constantTimeEquals(user.refreshToken, token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
        }

        val newAccessToken = jwtService.generateAccessToken(userId)

        return ResponseEntity.ok(
            AuthResponse(
                accessToken = newAccessToken,
                refreshToken = token,
                id = user.id,
                email = user.email,
                notify = user.notify,
                notificationDay = user.notificationDay,
                verified = user.verified
            )
        )
    }

    @Transactional
    @DeleteMapping("/deleteAcc")
    fun deleteAcc(
        @AuthenticationPrincipal userId: Int
    ): ResponseEntity<String> {
        val user = userRepository.findById(userId).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        val isOwner = user.datagroup == user.ownDatagroup

        if (isOwner) {
            val groupToDelete = user.datagroup

            // Alle anderen Mitglieder zurück in ihre eigene Datengruppe
            val members = userRepository.findWithLockByDatagroup(groupToDelete)
                .filter { it.id != user.id }
            members.forEach { it.datagroup = it.ownDatagroup }
            userRepository.saveAll(members)

            // Alle Produkte der Gruppe löschen
            productRepository.deleteAll(productRepository.findByDatagroup(groupToDelete))
        }

        userRepository.delete(user)

        return ResponseEntity.ok("Account deleted successfully")
    }

    @Transactional
    @PostMapping("/updateNotify")
    fun updateNotify(
        @AuthenticationPrincipal userId: Int,
        @RequestParam notify: Boolean
    ): ResponseEntity<String> {
        val user = userRepository.findById(userId).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        if (user.verified) {
            user.notify = notify
            userRepository.save(user)
            return ResponseEntity.ok("Notification preference updated successfully")
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build()
        }
    }

    @PostMapping("/updateNotificationDay")
    fun updateNotificationDay(
        @AuthenticationPrincipal userId: Int,
        @RequestParam notificationDay: Int
    ): ResponseEntity<String> {
        if (notificationDay !in 1..7) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid notification day. Must be between 1 and 7")
        }
        val user = userRepository.findById(userId).orElse(null)
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        if (user.verified) {
            user.notificationDay = notificationDay
            userRepository.save(user)
            return ResponseEntity.ok("Notification day updated successfully")
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build()
        }
    }
}