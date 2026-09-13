package org.qiuhua.server.arcartx.core.entity.data;

public enum CostumeSlot {
    HEAD("HEAD"),
    BODY("BODY"),
    LEGS("LEGS"),
    FEET("FEET"),
    DECORATION("DECORATION");

    private final String id;

    CostumeSlot(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
