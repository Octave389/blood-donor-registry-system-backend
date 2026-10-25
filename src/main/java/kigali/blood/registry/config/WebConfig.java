package kigali.blood.registry.config;

import kigali.blood.registry.models.DonationStatus;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Locale;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, DonationStatus.class,
                value -> DonationStatus.valueOf(value.trim().toUpperCase(Locale.ROOT)));
    }
}
