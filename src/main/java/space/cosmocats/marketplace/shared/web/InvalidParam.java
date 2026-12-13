package space.cosmocats.marketplace.shared.web;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One entry of the {@code errors} extension member of a 400 problem detail.
 * Exactly one of {@code pointer} (JSON Pointer into the body, RFC 6901) or {@code parameter} (query/path) is set.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InvalidParam(String pointer, String parameter, String detail) {

    public static InvalidParam inBody(String propertyPath, String detail) {
        String pointer = "/" + propertyPath.replace('.', '/').replaceAll("\\[(\\d+)]", "/$1");
        return new InvalidParam(pointer, null, detail);
    }

    public static InvalidParam inQuery(String name, String detail) {
        return new InvalidParam(null, name, detail);
    }

    String target() {
        return parameter != null ? parameter : pointer.substring(1).replace('/', '.');
    }
}
