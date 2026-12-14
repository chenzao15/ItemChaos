package com.dafeiyu.itemchaos;

/** Coarse block groups used to control which blocks take part in block randomization. */
public enum BlockCategory {
    BUILDING("building", "建筑方块"),
    NATURAL("natural", "自然方块"),
    ORES("ores", "矿石"),
    PLANTS("plants", "植物"),
    FUNCTIONAL("functional", "功能方块"),
    LIGHT("light", "光源"),
    DECORATION("decoration", "装饰"),
    MISC("misc", "其他");

    private final String id;
    private final String displayName;

    BlockCategory(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public static BlockCategory byId(String id) {
        for (BlockCategory category : values()) {
            if (category.id.equals(id)) {
                return category;
            }
        }
        return null;
    }
}
