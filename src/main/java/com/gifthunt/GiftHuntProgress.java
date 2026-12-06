package com.gifthunt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

public final class GiftHuntProgress {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("gifthunt_progress.json");
    private static final Type SET_TYPE = new TypeToken<HashSet<String>>() {}.getType();

    private static final Set<String> finished = new HashSet<>();

    private GiftHuntProgress() {}

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                Set<String> loaded = GSON.fromJson(reader, SET_TYPE);
                if (loaded != null) {
                    finished.clear();
                    finished.addAll(loaded);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(finished, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean isFinished(GiftLocation loc) {
        return finished.contains(loc.key());
    }

    public static boolean markFinished(GiftLocation loc) {
        if (finished.add(loc.key())) {
            save();
            return true;
        }
        return false;
    }

    public static int markAllFinished() {
        int added = 0;
        for (GiftLocation loc : GiftLocations.LOCATIONS) {
            if (finished.add(loc.key())) {
                added++;
            }
        }
        if (added > 0) {
            save();
        }
        return added;
    }

    public static void reset() {
        finished.clear();
        save();
    }

    public static int finishedCount() {
        int count = 0;
        for (GiftLocation loc : GiftLocations.LOCATIONS) {
            if (isFinished(loc)) {
                count++;
            }
        }
        return count;
    }
}
