package com.medident.medident;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/** Reads a template with its extracted local assets for source-level regression checks. */
public final class TemplateSource {
    private TemplateSource() {}

    public static String read(Path template) throws IOException {
        return expand(Files.readString(template));
    }

    public static String resource(String template) throws IOException {
        String name = template.startsWith("/") ? template.substring(1) : template;
        try (var input = TemplateSource.class.getClassLoader().getResourceAsStream(name)) {
            if (input == null) throw new IOException("Missing template " + name);
            return expand(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static String expand(String html) throws IOException {
        StringBuilder result = new StringBuilder(html);
        var urls = Pattern.compile("@\\{(/(?:css|js)/pages/[^()]+)\\(v=").matcher(html);
        while (urls.find()) {
            try (var input = TemplateSource.class.getResourceAsStream("/static" + urls.group(1))) {
                if (input == null) throw new IOException("Missing asset " + urls.group(1));
                result.append('\n').append(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return result.toString();
    }
}
