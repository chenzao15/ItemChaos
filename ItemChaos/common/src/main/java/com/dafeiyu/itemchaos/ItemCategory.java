package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Coarse buckets used by the config screen and commands. A category switch turns
 * both the model and the sound randomization off for every item in that bucket,
 * and also stops items of that bucket from being used as donors.
 */
public enum ItemCategory {
    TOOLS("tools", "Tools"),
    WEAPONS("weapons", "Weapons"),
    ARMOR("armor", "Armor"),
    FOOD("food", "Food"),
    POTIONS("potions", "Potions"),
    BLOCKS("blocks", "Blocks"),
    SPAWN_EGGS("spawn_eggs", "Spawn Eggs"),
    BUCKETS("buckets", "Buckets"),
    MATERIALS("materials", "Materials"),
    MISC("misc", "Miscellaneous");

    private static final List<String> IDS;

    static {
        List<String> ids = new ArrayList<>();
        for (ItemCategory category : values()) {
            ids.add(category.id);
        }
        IDS = Collections.unmodifiableList(ids);
    }

    private final String id;
    private final String displayName;

    ItemCategory(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public static List<String> ids() {
        return IDS;
    }

    public static ItemCategory byId(String id) {
        if (id != null) {
            for (ItemCategory category : values()) {
                if (category.id.equalsIgnoreCase(id)) {
                    return category;
                }
            }
        }
        return null;
    }
}
