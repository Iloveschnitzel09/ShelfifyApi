package de.schnitzel.shelfifyapi.schedules

import de.schnitzel.shelfifyapi.repositories.ProductRepository
import de.schnitzel.shelfifyapi.repositories.UserRepository
import de.schnitzel.shelfifyapi.util.EmailService
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.LocalDate


@Component
class ExpirationCheckScheduler(
    val userRepository: UserRepository,
    val productRepository: ProductRepository,
    val emailService: EmailService
) {
    @Scheduled(cron = "0 0 0 * * *")
    fun checkExpiration() {
        val date = LocalDate.now()
        val future = date.plusDays(7)

        val users = userRepository.findAllByVerifiedIsTrueAndNotifyIsTrueAndNotificationDayIs(date.dayOfWeek.value)
        for (user in users) {
            val datagroup = user.datagroup

            val expired = productRepository.findByDatagroupAndAblaufdatumBefore(datagroup, date)
            val expiring = productRepository.findByDatagroupAndAblaufdatumBefore(datagroup, future)

            if(expiring.isNotEmpty() && expired.isNotEmpty()) {
                emailService.sendExpirationAlert(user, expired, expiring)
            }
        }
    }
}