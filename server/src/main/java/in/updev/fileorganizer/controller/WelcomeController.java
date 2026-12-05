package in.updev.fileorganizer.controller;

import in.updev.fileorganizer.config.AppPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides welcome pages for both browser visitors and REST API consumers
 * when running the backend standalone or bundled with static UI assets.
 */
@Controller
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class WelcomeController {

    private static final String APP_NAME = "File Organizer";
    private static final String APP_VERSION = "1.0.0";

    private final AppPaths appPaths;

    /**
     * Serves the bundled React SPA when static/index.html is packaged;
     * otherwise renders the standalone backend HTML welcome page.
     */
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public Object rootHtml() {
        if (hasBundledUi()) {
            return "forward:/index.html";
        }
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(buildHtmlWelcomePage());
    }

    /**
     * Explicit backend welcome page endpoint, always returning the server status HTML.
     */
    @GetMapping(value = "/welcome", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public ResponseEntity<String> welcomeHtml() {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(buildHtmlWelcomePage());
    }

    /**
     * JSON welcome & service discovery payload for API clients and health tools.
     */
    @GetMapping(value = {"/", "/welcome", "/api", "/api/welcome"}, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<Map<String, Object>> welcomeJson() {
        Map<String, Object> endpoints = new LinkedHashMap<>();
        endpoints.put("welcomeHtml", "/welcome");
        endpoints.put("heartbeat", "/api/telemetry/heartbeat");
        endpoints.put("healthMatrix", "/api/telemetry/health-matrix");
        endpoints.put("telemetryReport", "/api/telemetry/report");
        endpoints.put("pricing", "/api/pricing/tiers");
        endpoints.put("activeTasks", "/api/tasks/active");
        endpoints.put("organize", "/api/organize");
        endpoints.put("duplicates", "/api/duplicates/find");
        endpoints.put("workspaceExplorer", "/api/workspace/explorer");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("application", APP_NAME);
        payload.put("version", APP_VERSION);
        payload.put("status", "UP");
        payload.put("message", "Welcome to File Organizer Backend API");
        payload.put("uiBundled", hasBundledUi());
        payload.put("dataDir", appPaths.getDataDir());
        payload.put("defaultWorkspaceDir", appPaths.getDefaultWorkspaceDir());
        payload.put("websocket", "/ws/progress");
        payload.put("timestamp", Instant.now().toString());
        payload.put("endpoints", endpoints);

        return ResponseEntity.ok(payload);
    }

    /**
     * Serves bundled Markdown help guides for non-Electron web, Docker, Kubernetes, Cloud, and Serverless deployments.
     */
    @GetMapping(value = "/api/help/guides", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<List<Map<String, String>>> getHelpGuides() {
        List<String> guideNames = List.of("file-organizer", "duplicate-cleaner", "advanced-settings");
        List<Map<String, String>> guides = new ArrayList<>();

        for (String name : guideNames) {
            String content = loadGuideContent(name + ".md");
            if (content != null) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("name", name);
                item.put("content", content);
                guides.add(item);
            }
        }
        return ResponseEntity.ok(guides);
    }

    private String loadGuideContent(String fileName) {
        List<String> classpathCandidates = List.of("static/help/" + fileName, "help/" + fileName);
        for (String cp : classpathCandidates) {
            ClassPathResource resource = new ClassPathResource(cp);
            if (resource.exists()) {
                try (var is = resource.getInputStream()) {
                    return new String(is.readAllBytes(), StandardCharsets.UTF_8);
                } catch (Exception ignored) {
                    // Fallback to next candidate
                }
            }
        }

        List<Path> fsCandidates = List.of(
                Paths.get("wiki", "help", fileName),
                Paths.get("..", "wiki", "help", fileName)
        );
        for (Path path : fsCandidates) {
            if (Files.exists(path)) {
                try {
                    return Files.readString(path, StandardCharsets.UTF_8);
                } catch (Exception ignored) {
                    // Fallback to next candidate
                }
            }
        }
        return null;
    }

    private boolean hasBundledUi() {
        return new ClassPathResource("static/index.html").exists();
    }

    private String buildHtmlWelcomePage() {
        String safeDataDir = HtmlUtils.htmlEscape(appPaths.getDataDir());
        String safeWorkspaceDir = HtmlUtils.htmlEscape(appPaths.getDefaultWorkspaceDir());
        String uiBadge = hasBundledUi()
                ? "<a href=\"/\" class=\"btn\">Open Web UI</a>"
                : "<span class=\"pill muted\">API Mode (UI served separately or via Electron)</span>";

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                    <title>File Organizer Backend - Welcome</title>
                    <style>
                        :root { color-scheme: light dark; }
                        body {
                            margin: 0;
                            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                            background: #0f172a;
                            color: #e2e8f0;
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            min-height: 100vh;
                            padding: 24px;
                        }
                        .card {
                            max-width: 720px;
                            width: 100%;
                            background: #1e293b;
                            border: 1px solid #334155;
                            border-radius: 18px;
                            padding: 32px;
                            box-shadow: 0 20px 50px rgba(0, 0, 0, 0.35);
                        }
                        .header { display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap; }
                        h1 { margin: 0; font-size: 1.75rem; color: #f8fafc; }
                        .subtitle { margin: 8px 0 24px; color: #94a3b8; font-size: 0.95rem; }
                        .pill {
                            display: inline-flex;
                            align-items: center;
                            gap: 8px;
                            padding: 6px 12px;
                            border-radius: 999px;
                            font-size: 0.78rem;
                            font-weight: 700;
                            background: rgba(16, 185, 129, 0.15);
                            color: #34d399;
                            border: 1px solid rgba(52, 211, 153, 0.35);
                        }
                        .pill.muted {
                            background: rgba(148, 163, 184, 0.12);
                            color: #cbd5e1;
                            border-color: rgba(148, 163, 184, 0.25);
                        }
                        .grid {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
                            gap: 12px;
                            margin-bottom: 24px;
                        }
                        .box {
                            background: #0f172a;
                            border: 1px solid #334155;
                            border-radius: 12px;
                            padding: 14px;
                        }
                        .label { font-size: 0.72rem; text-transform: uppercase; letter-spacing: 0.06em; color: #64748b; font-weight: 700; }
                        .val { margin-top: 6px; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 0.85rem; word-break: break-all; color: #e2e8f0; }
                        ul { list-style: none; padding: 0; margin: 0 0 24px; display: grid; gap: 8px; }
                        li a {
                            display: flex;
                            justify-content: space-between;
                            padding: 10px 14px;
                            background: #0f172a;
                            border: 1px solid #334155;
                            border-radius: 10px;
                            color: #60a5fa;
                            text-decoration: none;
                            font-size: 0.88rem;
                            font-weight: 600;
                        }
                        li a:hover { border-color: #3b82f6; background: #172554; }
                        .btn {
                            display: inline-block;
                            padding: 8px 16px;
                            border-radius: 10px;
                            background: #2563eb;
                            color: #ffffff;
                            text-decoration: none;
                            font-weight: 700;
                            font-size: 0.85rem;
                        }
                    </style>
                </head>
                <body>
                    <div class="card">
                        <div class="header">
                            <h1>Welcome to File Organizer</h1>
                            <span class="pill">Backend Online &bull; v1.0.0</span>
                        </div>
                        <p class="subtitle">
                            Local &amp; Cloud File Organization, Deduplication, and Storage Analytics Engine.
                        </p>
                        <div class="grid">
                            <div class="box">
                                <div class="label">App Data Directory</div>
                                <div class="val">{{DATA_DIR}}</div>
                            </div>
                            <div class="box">
                                <div class="label">Default Workspace</div>
                                <div class="val">{{WORKSPACE_DIR}}</div>
                            </div>
                        </div>
                        <ul>
                            <li><a href="/api/welcome"><span>Service Discovery &amp; Endpoints JSON</span><span>/api/welcome</span></a></li>
                            <li><a href="/api/telemetry/heartbeat"><span>Server Health &amp; Memory Heartbeat</span><span>/api/telemetry/heartbeat</span></a></li>
                            <li><a href="/api/tasks/active"><span>Active Background Tasks</span><span>/api/tasks/active</span></a></li>
                            <li><a href="/api/telemetry/report"><span>Usage Telemetry Report</span><span>/api/telemetry/report</span></a></li>
                        </ul>
                        <div>{{UI_BADGE}}</div>
                    </div>
                </body>
                </html>
                """
                .replace("{{DATA_DIR}}", safeDataDir)
                .replace("{{WORKSPACE_DIR}}", safeWorkspaceDir)
                .replace("{{UI_BADGE}}", uiBadge);
    }
}
