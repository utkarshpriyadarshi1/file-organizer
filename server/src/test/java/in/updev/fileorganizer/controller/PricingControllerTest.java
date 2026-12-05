package in.updev.fileorganizer.controller;

import in.updev.fileorganizer.services.PricingService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PricingControllerTest {

    @Test
    void exposesTiersAndSelectionEndpoint() throws Exception {
        PricingService pricingService = Mockito.mock(PricingService.class);
        Mockito.when(pricingService.getTiersWithCurrentState()).thenReturn(Map.of(
                "activeTier", "FREEMIUM",
                "billingCycle", "MONTHLY",
                "tiers", List.of(
                        Map.of("code", "FREEMIUM", "name", "Freemium", "monthlyPriceUsd", 0),
                        Map.of("code", "BASIC", "name", "Basic", "monthlyPriceUsd", 9),
                        Map.of("code", "PRO", "name", "Pro", "monthlyPriceUsd", 24),
                        Map.of("code", "MAX", "name", "Max", "monthlyPriceUsd", 59)
                )
        ));
        Mockito.when(pricingService.selectTier("MAX", "ANNUAL")).thenReturn(Map.of(
                "activeTier", "MAX",
                "billingCycle", "ANNUAL"
        ));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new PricingController(pricingService))
                .build();

        mockMvc.perform(get("/api/pricing/tiers").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTier").value("FREEMIUM"))
                .andExpect(jsonPath("$.tiers.length()").value(4))
                .andExpect(jsonPath("$.tiers[3].code").value("MAX"));

        mockMvc.perform(post("/api/pricing/select")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tier\":\"MAX\",\"billingCycle\":\"ANNUAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTier").value("MAX"))
                .andExpect(jsonPath("$.billingCycle").value("ANNUAL"));
    }
}
