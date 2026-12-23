package com.blaublue1303.bigcreateautocrafter.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.blaublue1303.bigcreateautocrafter.BigCreateAutoCrafter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.loading.FMLPaths;

/** Remembers the Stock Keeper choice per world or server in {@code config/bigcreateautocrafter-selection.properties}. */
final class SelectionStore {
    private static final String FILE = BigCreateAutoCrafter.MODID + "-selection.properties";

    private SelectionStore() {
    }

    /** @return the text saved for the current world, or "" */
    static String load() {
        return read().getProperty(worldKey(), "");
    }

    static void save(String selection) {
        Properties all = read();
        String key = worldKey();
        if (selection.equals(all.getProperty(key, ""))) {
            return;
        }
        if (selection.isEmpty()) {
            all.remove(key);
        } else {
            all.setProperty(key, selection);
        }
        try (Writer writer = Files.newBufferedWriter(file())) {
            all.store(writer, "Big Create Auto Crafter: last choice at the Stock Keeper per world or server");
        } catch (IOException e) {
            BigCreateAutoCrafter.LOGGER.warn("Could not save the Stock Keeper choice", e);
        }
    }

    private static Properties read() {
        Properties all = new Properties();
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                all.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                BigCreateAutoCrafter.LOGGER.warn("Could not read the saved Stock Keeper choice", e);
            }
        }
        return all;
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE);
    }

    /** Folder name of the single-player world, or the address of the server. */
    private static String worldKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null) {
            return "world:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        }
        ServerData server = mc.getCurrentServer();
        return "server:" + (server == null ? "" : server.ip);
    }
}
