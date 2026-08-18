package com.tamara.insurance.config;

import com.tamara.insurance.model.PromoCode;
import com.tamara.insurance.repository.PromoCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Seeds demo promotional campaigns into the in-memory database on startup.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final PromoCodeRepository promoCodeRepository;
    private final boolean seedPromoCodes;

    public DataSeeder(PromoCodeRepository promoCodeRepository,
                      @Value("${app.installment.seed-promo-codes:true}") boolean seedPromoCodes) {
        this.promoCodeRepository = promoCodeRepository;
        this.seedPromoCodes = seedPromoCodes;
    }

    @Override
    public void run(String... args) {
        if (!seedPromoCodes) {
            return;
        }
        LocalDate today = LocalDate.now();
        seed("WELCOME10", new BigDecimal("10.00"), today.minusDays(30), today.plusMonths(6));
        seed("RAMADAN25", new BigDecimal("25.00"), today.minusDays(60), today.minusDays(1)); // expired
        seed("NEWYEAR50", new BigDecimal("50.00"), today.plusMonths(2), today.plusMonths(4)); // not yet valid
    }

    private void seed(String code, BigDecimal discount, LocalDate from, LocalDate to) {
        if (promoCodeRepository.findByCodeIgnoreCase(code).isEmpty()) {
            promoCodeRepository.save(new PromoCode(code, discount, from, to));
        }
    }
}
