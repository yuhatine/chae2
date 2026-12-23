package cv.yuhatine.chae.infrastructure.upstream;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Locale;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Defensive JSON value conversion matching the permissive decoding of the Go
 * implementation (numbers arrive as float64 there, strings stay strings).
 */
public final class JsonValues {

    private static final ObjectMapper CONVERTER = new ObjectMapper();

    private JsonValues() {
    }

    public static JsonNode field(JsonNode node, String name) {
        if (node == null || !node.isObject()) {
            return null;
        }
        return node.get(name);
    }

    public static String text(JsonNode node, String name) {
        JsonNode value = field(node, name);
        return value == null || value.isNull() ? "" : value.asText("");
    }

    public static String anyText(JsonNode value) {
        if (value == null || value.isNull()) {
            return "";
        }
        if (value.isTextual()) {
            return value.asText().trim();
        }
        if (value.isNumber()) {
            return numberLabel(value.decimalValue());
        }
        if (value.isBoolean()) {
            return value.booleanValue() ? "true" : "false";
        }
        return value.toString();
    }

    public static String firstString(JsonNode... values) {
        for (JsonNode value : values) {
            String text = anyText(value);
            if (!text.isEmpty()) {
                return text;
            }
        }
        return "";
    }

    public static Object anyValue(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isTextual()) {
            return value.asText();
        }
        if (value.isNumber()) {
            BigDecimal decimal = value.decimalValue().stripTrailingZeros();
            if (decimal.scale() <= 0) {
                BigInteger integer = decimal.toBigIntegerExact();
                if (integer.bitLength() < 63) {
                    return integer.longValue();
                }
                return integer;
            }
            return decimal.doubleValue();
        }
        if (value.isBoolean()) {
            return value.booleanValue();
        }
        return CONVERTER.convertValue(value, Object.class);
    }

    public static Double floatValue(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            return value.doubleValue();
        }
        if (value.isTextual()) {
            try {
                return Double.parseDouble(value.asText().trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    public static Double weightedValue(JsonNode value) {
        Double parsed = floatValue(value);
        if (parsed == null) {
            return null;
        }
        return Math.round(parsed * 100) / 100.0;
    }

    public static Integer intValue(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            return value.intValue();
        }
        if (value.isTextual()) {
            try {
                return Integer.parseInt(value.asText().trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    public static Long longValue(JsonNode value) {
        Integer parsed = intValue(value);
        return parsed == null ? null : parsed.longValue();
    }

    /** Approximates Go's %g formatting for the status label map. */
    public static String numberLabel(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() <= 0) {
            return stripped.toBigIntegerExact().toString();
        }
        return stripped.toPlainString().toLowerCase(Locale.ROOT);
    }
}
