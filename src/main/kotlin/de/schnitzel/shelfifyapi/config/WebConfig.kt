package de.schnitzel.shelfifyapi.config

import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.web.filter.FormContentFilter

@Configuration
class WebConfig {

    /** Erlaubt @RequestParam aus application/x-www-form-urlencoded Bodys auch bei PUT und DELETE. */
    @Bean
    fun formContentFilterRegistration(): FilterRegistrationBean<FormContentFilter> {
        return FilterRegistrationBean(FormContentFilter()).apply {
            order = Ordered.HIGHEST_PRECEDENCE + 20
        }
    }
}