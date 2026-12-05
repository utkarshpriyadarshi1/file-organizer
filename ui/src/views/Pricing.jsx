import React, { useState, useEffect, useCallback } from "react";
import apiClient from "../services/apiClient";
import { useTasks } from "../services/TaskContext";
import { Card, Row, Col, Button, Tag, Spin } from "../components/common";
import { Switch } from "antd";
import {
    CrownOutlined,
    CheckOutlined,
    ThunderboltOutlined,
    RocketOutlined,
    StarOutlined,
    SafetyCertificateOutlined
} from "@ant-design/icons";

export const DEFAULT_TIERS = [
    {
        code: "FREEMIUM",
        name: "Freemium",
        tagline: "Essential local file organization for personal folders",
        monthlyPriceUsd: 0,
        annualPriceUsd: 0,
        annualEffectiveMonthlyUsd: 0,
        maxFilesPerScan: 5000,
        maxConcurrentTasks: 1,
        recommended: false,
        supportedDeployments: ["Desktop (Windows/Electron)"],
        features: [
            "Core automatic file organizer",
            "Basic duplicate file detection",
            "Local disk space analyzer",
            "Up to 5,000 files per scan",
            "1 background worker thread",
        ],
    },
    {
        code: "BASIC",
        name: "Basic",
        tagline: "Expanded scan limits, incremental backups, and custom layouts",
        monthlyPriceUsd: 9,
        annualPriceUsd: 90,
        annualEffectiveMonthlyUsd: 7.5,
        maxFilesPerScan: 50000,
        maxConcurrentTasks: 2,
        recommended: false,
        supportedDeployments: ["Desktop", "Docker Container"],
        features: [
            "Everything in Freemium",
            "Up to 50,000 files per scan",
            "2 concurrent background tasks",
            "Incremental backup & folder sync jobs",
            "Custom folder layout & exclusion rules",
        ],
    },
    {
        code: "PRO",
        name: "Pro",
        tagline: "High-throughput deduplication, health matrix, and cloud deployments",
        monthlyPriceUsd: 24,
        annualPriceUsd: 240,
        annualEffectiveMonthlyUsd: 20,
        maxFilesPerScan: 500000,
        maxConcurrentTasks: 4,
        recommended: true,
        supportedDeployments: ["Desktop", "Docker Container", "Cloud Server / VM"],
        features: [
            "Everything in Basic",
            "Up to 500,000 files per scan",
            "4 concurrent background tasks",
            "Parallel duplicate hashing & smart selection",
            "Application Health Matrix & telemetry dashboard",
            "Docker & Cloud VM deployment profiles",
        ],
    },
    {
        code: "MAX",
        name: "Max",
        tagline: "Unlimited scale, full reversal audit trail, Kubernetes & serverless ready",
        monthlyPriceUsd: 59,
        annualPriceUsd: 590,
        annualEffectiveMonthlyUsd: 49.2,
        maxFilesPerScan: -1,
        maxConcurrentTasks: 8,
        recommended: false,
        supportedDeployments: ["Desktop", "Docker", "Kubernetes Pod", "Cloud Server", "Serverless"],
        features: [
            "Everything in Pro",
            "Unlimited files per scan",
            "Up to 8 parallel worker threads",
            "Full file reversal audit trail & encrypted locker",
            "Diagnostic JSON telemetry export",
            "Kubernetes Pod & Serverless deployment support",
        ],
    },
];

/**
 * Plans & Pricing Tiers view (Freemium, Basic, Pro, Max).
 */
const Pricing = ({ onTierChange }) => {
    const { addToast } = useTasks();
    const [tiers, setTiers] = useState(DEFAULT_TIERS);
    const [activeTier, setActiveTier] = useState(() => localStorage.getItem("file_organizer_plan_tier") || "FREEMIUM");
    const [billingCycle, setBillingCycle] = useState("MONTHLY");
    const [loading, setLoading] = useState(true);
    const [updatingTier, setUpdatingTier] = useState(null);

    const loadTiers = useCallback(async () => {
        try {
            const res = await apiClient.get("/pricing/tiers");
            if (Array.isArray(res.data?.tiers) && res.data.tiers.length > 0) {
                setTiers(res.data.tiers);
            }
            if (res.data?.activeTier) {
                setActiveTier(res.data.activeTier);
                localStorage.setItem("file_organizer_plan_tier", res.data.activeTier);
                if (typeof onTierChange === "function") {
                    onTierChange(res.data.activeTier);
                }
            }
            if (res.data?.billingCycle) {
                setBillingCycle(res.data.billingCycle);
            }
        } catch (err) {
            console.warn("[Pricing] Using local pricing catalog fallback:", err.message);
        } finally {
            setLoading(false);
        }
    }, [onTierChange]);

    useEffect(() => {
        loadTiers();
    }, [loadTiers]);

    const handleSelectTier = async (tierCode) => {
        setUpdatingTier(tierCode);
        try {
            const res = await apiClient.post("/pricing/select", {
                tier: tierCode,
                billingCycle,
            });
            const nextTier = res.data?.activeTier || tierCode;
            setActiveTier(nextTier);
            localStorage.setItem("file_organizer_plan_tier", nextTier);
            if (typeof onTierChange === "function") {
                onTierChange(nextTier);
            }
            addToast(`Active plan updated to ${nextTier} (${billingCycle.toLowerCase()}).`, "success");
        } catch (err) {
            console.error("[Pricing] Failed to persist selected tier to server:", err);
            // Still allow local plan preview if backend is temporarily offline
            setActiveTier(tierCode);
            localStorage.setItem("file_organizer_plan_tier", tierCode);
            if (typeof onTierChange === "function") {
                onTierChange(tierCode);
            }
            addToast(`Switched local plan preview to ${tierCode}.`, "info");
        } finally {
            setUpdatingTier(null);
        }
    };

    const getTierIcon = (code) => {
        switch (code) {
            case "FREEMIUM": return <StarOutlined className="text-slate-500 text-lg" />;
            case "BASIC": return <SafetyCertificateOutlined className="text-blue-600 text-lg" />;
            case "PRO": return <ThunderboltOutlined className="text-indigo-600 text-lg" />;
            case "MAX": return <CrownOutlined className="text-amber-500 text-lg" />;
            default: return <RocketOutlined className="text-blue-500 text-lg" />;
        }
    };

    const formatPrice = (tier) => {
        if (tier.monthlyPriceUsd === 0) return "$0";
        if (billingCycle === "ANNUAL") {
            return `$${tier.annualEffectiveMonthlyUsd}`;
        }
        return `$${tier.monthlyPriceUsd}`;
    };

    if (loading) {
        return (
            <div className="flex flex-col items-center justify-center min-h-[45vh] space-y-3">
                <Spin size="large" />
                <p className="text-slate-500 text-xs font-semibold">Loading Plans &amp; Pricing...</p>
            </div>
        );
    }

    const activeDetails = tiers.find((t) => t.code === activeTier) || tiers[0];

    return (
        <div className="space-y-6 max-w-7xl mx-auto">
            {/* Header & Billing Toggle */}
            <div className="rounded-3xl bg-gradient-to-br from-slate-900 via-indigo-950 to-slate-900 p-7 sm:p-8 text-white shadow-xl border border-slate-800">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-5">
                    <div className="space-y-2">
                        <div className="flex items-center gap-2.5 flex-wrap">
                            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold bg-indigo-500/20 border border-indigo-400/30 text-indigo-200">
                                <CrownOutlined /> Plans &amp; Pricing Tiers
                            </span>
                            <Tag className="m-0 border-0 bg-emerald-500/20 text-emerald-300 font-bold uppercase text-[11px] px-3 py-0.5 rounded-full">
                                Active Plan: {activeDetails?.name || activeTier}
                            </Tag>
                        </div>
                        <h1 className="text-2xl sm:text-3xl font-black tracking-tight text-white m-0">
                            Choose the Right Scale for Your Workspace
                        </h1>
                        <p className="text-slate-300 text-xs sm:text-sm font-medium m-0">
                            Start free with Freemium or unlock multi-worker parallelism, telemetry diagnostics, Kubernetes, and Serverless support.
                        </p>
                    </div>

                    <div className="flex items-center gap-3 bg-white/10 px-4 py-2.5 rounded-2xl border border-white/15 shrink-0">
                        <span className={`text-xs font-bold ${billingCycle === "MONTHLY" ? "text-white" : "text-slate-400"}`}>
                            Monthly
                        </span>
                        <Switch
                            checked={billingCycle === "ANNUAL"}
                            onChange={(checked) => setBillingCycle(checked ? "ANNUAL" : "MONTHLY")}
                            aria-label="Toggle annual billing"
                        />
                        <span className={`text-xs font-bold flex items-center gap-1.5 ${billingCycle === "ANNUAL" ? "text-white" : "text-slate-400"}`}>
                            Annual
                            <Tag color="success" className="m-0 border-0 text-[10px] font-bold rounded-full">
                                Save 17%
                            </Tag>
                        </span>
                    </div>
                </div>
            </div>

            {/* 4-Tier Comparison Grid: Freemium, Basic, Pro, Max */}
            <Row gutter={[16, 16]} align="stretch">
                {tiers.map((tier) => {
                    const isCurrent = tier.code === activeTier;
                    const isPro = tier.recommended;

                    return (
                        <Col xs={24} md={12} xl={6} key={tier.code} className="flex">
                            <Card
                                className={`w-full flex flex-col justify-between rounded-2xl transition-all duration-200 ${
                                    isPro
                                        ? "border-2 border-indigo-500 shadow-lg shadow-indigo-500/10 bg-white dark:bg-slate-900"
                                        : "border border-slate-200/80 dark:border-slate-800 shadow-sm bg-white dark:bg-slate-900"
                                }`}
                                styles={{ body: { display: "flex", flexDirection: "column", height: "100%", padding: "22px" } }}
                            >
                                <div className="flex-1 space-y-4">
                                    {/* Tier Title + Badges */}
                                    <div className="flex items-center justify-between gap-2">
                                        <div className="flex items-center gap-2">
                                            {getTierIcon(tier.code)}
                                            <span className="text-base font-black text-slate-800 dark:text-slate-100">
                                                {tier.name}
                                            </span>
                                        </div>
                                        {isPro && (
                                            <Tag color="geekblue" className="m-0 border-0 text-[10px] font-bold uppercase rounded-full px-2.5">
                                                Popular
                                            </Tag>
                                        )}
                                        {isCurrent && !isPro && (
                                            <Tag color="success" className="m-0 border-0 text-[10px] font-bold uppercase rounded-full px-2.5">
                                                Active
                                            </Tag>
                                        )}
                                    </div>

                                    <p className="text-xs text-slate-500 dark:text-slate-400 m-0 min-h-[34px]">
                                        {tier.tagline}
                                    </p>

                                    {/* Price */}
                                    <div className="pt-1 pb-2 border-b border-slate-100 dark:border-slate-800">
                                        <div className="flex items-baseline gap-1">
                                            <span className="text-3xl font-black text-slate-900 dark:text-white">
                                                {formatPrice(tier)}
                                            </span>
                                            <span className="text-xs font-semibold text-slate-400">
                                                {tier.monthlyPriceUsd === 0 ? "forever" : "/ month"}
                                            </span>
                                        </div>
                                        {billingCycle === "ANNUAL" && tier.annualPriceUsd > 0 && (
                                            <div className="text-[11px] text-emerald-600 dark:text-emerald-400 font-semibold mt-0.5">
                                                Billed ${tier.annualPriceUsd} yearly
                                            </div>
                                        )}
                                    </div>

                                    {/* Quotas */}
                                    <div className="flex flex-wrap gap-1.5">
                                        <Tag className="m-0 text-[10px] font-semibold rounded-md bg-slate-100 dark:bg-slate-800 border-0 text-slate-700 dark:text-slate-300">
                                            {tier.maxFilesPerScan < 0 ? "Unlimited Files" : `${tier.maxFilesPerScan.toLocaleString()} Files / Scan`}
                                        </Tag>
                                        <Tag className="m-0 text-[10px] font-semibold rounded-md bg-slate-100 dark:bg-slate-800 border-0 text-slate-700 dark:text-slate-300">
                                            {tier.maxConcurrentTasks} {tier.maxConcurrentTasks === 1 ? "Worker" : "Workers"}
                                        </Tag>
                                    </div>

                                    {/* Feature List */}
                                    <ul className="space-y-2 m-0 p-0 list-none pt-1">
                                        {(tier.features || []).map((feat, idx) => (
                                            <li key={idx} className="flex items-start gap-2 text-xs text-slate-600 dark:text-slate-300">
                                                <CheckOutlined className="text-emerald-500 mt-0.5 shrink-0 text-[11px]" />
                                                <span>{feat}</span>
                                            </li>
                                        ))}
                                    </ul>
                                </div>

                                {/* Action Button */}
                                <div className="pt-5 mt-auto">
                                    <Button
                                        type={isCurrent ? "default" : (isPro ? "primary" : "default")}
                                        block
                                        disabled={isCurrent}
                                        loading={updatingTier === tier.code}
                                        onClick={() => handleSelectTier(tier.code)}
                                        className={`h-10 rounded-xl font-bold text-xs ${
                                            isPro && !isCurrent
                                                ? "bg-indigo-600 hover:bg-indigo-700 border-0 text-white"
                                                : ""
                                        }`}
                                    >
                                        {isCurrent ? "Current Plan" : `Select ${tier.name}`}
                                    </Button>
                                </div>
                            </Card>
                        </Col>
                    );
                })}
            </Row>
        </div>
    );
};

export default Pricing;
