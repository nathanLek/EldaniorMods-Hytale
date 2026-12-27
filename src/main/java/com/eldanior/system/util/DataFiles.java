package com.eldanior.system.util;

import com.eldanior.system.config.EldaniorLogger;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Donnees generees par les scripts (scripts/...) et livrees en JSON dans le mod (/eldanior/*.json) au lieu de grandes classes
 * Java generees (2026-12-23) : catalogue des classes, degats des runes, butins des monstres, pages de passifs, talents...
 */
public final class DataFiles {

    private DataFiles() {}

    /** Objet JSON racine de la ressource ; objet vide (et erreur au journal) si elle manque ou est illisible. */
    public static JsonObject object(String resource) {
        JsonElement e = read(resource);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    private static JsonElement read(String resource) {
        try (InputStream in = DataFiles.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException(resource + " absent du mod");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            EldaniorLogger.error("[Donnees] lecture de " + resource, e);
            return null;
        }
    }
}
