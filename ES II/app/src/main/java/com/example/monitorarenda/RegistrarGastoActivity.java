package com.example.monitorarenda;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Locale;

public class RegistrarGastoActivity extends AppCompatActivity {

    // Virá do banco (último hodômetro registrado). Por enquanto fixo, pra bater com o mockup.
    private static final double HODOMETRO_ANTERIOR = 12080;
    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    private EditText edValor, edLitros, edHodometro;
    private TextView tvPreco, tvConsumo, tvCombKm, subPreco, subConsumo, subCombKm;
    private TextView abaAbastecimento, abaManutencao, abaOutro;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_gasto);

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

        findViewById(R.id.btnSalvar).setOnClickListener(v -> {
            Toast.makeText(this, "Gasto salvo (banco a implementar)", Toast.LENGTH_SHORT).show();
            // TODO: salvar o gasto no banco e atualizar o custo por km
        });

        recalcular();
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
        double kmRodados = Math.max(0, hodometro - HODOMETRO_ANTERIOR);
        double consumo = litros > 0 ? kmRodados / litros : 0;
        double combKm = consumo > 0 ? preco / consumo : 0;

        tvPreco.setText(money(preco));
        tvConsumo.setText(String.format(BR, "%.0f km/l", consumo));
        tvCombKm.setText(money(combKm));

        subPreco.setText(String.format(BR, "%s ÷ %.0f l", money(valor), litros));
        subConsumo.setText(String.format(BR, "%.0f km desde o último abastecimento ÷ %.0f l", kmRodados, litros));
        subCombKm.setText(String.format(BR, "%s ÷ %.0f km/l", money(preco), consumo));
    }

    private void selecionarAba(TextView selecionada) {
        TextView[] abas = {abaAbastecimento, abaManutencao, abaOutro};
        for (TextView aba : abas) {
            boolean sel = aba == selecionada;
            aba.setBackgroundResource(sel ? R.drawable.bg_tab_selected : R.drawable.bg_chip);
            aba.setTextColor(ContextCompat.getColor(this, sel ? R.color.branco : R.color.preto));
        }
        // TODO: Manutenção e Outro mostram campos diferentes (sem litros/consumo). Refinamento futuro.
    }

    private String money(double v) {
        return String.format(BR, "R$ %,.2f", v);
    }
}