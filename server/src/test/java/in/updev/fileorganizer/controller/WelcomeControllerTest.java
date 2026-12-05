package in.updev.fileorganizer.controller;

import in.updev.fileorganizer.config.AppPaths;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WelcomeControllerTest {

    private final AppPaths appPaths = new AppPaths("/data", "/workspace");
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new WelcomeController(appPaths))
            .build();

    @Test
    void returnsWelcomeHtmlPage() throws Exception {
        mockMvc.perform(get("/welcome").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Welcome to File Organizer")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/data")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/workspace")));
    }

    @Test
    void returnsRootWelcomeHtmlWhenUiNotBundled() throws Exception {
        mockMvc.perform(get("/").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Welcome to File Organizer")));
    }

    @Test
    void returnsWelcomeJsonPayload() throws Exception {
        mockMvc.perform(get("/api/welcome").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.application").value("File Organizer"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.dataDir").value("/data"))
                .andExpect(jsonPath("$.defaultWorkspaceDir").value("/workspace"))
                .andExpect(jsonPath("$.endpoints.heartbeat").value("/api/telemetry/heartbeat"));
    }

    @Test
    void returnsHelpGuidesJsonArray() throws Exception {
        mockMvc.perform(get("/api/help/guides").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray());
    }
}
