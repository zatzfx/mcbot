package me.creepermaxcz.mcbots;

import com.diogonunes.jcolor.Attribute;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static com.diogonunes.jcolor.Ansi.colorize;

public class Utils {

    private static JsonObject lang;

    public static String getFullText(TextComponent message, boolean colored) {
        if (!message.children().isEmpty()) {
            StringBuilder text = new StringBuilder();
            text.append(parseColor(message, colored));
            for (Component child : message.children()) {
                if (child instanceof TextComponent) {
                    text.append(getFullText((TextComponent) child, colored));
                } else if (child instanceof TranslatableComponent) {
                    text.append(translate((TranslatableComponent) child));
                }
            }
            return text.toString();
        } else {
            return parseColor(message, colored);
        }
    }

    /**
     * Merge sender and message TextComponents into a "Username : Message" formatted string.
     *
     * @param sender  The TextComponent for sender (nullable).
     * @param message The TextComponent for message.
     * @param colored Whether to apply terminal colors.
     * @return Formatted string.
     */
    public static String getFullText(@Nullable TextComponent sender, TextComponent message, boolean colored) {
        if (colored) {
            Style messageStyle = message.style();
            StringBuilder outString = new StringBuilder();

            if (sender != null) {
                Style senderStyle = sender.style();
                if (senderStyle.color() != null) {
                    outString.append(colorizeText(sender.content(), senderStyle.color()));
                } else {
                    outString.append(sender.content());
                }
                outString.append(" : ");
            }

            // FIX: was incorrectly colorizing sender content with message color
            if (messageStyle.color() != null) {
                outString.append(colorizeText(message.content(), messageStyle.color()));
            } else {
                outString.append(message.content());
            }

            // Append colored children
            if (!message.children().isEmpty()) {
                for (Component child : message.children()) {
                    if (child instanceof TextComponent) {
                        outString.append(getFullText((TextComponent) child, colored));
                    } else if (child instanceof TranslatableComponent) {
                        outString.append(translate((TranslatableComponent) child));
                    }
                }
            }

            return outString.toString();
        } else {
            StringBuilder plain = new StringBuilder();
            if (sender != null) {
                plain.append(sender.content()).append(" : ");
            }
            plain.append(getFullText(message, false));
            return plain.toString();
        }
    }

    private static String parseColor(TextComponent message, boolean colored) {
        String out = message.content();
        if (colored && message.style().color() != null) {
            List<Attribute> formats = new ArrayList<>(getFormats(message.style().decorations()));
            TextColor color = message.style().color();
            formats.add(Attribute.TEXT_COLOR(color.red(), color.green(), color.blue()));
            out = colorize(out, formats.toArray(new Attribute[0]));
        }
        return out;
    }

    private static String colorizeText(String text, TextColor color) {
        return colorize(text, Attribute.TEXT_COLOR(color.red(), color.green(), color.blue()));
    }

    public static List<Attribute> getFormats(Map<TextDecoration, TextDecoration.State> decorations) {
        List<Attribute> list = new ArrayList<>();
        decorations.forEach((format, state) -> {
            if (state.equals(TextDecoration.State.TRUE)) {
                switch (format) {
                    case ITALIC:
                        list.add(Attribute.ITALIC());
                        break;
                    case UNDERLINED:
                        list.add(Attribute.UNDERLINE());
                        break;
                    case STRIKETHROUGH:
                        list.add(Attribute.STRIKETHROUGH());
                        break;
                    default:
                        break;
                }
            }
        });
        return list;
    }

    public static String translate(TranslatableComponent message) {
        try {
            if (lang == null) {
                InputStream resource = Utils.class.getResourceAsStream("/files/lang.json");
                if (resource == null) {
                    throw new Exception("Failed to load lang resource.");
                }
                lang = JsonParser.parseReader(new InputStreamReader(resource)).getAsJsonObject();
            }

            String key = message.key();
            String base = key;

            JsonElement value = lang.get(key);
            if (value != null) {
                base = value.getAsString();
            }

            // Replace %s placeholders with %1$s style to avoid index issues
            base = base.replace("%s", "%1$s");

            ArrayList<String> placeholders = new ArrayList<>();

            if (!message.arguments().isEmpty()) {
                for (TranslationArgument arg : message.arguments()) {
                    Component component = arg.asComponent();
                    if (component instanceof TranslatableComponent) {
                        placeholders.add(translate((TranslatableComponent) component));
                    } else if (component instanceof TextComponent) {
                        placeholders.add(getFullText((TextComponent) component, false));
                    } else {
                        placeholders.add(component.toString());
                    }
                }
                try {
                    return String.format(base, placeholders.toArray());
                } catch (Exception e) {
                    Log.error("Error formatting '" + base + "' with placeholders " + Arrays.toString(placeholders.toArray()));
                    return base;
                }
            } else {
                return base;
            }
        } catch (Exception e) {
            Log.error(e);
        }
        return "";
    }
}
