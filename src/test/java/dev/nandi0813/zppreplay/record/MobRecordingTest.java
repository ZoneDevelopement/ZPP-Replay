package dev.nandi0813.zppreplay.record;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.api.Enum.MatchType;
import dev.nandi0813.api.Interface.Match;
import dev.nandi0813.zppreplay.format.ReplayReader;
import dev.nandi0813.zppreplay.format.ReplayReader.Rec;
import dev.nandi0813.zppreplay.storage.ReplayStore;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Mobs are recorded like other entities, at most 64 alive at once; armor stands and players are never recorded as mobs. */
class MobRecordingTest {

    private static final World WORLD = proxy(World.class, method -> defaultValue(method.getReturnType()));

    @TempDir Path temp;

    @Test
    void mobInsideArenaIsWrittenWithItsTypeKey() throws Exception {
        Recording recording = new Recording(match(), 0, 1000, false, Map.of(UUID.randomUUID(), 1), null);
        recording.entitySpawned(entity(org.bukkit.entity.Creeper.class, EntityType.CREEPER, new boolean[] {true}), 10);

        assertEquals(List.of("minecraft:creeper"), spawns(finish(recording, 11)));
    }

    @Test
    void armorStandAndPlayerAreNotRecorded() throws Exception {
        Recording recording = new Recording(match(), 0, 1000, false, Map.of(UUID.randomUUID(), 1), null);
        recording.entitySpawned(entity(ArmorStand.class, EntityType.ARMOR_STAND, new boolean[] {true}), 10);
        recording.entitySpawned(entity(Player.class, EntityType.PLAYER, new boolean[] {true}), 10);

        assertEquals(List.of(), spawns(finish(recording, 11)));
    }

    @Test
    void capCountsOnlyLiveMobs() throws Exception {
        Recording recording = new Recording(match(), 0, 1000, false, Map.of(UUID.randomUUID(), 1), null);
        List<boolean[]> alive = new ArrayList<>();
        for (int i = 0; i < 65; i++) {
            boolean[] flag = {true};
            alive.add(flag);
            recording.entitySpawned(entity(org.bukkit.entity.Creeper.class, EntityType.CREEPER, flag), 10);
        }
        // the 65th mob was ignored; a dead one leaves the tracked list, so the next spawn is recorded
        alive.getFirst()[0] = false;
        recording.tick(11);
        recording.entitySpawned(entity(org.bukkit.entity.Creeper.class, EntityType.CREEPER, new boolean[] {true}), 12);

        assertEquals(65, spawns(finish(recording, 13)).size());
    }

    private List<String> spawns(List<Rec> records) {
        return records.stream()
                .filter(record -> record instanceof Rec.EntitySpawn)
                .map(record -> ((Rec.EntitySpawn) record).entityType())
                .toList();
    }

    /** Finishes the recording into a temp store and returns the records of the saved replay. */
    private List<Rec> finish(Recording recording, int now) throws Exception {
        ReplayStore store = new ReplayStore(temp, Logger.getAnonymousLogger(), RecordProfiler.create(Logger.getAnonymousLogger(), true));
        try {
            recording.finish(now, store);
        } finally {
            store.close();
        }
        Path file;
        try (var paths = Files.list(temp.resolve("replays"))) {
            file = paths.filter(path -> path.toString().endsWith(".zrp")).findFirst().orElseThrow();
        }
        return ReplayReader.read(Files.readAllBytes(file)).records();
    }

    /** A standing entity in the arena centre; {@code alive[0]} turns false to make it invalid, as a dead entity is. */
    private static <T extends Entity> T entity(Class<T> type, EntityType entityType, boolean[] alive) {
        UUID id = UUID.randomUUID();
        return proxy(type, method -> switch (method.getName()) {
            case "getUniqueId" -> id;
            case "getType" -> entityType;
            case "getWorld" -> WORLD;
            case "getX", "getY", "getZ" -> 5D;
            case "isValid" -> alive[0];
            default -> defaultValue(method.getReturnType());
        });
    }

    private static Match match() {
        return proxy(Match.class, method -> switch (method.getName()) {
            case "getArenaWorld" -> WORLD;
            case "getArenaBounds" -> new BoundingBox(0, 0, 0, 10, 10, 10);
            case "getMatchId" -> "mobs";
            case "getLadderName" -> "classic";
            case "getMatchType" -> MatchType.DUEL;
            case "getOriginalArenaName", "getArenaName" -> "arena";
            case "getPlayers", "getBotBodies", "getSpectators" -> List.of();
            default -> defaultValue(method.getReturnType());
        });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        return null;
    }

    private static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> {
            if (method.getDeclaringClass() == Object.class) return switch (method.getName()) {
                case "hashCode" -> System.identityHashCode(self);
                case "equals" -> self == args[0];
                default -> type.getSimpleName() + " proxy";
            };
            return answer.answer(method);
        }));
    }

    @FunctionalInterface private interface Answer {
        Object answer(Method method);
    }
}
