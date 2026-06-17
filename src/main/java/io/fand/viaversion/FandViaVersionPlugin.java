package io.fand.viaversion;

import io.fand.api.Fand;
import io.fand.api.plugin.Plugin;
import io.fand.api.plugin.PluginContext;
import io.fand.api.protocol.ProtocolCompatibilityRegistration;

public final class FandViaVersionPlugin implements Plugin {

    private ProtocolCompatibilityRegistration registration;
    private ViaProtocolCompatibility via;

    @Override
    public void onEnable(PluginContext context) {
        if (!context.config().getBoolean("enabled", true)) {
            context.logger().info("fand-viaversion disabled by config");
            return;
        }
        var minimumProtocol = context.config().getInt("minimum-protocol", 767);
        via = new ViaProtocolCompatibility(context, minimumProtocol);
        via.enable();
        registration = Fand.server().protocolCompatibility().register(via);
        context.logger().info("fand-viaversion enabled for client protocols >= {}", minimumProtocol);
    }

    @Override
    public void onDisable(PluginContext context) {
        if (registration != null) {
            registration.unregister();
            registration = null;
        }
        if (via != null) {
            via.disable();
            via = null;
        }
        context.logger().info("fand-viaversion disabled");
    }
}
