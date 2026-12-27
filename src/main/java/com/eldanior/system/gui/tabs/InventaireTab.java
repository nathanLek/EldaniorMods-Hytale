package com.eldanior.system.gui.tabs;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;

public class InventaireTab {

    public static String translate(String key) {
        if (key == null || key.isEmpty()) return null;
        try {
            String result = I18nModule.get().getMessage("en_us", key);
            if (result != null && !result.isEmpty() && !result.equals(key)) return result;
        } catch (Exception e) { EldaniorLogger.error("InventaireTab", e); }
        return null;
    }

    public static String formatItemName(String itemId) {
        // "Hytale:iron_sword" -> "Iron Sword"
        String id = itemId;
        int colon = id.indexOf(':');
        if (colon >= 0) id = id.substring(colon + 1);

        String[] parts = id.replace("_", " ").split(" ");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) sb.append(part.substring(1));
            }
        }
        return sb.toString();
    }
}
