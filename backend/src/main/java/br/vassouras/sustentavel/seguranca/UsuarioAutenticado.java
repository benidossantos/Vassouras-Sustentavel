package br.vassouras.sustentavel.seguranca;

import br.vassouras.sustentavel.comum.AcessoNegadoException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;
import java.util.stream.Collectors;

/** Acesso ao usuário autenticado a partir do token JWT. */
public final class UsuarioAutenticado {
    private UsuarioAutenticado() {}

    public static Long id() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof Jwt jwt)) throw new AcessoNegadoException("Não autenticado");
        return Long.valueOf(jwt.getSubject());
    }

    public static Long idOuNulo() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof Jwt jwt)) return null;
        return Long.valueOf(jwt.getSubject());
    }

    public static String email() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof Jwt jwt) return jwt.getClaimAsString("email");
        return null;
    }

    public static Set<String> perfis() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null) return Set.of();
        return a.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(s -> s.startsWith("ROLE_")).map(s -> s.substring(5)).collect(Collectors.toSet());
    }

    public static boolean possui(String perfil) {
        return perfis().contains(perfil);
    }
}
