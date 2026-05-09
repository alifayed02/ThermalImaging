package com.example.nightvisionmod.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric entrypoint. Client rendering hooks are implemented as Java mixins.
 */
public class NightvisionmodClient implements ClientModInitializer {
    public static final String MOD_ID = "nightvisionmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("{} initialized", MOD_ID);
    }
}
