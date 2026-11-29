package com.example.monitorarenda;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Locale;

public class RegistrarCorridaActivity extends AppCompatActivity {

    private config cfg; // veículo e custos (banco)
    private Db db;      // turnos e corridas (banco)
    private double custoKm;
    private double custoHora;

    private EditText edValor, edKm, edMin;
    private TextView tvSobra, tvConta, lblResultado;
    private LinearLayout cardResultado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_corrida);

        cfg = new config(this);
        db = new Db(this);
        custoKm = cfg.custoKm();
        custoHora = cfg.custoHora();

        edValor = findViewById(R.id.edValor);
        edKm = findViewById(R.id.edKm);
        edMin = findViewById(R.id.edMin);
        tvSobra = findViewById(R.id.tvSobra);
        tvConta = findViewById(R.id.tvConta);
        lblResultado = findViewById(R.id.lblResultado);
        cardResultado = findViewById(R.id.cardResultado);

        findViewById(R.id.btnFechar).setOnClickListener(v -> finish());
        findViewById(R.id.chipAbastecimento).setOnClickListener(v ->
                startActivity(new Intent(this, RegistrarGastoActivity.class)));

        // Recalcula a previa a cada letra digitada
        TextWatcher recalc = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { recalcular(); }
            public void afterTextChanged(Editable s) {}
        };
        edValor.addTextChangedListener(recalc);
        edKm.addTextChangedListener(recalc);
        edMin.addTextChangedListener(recalc);

        findViewById(R.id.btnSalvar).setOnClickListener(v -> salvar());

        findViewById(R.id.btnVoz).setOnClickListener(v ->
                Toast.makeText(this, "Registro por voz (tela 3.2, a implementar)", Toast.LENGTH_SHORT).show());

        recalcular();
    }

    /** Grava a corrida no turno aberto e volta pra Home. */
    private void salvar() {
        double valor = ler(edValor);
        double km = ler(edKm);
        double min = ler(edMin);

        if (valor <= 0) {
            Toast.makeText(this, "Informe o valor recebido na corrida.", Toast.LENGTH_SHORT).show();
            return;
        }

        Db.Shift aberto = db.openShift();
        if (aberto == null) {
            Toast.makeText(this, "Inicie um turno na tela inicial antes de registrar.", Toast.LENGTH_LONG).show();
            return;
        }

        db.addRide(aberto.id, valor, km, min);
        Toast.makeText(this, "Corrida salva.", Toast.LENGTH_SHORT).show();
        finish();  // a Home recalcula sozinha no onResume
    }

    private double ler(EditText e) {
        String s = e.getText().toString().trim().replace(",", ".");
        if (s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (Exception ex) { return 0; }
    }

    private void recalcular() {
        double valor = ler(edValor);
        double km = ler(edKm);
        double min = ler(edMin);

        double custo = km * custoKm + (min / 60.0) * custoHora;
        double sobra = valor - custo;

        tvSobra.setText(money(sobra));
        tvConta.setText(String.format(Locale.forLanguageTag("pt-BR"),
                "Custo: %.1f km × R$ %.2f + %d min × R$ %.2f/h = %s",
                km, custoKm, (int) min, custoHora, money(custo)));

        boolean abaixoDoCusto = sobra < 0;
        if (abaixoDoCusto) {
            cardResultado.setBackgroundResource(R.drawable.bg_card_coral);
            lblResultado.setText("ESTA CORRIDA NÃO PAGA O CUSTO");
            int branco = ContextCompat.getColor(this, R.color.branco);
            lblResultado.setTextColor(branco);
            tvSobra.setTextColor(branco);
            tvConta.setTextColor(branco);
        } else {
            cardResultado.setBackgroundResource(R.drawable.bg_card_light);
            lblResultado.setText("SOBRA DESTA CORRIDA");
            lblResultado.setTextColor(ContextCompat.getColor(this, R.color.texto_2));
            tvSobra.setTextColor(ContextCompat.getColor(this, R.color.preto));
            tvConta.setTextColor(ContextCompat.getColor(this, R.color.texto_2));
        }
    }

    private String money(double v) {
        String sinal = v < 0 ? "−" : "";
        return sinal + String.format(Locale.forLanguageTag("pt-BR"), "R$ %,.2f", Math.abs(v));
    }
}