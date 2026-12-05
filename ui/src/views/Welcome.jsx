import React, { useState, useEffect } from "react";
import apiClient from "../services/apiClient";
import { useTasks } from "../services/TaskContext";
import { useI18n } from "../services/I18nContext";
import appConfig from "../app.config.json";
import { Card, Row, Col, Button, Input, Checkbox, Tag } from "../components/common";
import {
    RocketOutlined,
    FolderOpenOutlined,
    CopyOutlined,
    DeploymentUnitOutlined,
    SettingOutlined,
    ArrowRightOutlined,
    CheckCircleOutlined,
    DashboardOutlined,
    SaveOutlined,
    CrownOutlined
} from "@ant-design/icons";

/**
 * Welcome & First-Run Onboarding Page.
 * Introduces core workflows, allows setting the default workspace path,
 * and transitions users smoothly into the Overview Dashboard or feature tabs.
 */
const Welcome = ({ setActiveTab }) => {
    const { selectFolder, addToast, wsConnected } = useTasks();
    const { t } = useI18n();
    const [defaultPath, setDefaultPath] = useState("");
    const [savingPath, setSavingPath] = useState(false);
    const [backendInfo, setBackendInfo] = useState(null);
    const [showOnStartup, setShowOnStartup] = useState(() => {
        const pref = localStorage.getItem("file_organizer_show_welcome");
        return pref !== "false";
    });

    useEffect(() => {
        apiClient.get("/welcome")
            .then(res => setBackendInfo(res.data))
            .catch(() => setBackendInfo(null));

        apiClient.get("/settings/default-path")
            .then(res => {
                if (res.data?.defaultPath) {
                    setDefaultPath(res.data.defaultPath);
                }
            })
            .catch(() => {
                // Non-fatal if backend is still starting
            });
    }, []);

    const handleBrowseWorkspace = async () => {
        const picked = await selectFolder(defaultPath);
        if (picked) {
            setDefaultPath(picked);
        }
    };

    const handleSaveDefaultPath = async () => {
        if (!defaultPath.trim()) {
            addToast("Please select or enter a valid workspace folder path.", "warning");
            return;
        }
        setSavingPath(true);
        try {
            await apiClient.post("/settings/default-path", { path: defaultPath.trim() });
            addToast("Default workspace directory saved.", "success");
        } catch (err) {
            addToast("Could not save default workspace directory.", "error");
        } finally {
            setSavingPath(false);
        }
    };

    const handleToggleStartup = (e) => {
        const checked = e.target.checked;
        setShowOnStartup(checked);
        localStorage.setItem("file_organizer_show_welcome", checked ? "true" : "false");
    };

    const handleEnterDashboard = (targetTab = "overview") => {
        localStorage.setItem("file_organizer_welcome_seen", "true");
        if (typeof setActiveTab === "function") {
            setActiveTab(targetTab);
        }
    };

    const quickWorkflows = [
        {
            key: "organizer",
            title: t("fileOrganizer") || "File Organizer",
            desc: "Automatically sort cluttered folders into structured layouts with safe, reversible undo tracking.",
            icon: <FolderOpenOutlined className="text-xl text-blue-600 dark:text-blue-400" />,
            accent: "bg-blue-50 dark:bg-blue-950/40 border-blue-100 dark:border-blue-900/50",
        },
        {
            key: "duplicates",
            title: t("duplicates") || "Duplicate Cleaner",
            desc: "Locate byte-identical duplicates across drives using parallel hashing and safely prune extras.",
            icon: <CopyOutlined className="text-xl text-indigo-600 dark:text-indigo-400" />,
            accent: "bg-indigo-50 dark:bg-indigo-950/40 border-indigo-100 dark:border-indigo-900/50",
        },
        {
            key: "workspaceExplorer",
            title: t("workspaceExplorer") || "Disk Analyzer",
            desc: "Inspect folder sizes, preview virtual organization trees, and search extracted file metadata.",
            icon: <DeploymentUnitOutlined className="text-xl text-emerald-600 dark:text-emerald-400" />,
            accent: "bg-emerald-50 dark:bg-emerald-950/40 border-emerald-100 dark:border-emerald-900/50",
        },
        {
            key: "settings",
            title: t("settings") || "Settings & Rules",
            desc: "Customize folder layout patterns, global ignore exclusions, thread limits, and cache pruning.",
            icon: <SettingOutlined className="text-xl text-amber-600 dark:text-amber-400" />,
            accent: "bg-amber-50 dark:bg-amber-950/40 border-amber-100 dark:border-amber-900/50",
        },
    ];

    const isBackendUp = Boolean(backendInfo?.status === "UP" || wsConnected);

    return (
        <div className="space-y-6 max-w-6xl mx-auto">
            {/* Hero Section */}
            <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-blue-600 via-indigo-600 to-violet-700 p-8 sm:p-10 text-white shadow-xl border border-white/10">
                <div className="absolute -top-24 -right-24 w-72 h-72 rounded-full bg-white/10 blur-3xl pointer-events-none" />
                <div className="relative z-10 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
                    <div className="space-y-3 max-w-2xl">
                        <div className="flex items-center gap-2.5 flex-wrap">
                            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold bg-white/15 backdrop-blur-md border border-white/20">
                                <RocketOutlined /> Welcome to {appConfig.appName}
                            </span>
                            <Tag className="m-0 border-0 bg-black/20 text-white font-mono text-[11px] px-2.5 py-0.5 rounded-full">
                                v{appConfig.version}
                            </Tag>
                            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-white/10">
                                <span className={`w-2 h-2 rounded-full ${isBackendUp ? "bg-emerald-400 animate-pulse" : "bg-amber-300"}`} />
                                {isBackendUp ? "Backend Connected" : "Connecting to Engine..."}
                            </span>
                        </div>

                        <h1 className="text-3xl sm:text-4xl font-black tracking-tight text-white m-0">
                            {appConfig.subtitle || "Clean and Organize your Files"}
                        </h1>
                        <p className="text-blue-100 text-sm sm:text-base font-medium leading-relaxed m-0">
                            Get started quickly by verifying your default workspace folder or jumping straight into organizing, deduplicating, and analyzing your storage.
                        </p>
                    </div>

                    <div className="shrink-0 flex flex-col sm:flex-row lg:flex-col gap-3">
                        <Button
                            type="primary"
                            size="large"
                            icon={<DashboardOutlined />}
                            onClick={() => handleEnterDashboard("overview")}
                            className="h-11 px-6 rounded-xl font-bold bg-white text-blue-700 hover:bg-blue-50 border-0 shadow-lg flex items-center justify-center gap-2"
                        >
                            <span>Open Dashboard</span>
                            <ArrowRightOutlined />
                        </Button>
                        <Button
                            size="large"
                            icon={<CrownOutlined />}
                            onClick={() => handleEnterDashboard("pricing")}
                            className="h-10 px-5 rounded-xl font-bold bg-white/15 text-white hover:bg-white/25 border border-white/25 flex items-center justify-center gap-2"
                        >
                            <span>Compare Plans</span>
                        </Button>
                    </div>
                </div>
            </div>

            {/* Optional Quick Workspace Setup */}
            <Card className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-sm">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                    <div className="space-y-1">
                        <div className="flex items-center gap-2">
                            <CheckCircleOutlined className="text-emerald-500" />
                            <span className="text-sm font-bold text-slate-800 dark:text-slate-100">
                                Default Workspace Directory
                            </span>
                        </div>
                        <p className="text-xs text-slate-500 dark:text-slate-400 m-0">
                            Pre-populates folder selectors across Organizer, Duplicate Cleaner, and Disk Analyzer.
                        </p>
                    </div>

                    <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-2 flex-1 max-w-xl">
                        <Input
                            value={defaultPath}
                            onChange={(e) => setDefaultPath(e.target.value)}
                            placeholder="Select or type your default directory path..."
                            className="h-9 text-xs font-mono rounded-lg"
                        />
                        <div className="flex items-center gap-2 shrink-0">
                            <Button
                                icon={<FolderOpenOutlined />}
                                onClick={handleBrowseWorkspace}
                                className="h-9 rounded-lg text-xs font-semibold"
                            >
                                Browse
                            </Button>
                            <Button
                                type="primary"
                                icon={<SaveOutlined />}
                                loading={savingPath}
                                onClick={handleSaveDefaultPath}
                                className="h-9 rounded-lg text-xs font-bold bg-blue-600 hover:bg-blue-700"
                            >
                                Save
                            </Button>
                        </div>
                    </div>
                </div>
            </Card>

            {/* Quick Start Workflow Cards */}
            <Row gutter={[16, 16]}>
                {quickWorkflows.map((item) => (
                    <Col xs={24} sm={12} key={item.key}>
                        <Card
                            hoverable
                            onClick={() => handleEnterDashboard(item.key)}
                            className="h-full rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm hover:shadow-md transition-all cursor-pointer"
                        >
                            <div className="flex items-start gap-4">
                                <div className={`w-12 h-12 rounded-xl border flex items-center justify-center shrink-0 ${item.accent}`}>
                                    {item.icon}
                                </div>
                                <div className="flex-1 min-w-0 space-y-1">
                                    <div className="flex items-center justify-between gap-2">
                                        <span className="text-sm font-bold text-slate-800 dark:text-slate-100">
                                            {item.title}
                                        </span>
                                        <ArrowRightOutlined className="text-xs text-slate-400" />
                                    </div>
                                    <p className="text-xs text-slate-500 dark:text-slate-400 leading-relaxed m-0">
                                        {item.desc}
                                    </p>
                                </div>
                            </div>
                        </Card>
                    </Col>
                ))}
            </Row>

            {/* Startup Preference Footer */}
            <div className="flex flex-col sm:flex-row items-center justify-between gap-3 px-2 pt-1 text-xs text-slate-500 dark:text-slate-400">
                <Checkbox checked={showOnStartup} onChange={handleToggleStartup}>
                    <span className="text-xs font-medium text-slate-600 dark:text-slate-300">
                        Show Welcome page on startup
                    </span>
                </Checkbox>
                <span>
                    Tip: You can return to this page anytime from the sidebar navigation.
                </span>
            </div>
        </div>
    );
};

export default Welcome;
