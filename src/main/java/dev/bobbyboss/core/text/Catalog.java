package dev.bobbyboss.core.text;

import java.io.Reader;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/** German and English message catalogue with {0}-style placeholders. */
public final class Catalog {
    public enum Language {
        DE(Locale.GERMANY, "de_DE"), EN(Locale.US, "en_US");

        public final Locale locale;
        public final String file;

        Language(Locale locale, String file) {
            this.locale = locale;
            this.file = file;
        }
    }

    private final Map<Language, Map<String, String>> entries = new HashMap<>();

    /** preference is "de", "en" or null/"auto"; unsupported client languages get English. */
    public static Language resolve(String preference, Locale client) {
        if ("de".equalsIgnoreCase(preference)) return Language.DE;
        if ("en".equalsIgnoreCase(preference)) return Language.EN;
        return client != null && client.getLanguage().equals("de") ? Language.DE : Language.EN;
    }

    public void load(Language language, Reader yaml) {
        Map<String, String> flat = new HashMap<>();
        flatten("", new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml), flat);
        entries.computeIfAbsent(language, k -> new HashMap<>()).putAll(flat);
    }

    private static void flatten(String prefix, Object node, Map<String, String> out) {
        if (node instanceof Map<?, ?> map) {
            map.forEach((k, v) -> flatten(prefix.isEmpty() ? k.toString() : prefix + "." + k, v, out));
        } else if (node != null) {
            out.put(prefix, node.toString());
        }
    }

    public Set<String> keys(Language language) {
        return entries.getOrDefault(language, Map.of()).keySet();
    }

    public String raw(Language language, String key) {
        String s = entries.getOrDefault(language, Map.of()).get(key);
        if (s == null) s = entries.getOrDefault(Language.EN, Map.of()).get(key);
        return s == null ? key : s;
    }

    /** Numbers are formatted for the locale; strings are inserted as given. */
    public String format(Language language, String key, Object... args) {
        String s = raw(language, key);
        for (int i = 0; i < args.length; i++) {
            String value = args[i] instanceof Number n
                    ? NumberFormat.getIntegerInstance(language.locale).format(n) : String.valueOf(args[i]);
            s = s.replace("{" + i + "}", value);
        }
        return s;
    }
}
