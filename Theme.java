package com.custommusic.config;

public record Theme(String name, int accent, int island, int panel, int card, int btn, int btnHover) {
    public static final Theme[] ALL = {
            new Theme("Dark",     0xFF42D6A4, 0xE8151820, 0xF0141720, 0xFF20242F, 0xFF272C39, 0xFF353B4B),
            new Theme("Midnight", 0xFF5A9BFF, 0xE80B1020, 0xF00A0E1C, 0xFF141B30, 0xFF1B2440, 0xFF28335A),
            new Theme("Neon",     0xFFFF2BD6, 0xE80D0614, 0xF00E0618, 0xFF1A0C2E, 0xFF241240, 0xFF38205E),
            new Theme("Sunset",   0xFFFF8C42, 0xE81C1014, 0xF01A0F12, 0xFF2A171B, 0xFF351E22, 0xFF4A2C32),
            new Theme("Forest",   0xFF7BE08A, 0xE80E1812, 0xF00C1610, 0xFF16261C, 0xFF1D3225, 0xFF2A4635),
            new Theme("Glass",    0xFFFFFFFF, 0x99202530, 0xB0181C26, 0xA02A3040, 0xA0353C50, 0xC0465068),
            new Theme("Pixie",    0xFFC77DFF, 0xE8170F24, 0xF0130C1F, 0xFF221638, 0xFF2D1E49, 0xFF432E69),
            new Theme("Sakura",   0xFFFF8FB8, 0xE822121A, 0xF01E0F17, 0xFF321A27, 0xFF412233, 0xFF5B3048),
            new Theme("Ocean",    0xFF35D6E8, 0xE8071820, 0xF006141B, 0xFF0D252F, 0xFF12323F, 0xFF1C4A5C),
            new Theme("Gold",     0xFFFFCB47, 0xE81A150A, 0xF0171208, 0xFF282011, 0xFF342A16, 0xFF4C3E21)
    };

    public static Theme cur() {
        int i = ModConfig.get().themeIndex;
        return ALL[Math.floorMod(i, ALL.length)];
    }
}
