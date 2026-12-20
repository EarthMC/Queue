package net.earthmc.queue;

import net.earthmc.queue.config.QueueConfig.BossBarSettings;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class BossBarManagerTests {

    @Test
    void testFormatTitleActiveAndPaused() {
        BossBarSettings settings = new BossBarSettings(
                true,
                "<yellow>Queue <server> (<subqueue>): <position>/<total>",
                "<red>Paused <server>: <position>/<total>",
                BossBar.Color.YELLOW,
                BossBar.Overlay.PROGRESS
        );

        Component active = BossBarManager.formatTitle(settings, "Towny", "regular", 0, 12, false);
        assertEquals("Queue Towny (regular): 1/12", PlainTextComponentSerializer.plainText().serialize(active));

        Component paused = BossBarManager.formatTitle(settings, "Towny", "priority", 2, 5, true);
        assertEquals("Paused Towny: 3/5", PlainTextComponentSerializer.plainText().serialize(paused));
    }

    @Test
    void testCalculateProgressBounds() {
        assertEquals(1.0f, BossBarManager.calculateProgress(0, 0), 1e-5f);
        assertEquals(1.0f, BossBarManager.calculateProgress(0, 1), 1e-5f);
        assertEquals(1.0f, BossBarManager.calculateProgress(0, 10), 1e-5f);
        assertEquals(0.5f, BossBarManager.calculateProgress(5, 10), 1e-5f);
        assertEquals(0.0f, BossBarManager.calculateProgress(15, 10), 1e-5f);
    }

    @Test
    void testShowUpdateAndHideBossBar() {
        BossBarManager manager = new BossBarManager(() -> BossBarSettings.DEFAULT);
        Audience audience = mock(Audience.class);
        UUID uuid = UUID.randomUUID();

        manager.updatePlayer(uuid, audience, "Towny", "regular", 2, 10, false);

        ArgumentCaptor<BossBar> captor = ArgumentCaptor.forClass(BossBar.class);
        verify(audience, times(1)).showBossBar(captor.capture());
        BossBar bar = captor.getValue();
        assertEquals(0.8f, bar.progress(), 1e-5f);
        assertEquals("Queue for Towny: position 3 of 10", PlainTextComponentSerializer.plainText().serialize(bar.name()));

        // Updating an existing bar should mutate it in-place without calling showBossBar again
        manager.updatePlayer(uuid, audience, "Towny", "regular", 0, 10, false);
        verify(audience, times(1)).showBossBar(any());
        assertEquals(1.0f, bar.progress(), 1e-5f);
        assertEquals("Queue for Towny: position 1 of 10", PlainTextComponentSerializer.plainText().serialize(bar.name()));

        // Hiding should remove and hide the same bar
        manager.hide(uuid, audience);
        verify(audience, times(1)).hideBossBar(bar);
    }

    @Test
    void testDisabledBossBarDoesNotShow() {
        BossBarSettings disabled = new BossBarSettings(false, "text", "paused", BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        BossBarManager manager = new BossBarManager(() -> disabled);
        Audience audience = mock(Audience.class);

        manager.updatePlayer(UUID.randomUUID(), audience, "Towny", "regular", 0, 5, false);
        verify(audience, never()).showBossBar(any());
    }
}
