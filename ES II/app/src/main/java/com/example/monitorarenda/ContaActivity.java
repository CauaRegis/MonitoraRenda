package com.example.monitorarenda;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Tela 4.1: Como calculamos. A conta de um turno, aberta linha por linha. */
public class ContaActivity extends AppCompatActivity {

    private config cfg;
    private Db db;
    private Db.Shift turno;
    private calculo.Resumo r;
    private String dia;
    private boolean hoje;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_conta);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        cfg = new config(this);
        db = new Db(this);

        long id = getIntent().getLongExtra("shift", -1);
        turno = id >= 0 ? db.getShift(id) : db.openShift();
        if (turno == null) {
            Toast.makeText(this, "Nenhum turno para mostrar.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        r = db.resumo(turno, cfg);
        dia = new SimpleDateFormat("EEE, d MMM", calculo.BR).format(new Date(turno.start));
        hoje = calculo.inicioDoDia(turno.start) == calculo.inicioDoDia(System.currentTimeMillis());

        preencher();
        configurarCliques();
    }

    private void preencher() {
        boolean temNumero = r.horas >= 0.02 && r.corridas > 0;
        double ckm = cfg.custoKm(), ch = cfg.custoHora();

        setTexto(R.id.tvChip, (hoje ? "Hoje · " : "") + dia);
        setTexto(R.id.tvTitle, "Como chegamos em " + (temNumero ? calculo.money(r.liquidoHora) : "R$ —") + "/h");

        String sub = (hoje ? "A conta de hoje" : "A conta de " + dia)
                + ", feita só com os seus registros. Toque em qualquer linha para ver de onde veio o número.";
        if (turno.demo) sub += " (Dados de demonstração.)";
        if (!cfg.temCustosProprios()) {
            sub += "\nUsando custos de exemplo: informe os seus em Veículo e custos.";
        }
        setTexto(R.id.tvSub, sub);

        // 1 · O que sobrou
        linha(R.id.rowBruto, "Bruto recebido",
                r.corridas + (r.corridas == 1 ? " corrida registrada" : " corridas registradas"),
                calculo.money(r.bruto));
        linha(R.id.rowKm, "Custo por km",
                num(r.km) + (r.kmDoHodometro ? " km rodados" : " km das corridas") + " × " + calculo.money(ckm),
                calculo.money(-r.custoKm));
        linha(R.id.rowHora, "Custo por hora",
                calculo.hm(r.horas) + " no app × " + calculo.money(ch),
                calculo.money(-r.custoHora));
        TextView sobrou = linha(R.id.rowLiquido, "Sobrou", "Líquido do turno", calculo.money(r.liquido));
        sobrou.setTextSize(22);
        if (r.liquido < 0) sobrou.setTextColor(getColor(R.color.mr_coral_text));

        // 2 · Quanto tempo você deu
        double emCorrida = Math.min(r.horas, r.minCorrida / 60.0);
        setTexto(R.id.tvHours, calculo.hm(r.horas));
        setPeso(R.id.barRun, emCorrida);
        setPeso(R.id.barWait, r.esperaH);
        setTexto(R.id.tvRun, calculo.hm(emCorrida));
        setTexto(R.id.tvWait, calculo.hm(r.esperaH));

        // 3 · Ganho real por hora
        setTexto(R.id.tvCalc, calculo.money(r.liquido) + " ÷ " + calculo.hm(r.horas));
        TextView grande = findViewById(R.id.tvBig);
        grande.setText(temNumero ? calculo.money(r.liquidoHora) : "R$ —");
        grande.setTextColor(getColor(temNumero && r.liquidoHora < 0 ? R.color.mr_coral : R.color.mr_lime));
        setTexto(R.id.tvNote, r.minCorrida > 0
                ? "Contando só o tempo em corrida, o bruto parece " + calculo.money(r.brutoAparenteHora)
                + "/h. Custos e espera explicam a diferença."
                : "Registre corridas para ver a comparação entre o bruto aparente e o ganho real.");
    }

    private void configurarCliques() {
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.rowBruto).setOnClickListener(v -> explicar("Bruto recebido",
                "Soma do valor de cada corrida que você registrou neste turno.\n\n"
                        + r.corridas + " corridas = " + calculo.money(r.bruto)));

        findViewById(R.id.rowKm).setOnClickListener(v -> explicar("Custo por km", detalheKm()));

        findViewById(R.id.rowHora).setOnClickListener(v -> explicar("Custo por hora", detalheHora()));

        findViewById(R.id.rowLiquido).setOnClickListener(v -> explicar("Sobrou",
                "Bruto recebido − custo por km − custo por hora.\n\n"
                        + calculo.money(r.bruto) + " − " + calculo.money(r.custoKm) + " − "
                        + calculo.money(r.custoHora) + " = " + calculo.money(r.liquido)));

        findViewById(R.id.btnMethod).setOnClickListener(v -> explicar("Método completo",
                "1. Você registra o turno (hodômetro) e as corridas (valor, km e tempo).\n\n"
                        + "2. O custo por km soma combustível, manutenção, pneus e kit relação.\n\n"
                        + "3. O custo por hora divide os gastos fixos do mês (seguro, IPVA, depreciação, celular e MEI) pelas horas que você trabalha.\n\n"
                        + "4. Cada hora no app custa, inclusive a hora de espera.\n\n"
                        + "5. Ganho líquido por hora = (bruto − custos) ÷ horas no app.\n\n"
                        + "Nenhum número é arredondado para parecer melhor. O app mostra padrão, não dá ordem: a decisão é sua."
                        + (cfg.temCustosProprios() ? "" : "\n\nAtenção: você ainda não informou seus custos, então estamos usando valores de exemplo.")));

        findViewById(R.id.btnExport).setOnClickListener(v -> exportar());
    }

    private String detalheKm() {
        double kml = cfg.consumoUsado(), litro = cfg.litroUsado();
        double mV = cfg.get("mV", 300), mK = cfg.get("mK", 3000);
        double pV = cfg.get("pV", 480), pK = cfg.get("pK", 12000);
        double kV = cfg.get("kV", 300), kK = cfg.get("kK", 15000);
        return "Custo por km = " + calculo.money(cfg.custoKm()) + "\n\n"
                + "• Combustível " + calculo.money(calculo.div(litro, kml)) + " (" + calculo.money(litro)
                + " ÷ " + calculo.n2(kml) + " km/l, "
                + (cfg.consumoEhReal() ? "consumo real dos seus abastecimentos" : "consumo informado") + ")\n"
                + "• Manutenção " + calculo.money(calculo.div(mV, mK)) + " (" + calculo.money(mV) + " a cada " + num(mK) + " km)\n"
                + "• Pneus " + calculo.money(calculo.div(pV, pK)) + " (" + calculo.money(pV) + ", duram " + num(pK) + " km)\n"
                + "• Kit relação " + calculo.money(calculo.div(kV, kK)) + " (" + calculo.money(kV) + " a cada " + num(kK) + " km)\n\n"
                + "Km deste turno: " + num(r.km) + " ("
                + (r.kmDoHodometro ? "hodômetro final − inicial, inclui o km vazio"
                : "soma dos km digitados nas corridas; sem hodômetro não conta o km vazio, então o custo pode estar subestimado")
                + ")\n\n" + num(r.km) + " km × " + calculo.money(cfg.custoKm()) + " = " + calculo.money(r.custoKm);
    }

    private String detalheHora() {
        double hs = cfg.horasSemana();
        return "Custo por hora = " + calculo.money(cfg.custoHora()) + "\n\n"
                + "Gastos fixos do mês: " + calculo.money(cfg.fixosMes()) + "\n"
                + "• Seguro " + calculo.money(cfg.get("seg", 120)) + "\n"
                + "• IPVA e licenciamento " + calculo.money(cfg.get("ipva", 30)) + "\n"
                + "• Depreciação (estimativa) " + calculo.money(cfg.get("dep", 150)) + "\n"
                + "• Celular e internet " + calculo.money(cfg.get("cel", 60)) + "\n"
                + "• MEI (DAS) " + calculo.money(cfg.get("mei", 80)) + "\n\n"
                + "÷ " + num(hs) + " h por semana × 4,33 = " + calculo.n2(hs * 4.33) + " h no mês\n\n"
                + "Neste turno: " + calculo.hm(r.horas) + " no app × " + calculo.money(cfg.custoHora())
                + " = " + calculo.money(r.custoHora) + ". A hora de espera também conta."
                + "\n\nO custo por hora é provisório: usa as horas por semana que você informou.";
    }

    private void exportar() {
        String t = "Conta do turno (" + dia + ")\n"
                + "Bruto recebido: " + calculo.money(r.bruto) + " (" + r.corridas + " corridas)\n"
                + "Custo por km: " + calculo.money(-r.custoKm) + " (" + num(r.km) + " km × " + calculo.money(cfg.custoKm()) + ")\n"
                + "Custo por hora: " + calculo.money(-r.custoHora) + " (" + calculo.hm(r.horas) + " no app × " + calculo.money(cfg.custoHora()) + ")\n"
                + "Sobrou: " + calculo.money(r.liquido) + "\n"
                + "Em espera, sem pagamento: " + calculo.hm(r.esperaH) + "\n"
                + "Ganho líquido por hora: " + calculo.money(r.liquidoHora) + "\n\n"
                + "Gerado pelo Monitora Renda" + (turno.demo ? " · dados de demonstração" : "") + ".\n"
                + "Este resumo organiza números. Não é orientação fiscal: confira com um contador.";
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, t);
        startActivity(Intent.createChooser(i, "Exportar esta conta"));
    }

    // ---------- ajudantes ----------

    private TextView linha(int rowId, String label, String detalhe, String valor) {
        View row = findViewById(rowId);
        ((TextView) row.findViewById(R.id.tvLabel)).setText(label);
        ((TextView) row.findViewById(R.id.tvDetail)).setText(detalhe);
        TextView v = row.findViewById(R.id.tvValue);
        v.setText(valor);
        return v;
    }

    private void setPeso(int id, double peso) {
        View v = findViewById(id);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.weight = (float) Math.max(peso, 0.0001);
        v.setLayoutParams(lp);
    }

    private void explicar(String titulo, String msg) {
        new AlertDialog.Builder(this).setTitle(titulo).setMessage(msg)
                .setPositiveButton("Entendi", null).show();
    }

    private void setTexto(int id, String texto) {
        ((TextView) findViewById(id)).setText(texto);
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(calculo.BR, "%.1f", v);
    }
}