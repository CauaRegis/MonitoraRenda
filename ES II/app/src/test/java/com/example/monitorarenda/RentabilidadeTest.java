package com.example.monitorarenda;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Prova o relatório de rentabilidade por turno e dia da semana. */
public class RentabilidadeTest {
    private static final double D = 0.005;
    private static final double CKM = 0.31, CH = 2.75;

    /** dia: 9 = segunda 09/nov/2026, 11 = quarta. */
    private long t(int dia, int hora, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.NOVEMBER, dia, hora, min, 0);
        return c.getTimeInMillis();
    }

    private Rentabilidade.Turno turno(long inicio, long fim, double km) {
        Rentabilidade.Turno x = new Rentabilidade.Turno();
        x.inicio = inicio; x.fim = fim; x.km = km;
        return x;
    }

    private void corrida(Rentabilidade.Turno x, long ts, double valor) {
        Rentabilidade.Corrida c = new Rentabilidade.Corrida();
        c.ts = ts; c.valor = valor;
        x.corridas.add(c);
    }

    private Rentabilidade.Relatorio rel(Rentabilidade.Turno... ts) {
        List<Rentabilidade.Turno> l = new ArrayList<>();
        for (Rentabilidade.Turno x : ts) l.add(x);
        return Rentabilidade.calcular(l, CKM, CH);
    }

    @Test
    public void faixas_batemComMockup() {
        assertEquals(Rentabilidade.ABAIXO, Rentabilidade.faixa(-0.01));
        assertEquals(Rentabilidade.BAIXO, Rentabilidade.faixa(0));
        assertEquals(Rentabilidade.BAIXO, Rentabilidade.faixa(14.99));
        assertEquals(Rentabilidade.MEDIO, Rentabilidade.faixa(15));
        assertEquals(Rentabilidade.MEDIO, Rentabilidade.faixa(21.99));
        assertEquals(Rentabilidade.ALTO, Rentabilidade.faixa(22));
    }

    @Test
    public void umTurnoNaNoiteDeSegunda() {
        // seg 19h-21h, 10 km, R$ 60 -> custos 2*2,75 + 10*0,31 = 8,60 -> líquido 51,40 -> 25,70/h
        Rentabilidade.Turno x = turno(t(9, 19, 0), t(9, 21, 0), 10);
        corrida(x, t(9, 19, 30), 25);
        corrida(x, t(9, 20, 30), 35);
        Rentabilidade.Celula c = rel(x).cel[3][0];     // Noite x Seg
        assertEquals(2.0, c.horas, 0.0001);
        assertEquals(60.0, c.bruto, 0.0001);
        assertEquals(8.60, c.custos, D);
        assertEquals(25.70, c.liquidoHora(), D);
        assertEquals(Rentabilidade.ALTO, c.faixa());
    }

    @Test
    public void turnoQueAtravessaDoisPeriodos_divideTempoCustoEBruto() {
        // seg 10h-12h: 1 h de Manhã e 1 h de Almoço. 10 km divididos 5 e 5.
        Rentabilidade.Turno x = turno(t(9, 10, 0), t(9, 12, 0), 10);
        corrida(x, t(9, 10, 30), 20);   // Manhã
        corrida(x, t(9, 11, 30), 30);   // Almoço
        Rentabilidade.Relatorio r = rel(x);
        assertEquals(1.0, r.cel[0][0].horas, 0.0001);
        assertEquals(1.0, r.cel[1][0].horas, 0.0001);
        assertEquals(15.70, r.cel[0][0].liquidoHora(), D);   // 20 - (2,75 + 1,55)
        assertEquals(25.70, r.cel[1][0].liquidoHora(), D);   // 30 - (2,75 + 1,55)
        assertEquals(Rentabilidade.MEDIO, r.cel[0][0].faixa());
        assertEquals(Rentabilidade.ALTO, r.cel[1][0].faixa());
    }

    @Test
    public void horasSemCorrida_naoPagamOCusto() {
        // qua 15h-17h sem nenhuma corrida: só espera -> -2,75 por hora
        Rentabilidade.Celula c = rel(turno(t(11, 15, 0), t(11, 17, 0), 0)).cel[2][2];  // Tarde x Qua
        assertEquals(-2.75, c.liquidoHora(), D);
        assertEquals(Rentabilidade.ABAIXO, c.faixa());
    }

    @Test
    public void poucoDado_ficaSemFaixa() {
        // 30 minutos de turno não bastam para uma conclusão
        Rentabilidade.Celula c = rel(turno(t(9, 19, 0), t(9, 19, 30), 3)).cel[3][0];
        assertFalse(c.temDado());
        assertTrue(Double.isNaN(c.liquidoHora()));
        assertEquals(Rentabilidade.SEM_DADO, c.faixa());
    }

    @Test
    public void doisTurnosNaMesmaCelula_somamPorHoras() {
        // Turno A: 2 h, R$ 60. Turno B: 2 h, sem corridas. Sem km, custo/hora 2,75.
        Rentabilidade.Turno a = turno(t(9, 19, 0), t(9, 21, 0), 0);
        corrida(a, t(9, 20, 0), 60);
        Rentabilidade.Turno b = turno(t(9, 21, 0), t(9, 23, 0), 0);   // também Noite de segunda
        Rentabilidade.Celula c = rel(a, b).cel[3][0];
        assertEquals(4.0, c.horas, 0.0001);
        assertEquals((60 - 4 * 2.75) / 4.0, c.liquidoHora(), D);       // 12,25
        assertEquals(Rentabilidade.BAIXO, c.faixa());                  // faixa 0 a 14
    }

    @Test
    public void melhorPiorEAbaixoDoCusto() {
        Rentabilidade.Turno x = turno(t(9, 10, 0), t(9, 12, 0), 10);     // seg manhã/almoço
        corrida(x, t(9, 10, 30), 20);
        corrida(x, t(9, 11, 30), 30);
        Rentabilidade.Turno y = turno(t(11, 15, 0), t(11, 17, 0), 0);    // qua tarde, sem corrida
        Rentabilidade.Relatorio r = rel(x, y);
        assertEquals("Seg · almoço", r.melhor().nome());
        assertEquals("Qua · tarde", r.pior().nome());
        assertEquals(1, r.abaixoDoCusto().size());
        assertEquals(2, r.turnos);
    }

    @Test
    public void semTurnos_naoQuebra() {
        Rentabilidade.Relatorio r = rel();
        assertEquals(0, r.turnos);
        assertTrue(r.melhor() == null);
        assertTrue(r.pior() == null);
        assertEquals(0, r.abaixoDoCusto().size());
    }
}