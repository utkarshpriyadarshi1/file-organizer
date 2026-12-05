package in.updev.fileorganizer.controller;

import in.updev.fileorganizer.services.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/pricing")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class PricingController {

    private final PricingService pricingService;

    @GetMapping("/tiers")
    public ResponseEntity<Map<String, Object>> getTiers() {
        return ResponseEntity.ok(pricingService.getTiersWithCurrentState());
    }

    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentTier() {
        return ResponseEntity.ok(pricingService.getCurrentSubscription());
    }

    @PostMapping("/select")
    public ResponseEntity<?> selectTier(@RequestBody Map<String, String> payload) throws Exception {
        String tier = payload != null ? payload.get("tier") : null;
        String billingCycle = payload != null ? payload.getOrDefault("billingCycle", "MONTHLY") : "MONTHLY";
        try {
            return ResponseEntity.ok(pricingService.selectTier(tier, billingCycle));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }
}
