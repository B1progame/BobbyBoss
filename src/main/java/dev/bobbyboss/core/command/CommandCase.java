package dev.bobbyboss.core.command;

import java.util.Locale;
import java.util.regex.Pattern;

/** Minecraft commands are case sensitive; ours should also work as /Bobby. */
public final class CommandCase {
    private static final Pattern LABEL = Pattern.compile("^/(bobbyboss:)?bobby(?=\\s|$)", Pattern.CASE_INSENSITIVE);

    private CommandCase() {}

    /** The message with our command name in lower case; any other command is returned unchanged. */
    public static String fix(String message) {
        var m = LABEL.matcher(message);
        return m.find() ? m.group().toLowerCase(Locale.ROOT) + message.substring(m.end()) : message;
    }
}
