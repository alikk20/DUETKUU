package com.duetkuuu.config;

import com.duetkuuu.entity.AppSettings;
import com.duetkuuu.entity.EssentialFund;
import com.duetkuuu.repository.AppSettingsRepository;
import com.duetkuuu.repository.EssentialFundRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class AppStartupInitializer implements CommandLineRunner {

    private final AppSettingsRepository appSettingsRepository;
    private final EssentialFundRepository essentialFundRepository;

    public AppStartupInitializer(AppSettingsRepository appSettingsRepository,
                                 EssentialFundRepository essentialFundRepository) {
        this.appSettingsRepository = appSettingsRepository;
        this.essentialFundRepository = essentialFundRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (appSettingsRepository.findTopByOrderByIdAsc().isEmpty()) {
            AppSettings settings = new AppSettings();
            settings.setAppName("DUETKUUU");
            settings.setInitialSetupCompleted(false);
            appSettingsRepository.save(settings);
        }

        if (essentialFundRepository.findTopByOrderByIdAsc().isEmpty()) {
            EssentialFund fund = new EssentialFund();
            fund.setName("KEBUTUHAN POKOK");
            fund.setTargetAmount(new BigDecimal("150000.00"));
            fund.setCurrentAmount(BigDecimal.ZERO);
            essentialFundRepository.save(fund);
        }
    }
}
