package net.astrominers.astrostaff;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import net.astrominers.astrostaff.commands.*;
import net.astrominers.astrostaff.config.ConfigManager;
import net.astrominers.astrostaff.database.DatabaseManager;
import net.astrominers.astrostaff.discord.DiscordBot;
import net.astrominers.astrostaff.listeners.*;
import net.astrominers.astrostaff.managers.*;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(
    id = "astrostaff",
    name = "AstroStaff",
    version = "1.0.1",
    description = "Sistema premium de gestión de staff para AstroMiners Network",
    authors = {"rtxjean"}
)
public class AstroStaff {

    private static AstroStaff instance;
    private final ProxyServer server;
    private final Logger logger;
    private final Path dataDirectory;
    
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private StaffManager staffManager;
    private SessionManager sessionManager;
    private StaffChatManager staffChatManager;
    private ReportManager reportManager;
    private DiscordBot discordBot;

    @Inject
    public AstroStaff(ProxyServer server, Logger logger, @DataDirectory Path dataDirectory) {
        instance = this;
        this.server = server;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        // Códigos de color ANSI para la consola
        String BORDER = "\u001B[36m"; // Cyan para el borde
        String TEXT = "\u001B[35m";   // Morado/Magenta para el texto
        String RESET = "\u001B[0m";   // Reset

        // Banner ASCII Integrado
        logger.info(BORDER + "***************************************************" + RESET);
        logger.info(BORDER + "*" + TEXT + "  __    __ _____ ___  __    __ _____ __  ___ ___ " + BORDER + "*" + RESET);
        logger.info(BORDER + "*" + TEXT + " /  \\ /' _/_   _| _ \\/__\\ /' _/_   _/  \\| __| __|" + BORDER + "*" + RESET);
        logger.info(BORDER + "*" + TEXT + "| /\\ |`._`. | | | v / \\/ |`._`. | || /\\ | _|| _| " + BORDER + "*" + RESET);
        logger.info(BORDER + "*" + TEXT + "|_||_||___/ |_| |_|_\\\\__/ |___/ |_||_||_|_| |_|  " + BORDER + "*" + RESET);
        logger.info(BORDER + "***************************************************" + RESET);
        logger.info(TEXT +   "          v1.0.2 By rtxjean            " + RESET);
        logger.info("");

        // Registrar canal de Plugin Messaging
        server.getChannelRegistrar().register(
            com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier.create("astrostaff", "main")
        );

        // Inicializar configuración
        configManager = new ConfigManager(this);
        configManager.loadConfig();

        // Inicializar base de datos
        databaseManager = new DatabaseManager(this);
        if (!databaseManager.connect()) {
            logger.error("No se pudo conectar a la base de datos. Deshabilitando plugin...");
            return;
        }

        // Inicializar managers
        staffManager = new StaffManager(this);
        sessionManager = new SessionManager(this);
        staffChatManager = new StaffChatManager(this);
        reportManager = new ReportManager(this);

        // Inicializar Discord Bot
        if (configManager.isDiscordEnabled()) {
            discordBot = new DiscordBot(this);
            discordBot.connect();
            
            // Actualizar actividad del bot cada 5 minutos
            server.getScheduler()
                .buildTask(this, () -> {
                    if (discordBot != null) {
                        discordBot.updateActivity();
                    }
                })
                .repeat(java.time.Duration.ofMinutes(5))
                .schedule();
        }

        // Registrar comandos
        registerCommands();

        // Registrar listeners
        registerListeners();

        logger.info("========================================");
        logger.info("  ✓ AstroStaff habilitado correctamente!");
        logger.info("========================================");
    }

    private void registerCommands() {
        // Comandos principales
        server.getCommandManager().register("staffchat", new StaffChatCommand(this), "sc");
        server.getCommandManager().register("staffinfo", new StaffInfoCommand(this), "sinfo");
        server.getCommandManager().register("staffsessions", new StaffSessionsCommand(this), "sessions");
        server.getCommandManager().register("staffreport", new StaffReportCommand(this), "sreport");
        server.getCommandManager().register("astrostaff", new AstroStaffCommand(this), "as");
        server.getCommandManager().register("staffalert", new StaffAlertCommand(this), "salert");
        server.getCommandManager().register("staffvanish", new StaffVanishCommand(this), "sv");
        server.getCommandManager().register("staffnotes", new StaffNotesCommand(this), "snotes");
        
        // Comandos de administración
        server.getCommandManager().register("staffwarn", new StaffWarnCommand(this), "swarn");
        server.getCommandManager().register("staffstats", new StaffStatsCommand(this), "sstats");
        server.getCommandManager().register("stafflist", new StaffListCommand(this), "slist");
    }

    private void registerListeners() {
        // Registrar listeners normales
        server.getEventManager().register(this, new PlayerConnectionListener(this));
        server.getEventManager().register(this, new ServerSwitchListener(this));
        
        // Registrar listener de Plugin Messaging para comunicación con backends
        server.getEventManager().register(this, new PluginMessageListener(this));
        
        logger.info("Listeners registrados (Plugin Messaging activado para toggle de chat)");
    }

    // Getters
    public static AstroStaff getInstance() {
        return instance;
    }

    public ProxyServer getServer() {
        return server;
    }

    public Logger getLogger() {
        return logger;
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public StaffManager getStaffManager() {
        return staffManager;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public StaffChatManager getStaffChatManager() {
        return staffChatManager;
    }

    public ReportManager getReportManager() {
        return reportManager;
    }

    public DiscordBot getDiscordBot() {
        return discordBot;
    }
}