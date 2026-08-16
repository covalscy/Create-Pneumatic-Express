package com.battlecraft.pneumaticexpress.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ModConfig {
    public static final Client CLIENT;
    public static final ModConfigSpec CLIENT_SPEC;

    static {
        Pair<Client, ModConfigSpec> clientPair = new ModConfigSpec.Builder().configure(Client::new);
        CLIENT = clientPair.getLeft();
        CLIENT_SPEC = clientPair.getRight();
    }

    public static class Client {
        public final ModConfigSpec.BooleanValue debugPipeAirflowParticles;

        public Client(ModConfigSpec.Builder builder) {
            builder.push("debug");
            debugPipeAirflowParticles = builder
                    .comment("If true, spawns debug airflow particles inside all pipes to visualize the network flow direction.")
                    .define("debugPipeAirflowParticles", false);
            builder.pop();
        }
    }
}
