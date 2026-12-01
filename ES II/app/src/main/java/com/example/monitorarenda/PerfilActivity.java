package com.example.monitorarenda;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;

import java.util.Calendar;
import java.util.List;

/** Tela 5.2: perfil. Só mostra o que o app realmente sabe. */
public class PerfilActivity extends AppCompatActivity {

    private Db db;
    private config cfg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_perfil);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        cfg = new config(this);
        db = new Db(this);
        configurarMenu();

        findViewById(R.id.cardComoCalc).setOnClickListener(v -> {
            Db.Shift s = db.openShift();
            if (s == null) s = db.lastShift();
            if (s == null) {
                Toast.makeText(this, "Registre um turno para ver a conta.", Toast.LENGTH_SHORT).show();
            } else {
                startActivity(new Intent(this, ContaActivity.class).putExtra("shift", s.id));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        montar();
    }

    private void montar() {
        String nome = cfg.nome();
        String[] p = nome.trim().split("\\s+");
        String ini = p[0].substring(0, 1);
        if (p.length > 1) ini += p[p.length - 1].substring(0, 1);
        ((TextView) findViewById(R.id.tvAvatarP)).setText(ini.toUpperCase());
        ((TextView) findViewById(R.id.tvNomeP)).setText(p[0]);

        String tipo = cfg.tipoVeiculo();
        String veic = tipo.isEmpty() ? "Moto" : tipo.substring(0, 1).toUpperCase() + tipo.substring(1);
        ((TextView) findViewById(R.id.tvVeiculoP)).setText(veic);

        // Semana: soma dos turnos encerrados desde a segunda-feira
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        List<Db.Shift> turnos = db.closedShiftsSince(c.getTimeInMillis());
        double horas = 0, espera = 0;
        for (Db.Shift s : turnos) {
            calculo.Resumo r = db.resumo(s, cfg);
            horas += r.horas;
            espera += r.esperaH;
        }
        ((TextView) findViewById(R.id.tvSemHoras)).setText(turnos.isEmpty() ? "—" : calculo.hm(horas));
        ((TextView) findViewById(R.id.tvSemEspera)).setText(turnos.isEmpty() ? "—" : calculo.hm(espera));
        ((TextView) findViewById(R.id.tvSemCustoKm)).setText(calculo.money(cfg.custoKm()));

        ((TextView) findViewById(R.id.tvVeiculoCustos)).setText(
                veic + " · " + calculo.money(cfg.custoKm()) + "/km e "
                        + calculo.money(cfg.custoHora()) + "/h"
                        + (cfg.temCustosProprios() ? "" : " (valores de exemplo)"));

        ((TextView) findViewById(R.id.tvNotaPerfil)).setText(db.hasDemo()
                ? "A semana soma turnos encerrados, incluindo dados de demonstração (sintéticos)."
                : "A semana soma os turnos encerrados desde segunda-feira.");
    }

    private void configurarMenu() {
        ((MaterialCardView) findViewById(R.id.navHome)).setCardBackgroundColor(getColor(R.color.mr_divider));
        ((MaterialCardView) findViewById(R.id.navUser)).setCardBackgroundColor(getColor(R.color.mr_lime));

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
        findViewById(R.id.navChart).setOnClickListener(v ->
                startActivity(new Intent(this, PadroesActivity.class)));
    }
}