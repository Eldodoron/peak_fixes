package com.eldodoron.peakfixes.compat;

import me.clefal.lootbeams.data.lbitementity.LBItemEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Allocation-free pre-check for Loot Beams Refork's {@code Hooker.renderLootInformation}.
 * Uses cached reflection for {@code fzzy_config}-backed fields so no extra compile-time
 * libraries are required.
 */
public final class LootBeamsFastPath {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private static volatile boolean resolved = false;
    private static volatile boolean disabled = false;

    private static Field configField;
    private static Field controlSectionField;
    private static Field statusField;
    private static Object statusTooltipsOnly;
    private static Field nameTagSectionField;
    private static Field renderOnLookField;
    private static Field lookSensitivityField;
    private static Method validatedFloatGetMethod;

    private LootBeamsFastPath() {}

    private static synchronized void resolve() {
        if (resolved || disabled) {
            return;
        }
        try {
            Class<?> configCls = Class.forName("me.clefal.lootbeams.config.configs.LootInfomationConfig");
            configField = configCls.getField("lootInfomationConfig");
            controlSectionField = configCls.getField("lootInformationControl");
            nameTagSectionField = configCls.getField("nameTag");

            Class<?> controlCls = Class.forName("me.clefal.lootbeams.config.configs.LootInfomationConfig$LootInformationControlSection");
            statusField = controlCls.getField("loot_information_status");

            Class<?> statusEnumCls = Class.forName("me.clefal.lootbeams.modules.tooltip.LootInformationEnableStatus$LootInformationStatus");
            Object found = null;
            Object[] constants = statusEnumCls.getEnumConstants();
            if (constants != null) {
                for (Object c : constants) {
                    if ("NAME_AND_RARITY_IN_TOOLTIPS".equals(String.valueOf(c))) {
                        found = c;
                        break;
                    }
                }
            }
            statusTooltipsOnly = found;

            Class<?> nameTagCls = Class.forName("me.clefal.lootbeams.config.configs.LootInfomationConfig$nameTagSection");
            renderOnLookField = nameTagCls.getField("render_name_tag_on_look");
            lookSensitivityField = nameTagCls.getField("name_tag_look_sensitivity");

            Class<?> validatedFloatCls = lookSensitivityField.getType();
            validatedFloatGetMethod = validatedFloatCls.getMethod("get");

            resolved = true;
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Loot Beams nametag fast path (reflection failed): {}", t.toString());
        }
    }

    public static boolean shouldSkipLootInformation(LBItemEntity lbItem) {
        if (disabled || lbItem == null) {
            return false;
        }
        if (!resolved) {
            resolve();
            if (disabled) {
                return false;
            }
        }
        try {
            Object cfg = configField.get(null);
            if (cfg == null) {
                return false;
            }
            Object control = controlSectionField.get(cfg);
            if (control != null) {
                Object status = statusField.get(control);
                if (statusTooltipsOnly != null && status == statusTooltipsOnly) {
                    return true;
                }
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null) {
                return true;
            }
            if (mc.player.isCrouching()) {
                return false;
            }
            Object nameTag = nameTagSectionField.get(cfg);
            if (nameTag == null || !renderOnLookField.getBoolean(nameTag)) {
                return true;
            }
            Entity cam = mc.getCameraEntity();
            if (cam == null) {
                return true;
            }
            ItemEntity item = lbItem.item();
            if (item == null) {
                return true;
            }

            double dx = item.getX() - mc.player.getX();
            double dy = item.getY() - mc.player.getEyeY();
            double dz = item.getZ() - mc.player.getZ();
            double lenSq = dx * dx + dy * dy + dz * dz;
            if (lenSq <= 1.0E-12D) {
                return false;
            }
            double len = Math.sqrt(lenSq);
            Vec3 look = cam.getLookAngle();
            double lookLenSq = look.x * look.x + look.y * look.y + look.z * look.z;
            double lookLen = lookLenSq > 1.0E-12D ? Math.sqrt(lookLenSq) : 1.0D;
            double dot = (look.x * dx + look.y * dy + look.z * dz) / (lookLen * len);

            Object validatedSensitivity = lookSensitivityField.get(nameTag);
            double sensitivity = ((Number) validatedFloatGetMethod.invoke(validatedSensitivity)).doubleValue();
            return !(dot > 1.0D - (sensitivity / len));
        } catch (Throwable t) {
            disabled = true;
            LOGGER.warn("[PEAK Fixes] Disabling Loot Beams nametag fast path (invocation failed): {}", t.toString());
            return false;
        }
    }
}
