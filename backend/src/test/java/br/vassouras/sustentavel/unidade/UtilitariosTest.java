package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.Cpf;
import br.vassouras.sustentavel.comum.CriptografiaService;
import br.vassouras.sustentavel.comum.Geo;
import br.vassouras.sustentavel.comum.Textos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class UtilitariosTest {

    @ParameterizedTest
    @ValueSource(strings = {"529.982.247-25", "52998224725", "111.444.777-35"})
    void cpfValido(String cpf) {
        assertThat(Cpf.valido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"111.111.111-11", "529.982.247-26", "123", "", "abcdefghijk"})
    void cpfInvalido(String cpf) {
        assertThat(Cpf.valido(cpf)).isFalse();
    }

    @Test
    void distanciaHaversine() {
        // Aproximadamente 111 m para 0,001 grau de latitude
        double d = Geo.distanciaMetros(-22.4039, -43.6626, -22.4049, -43.6626);
        assertThat(d).isBetween(105.0, 116.0);
        assertThat(Geo.distanciaMetros(-22.4, -43.6, -22.4, -43.6)).isZero();
    }

    @Test
    void coordenadaInvalida() {
        assertThat(Geo.coordenadaValida(null, -43.0)).isFalse();
        assertThat(Geo.coordenadaValida(0d, 0d)).isFalse();
        assertThat(Geo.coordenadaValida(95d, 10d)).isFalse();
        assertThat(Geo.coordenadaValida(-22.4, -43.6)).isTrue();
    }

    @Test
    void cifraCpfReversivelEHashDeterministico() {
        CriptografiaService c = new CriptografiaService(Fixtures.props());
        String cifrado = c.cifrar("52998224725");
        assertThat(cifrado).doesNotContain("52998224725");
        assertThat(c.decifrar(cifrado)).isEqualTo("52998224725");
        assertThat(c.cifrar("52998224725")).isNotEqualTo(cifrado); // IV aleatório
        assertThat(c.hmac("52998224725")).isEqualTo(c.hmac("52998224725")).hasSize(64);
    }

    @Test
    void slugSemAcentos() {
        assertThat(Textos.slug("Óleo de cozinha: por que não jogar na pia?")).isEqualTo("oleo-de-cozinha-por-que-nao-jogar-na-pia");
    }
}
