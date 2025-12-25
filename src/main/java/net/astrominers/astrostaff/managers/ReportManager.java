package net.astrominers.astrostaff.managers;

import net.astrominers.astrostaff.AstroStaff;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ReportManager {

    private final AstroStaff plugin;

    public ReportManager(AstroStaff plugin) {
        this.plugin = plugin;
        startWeeklyReportScheduler();
    }

    private void startWeeklyReportScheduler() {
        // Generar reportes semanales automáticamente cada 7 días
        plugin.getServer().getScheduler()
            .buildTask(plugin, this::generateAutomaticWeeklyReport)
            .repeat(7, TimeUnit.DAYS)
            .schedule();
    }

    private void generateAutomaticWeeklyReport() {
        plugin.getLogger().info("Generando reporte semanal automático...");

        int limit = plugin.getConfigManager().getTopWeeklyDisplay();
        List<Map<String, Object>> topStaff = plugin.getDatabaseManager().getTopStaffWeekly(limit);

        if (topStaff.isEmpty()) {
            plugin.getLogger().warn("No hay datos suficientes para generar el reporte semanal.");
            return;
        }

        // Guardar reporte en la base de datos
        long weekStart = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000);
        long weekEnd = System.currentTimeMillis();

        // Enviar a Discord
        if (plugin.getConfigManager().isDiscordEnabled() && plugin.getDiscordBot() != null) {
            plugin.getDiscordBot().sendWeeklyReport(topStaff);
        }

        plugin.getLogger().info("Reporte semanal generado exitosamente con " + topStaff.size() + " miembros del staff.");
    }

    public void generateManualReport() {
        generateAutomaticWeeklyReport();
    }
}