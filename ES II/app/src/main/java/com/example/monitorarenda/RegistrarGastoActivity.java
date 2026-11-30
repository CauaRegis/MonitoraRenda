package com.example.monitorarenda;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Locale;

public class RegistrarGastoActivity extends AppCompatActivity {

    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    private Db db;
    private String tipo = "abastecimento";   // aba selecionada
    private double hodAnterior = 0;          // último hodômetro de abastecimento (vem do banco)

    private EditText edValor, edLitros, edHodometro;
    private TextView tvPreco, tvConsumo, tvCombKm, subPreco, subConsumo, subCombKm;
    private TextView abaAbastecimento, abaManutencao, abaOutro, btnSalvar;
    private View rowLitrosHodometro, lblAtualizaCusto, cardPrevia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_gasto);

        db = new Db(this);
        hodAnterior = ultimoHodometro();

        edValor = findViewById(R.id.edValor);
        edLitros = findViewById(R.id.edLitros);
        edHodometro = findViewById(R.id.edHodometro);
        tvPreco = findViewById(R.id.tvPreco);
        tvConsumo = findViewById(R.id.tvConsumo);
        tvCombKm = findViewById(R.id.tvCombKm);
        subPreco = findViewById(R.id.subPreco);
        subConsumo = findViewById(R.id.subConsumo);
        subCombKm = findViewById(R.id.subCombKm);
        abaAbastecimento = findViewById(R.id.abaAbastecimento);
        abaManutencao = findViewById(R.id.abaManutencao);
        abaOutro = findViewById(R.id.abaOutro);
        btnSalvar = findViewById(R.id.btnSalvar);
        rowLitrosHodometro = findViewById(R.id.rowLitrosHodometro);
        lblAtualizaCusto = findViewById(R.id.lblAtualizaCusto);
        cardPrevia = findViewById(R.id.cardPrevia);

        findViewById(R.id.btnFechar).setOnClickListener(v -> finish());

        abaAbastecimento.setOnClickListener(v -> selecionarAba(abaAbastecimento));
        abaManutencao.setOnClickListener(v -> selecionarAba(abaManutencao));
        abaOutro.setOnClickListener(v -> selecionarAba(abaOutro));

        TextWatcher recalc = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { recalcular(); }
            public void afterTextChanged(Editable s) {}
        };
        edValor.addTextChangedListener(recalc);
        edLitros.addTextChangedListener(recalc);
        edHodometro.addTextChangedListener(recalc);

        btnSalvar.setOnClickListener(v -> salvar());

        selecionarAba(abaAbastecimento);  // estado inicial (abas + visibilidade + nome do botão)
        recalcular();
    }

    /** Último hodômetro informado num abastecimento (0 = ainda não há). */
    private double ultimoHodometro() {
        List<Db.Expense> ab = db.expenses("abastecimento", 0);
        for (int i = ab.size() - 1; i >= 0; i--) {
            if (ab.get(i).odometro > 0) return ab.get(i).odometro;
        }
        return 0;
    }

    /** Grava o gasto no banco e volta. */
    private void salvar() {
        double valor = ler(edValor);
        if (valor <= 0) {
            Toast.makeText(this, "Informe o valor pago.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (tipo.equals("abastecimento")) {
            double litros = ler(edLitros);
            double odometro = ler(edHodometro);
            db.addExpense("abastecimento", valor, litros, odometro);
        } else {
            // Manutenção e Outro: só o valor importa
            db.addExpense(tipo, valor, 0, 0);
        }

        Toast.makeText(this, "Gasto salvo.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private double ler(EditText e) {
        String s = e.getText().toString().trim().replace(",", ".");
        if (s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (Exception ex) { return 0; }
    }

    private void recalcular() {
        double valor = ler(edValor);
        double litros = ler(edLitros);
        double hodometro = ler(edHodometro);

        double preco = litros > 0 ? valor / litros : 0;
        double kmRodados = hodAnterior > 0 ? Math.max(0, hodometro - hodAnterior) : 0;
        double consumo = litros > 0 ? kmRodados / litros : 0;
        double combKm = consumo > 0 ? preco / consumo : 0;

        tvPreco.setText(money(preco));
        tvConsumo.setText(String.format(BR, "%.0f km/l", consumo));
        tvCombKm.setText(money(combKm));

        subPreco.setText(String.format(BR, "%s ÷ %.0f l", money(valor), litros));
        if (hodAnterior > 0) {
            subConsumo.setText(String.format(BR,
                    "%.0f km desde o último abastecimento ÷ %.0f l", kmRodados, litros));
        } else {
            subConsumo.setText("Primeiro abastecimento — o consumo aparece no próximo");
        }
        subCombKm.setText(String.format(BR, "%s ÷ %.0f km/l", money(preco), consumo));
    }

    private void selecionarAba(TextView selecionada) {
        TextView[] abas = {abaAbastecimento, abaManutencao, abaOutro};
        for (TextView aba : abas) {
            boolean sel = aba == selecionada;
            aba.setBackgroundResource(sel ? R.drawable.bg_tab_selected : R.drawable.bg_chip);
            aba.setTextColor(ContextCompat.getColor(this, sel ? R.color.branco : R.color.preto));
        }

        if (selecionada == abaAbastecimento) tipo = "abastecimento";
        else if (selecionada == abaManutencao) tipo = "manutencao";
        else tipo = "outro";

        // Litros, hodômetro e a prévia do custo só existem no abastecimento
        boolean abast = tipo.equals("abastecimento");
        int vis = abast ? View.VISIBLE : View.GONE;
        rowLitrosHodometro.setVisibility(vis);
        lblAtualizaCusto.setVisibility(vis);
        cardPrevia.setVisibility(vis);

        if (abast) btnSalvar.setText("Salvar abastecimento");
        else if (tipo.equals("manutencao")) btnSalvar.setText("Salvar manutenção");
        else btnSalvar.setText("Salvar gasto");
    }

    private String money(double v) {
        return String.format(BR, "R$ %,.2f", v);
    }
}