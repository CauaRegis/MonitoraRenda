package com.example.monitorarenda;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Prova que o custo por km e o ponto de equilíbrio batem com os números do mockup. */
public class CustoKmTest {
    private static final double D = 0.005;

    @Test
    public void custoPorKm_batesComMockup() {
        // combustível 6/40 + manutenção 300/3000 + pneus 480/12000 + kit 300/15000
        assertEquals(0.31, calculo.custoKm(40, 6, 300, 3000, 480, 12000, 300, 15000), D);
    }

    @Test
    public void custoPorHora_cadastroNovo38h() {
        assertEquals(2.67, calculo.custoHora(440, 38), D);
    }

    @Test
    public void custoPorHora_160hReais() {
        assertEquals(2.75, calculo.custoHora(440, 160 / 4.33), D);
    }

    @Test
    public void corridaBoa_sobraPositiva() {
        assertEquals(2.93, calculo.valorMinimo(6.2, 22, 0.31, 2.75), D);
        assertEquals(15.57, calculo.sobra(18.50, 6.2, 22, 0.31, 2.75), D);
        assertFalse(calculo.abaixoDoCusto(18.50, 6.2, 22, 0.31, 2.75));
    }

    @Test
    public void corridaRuim_abaixoDoCusto() {
        assertEquals(7.87, calculo.valorMinimo(18, 50, 0.31, 2.75), D);
        assertEquals(-0.87, calculo.sobra(7.00, 18, 50, 0.31, 2.75), D);
        assertTrue(calculo.abaixoDoCusto(7.00, 18, 50, 0.31, 2.75));
    }

    @Test
    public void pontoDeEquilibrio_porKm() {
        assertEquals(0.437, calculo.minimoPorKm(18, 50, 0.31, 2.75), 0.001);
        assertEquals(0.0, calculo.minimoPorKm(0, 50, 0.31, 2.75), 0.0);
    }

    @Test
    public void consumoReal_doisAbastecimentos() {
        // mockup 3.4: 400 km com 10 litros = 40 km/l
        assertEquals(40.0, calculo.consumoMedio(new double[]{12000, 12400}, new double[]{9, 10}), 0.001);
    }

    @Test
    public void consumoReal_tresAbastecimentos() {
        // (400 + 380) km / (10 + 9,5) litros = 40 km/l
        assertEquals(40.0,
                calculo.consumoMedio(new double[]{12000, 12400, 12780}, new double[]{9, 10, 9.5}), 0.001);
    }

    @Test
    public void consumoReal_semDadosSuficientes() {
        assertEquals(0.0, calculo.consumoMedio(new double[]{12000}, new double[]{9}), 0.0);
        // hodômetro que volta para trás é ignorado
        assertEquals(0.0, calculo.consumoMedio(new double[]{12400, 12000}, new double[]{9, 10}), 0.0);
    }

    @Test
    public void precoMedioDoLitro() {
        assertEquals(6.0, calculo.precoMedioLitro(new double[]{57, 60}, new double[]{9.5, 10}), 0.001);
    }
}