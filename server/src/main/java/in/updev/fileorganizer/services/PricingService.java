package in.updev.fileorganizer.services;

import in.updev.fileorganizer.entities.AppSetting;
import in.updev.fileorganizer.enums.PricingTier;
import in.updev.fileorganizer.repositories.AppSettingRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manages Freemium, Basic, Pro, and Max pricing tier catalog and active plan state.
 */
@Service
@RequiredArgsConstructor
public class PricingService {
    private static final Logger logger = LoggerFactory.getLogger(PricingService.class);

    static final String SETTING_KEY_TIER = "pricing_tier";
    static final String SETTING_KEY_CYCLE = "pricing_billing_cycle";

    private final AppSettingRepository appSettingRepository;
    private final SqliteWriteQueueService sqliteWriteQueueService;

    public List<Map<String, Object>> getAllTiers() {
        return Arrays.stream(PricingTier.values())
                .map(this::toTierMap)
                .collect(Collectors.toList());
    }

    public Map<String, Object> getCurrentSubscription() {
        PricingTier activeTier = PricingTier.FREEMIUM;
        String billingCycle = "MONTHLY";

        try {
            String savedTier = appSettingRepository.findByKey(SETTING_KEY_TIER)
                    .map(AppSetting::getValue)
                    .orElse(PricingTier.FREEMIUM.getCode());
            activeTier = PricingTier.fromCode(savedTier);
        } catch (Exception e) {
            logger.warn("Unable to read saved pricing tier, defaulting to FREEMIUM: {}", e.getMessage());
        }

        try {
            String savedCycle = appSettingRepository.findByKey(SETTING_KEY_CYCLE)
                    .map(AppSetting::getValue)
                    .orElse("MONTHLY");
            billingCycle = normalizeCycle(savedCycle);
        } catch (Exception e) {
            logger.warn("Unable to read saved billing cycle, defaulting to MONTHLY: {}", e.getMessage());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activeTier", activeTier.getCode());
        result.put("billingCycle", billingCycle);
        result.put("tierDetails", toTierMap(activeTier));
        result.put("updatedAt", Instant.now().toString());
        return result;
    }

    public Map<String, Object> getTiersWithCurrentState() {
        Map<String, Object> current = getCurrentSubscription();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("activeTier", current.get("activeTier"));
        response.put("billingCycle", current.get("billingCycle"));
        response.put("tiers", getAllTiers());
        return response;
    }

    public Map<String, Object> selectTier(String tierCode, String requestedCycle) throws Exception {
        PricingTier targetTier = PricingTier.fromCode(tierCode);
        String cycle = normalizeCycle(requestedCycle);

        sqliteWriteQueueService.executeWrite(() -> {
            AppSetting tierSetting = appSettingRepository.findByKey(SETTING_KEY_TIER)
                    .orElseGet(() -> new AppSetting(null, SETTING_KEY_TIER, targetTier.getCode()));
            tierSetting.setValue(targetTier.getCode());
            appSettingRepository.save(tierSetting);

            AppSetting cycleSetting = appSettingRepository.findByKey(SETTING_KEY_CYCLE)
                    .orElseGet(() -> new AppSetting(null, SETTING_KEY_CYCLE, cycle));
            cycleSetting.setValue(cycle);
            appSettingRepository.save(cycleSetting);
            return null;
        });

        logger.info("Updated active plan tier to {} ({})", targetTier.getCode(), cycle);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activeTier", targetTier.getCode());
        result.put("billingCycle", cycle);
        result.put("tierDetails", toTierMap(targetTier));
        result.put("updatedAt", Instant.now().toString());
        return result;
    }

    private String normalizeCycle(String rawCycle) {
        if (rawCycle != null && "ANNUAL".equalsIgnoreCase(rawCycle.trim())) {
            return "ANNUAL";
        }
        return "MONTHLY";
    }

    public Map<String, Object> toTierMap(PricingTier tier) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", tier.getCode());
        map.put("name", tier.getDisplayName());
        map.put("tagline", tier.getTagline());
        map.put("monthlyPriceUsd", tier.getMonthlyPriceUsd());
        map.put("annualPriceUsd", tier.getAnnualPriceUsd());
        map.put("annualEffectiveMonthlyUsd", tier.getAnnualPriceUsd() > 0 ? Math.round((tier.getAnnualPriceUsd() / 12.0) * 10.0) / 10.0 : 0);
        map.put("maxFilesPerScan", tier.getMaxFilesPerScan());
        map.put("maxConcurrentTasks", tier.getMaxConcurrentTasks());
        map.put("recommended", tier.isRecommended());
        map.put("supportedDeployments", tier.getSupportedDeployments());
        map.put("features", tier.getFeatures());
        return map;
    }
}
