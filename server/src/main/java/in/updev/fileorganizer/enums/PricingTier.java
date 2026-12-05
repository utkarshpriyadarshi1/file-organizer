package in.updev.fileorganizer.enums;

import java.util.List;

/**
 * Supported subscription and feature tier levels for File Organizer.
 */
public enum PricingTier {
    FREEMIUM(
            "FREEMIUM",
            "Freemium",
            "Essential local file organization for personal folders",
            0,
            0,
            5000,
            1,
            false,
            List.of("Desktop (Windows/Electron)"),
            List.of(
                    "Core automatic file organizer",
                    "Basic duplicate file detection",
                    "Local disk space analyzer",
                    "Up to 5,000 files per scan",
                    "1 background worker thread"
            )
    ),
    BASIC(
            "BASIC",
            "Basic",
            "Expanded scan limits, incremental backups, and custom layouts",
            9,
            90,
            50000,
            2,
            false,
            List.of("Desktop", "Docker Container"),
            List.of(
                    "Everything in Freemium",
                    "Up to 50,000 files per scan",
                    "2 concurrent background tasks",
                    "Incremental backup & folder sync jobs",
                    "Custom folder layout & exclusion rules"
            )
    ),
    PRO(
            "PRO",
            "Pro",
            "High-throughput deduplication, health matrix, and cloud deployments",
            24,
            240,
            500000,
            4,
            true,
            List.of("Desktop", "Docker Container", "Cloud Server / VM"),
            List.of(
                    "Everything in Basic",
                    "Up to 500,000 files per scan",
                    "4 concurrent background tasks",
                    "Parallel duplicate hashing & smart selection",
                    "Application Health Matrix & telemetry dashboard",
                    "Docker & Cloud VM deployment profiles"
            )
    ),
    MAX(
            "MAX",
            "Max",
            "Unlimited scale, full reversal audit trail, Kubernetes & serverless ready",
            59,
            590,
            -1,
            8,
            false,
            List.of("Desktop", "Docker", "Kubernetes Pod", "Cloud Server", "Serverless"),
            List.of(
                    "Everything in Pro",
                    "Unlimited files per scan",
                    "Up to 8 parallel worker threads",
                    "Full file reversal audit trail & encrypted locker",
                    "Diagnostic JSON telemetry export",
                    "Kubernetes Pod & Serverless deployment support"
            )
    );

    private final String code;
    private final String displayName;
    private final String tagline;
    private final int monthlyPriceUsd;
    private final int annualPriceUsd;
    private final int maxFilesPerScan;
    private final int maxConcurrentTasks;
    private final boolean recommended;
    private final List<String> supportedDeployments;
    private final List<String> features;

    PricingTier(
            String code,
            String displayName,
            String tagline,
            int monthlyPriceUsd,
            int annualPriceUsd,
            int maxFilesPerScan,
            int maxConcurrentTasks,
            boolean recommended,
            List<String> supportedDeployments,
            List<String> features) {
        this.code = code;
        this.displayName = displayName;
        this.tagline = tagline;
        this.monthlyPriceUsd = monthlyPriceUsd;
        this.annualPriceUsd = annualPriceUsd;
        this.maxFilesPerScan = maxFilesPerScan;
        this.maxConcurrentTasks = maxConcurrentTasks;
        this.recommended = recommended;
        this.supportedDeployments = supportedDeployments;
        this.features = features;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getTagline() {
        return tagline;
    }

    public int getMonthlyPriceUsd() {
        return monthlyPriceUsd;
    }

    public int getAnnualPriceUsd() {
        return annualPriceUsd;
    }

    public int getMaxFilesPerScan() {
        return maxFilesPerScan;
    }

    public int getMaxConcurrentTasks() {
        return maxConcurrentTasks;
    }

    public boolean isRecommended() {
        return recommended;
    }

    public List<String> getSupportedDeployments() {
        return supportedDeployments;
    }

    public List<String> getFeatures() {
        return features;
    }

    public static PricingTier fromCode(String rawCode) {
        if (rawCode == null || rawCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Pricing tier cannot be empty.");
        }
        String normalized = rawCode.trim().toUpperCase();
        for (PricingTier tier : values()) {
            if (tier.code.equals(normalized)) {
                return tier;
            }
        }
        throw new IllegalArgumentException("Unknown pricing tier: " + rawCode + ". Supported tiers: FREEMIUM, BASIC, PRO, MAX.");
    }
}
