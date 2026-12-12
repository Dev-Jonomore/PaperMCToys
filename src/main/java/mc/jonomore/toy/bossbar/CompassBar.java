package mc.jonomore.toy.bossbar;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A bossbar that fakes a compass item: the needle sprite follows the player's yaw, pointing at north. */
public final class CompassBar {
  private static final int FRAMES = 32;
  private static final MiniMessage MM = MiniMessage.miniMessage();
  private static final Map<UUID, Active> ACTIVE = new HashMap<>();
  private static final Map<UUID, Location> TARGETS = new HashMap<>();

  private record Active(BossBar bar, ScheduledTask task) {}

  private static String sprite(int frame) {
    return "<sprite:'minecraft:items':item/compass_%02d>".formatted(frame);
  }

  /**
   * Vanilla's compass model shows compass_16 when the target is straight ahead and steps clockwise
   * through 17..31, 00..15. North is yaw 180, so the target's clockwise angle from the player's facing
   * is (180 - yaw) / 360 of a turn.
   */
  static int frameFor(float yaw, double targetYaw) {
    double turns = (targetYaw - yaw) / 360.0;
    int steps = (int) Math.round(turns * FRAMES);
    return Math.floorMod(16 + steps, FRAMES);
  }

  /** Frame for the player's current facing, aimed at their target (north when none or in another world). */
  private static int frameFor(Player player) {
    Location loc = player.getLocation();
    Location target = TARGETS.get(player.getUniqueId());
    double targetYaw = 180.0;
    if (target != null && target.getWorld() == loc.getWorld()) {
      double dx = target.getX() - loc.getX();
      double dz = target.getZ() - loc.getZ();
      if (dx != 0 || dz != 0) targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
    }
    return frameFor(loc.getYaw(), targetYaw);
  }

  /** Point the compass at a location; null goes back to north. */
  public static void setTarget(Player player, Location target) {
    if (target == null) TARGETS.remove(player.getUniqueId());
    else TARGETS.put(player.getUniqueId(), target.clone());
  }

  private static Component label(int frame) {
    return MM.deserialize("Compass: " + sprite(frame));
  }

  private static Component allFrames() {
    StringBuilder sb = new StringBuilder("Compass: ");
    for (int i = 0; i < FRAMES; i++) sb.append(sprite(i));
    return MM.deserialize(sb.toString());
  }

  public static boolean isShowing(Player player) {
    return ACTIVE.containsKey(player.getUniqueId());
  }

  public static void toggle(Plugin plugin, Player player) {
    if (isShowing(player)) hideBar(player);
    else showBar(plugin, player);
  }

  public static void showBar(Plugin plugin, Player player) {
    if (isShowing(player)) return;
    int frame = frameFor(player);
    BossBar bar = BossBar.bossBar(label(frame), 1, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS);
    int[] last = {frame};
    ScheduledTask task = player.getScheduler().runAtFixedRate(plugin, t -> {
      int f = frameFor(player);
      if (f != last[0]) {
        last[0] = f;
        bar.name(label(f));
      }
    }, () -> remove(player), 1L, 2L);
    ACTIVE.put(player.getUniqueId(), new Active(bar, task));
    player.showBossBar(bar);
    player.sendMessage(allFrames());
  }

  public static void hideBar(Player player) {
    Active a = remove(player);
    if (a != null) player.sendMessage(MM.deserialize("Compass hidden."));
  }

  private static Active remove(Player player) {
    Active a = ACTIVE.remove(player.getUniqueId());
    TARGETS.remove(player.getUniqueId());
    if (a != null) {
      a.task().cancel();
      player.hideBossBar(a.bar());
    }
    return a;
  }
}
