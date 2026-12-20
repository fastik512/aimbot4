package com.example.aimbot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

public class AimbotConfig {
    public boolean enabled = false;
    public boolean espEnabled = false;
    public double radius = 3.2;
    public float turnSpeed = 180.0f;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File FILE = FabricLoader.getInstance().getConfigDir().resolve("aimbot.json").toFile();

    public static AimbotConfig load() {
        if (FILE.exists()) {
            try (FileReader reader = new FileReader(FILE)) {
                AimbotConfig cfg = GSON.fromJson(reader, AimbotConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception ignored) {}
        }
        return new AimbotConfig();
    }

    public void save() {
        try (FileWriter writer = new FileWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception ignored) {}
    }

    public Screen createScreen(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("Aimbot 3.2 + ESP Settings"));

        ConfigEntryBuilder entry = builder.entryBuilder();
        var category = builder.getOrCreateCategory(Text.literal("General"));

        category.addEntry(entry.startBooleanToggle(Text.literal("Aimbot Enabled"), enabled)
                .setDefaultValue(false)
                .setSaveConsumer(v -> enabled = v)
                .build());

        category.addEntry(entry.startBooleanToggle(Text.literal("ESP Enabled"), espEnabled)
                .setDefaultValue(false)
                .setSaveConsumer(v -> espEnabled = v)
                .build());

        category.addEntry(entry.startDoubleField(Text.literal("Radius (blocks)"), radius)
                .setDefaultValue(3.2)
                .setMin(1.0)
                .setMax(6.0)
                .setSaveConsumer(v -> radius = v)
                .build());

        category.addEntry(entry.startFloatField(Text.literal("Turn Speed (deg/sec)"), turnSpeed)
                .setDefaultValue(180.0f)
                .setMin(30.0f)
                .setMax(3600.0f)
                .setSaveConsumer(v -> turnSpeed = v)
                .build());

        builder.setSavingRunnable(() -> {
            this.save();
            AimbotMod.CONFIG = this;
        });

        return builder.build();
    }
}
