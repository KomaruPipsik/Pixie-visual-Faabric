package com.custommusic.platform;

import com.custommusic.CustomMusicPlayer;
import net.fabricmc.api.ClientModInitializer;

public final class FabricEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CustomMusicPlayer.init();
    }
}
