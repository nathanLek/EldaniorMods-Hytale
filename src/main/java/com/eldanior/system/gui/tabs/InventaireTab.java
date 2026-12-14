package com.eldanior.system.gui.tabs;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;

public class InventaireTab {

    private static void renderSlot(UICommandBuilder ui, String slotId, ItemStack item) {
        String iconPath = slotId + " #Icon";
        String qtyPath = slotId + " #Qty";

        boolean hasItem = item != null && !item.isEmpty();
        ui.set(iconPath + ".Visible", hasItem);

        if (hasItem) {
            ui.set(iconPath + ".ItemId", item.getItemId());
            ui.set(qtyPath + ".Text", item.getQuantity() > 1 ? String.valueOf(item.getQuantity()) : "");
            ui.set(slotId + ".TooltipText", buildTooltip(item));
        } else {
            ui.set(qtyPath + ".Text", "");
            ui.set(slotId + ".TooltipText", "");
        }
    }

    private static String buildTooltip(ItemStack stack) {
        StringBuilder sb = new StringBuilder();

        // === NOM ===
        String name = getTranslatedName(stack);
        sb.append(name);

        try {
            Item itemConfig = stack.getItem();
            if (itemConfig == null) return name;

            // === RARETE ===
            try {
                int qualityIdx = itemConfig.getQualityIndex();
                var qualityMap = ItemQuality.getAssetMap();
                if (qualityMap != null) {
                    ItemQuality quality = qualityMap.getAsset(qualityIdx);
                    if (quality != null) {
                        String rarityName = translate(quality.getLocalizationKey());
                        if (rarityName == null) rarityName = formatItemName(quality.getId());
                        sb.append("\n").append(rarityName);
                    }
                }
            } catch (Exception e) { EldaniorLogger.error("InventaireTab", e); }

            // === DESCRIPTION ===
            try {
                String descKey = itemConfig.getDescriptionTranslationKey();
                String desc = translate(descKey);
                if (desc != null && !desc.isEmpty()) {
                    sb.append("\n");
                    sb.append("\n\"").append(desc).append("\"");
                }
            } catch (Exception e) { EldaniorLogger.error("InventaireTab", e); }

            // === INFOS GENERALES ===
            boolean hasInfo = false;

            if (stack.getQuantity() > 1) {
                if (!hasInfo) { sb.append("\n\n---- Infos ----"); hasInfo = true; }
                sb.append("\nQuantite : ").append(stack.getQuantity()).append(" / ").append(itemConfig.getMaxStack());
            }

            int level = itemConfig.getItemLevel();
            if (level > 0) {
                if (!hasInfo) { sb.append("\n\n---- Infos ----"); hasInfo = true; }
                sb.append("\nNiveau : ").append(level);
            }

            double dur = stack.getDurability();
            double maxDur = stack.getMaxDurability();
            if (maxDur > 0) {
                if (!hasInfo) { sb.append("\n\n---- Infos ----"); hasInfo = true; }
                int pct = (int) ((dur / maxDur) * 100);
                sb.append("\nDurabilite : ").append((int) dur).append(" / ").append((int) maxDur)
                  .append(" (").append(pct).append("%)");
            }

            // === EQUIPEMENT ===
            boolean hasEquip = false;

            if (itemConfig.getArmor() != null) {
                var armor = itemConfig.getArmor();
                sb.append("\n\n---- Armure ----");
                hasEquip = true;
                if (armor.getArmorSlot() != null) {
                    sb.append("\nEmplacement : ").append(formatItemName(armor.getArmorSlot().name()));
                }
                double resist = armor.getBaseDamageResistance();
                if (resist > 0) {
                    sb.append("\nResistance : +").append((int) resist);
                }
            }

            if (itemConfig.getWeapon() != null) {
                if (!hasEquip) sb.append("\n\n---- Equipement ----");
                sb.append("\nType : Arme");
            }

            if (itemConfig.getTool() != null) {
                if (!hasEquip) sb.append("\n\n---- Equipement ----");
                sb.append("\nType : Outil");
            }

            if (itemConfig.isConsumable()) {
                sb.append("\n\nConsommable");
            }
        } catch (Exception e) { EldaniorLogger.error("InventaireTab", e); }

        return sb.toString();
    }

    private static String getTranslatedName(ItemStack stack) {
        try {
            Item itemConfig = stack.getItem();
            if (itemConfig != null) {
                String key = itemConfig.getTranslationKey();
                String translated = translate(key);
                if (translated != null) return translated;
            }
        } catch (Exception e) { EldaniorLogger.error("InventaireTab", e); }
        return formatItemName(stack.getItemId());
    }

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
