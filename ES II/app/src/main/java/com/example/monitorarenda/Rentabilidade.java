package com.example.monitorarenda;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Relatório de rentabilidade por turno do dia e dia da semana.
 * Só matemática: recebe turnos e corridas e devolve a matriz 4 turnos x 7 dias.
 * Revela padrão, não dá ordem: a decisão continua sendo do trabalhador.
 */
public class Rentabilidade {

    // Faixas do mapa de calor (R$/h líquido), iguais às do mockup
    public static final int SEM_DADO = -1, ABAIXO = 0, BAIXO = 1, MEDIO = 2, ALTO = 3;
    public static final double LIMITE_MEDIO = 15, LIMITE_ALTO = 22;

    /** Menos horas que isso numa célula é pouco dado para tirar conclusão. */
    public static final double MIN_HORAS = 1.0;

    public static class Corrida {
        public long ts;
        public double valor;
    }

    public static class Turno {
        public long inicio, fim;          // em milissegundos
        public double km;                 // km do turno (hodômetro, ou soma das corridas)
        public List<Corrida> corridas = new ArrayList<>();
    }

    public static class Celula {
        public final int turno, dia;      // turno: 0 Manhã ... 3 Noite | dia: 0 Seg ... 6 Dom
        public double horas, bruto, custos;

        Celula(int turno, int dia) { this.turno = turno; this.dia = dia; }

        public boolean temDado() { return horas >= MIN_HORAS; }

        public double liquido() { return bruto - custos; }

        /** Ganho líquido por hora (NaN se houver pouco dado). A espera já está nas horas. */
        public double liquidoHora() { return temDado() ? liquido() / horas : Double.NaN; }

        public int faixa() { return temDado() ? Rentabilidade.faixa(liquidoHora()) : SEM_DADO; }

        public String nome() { return calculo.DIAS[dia] + " · " + calculo.TURNOS[turno].toLowerCase(); }
    }

    public static class Relatorio {
        public final Celula[][] cel = new Celula[4][7];
        public int turnos;

        Relatorio() {
            for (int t = 0; t < 4; t++) for (int d = 0; d < 7; d++) cel[t][d] = new Celula(t, d);
        }

        /** Melhor janela entre as que têm dado suficiente (null se nenhuma). */
        public Celula melhor() {
            Celula m = null;
            for (Celula[] linha : cel) for (Celula c : linha) {
                if (c.temDado() && (m == null || c.liquidoHora() > m.liquidoHora())) m = c;
            }
            return m;
        }

        public Celula pior() {
            Celula m = null;
            for (Celula[] linha : cel) for (Celula c : linha) {
                if (c.temDado() && (m == null || c.liquidoHora() < m.liquidoHora())) m = c;
            }
            return m;
        }

        /** Janelas que não pagaram o próprio custo. */
        public List<Celula> abaixoDoCusto() {
            List<Celula> l = new ArrayList<>();
            for (Celula[] linha : cel) for (Celula c : linha) if (c.faixa() == ABAIXO) l.add(c);
            return l;
        }
    }

    public static int faixa(double liquidoHora) {
        if (liquidoHora < 0) return ABAIXO;
        if (liquidoHora >= LIMITE_ALTO) return ALTO;
        if (liquidoHora >= LIMITE_MEDIO) return MEDIO;
        return BAIXO;
    }

    /**
     * O tempo de cada turno é repartido hora a hora entre as células (a espera entra, porque
     * é tempo do trabalhador). O custo por km é repartido na proporção do tempo. O bruto vai
     * para a célula do horário em que a corrida foi feita.
     */
    public static Relatorio calcular(List<Turno> turnos, double cKm, double cHora) {
        Relatorio r = new Relatorio();
        for (Turno tu : turnos) {
            double total = (tu.fim - tu.inicio) / 3600000.0;
            if (total <= 0) continue;
            r.turnos++;
            long t = tu.inicio;
            while (t < tu.fim) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(t);
                Calendar n = (Calendar) c.clone();
                n.set(Calendar.MINUTE, 0); n.set(Calendar.SECOND, 0); n.set(Calendar.MILLISECOND, 0);
                n.add(Calendar.HOUR_OF_DAY, 1);
                long prox = Math.min(tu.fim, n.getTimeInMillis());
                double h = (prox - t) / 3600000.0;
                Celula ce = r.cel[calculo.turno(c.get(Calendar.HOUR_OF_DAY))][calculo.diaIdx(c.get(Calendar.DAY_OF_WEEK))];
                ce.horas += h;
                ce.custos += h * cHora + tu.km * (h / total) * cKm;
                t = prox;
            }
            for (Corrida co : tu.corridas) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(co.ts);
                r.cel[calculo.turno(c.get(Calendar.HOUR_OF_DAY))][calculo.diaIdx(c.get(Calendar.DAY_OF_WEEK))].bruto += co.valor;
            }
        }
        return r;
    }
}