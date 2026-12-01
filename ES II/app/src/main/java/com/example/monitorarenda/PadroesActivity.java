package com.example.monitorarenda;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/** Tela 5.1: mapa de rentabilidade (4 turnos x 7 dias). Mostra o padrão, não dá ordem. */
public class PadroesActivity extends AppCompatActivity {

    private Db db;
    private config cfg;
    private int periodo = 0;  // 0 = 4 semanas, 1 = este mês, 2 = tudo

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_padroes);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        cfg = new config(this);
        db = new Db(this);
        configurarMenu();
        findViewById(R.id.chip4).setOnClickListener(v -> escolher(0));
        findViewById(R.id.chipMes).setOnClickListener(v -> escolher(1));
        findViewById(R.id.chipTudo).setOnClickListener(v -> escolher(2));
    }

    @Override
    protected void onResume() {
        super.onResume();
        montar();
    }

    private void escolher(int p) {
        periodo = p;
        montar();
    }

    private void pintarChip(int idCard, int idTexto, boolean ativo) {
        ((MaterialCardView) findViewById(idCard)).setCardBackgroundColor(
                getColor(ativo ? R.color.mr_inverse : R.color.mr_surface_muted));
        ((TextView) findViewById(idTexto)).setTextColor(
                getColor(ativo ? R.color.mr_white : R.color.mr_text));
    }

    private void montar() {
        pintarChip(R.id.chip4, R.id.tvChip4, periodo == 0);
        pintarChip(R.id.chipMes, R.id.tvChipMes, periodo == 1);
        pintarChip(R.id.chipTudo, R.id.tvChipTudo, periodo == 2);

        long agora = System.currentTimeMillis();
        long desde = periodo == 0 ? agora - 28L * 86400000L
                : periodo == 1 ? inicioDoMesAtual() : 0;
        String[] subs = {
                "Onde e quando seu trabalho compensa, com base nas suas últimas 4 semanas.",
                "Onde e quando seu trabalho compensa, com base neste mês.",
                "Onde e quando seu trabalho compensa, com base em todos os seus turnos."};
        ((TextView) findViewById(R.id.tvSub)).setText(subs[periodo]);

        Rentabilidade.Relatorio rel = db.relatorio(desde, cfg);

        // ---- mapa ----
        LinearLayout grade = findViewById(R.id.gridContainer);
        grade.removeAllViews();

        LinearLayout cab = linha();
        cab.addView(rotulo("", 52, 20));
        for (int d = 0; d < 7; d++) cab.addView(rotuloDia(calculo.DIAS[d].toUpperCase(calculo.BR)));
        grade.addView(cab);

        for (int t = 0; t < 4; t++) {
            LinearLayout l = linha();
            l.addView(rotulo(calculo.TURNOS[t].toUpperCase(calculo.BR), 52, 36));
            for (int d = 0; d < 7; d++) l.addView(celula(rel.cel[t][d]));
            grade.addView(l);
        }

        TextView melhor = findViewById(R.id.tvMelhor);
        Rentabilidade.Celula m = rel.melhor();
        String txt = "R$/h líquido, com a espera incluída.";
        if (m != null) txt += " Maior ganho: " + m.nome() + ".";
        else txt += " Ainda há pouco tempo em cada janela (menos de 1 h) para comparar.";
        if (rel.turnos == 0) txt = "Ainda não há turnos encerrados nesse período.";
        melhor.setText(txt);

        // ---- histórico: últimos 5 turnos encerrados ----
        LinearLayout hist = findViewById(R.id.histContainer);
        hist.removeAllViews();
        List<Db.Shift> turnos = db.closedShiftsSince(desde);
        SimpleDateFormat fmt = new SimpleDateFormat("EEE, d MMM", calculo.BR);
        int mostrados = 0;
        for (int i = turnos.size() - 1; i >= 0 && mostrados < 5; i--, mostrados++) {
            Db.Shift s = turnos.get(i);
            calculo.Resumo r = db.resumo(s, cfg);
            boolean ok = calculo.numeroConfiavel(r);
            String sub = calculo.hm(r.horas) + " no app · " + r.corridas + " corridas";
            hist.addView(linhaHistorico(fmt.format(new Date(s.start)), sub,
                    ok ? calculo.money(r.liquidoHora) + "/h" : "—"));
        }
        if (mostrados == 0) {
            TextView vazio = new TextView(this);
            vazio.setText("Nenhum turno encerrado nesse período.");
            vazio.setTextColor(getColor(R.color.mr_text_secondary));
            vazio.setTextSize(14);
            hist.addView(vazio);
        }

        TextView nota = findViewById(R.id.tvNotaPadroes);
        nota.setText(db.hasDemo()
                ? "Dados de demonstração, sintéticos. Não são ganhos reais."
                : "Toque numa bolinha para ver as horas e o valor.");
    }

    /** Primeiro instante do mês atual, em milissegundos. */
    private long inicioDoMesAtual() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.DAY_OF_MONTH, 1);
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    // ---------- peças ----------

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private LinearLayout linha() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return l;
    }

    private TextView rotulo(String texto, int larguraDp, int alturaDp) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(10);
        tv.setTextColor(getColor(R.color.mr_text_tertiary));
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setLayoutParams(new LinearLayout.LayoutParams(dp(larguraDp), dp(alturaDp)));
        return tv;
    }

    private TextView rotuloDia(String texto) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(9);
        tv.setTextColor(getColor(R.color.mr_text_tertiary));
        tv.setGravity(Gravity.CENTER);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(20), 1f));
        return tv;
    }

    private View celula(Rentabilidade.Celula c) {
        LinearLayout caixa = new LinearLayout(this);
        caixa.setGravity(Gravity.CENTER);
        caixa.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));

        MaterialCardView bola = new MaterialCardView(this);
        bola.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        bola.setRadius(dp(15));
        bola.setCardElevation(0);
        bola.setStrokeWidth(0);

        int fundo, corTexto;
        switch (c.faixa()) {
            case Rentabilidade.ALTO:
                fundo = getColor(R.color.mr_lime); corTexto = getColor(R.color.mr_text); break;
            case Rentabilidade.MEDIO:
                fundo = getColor(R.color.mr_inverse_raised); corTexto = getColor(R.color.mr_white); break;
            case Rentabilidade.BAIXO:
                fundo = getColor(R.color.mr_inverse_raised); corTexto = getColor(R.color.mr_text_tertiary); break;
            case Rentabilidade.ABAIXO:
                fundo = getColor(R.color.mr_coral); corTexto = getColor(R.color.mr_text); break;
            default:
                fundo = getColor(R.color.mr_inverse); corTexto = getColor(R.color.mr_text_tertiary);
        }
        bola.setCardBackgroundColor(fundo);

        boolean semDado = c.faixa() == Rentabilidade.SEM_DADO;
        TextView tv = new TextView(this);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(corTexto);
        tv.setText(semDado ? "—" : String.valueOf(Math.round(c.liquidoHora())));
        bola.addView(tv, new MaterialCardView.LayoutParams(
                MaterialCardView.LayoutParams.MATCH_PARENT, MaterialCardView.LayoutParams.MATCH_PARENT));

        bola.setOnClickListener(v -> {
            String msg = semDado
                    ? c.nome() + ": só " + calculo.hm(c.horas) + " de dado, pouco para concluir."
                    : c.nome() + ": " + calculo.hm(c.horas) + " de dado · "
                    + calculo.money(c.liquidoHora()) + "/h líquido";
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        });
        caixa.addView(bola);
        return caixa;
    }

    private View linhaHistorico(String data, String sub, String valor) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(10), 0, dp(10));

        LinearLayout esq = new LinearLayout(this);
        esq.setOrientation(LinearLayout.VERTICAL);
        esq.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView a = new TextView(this);
        a.setText(data);
        a.setTextSize(15);
        a.setTypeface(Typeface.DEFAULT_BOLD);
        a.setTextColor(getColor(R.color.mr_text));
        TextView b = new TextView(this);
        b.setText(sub);
        b.setTextSize(12);
        b.setTextColor(getColor(R.color.mr_text_secondary));
        esq.addView(a);
        esq.addView(b);

        TextView dir = new TextView(this);
        dir.setText(valor);
        dir.setTextSize(15);
        dir.setTypeface(Typeface.DEFAULT_BOLD);
        dir.setTextColor(getColor(R.color.mr_text));

        l.addView(esq);
        l.addView(dir);
        return l;
    }

    // ---------- menu inferior ----------

    private void configurarMenu() {
        ((MaterialCardView) findViewById(R.id.navHome)).setCardBackgroundColor(getColor(R.color.mr_divider));
        ((MaterialCardView) findViewById(R.id.navChart)).setCardBackgroundColor(getColor(R.color.mr_lime));

        findViewById(R.id.navHome).setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        findViewById(R.id.navAdd).setOnClickListener(v -> {
            if (db.openShift() == null)
                Toast.makeText(this, "Inicie um turno para registrar corridas.", Toast.LENGTH_SHORT).show();
            else startActivity(new Intent(this, RegistrarCorridaActivity.class));
        });
        findViewById(R.id.navUser).setOnClickListener(v ->
                startActivity(new Intent(this, PerfilActivity.class)));
    }
}