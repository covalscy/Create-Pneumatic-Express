package com.battlecraft.pneumaticexpress.network.packet;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class PneumaticPacketHandler {
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(
                SyncPneumaticItemPayload.TYPE,
                SyncPneumaticItemPayload.STREAM_CODEC,
                SyncPneumaticItemPayload::handle
        );

        registrar.playToClient(
                RemovePneumaticItemPayload.TYPE,
                RemovePneumaticItemPayload.STREAM_CODEC,
                RemovePneumaticItemPayload::handle
        );

        registrar.playToClient(
                SyncPipeAirflowPayload.TYPE,
                SyncPipeAirflowPayload.STREAM_CODEC,
                SyncPipeAirflowPayload::handle
        );
    }
}
