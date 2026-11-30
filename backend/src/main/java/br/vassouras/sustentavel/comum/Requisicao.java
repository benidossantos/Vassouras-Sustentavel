package br.vassouras.sustentavel.comum;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class Requisicao {
    private Requisicao() {}

    public static HttpServletRequest atual() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes s ? s.getRequest() : null;
    }

    /** IP de origem. Atrás de proxy reverso confiável, considera o primeiro X-Forwarded-For. */
    public static String ip() {
        HttpServletRequest r = atual();
        if (r == null) return null;
        String xff = r.getHeader("X-Forwarded-For");
        String ip = (xff != null && !xff.isBlank()) ? xff.split(",")[0].trim() : r.getRemoteAddr();
        return ip.length() > 64 ? ip.substring(0, 64) : ip;
    }

    public static String userAgent() {
        HttpServletRequest r = atual();
        if (r == null) return null;
        String ua = r.getHeader("User-Agent");
        return ua == null ? null : (ua.length() > 300 ? ua.substring(0, 300) : ua);
    }
}
