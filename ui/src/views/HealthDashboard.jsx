import React, { useState, useEffect, useCallback } from "react";
import apiClient from "../services/apiClient";
import { useTasks } from "../services/TaskContext";
import { Card, Row, Col, Table, Tag, Progress, Button, Statistic, Alert, Spin, Badge } from "../components/common";
import { Switch } from "antd";
import {
    HeartOutlined,
    ReloadOutlined,
    CheckCircleOutlined,
    WarningOutlined,
    CloseCircleOutlined,
    DatabaseOutlined,
    CloudServerOutlined,
    ThunderboltOutlined,
    HddOutlined,
    CopyOutlined,
    ClockCircleOutlined
} from "@ant-design/icons";

/**
 * Application Health Matrix & Diagnostics Dashboard.
 * Displays real-time subsystem health checks, JVM/disk resource gauges,
 * and operational telemetry KPIs.
 */
const HealthDashboard = () => {
    const { addToast, wsConnected } = useTasks();
    const [healthData, setHealthData] = useState(null);
    const [telemetryReport, setTelemetryReport] = useState(null);
    const [loading, setLoading] = useState(true);
    const [refreshing, setRefreshing] = useState(false);
    const [autoRefresh, setAutoRefresh] = useState(true);
    const [error, setError] = useState("");

    const fetchHealthMetrics = useCallback(async (isBackground = false) => {
        if (!isBackground) {
            setRefreshing(true);
        }
        try {
            const [matrixRes, reportRes] = await Promise.all([
                apiClient.get("/telemetry/health-matrix"),
                apiClient.get("/telemetry/report").catch(() => ({ data: null })),
            ]);
            setHealthData(matrixRes.data);
            if (reportRes?.data) {
                setTelemetryReport(reportRes.data);
            }
            setError("");
        } catch (err) {
            console.error("[HealthDashboard] Failed to fetch health matrix:", err);
            setError("Unable to reach backend telemetry endpoint (/api/telemetry/health-matrix).");
        } finally {
            setLoading(false);
            setRefreshing(false);
        }
    }, []);

    useEffect(() => {
        fetchHealthMetrics(false);
    }, [fetchHealthMetrics]);

    useEffect(() => {
        if (!autoRefresh) return undefined;
        const interval = setInterval(() => {
            fetchHealthMetrics(true);
        }, 5000);
        return () => clearInterval(interval);
    }, [autoRefresh, fetchHealthMetrics]);

    const handleCopyDiagnostics = () => {
        if (!healthData) return;
        const snapshot = {
            healthMatrix: healthData,
            usageReport: telemetryReport,
            clientWebSocketConnected: wsConnected,
        };
        navigator.clipboard.writeText(JSON.stringify(snapshot, null, 2))
            .then(() => addToast("Health diagnostic snapshot copied to clipboard.", "success"))
            .catch(() => addToast("Failed to copy diagnostics.", "error"));
    };

    const formatUptime = (seconds = 0) => {
        const hrs = Math.floor(seconds / 3600);
        const mins = Math.floor((seconds % 3600) / 60);
        const secs = seconds % 60;
        if (hrs > 0) return `${hrs}h ${mins}m ${secs}s`;
        if (mins > 0) return `${mins}m ${secs}s`;
        return `${secs}s`;
    };

    const getStatusTag = (status) => {
        if (status === "HEALTHY") {
            return (
                <Tag icon={<CheckCircleOutlined />} color="success" className="font-bold uppercase text-[10px] rounded-full px-2.5 py-0.5 border-0">
                    HEALTHY
                </Tag>
            );
        }
        if (status === "DEGRADED") {
            return (
                <Tag icon={<WarningOutlined />} color="warning" className="font-bold uppercase text-[10px] rounded-full px-2.5 py-0.5 border-0">
                    DEGRADED
                </Tag>
            );
        }
        return (
            <Tag icon={<CloseCircleOutlined />} color="error" className="font-bold uppercase text-[10px] rounded-full px-2.5 py-0.5 border-0">
                CRITICAL
            </Tag>
        );
    };

    const columns = [
        {
            title: <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">Subsystem</span>,
            dataIndex: "name",
            key: "name",
            render: (text, record) => (
                <div>
                    <div className="font-bold text-xs text-slate-800 dark:text-slate-100">{text}</div>
                    <div className="text-[10px] text-slate-400 font-semibold">{record.category}</div>
                </div>
            ),
        },
        {
            title: <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">Status</span>,
            dataIndex: "status",
            key: "status",
            render: (status) => getStatusTag(status),
        },
        {
            title: <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">Load / Utilization</span>,
            dataIndex: "utilizationPercent",
            key: "utilizationPercent",
            width: 180,
            render: (val, record) => {
                const percent = Math.min(100, Math.max(0, Number(val) || 0));
                const strokeColor = record.status === "CRITICAL"
                    ? "#ef4444"
                    : (record.status === "DEGRADED" ? "#f59e0b" : "#10b981");
                return (
                    <Progress
                        percent={percent}
                        size="small"
                        strokeColor={strokeColor}
                        format={(p) => `${p}%`}
                    />
                );
            },
        },
        {
            title: <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">Live Diagnostic Summary</span>,
            dataIndex: "summary",
            key: "summary",
            render: (text) => (
                <span className="text-xs font-mono text-slate-600 dark:text-slate-300">{text}</span>
            ),
        },
    ];

    if (loading) {
        return (
            <div className="flex flex-col items-center justify-center min-h-[50vh] space-y-3">
                <Spin size="large" />
                <p className="text-slate-500 text-xs font-semibold">Collecting Application Health Matrix...</p>
            </div>
        );
    }

    const overallStatus = healthData?.overallStatus || "CRITICAL";
    const jvm = healthData?.jvm || {};
    const storage = healthData?.storage || {};
    const matrix = Array.isArray(healthData?.matrix) ? healthData.matrix : [];

    const totalTasks = Number(telemetryReport?.total_tasks_run || 0);
    const completedTasks = Number(telemetryReport?.tasks_completed_successfully || 0);
    const successRate = totalTasks > 0 ? Math.round((completedTasks * 100) / totalTasks) : 100;

    const bannerGradient = overallStatus === "HEALTHY"
        ? "from-emerald-600 via-teal-600 to-cyan-700"
        : (overallStatus === "DEGRADED"
            ? "from-amber-500 via-orange-600 to-amber-700"
            : "from-rose-600 via-red-600 to-rose-800");

    return (
        <div className="space-y-6 max-w-7xl mx-auto">
            {error && (
                <Alert
                    type="error"
                    message="Telemetry Unavailable"
                    description={error}
                    showIcon
                    className="rounded-xl"
                />
            )}

            {/* Overall Health Header */}
            <div className={`relative overflow-hidden rounded-3xl bg-gradient-to-br ${bannerGradient} p-7 sm:p-8 text-white shadow-xl`}>
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-5">
                    <div className="space-y-2">
                        <div className="flex items-center gap-2.5 flex-wrap">
                            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold bg-white/15 border border-white/20">
                                <HeartOutlined /> Application Health Matrix
                            </span>
                            <Tag className="m-0 border-0 bg-black/25 text-white font-black uppercase text-[11px] px-3 py-0.5 rounded-full">
                                {overallStatus}
                            </Tag>
                        </div>
                        <h1 className="text-2xl sm:text-3xl font-black tracking-tight text-white m-0">
                            System Diagnostics &amp; Telemetry Dashboard
                        </h1>
                        <p className="text-white/85 text-xs sm:text-sm font-medium m-0 flex items-center gap-3 flex-wrap">
                            <span className="inline-flex items-center gap-1">
                                <ClockCircleOutlined /> Uptime: {formatUptime(healthData?.uptimeSeconds)}
                            </span>
                            <span>&bull;</span>
                            <span>CPU Cores: {jvm.availableProcessors || "-"}</span>
                            <span>&bull;</span>
                            <span>WS Stream: {wsConnected ? "Connected" : "Reconnecting"}</span>
                        </p>
                    </div>

                    <div className="flex flex-wrap items-center gap-3">
                        <div className="flex items-center gap-2 bg-white/15 px-3 py-1.5 rounded-xl border border-white/20">
                            <span className="text-xs font-semibold">Auto-Refresh (5s)</span>
                            <Switch size="small" checked={autoRefresh} onChange={setAutoRefresh} />
                        </div>
                        <Button
                            icon={<ReloadOutlined spin={refreshing} />}
                            onClick={() => fetchHealthMetrics(false)}
                            className="h-9 rounded-xl font-bold bg-white text-slate-800 border-0 hover:bg-slate-100"
                        >
                            Refresh
                        </Button>
                        <Button
                            icon={<CopyOutlined />}
                            onClick={handleCopyDiagnostics}
                            className="h-9 rounded-xl font-bold bg-black/25 text-white border border-white/20 hover:bg-black/35"
                        >
                            Copy JSON
                        </Button>
                    </div>
                </div>
            </div>

            {/* Resource & Operational KPI Cards */}
            <Row gutter={[16, 16]}>
                <Col xs={24} sm={12} lg={6}>
                    <Card className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm h-full">
                        <div className="flex items-center justify-between mb-2">
                            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">JVM Heap Usage</span>
                            <CloudServerOutlined className="text-blue-500 text-base" />
                        </div>
                        <Statistic
                            value={`${jvm.heapUsedMb ?? 0} / ${jvm.heapMaxMb ?? 0} MB`}
                            styles={{ content: { fontSize: "20px", fontWeight: 800 } }}
                        />
                        <Progress
                            percent={Number(jvm.heapUsagePercent || 0)}
                            size="small"
                            className="mt-2"
                            strokeColor={jvm.heapUsagePercent > 80 ? "#ef4444" : "#2563eb"}
                        />
                    </Card>
                </Col>

                <Col xs={24} sm={12} lg={6}>
                    <Card className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm h-full">
                        <div className="flex items-center justify-between mb-2">
                            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Workspace Free Space</span>
                            <HddOutlined className="text-emerald-500 text-base" />
                        </div>
                        <Statistic
                            value={storage.workspaceFreeMb >= 1024
                                ? `${(storage.workspaceFreeMb / 1024).toFixed(1)} GB`
                                : `${storage.workspaceFreeMb ?? 0} MB`}
                            styles={{ content: { fontSize: "20px", fontWeight: 800 } }}
                        />
                        <Progress
                            percent={Math.min(100, Math.round(100 - Number(storage.workspaceFreePercent || 0)))}
                            size="small"
                            className="mt-2"
                            status="normal"
                            format={() => `${storage.workspaceFreePercent ?? 0}% free`}
                        />
                    </Card>
                </Col>

                <Col xs={24} sm={12} lg={6}>
                    <Card className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm h-full">
                        <div className="flex items-center justify-between mb-2">
                            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Task Success Rate</span>
                            <ThunderboltOutlined className="text-indigo-500 text-base" />
                        </div>
                        <Statistic
                            value={`${successRate}%`}
                            styles={{ content: { fontSize: "20px", fontWeight: 800 } }}
                        />
                        <p className="text-[11px] text-slate-500 font-semibold mt-2 m-0">
                            {completedTasks} completed / {totalTasks} total runs ({telemetryReport?.app_crashes ?? 0} crashes)
                        </p>
                    </Card>
                </Col>

                <Col xs={24} sm={12} lg={6}>
                    <Card className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm h-full">
                        <div className="flex items-center justify-between mb-2">
                            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Indexed Files</span>
                            <DatabaseOutlined className="text-amber-500 text-base" />
                        </div>
                        <Statistic
                            value={telemetryReport?.total_files_indexed ?? 0}
                            styles={{ content: { fontSize: "20px", fontWeight: 800 } }}
                        />
                        <p className="text-[11px] text-slate-500 font-semibold mt-2 m-0 truncate" title={storage.dataDir}>
                            Data Dir: {storage.dataDir || "Default"}
                        </p>
                    </Card>
                </Col>
            </Row>

            {/* Subsystem Health Matrix Table */}
            <Card
                className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm"
                title={
                    <div className="flex items-center justify-between flex-wrap gap-2 py-1">
                        <div className="flex items-center gap-2">
                            <span className="text-sm font-black text-slate-800 dark:text-slate-100">
                                Subsystem Health Matrix
                            </span>
                            <Badge count={matrix.length} style={{ backgroundColor: "#2563eb" }} size="small" />
                        </div>
                        <span className="text-[11px] text-slate-400 font-medium">
                            Last sampled: {healthData?.generatedAt ? new Date(healthData.generatedAt).toLocaleTimeString() : "N/A"}
                        </span>
                    </div>
                }
            >
                <Table
                    dataSource={matrix}
                    columns={columns}
                    rowKey="id"
                    pagination={false}
                    size="middle"
                />
            </Card>
        </div>
    );
};

export default HealthDashboard;
