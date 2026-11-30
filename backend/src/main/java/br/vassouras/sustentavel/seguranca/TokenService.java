package br.vassouras.sustentavel.seguranca;

import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.dominio.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class TokenService {
    private final JwtEncoder encoder;
    private final AppProperties props;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    public String gerarAcesso(Usuario u) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.getJwt().getEmissor())
                .issuedAt(agora)
                .expiresAt(agora.plus(props.getJwt().getAcessoMinutos(), ChronoUnit.MINUTES))
                .subject(String.valueOf(u.getId()))
                .claim("email", u.getEmail())
                .claim("tipo", u.getTipo().name())
                .claim("perfis", u.getPerfis().stream().map(Perfil::getCodigo).toList())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public long segundosExpiracao() {
        return props.getJwt().getAcessoMinutos() * 60;
    }
}
