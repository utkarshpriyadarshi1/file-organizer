package in.updev.fileorganizer.services;

import in.updev.fileorganizer.entities.AppSetting;
import in.updev.fileorganizer.repositories.AppSettingRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;

class PricingServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void returnsAllFourTiersAndDefaultsToFreemium() {
        AppSettingRepository repo = Mockito.mock(AppSettingRepository.class);
        SqliteWriteQueueService writeQueue = Mockito.mock(SqliteWriteQueueService.class);
        Mockito.when(repo.findByKey(PricingService.SETTING_KEY_TIER)).thenReturn(Optional.empty());
        Mockito.when(repo.findByKey(PricingService.SETTING_KEY_CYCLE)).thenReturn(Optional.empty());

        PricingService service = new PricingService(repo, writeQueue);
        Map<String, Object> result = service.getTiersWithCurrentState();

        assertEquals("FREEMIUM", result.get("activeTier"));
        assertEquals("MONTHLY", result.get("billingCycle"));

        List<Map<String, Object>> tiers = (List<Map<String, Object>>) result.get("tiers");
        assertEquals(4, tiers.size());
        assertEquals("FREEMIUM", tiers.get(0).get("code"));
        assertEquals("BASIC", tiers.get(1).get("code"));
        assertEquals("PRO", tiers.get(2).get("code"));
        assertEquals("MAX", tiers.get(3).get("code"));
    }

    @Test
    void selectsProAndMaxTierAndRejectsUnknownTier() throws Exception {
        AppSettingRepository repo = Mockito.mock(AppSettingRepository.class);
        SqliteWriteQueueService writeQueue = Mockito.mock(SqliteWriteQueueService.class);

        Mockito.when(writeQueue.executeWrite(any())).thenAnswer(invocation -> {
            Callable<?> callable = invocation.getArgument(0);
            return callable.call();
        });
        Mockito.when(repo.findByKey(any())).thenReturn(Optional.empty());
        Mockito.when(repo.save(any(AppSetting.class))).thenAnswer(i -> i.getArgument(0));

        PricingService service = new PricingService(repo, writeQueue);
        Map<String, Object> proResult = service.selectTier("pro", "annual");
        assertEquals("PRO", proResult.get("activeTier"));
        assertEquals("ANNUAL", proResult.get("billingCycle"));

        Map<String, Object> maxResult = service.selectTier("MAX", "MONTHLY");
        assertEquals("MAX", maxResult.get("activeTier"));
        assertEquals("MONTHLY", maxResult.get("billingCycle"));

        assertThrows(IllegalArgumentException.class, () -> service.selectTier("ENTERPRISE", "MONTHLY"));
    }
}
