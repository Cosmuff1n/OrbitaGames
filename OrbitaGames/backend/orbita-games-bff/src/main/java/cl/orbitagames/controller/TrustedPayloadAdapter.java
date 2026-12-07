package cl.orbitagames.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Construye contratos internos únicamente desde campos públicos permitidos y el
 * JWT ya validado.
 */
final class TrustedPayloadAdapter {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private TrustedPayloadAdapter() {
    }

    static Map<String, Object> reservation(Map<String, Object> input, String memberSub) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", positiveLong(input.get("productId"), "productId"));
        body.put("quantity", positiveInt(input.get("quantity"), "quantity"));
        body.put("memberSub", requiredMember(memberSub));
        return body;
    }

    static Map<String, Object> checkout(Map<String, Object> input, String memberSub) {
        Map<String, Object> body = new LinkedHashMap<>();
        String idempotencyKey = requiredText(input.get("idempotencyKey"), "idempotencyKey");
        if (idempotencyKey.length() > 40) {
            throw invalid("idempotencyKey demasiado extenso");
        }
        body.put("idempotencyKey", idempotencyKey);

        Object rawCustomer = input.get("customer");
        if (!(rawCustomer instanceof Map<?, ?> customer)) {
            throw invalid("customer debe ser un objeto");
        }
        Map<String, Object> cleanCustomer = new LinkedHashMap<>();
        for (String property : List.of("name", "lastName", "email", "street", "city", "region")) {
            cleanCustomer.put(property, requiredText(customer.get(property), property));
        }
        String email = (String) cleanCustomer.get("email");
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw invalid("email inválido");
        }
        cleanCustomer.put("delivery", optionalText(customer.get("delivery"), "delivery"));
        cleanCustomer.put("notes", optionalText(customer.get("notes"), "notes"));
        body.put("customer", cleanCustomer);

        Object rawLines = input.get("lines");
        if (!(rawLines instanceof List<?> lines) || lines.isEmpty()) {
            throw invalid("lines debe contener al menos un producto");
        }
        if (lines.size() > 100) {
            throw invalid("Demasiadas líneas de pedido");
        }
        List<Map<String, Object>> cleanLines = new ArrayList<>();
        for (Object rawLine : lines) {
            if (!(rawLine instanceof Map<?, ?> line)) {
                throw invalid("Cada línea debe ser un objeto");
            }
            Map<String, Object> cleanLine = new LinkedHashMap<>();
            cleanLine.put("productId", positiveLong(line.get("productId"), "productId"));
            cleanLine.put("quantity", positiveInt(line.get("quantity"), "quantity"));
            cleanLine.put("reservationId", optionalText(line.get("reservationId"), "reservationId"));
            cleanLines.add(cleanLine);
        }
        body.put("lines", cleanLines);

        Object simulateFailure = input.get("simulateFailure");
        if (simulateFailure != null && !(simulateFailure instanceof Boolean)) {
            throw invalid("simulateFailure debe ser booleano");
        }
        body.put("simulateFailure", Boolean.TRUE.equals(simulateFailure));
        // El cliente jamás elige memberSub; se asigna desde el token o null para un invitado.
        body.put("memberSub", memberSub);
        return body;
    }

    private static String requiredMember(String memberSub) {
        if (memberSub == null || memberSub.isBlank()) {
            throw invalid("Se requiere identidad de miembro");
        }
        return memberSub;
    }

    private static String requiredText(Object value, String fieldName) {
        if (!(value instanceof String textValue) || textValue.isBlank()) {
            throw invalid(fieldName + " es obligatorio");
        }
        return textValue;
    }

    private static String optionalText(Object value, String fieldName) {
        if (value == null) {
            return null;
        }
        if (!(value instanceof String textValue)) {
            throw invalid(fieldName + " debe ser texto");
        }
        return textValue;
    }

    private static long positiveLong(Object value, String fieldName) {
        if (!(value instanceof Number numericValue)
                || !Double.isFinite(numericValue.doubleValue())
                || numericValue.doubleValue() != numericValue.longValue()
                || numericValue.longValue() <= 0) {
            throw invalid(fieldName + " debe ser un entero positivo");
        }
        return numericValue.longValue();
    }

    private static int positiveInt(Object value, String fieldName) {
        long number = positiveLong(value, fieldName);
        if (number > Integer.MAX_VALUE) {
            throw invalid(fieldName + " excede el límite");
        }
        return (int) number;
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
