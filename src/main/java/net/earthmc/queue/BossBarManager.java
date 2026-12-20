package net.earthmc.queue;

import com.velocitypowered.api.proxy.Player;
import net.earthmc.queue.config.QueueConfig.BossBarSettings;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class BossBarManager {
    private final Supplier<BossBarSettings> settingsSupplier;
    private final Map<UUID, BossBar> activeBars = new ConcurrentHashMap<>();

    public BossBarManager(final Supplier<BossBarSettings> settingsSupplier) {
        this.settingsSupplier = settingsSupplier;
    }

    public void updateQueue(final Queue queue) {
        final BossBarSettings settings = settingsSupplier.get();
        if (!settings.enabled()) {
            return;
        }

        final boolean paused = queue.paused();
        for (final SubQueue subQueue : queue.getSubQueues()) {
            final Deque<QueuedPlayer> players = subQueue.players();
            final int total = players.size();
            int index = 0;
            for (final QueuedPlayer player : players) {
                updatePlayer(player.uuid(), player, queue.getServerFormatted(), subQueue.name(), index, total, paused);
                index++;
            }
        }
    }

    public void updatePlayer(
            final UUID uuid,
            final Audience audience,
            final String serverName,
            final String subQueueName,
            final int position,
            final int total,
            final boolean paused
    ) {
        final BossBarSettings settings = settingsSupplier.get();
        if (!settings.enabled()) {
            hide(uuid, audience);
            return;
        }

        final Component title = formatTitle(settings, serverName, subQueueName, position, total, paused);
        final float progress = calculateProgress(position, total);

        final BossBar existing = activeBars.get(uuid);
        if (existing != null) {
            existing.name(title);
            existing.progress(progress);
            existing.color(settings.color());
            existing.overlay(settings.overlay());
        } else {
            final BossBar created = BossBar.bossBar(title, progress, settings.color(), settings.overlay());
            activeBars.put(uuid, created);
            audience.showBossBar(created);
        }
    }

    public void hide(final QueuedPlayer player) {
        hide(player.uuid(), player);
    }

    public void hide(final Player player) {
        hide(player.getUniqueId(), player);
    }

    public void hide(final UUID uuid, final Audience audience) {
        final BossBar bar = activeBars.remove(uuid);
        if (bar != null) {
            audience.hideBossBar(bar);
        }
    }

    public void hideAll(final Iterable<Player> onlinePlayers) {
        for (final Player player : onlinePlayers) {
            hide(player);
        }
        activeBars.clear();
    }

    public static Component formatTitle(
            final BossBarSettings settings,
            final String serverName,
            final String subQueueName,
            final int position,
            final int total,
            final boolean paused
    ) {
        final String template = paused ? settings.pausedText() : settings.text();
        final TagResolver placeholders = TagResolver.resolver(
                Placeholder.unparsed("server", serverName),
                Placeholder.unparsed("subqueue", subQueueName),
                Placeholder.unparsed("position", String.valueOf(position + 1)),
                Placeholder.unparsed("total", String.valueOf(Math.max(total, 1)))
        );
        return MiniMessage.miniMessage().deserialize(template, placeholders);
    }

    public static float calculateProgress(final int position, final int total) {
        if (total <= 1) {
            return 1.0f;
        }
        final float progress = 1.0f - ((float) position / (float) total);
        return Math.max(0.0f, Math.min(1.0f, progress));
    }
}
