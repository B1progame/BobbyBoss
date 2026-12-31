package dev.bobbyboss.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.bobbyboss.core.combat.AttackType;
import dev.bobbyboss.core.config.Settings;
import dev.bobbyboss.core.model.Variant;
import dev.bobbyboss.core.progress.EncounterStatus;
import dev.bobbyboss.core.text.Catalog;
import dev.bobbyboss.core.text.Catalog.Language;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class ResourceTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d}");

    private static Catalog catalog() throws IOException {
        Catalog catalog = new Catalog();
        for (Language language : Language.values()) {
            try (Reader r = Files.newBufferedReader(RESOURCES.resolve("lang/" + language.file + ".yml"))) {
                catalog.load(language, r);
            }
        }
        return catalog;
    }

    @Test
    void bothLanguagesHaveTheSameKeysAndPlaceholders() throws IOException {
        Catalog c = catalog();
        assertEquals(new TreeSet<>(c.keys(Language.EN)), new TreeSet<>(c.keys(Language.DE)));
        for (String key : c.keys(Language.EN)) {
            assertEquals(placeholders(c.raw(Language.EN, key)), placeholders(c.raw(Language.DE, key)), key);
        }
    }

    private static Set<String> placeholders(String s) {
        return PLACEHOLDER.matcher(s).results().map(r -> r.group()).collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void everyKeyUsedByTheCodeExists() throws IOException {
        Catalog c = catalog();
        Pattern literal = Pattern.compile("\"((name|item|milestone|chat|hud|fight|gui|cmd)\\.[A-Za-z0-9_.-]*[A-Za-z0-9])\"");
        Set<String> used = new TreeSet<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")
                    && !f.getFileName().toString().equals("Settings.java")).toList()) {
                literal.matcher(Files.readString(file)).results().forEach(r -> used.add(r.group(1)));
            }
        }
        used.removeIf(k -> k.equals("name.phase") || k.equals("fight.hint"));
        used.remove("gui.status");
        used.remove("item.armor.lore");
        used.remove("item.armor.lore6"); // deliberately blank, for armour from older versions
        used.removeIf(k -> k.equals("name.colour") || k.equals("chat.ignored"));
        for (String colour : List.of("white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown")) {
            used.add("name.colour." + colour);
        }
        // keys assembled at runtime
        for (AttackType t : AttackType.values()) used.add("name.attack." + t.key());
        for (Variant v : Variant.values()) {
            if (v != Variant.ORIGINAL) used.add("name." + v.name().toLowerCase(Locale.ROOT));
        }
        for (EncounterStatus s : EncounterStatus.values()) used.add("gui.status-" + s.name().toLowerCase(Locale.ROOT));
        for (int i = 1; i <= 8; i++) used.add("name.phase." + i);
        for (AttackType t : AttackType.values()) {
            if (t.ordinal() >= AttackType.BEAM.ordinal() && t != AttackType.SUMMON) used.add("fight.hint." + t.key());
        }
        for (int i = 1; i <= 5; i++) used.add("item.armor.lore" + i);
        for (var r : dev.bobbyboss.core.progress.EligibilityRules.Rejection.values()) {
            if (r.ordinal() >= 2) used.add("chat.ignored-" + r.name().toLowerCase(Locale.ROOT).replace('_', '-'));
        }
        for (long m : new Settings(k -> null, w -> {
        }).milestones) used.add("milestone." + m);
        List<String> missing = used.stream().filter(k -> !c.keys(Language.EN).contains(k)).toList();
        assertTrue(missing.isEmpty(), "missing: " + missing);
    }

    @Test
    void languageSelectionAndNumberFormat() throws IOException {
        assertEquals(Language.DE, Catalog.resolve(null, Locale.of("de", "AT")));
        assertEquals(Language.EN, Catalog.resolve(null, Locale.FRANCE));
        assertEquals(Language.EN, Catalog.resolve("auto", Locale.US));
        assertEquals(Language.DE, Catalog.resolve("de", Locale.US));
        Catalog c = catalog();
        assertTrue(c.format(Language.DE, "hud.progress", 3482, 10000).contains("3.482 / 10.000"));
        assertTrue(c.format(Language.EN, "hud.progress", 3482, 10000).contains("3,482 / 10,000"));
    }

    @Test
    void shippedConfigIsValidAndComplete() throws IOException {
        Map<String, Object> flat = new LinkedHashMap<>();
        flatten("", new Yaml().load(Files.readString(RESOURCES.resolve("config.yml"))), flat);
        List<String> warnings = new ArrayList<>();
        List<String> absent = new ArrayList<>();
        new Settings(path -> {
            if (!flat.containsKey(path)) absent.add(path);
            return flat.get(path);
        }, warnings::add);
        assertTrue(warnings.isEmpty(), warnings.toString());
        absent.removeIf(p -> p.startsWith("attacks.summon.") || p.startsWith("phases.attacks.")); // optional
        assertTrue(absent.isEmpty(), "not documented in config.yml: " + absent);
    }

    private static void flatten(String prefix, Object node, Map<String, Object> out) {
        if (node instanceof Map<?, ?> map) {
            map.forEach((k, v) -> flatten(prefix.isEmpty() ? k.toString() : prefix + "." + k, v, out));
        } else {
            out.put(prefix, node);
        }
    }
}
