package com.battlecraft.pneumaticexpress.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ModConfig {
    public static final Client CLIENT;
    public static final ForgeConfigSpec CLIENT_SPEC;

    static {
        Pair<Client, ForgeConfigSpec> clientPair = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = clientPair.getLeft();
        CLIENT_SPEC = clientPair.getRight();
    }

    public static class Client {
        public final ForgeConfigSpec.BooleanValue debugPipeAirflowParticles;

        public Client(ForgeConfigSpec.Builder builder) {
            builder.push("debug");
            debugPipeAirflowParticles = builder
                    .comment("If true, spawns debug airflow particles inside all pipes to visualize the network flow direction.")
                    .define("debugPipeAirflowParticles", false);
            builder.pop();
        }
    }
}
