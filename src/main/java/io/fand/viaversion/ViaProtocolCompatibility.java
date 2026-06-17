package io.fand.viaversion;

import com.viaversion.viaversion.ViaManagerImpl;
import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.platform.ViaInjector;
import com.viaversion.viaversion.api.platform.ViaPlatformLoader;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.commands.ViaCommandHandler;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.platform.UserConnectionViaVersionPlatform;
import com.viaversion.viaversion.platform.ViaChannelInitializer;
import com.viaversion.viaversion.platform.ViaDecodeHandler;
import com.viaversion.viaversion.platform.ViaEncodeHandler;
import io.fand.api.Fand;
import io.fand.api.plugin.PluginContext;
import io.fand.api.protocol.ProtocolCompatibilityProvider;
import io.netty.channel.ChannelPipeline;
import java.io.File;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

final class ViaProtocolCompatibility implements ProtocolCompatibilityProvider {

    private static final String SPLITTER = "splitter";
    private static final String PREPENDER = "prepender";

    private final PluginContext context;
    private final int minimumProtocol;
    private final Platform platform;
    private final Injector injector = new Injector();
    private final AtomicBoolean enabled = new AtomicBoolean();
    private final AtomicBoolean initialized = new AtomicBoolean();

    ViaProtocolCompatibility(PluginContext context, int minimumProtocol) {
        this.context = Objects.requireNonNull(context, "context");
        this.minimumProtocol = minimumProtocol;
        this.platform = new Platform(context.dataDirectory().resolve("viaversion").toFile(), context);
    }

    void enable() {
        enabled.set(true);
        init();
    }

    void disable() {
        enabled.set(false);
    }

    @Override
    public boolean acceptsClientProtocol(int clientProtocol, int serverProtocol) {
        return enabled.get() && clientProtocol >= minimumProtocol;
    }

    @Override
    public void inject(ChannelPipeline pipeline) {
        if (!enabled.get()) {
            return;
        }
        init();
        if (pipeline.get(ViaDecodeHandler.NAME) != null || pipeline.get(ViaEncodeHandler.NAME) != null) {
            return;
        }
        UserConnection connection = ViaChannelInitializer.createUserConnection(pipeline.channel(), false);
        pipeline.addAfter(SPLITTER, ViaDecodeHandler.NAME, new ViaDecodeHandler(connection));
        pipeline.addAfter(PREPENDER, ViaEncodeHandler.NAME, new ViaEncodeHandler(connection));
    }

    private void init() {
        if (Via.isLoaded()) {
            initialized.set(true);
            return;
        }
        if (!initialized.compareAndSet(false, true)) {
            return;
        }
        try {
            var manager = ViaManagerImpl.builder()
                    .platform(platform)
                    .injector(injector)
                    .loader(ViaPlatformLoader.NOOP)
                    .commandHandler(new ViaCommandHandler())
                    .build();
            Via.init(manager);
            manager.init();
            manager.onServerLoaded();
            context.logger().info("ViaVersion initialized");
        } catch (RuntimeException ex) {
            initialized.set(false);
            enabled.set(false);
            throw ex;
        }
    }

    private static final class Injector implements ViaInjector {

        @Override
        public void inject() {
        }

        @Override
        public void uninject() {
        }

        @Override
        public ProtocolVersion getServerProtocolVersion() {
            return serverProtocol();
        }

        @Override
        public SortedSet<ProtocolVersion> getServerProtocolVersions() {
            return new TreeSet<>(java.util.Set.of(serverProtocol()));
        }

        @Override
        public JsonObject getDump() {
            var dump = new JsonObject();
            dump.addProperty("type", "fand-plugin");
            dump.addProperty("serverProtocol", serverProtocol().getName());
            return dump;
        }

        private static ProtocolVersion serverProtocol() {
            var protocol = Fand.server().minecraftProtocolVersion();
            var known = ProtocolVersion.getProtocol(protocol);
            if (!known.isKnown()) {
                throw new IllegalStateException("Unknown Fand server protocol version: " + protocol);
            }
            return known;
        }
    }

    private static final class Platform extends UserConnectionViaVersionPlatform {

        private final PluginContext context;
        private final Logger logger;

        private Platform(File dataFolder, PluginContext context) {
            super(dataFolder);
            this.context = context;
            this.logger = new JulBridgeLogger(context);
        }

        @Override
        public Logger createLogger(String name) {
            return logger;
        }

        @Override
        public Logger getLogger() {
            return logger;
        }

        @Override
        public String getPlatformName() {
            return "Fand";
        }

        @Override
        public String getPlatformVersion() {
            return context.descriptor().version();
        }

        @Override
        public String getPluginVersion() {
            return "0.1.0";
        }

        @Override
        public JsonObject getDump() {
            var dump = new JsonObject();
            dump.addProperty("platform", "Fand");
            dump.addProperty("plugin", context.descriptor().id());
            dump.addProperty("serverProtocol", Injector.serverProtocol().getName());
            return dump;
        }
    }

    private static final class JulBridgeLogger extends Logger {

        private final org.slf4j.Logger delegate;

        private JulBridgeLogger(PluginContext context) {
            super("ViaVersion", null);
            this.delegate = context.logger();
        }

        @Override
        public void log(LogRecord record) {
            Objects.requireNonNull(record, "record");
            var message = record.getMessage();
            var thrown = record.getThrown();
            if (record.getLevel().intValue() >= Level.SEVERE.intValue()) {
                delegate.error(message, thrown);
            } else if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                delegate.warn(message, thrown);
            } else if (record.getLevel().intValue() >= Level.INFO.intValue()) {
                delegate.info(message, thrown);
            } else {
                delegate.debug(message, thrown);
            }
        }
    }
}
