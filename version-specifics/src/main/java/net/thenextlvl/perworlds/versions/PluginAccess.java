package net.thenextlvl.perworlds.versions;

import org.bukkit.plugin.Plugin;

public interface PluginAccess extends Plugin {
    /**
     * Logs the given error, points the user to the issue tracker and reports it to the error tracker.
     *
     * @param throwable the error that occurred
     * @param message   the log message, using {@code {}} placeholders
     * @param arguments the placeholder arguments
     */
    void handleError(Throwable throwable, String message, Object... arguments);
}
