package dev.bobbyboss.util;

import dev.bobbyboss.BobbyPlugin;
import dev.bobbyboss.core.text.Catalog;
import dev.bobbyboss.core.text.Catalog.Language;
import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.TranslationStore;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Per-player localisation. Messages follow /bobby language or the client language. Item text is
 * registered with the GlobalTranslator, which Paper renders per client language.
 */
public final class Lang {
    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final BobbyPlugin plugin;
    private Catalog catalog;
    private TranslationStore.StringBased<MessageFormat> items;

    public Lang(BobbyPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        catalog = new Catalog();
        for (Language language : Language.values()) {
            String path = "lang/" + language.file + ".yml";
            File file = new File(plugin.getDataFolder(), path);
            if (!file.exists()) plugin.saveResource(path, false);
            try (Reader bundled = new InputStreamReader(plugin.getResource(path), StandardCharsets.UTF_8)) {
                catalog.load(language, bundled); // defaults first, so new keys never go missing
                try (Reader own = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                    catalog.load(language, own);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Could not read " + path + ": " + e.getMessage());
            }
        }
        registerItemText();
    }

    private void registerItemText() {
        shutdown();
        items = TranslationStore.messageFormat(Key.key("bobbyboss", "items"));
        items.defaultLocale(Locale.US);
        List<Locale> german = List.of(Locale.GERMAN, Locale.GERMANY, Locale.of("de", "AT"), Locale.of("de", "CH"));
        for (String key : catalog.keys(Language.EN)) {
            if (!key.startsWith("item.") || key.equals("item.armor.lore6")) continue;
            items.register("bobbyboss." + key, Locale.US, pattern(Language.EN, key));
            items.register("bobbyboss." + key, Locale.ENGLISH, pattern(Language.EN, key));
            for (Locale locale : german) items.register("bobbyboss." + key, locale, pattern(Language.DE, key));
        }
        // armour handed out before the sixth lore line was removed still asks for it: show nothing
        for (Locale locale : java.util.stream.Stream.concat(java.util.stream.Stream.of(Locale.US, Locale.ENGLISH),
                german.stream()).toList()) {
            items.register("bobbyboss.item.armor.lore6", locale, new MessageFormat("", locale));
        }
        GlobalTranslator.translator().addSource(items);
    }

    private MessageFormat pattern(Language language, String key) {
        return new MessageFormat(catalog.raw(language, key).replace("'", "''"), language.locale);
    }

    public void shutdown() {
        if (items != null) GlobalTranslator.translator().removeSource(items);
        items = null;
    }

    /** A translatable component for item data; the fallback shows if the plugin is removed. */
    public Component itemText(String key) {
        return Component.translatable("bobbyboss." + key).fallback(catalog.raw(Language.EN, key));
    }

    public Language language(CommandSender sender) {
        if (!(sender instanceof Player p)) return Language.EN;
        return Catalog.resolve(plugin.store().state().languages.get(p.getUniqueId()), p.locale());
    }

    public String plain(CommandSender sender, String key, Object... args) {
        return catalog.format(language(sender), key, args);
    }

    public String raw(Language language, String key) {
        return catalog.raw(language, key);
    }

    public Component get(CommandSender sender, String key, Object... args) {
        Object[] safe = args.clone();
        for (int i = 0; i < safe.length; i++) {
            if (safe[i] instanceof String s) safe[i] = MINI.escapeTags(s);
        }
        return MINI.deserialize(catalog.format(language(sender), key, safe));
    }

    /** For item names and lore in menus: no default italics. */
    public Component label(CommandSender sender, String key, Object... args) {
        return get(sender, key, args).colorIfAbsent(NamedTextColor.WHITE).decorationIfAbsent(TextDecoration.ITALIC,
                TextDecoration.State.FALSE);
    }

    /** A raw catalogue value containing its own markup (on/off and the like). */
    public Component markup(CommandSender sender, String key, String insertKey) {
        String value = catalog.format(language(sender), key, catalog.raw(language(sender), insertKey));
        return MINI.deserialize(value).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public void send(CommandSender sender, String key, Object... args) {
        sender.sendMessage(get(sender, "chat.prefix").append(get(sender, key, args)));
    }

    public void actionBar(Player player, String key, Object... args) {
        player.sendActionBar(get(player, key, args));
    }

    public void title(Player player, String titleKey, String subtitleKey, int stayTicks) {
        player.showTitle(Title.title(
                titleKey == null ? Component.empty() : get(player, titleKey),
                subtitleKey == null ? Component.empty() : get(player, subtitleKey),
                Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(stayTicks * 50L), Duration.ofMillis(500))));
    }
}
