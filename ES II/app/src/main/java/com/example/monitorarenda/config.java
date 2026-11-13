package com.example.monitorarenda;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Veículo e custos da pessoa. Os custos ficam no banco (tabela cost_params).
 * Enquanto a pessoa não informar os dela, valem os valores de exemplo do Figma.
 * Se houver abastecimentos registrados, o consumo e o preço do litro passam a ser os REAIS.
 */
public class config {
    private final Db db;
    private final SharedPreferences sp;

    public config(Context c) {
        Context app = c.getApplicationContext();
        db = new Db(app);
        sp = app.getSharedPreferences("cfg", Context.MODE_PRIVATE);
    }

    public double get(String k, double def) { return db.param(k, def); }

    public void put(String k, double v) { db.setParam(k, v); }

    /** Há custos informados pela pessoa? (false = usando os valores de exemplo) */
    public boolean temCustosProprios() { return db.hasParams(); }

    public String tipoVeiculo() { return db.vehicle().tipo; }

    public void salvarVeiculo(String tipo, String nome) { db.saveVehicle(tipo, nome); }

    public String nome() { return sp.getString("nome", "João Vitor"); }

    public void setNome(String n) { sp.edit().putString("nome", n).apply(); }

    // ---------- consumo e preço do litro: real (abastecimentos) ou informado ----------

    /** Últimos 10 abastecimentos, do mais antigo para o mais novo. */
    private List<Db.Expense> abastecimentos() {
        List<Db.Expense> todos = db.expenses("abastecimento", 0);
        return todos.subList(Math.max(0, todos.size() - 10), todos.size());
    }

    /** Consumo real em km/l (precisa de 2 abastecimentos com hodômetro). 0 = sem dados. */
    public double consumoReal() {
        List<Double> od = new ArrayList<>(), li = new ArrayList<>();
        for (Db.Expense e : abastecimentos()) {
            if (e.odometro > 0 && e.litros > 0) { od.add(e.odometro); li.add(e.litros); }
        }
        return calculo.consumoMedio(paraArray(od), paraArray(li));
    }

    /** Preço médio real do litro. 0 = sem dados. */
    public double precoRealLitro() {
        List<Double> va = new ArrayList<>(), li = new ArrayList<>();
        for (Db.Expense e : abastecimentos()) {
            if (e.litros > 0) { va.add(e.valor); li.add(e.litros); }
        }
        return calculo.precoMedioLitro(paraArray(va), paraArray(li));
    }

    public double consumoUsado() {
        double r = consumoReal();
        return r > 0 ? r : get("kml", 40);
    }

    public double litroUsado() {
        double p = precoRealLitro();
        return p > 0 ? p : get("litro", 6);
    }

    /** true quando o consumo usado no cálculo vem dos abastecimentos (e não do que a pessoa informou). */
    public boolean consumoEhReal() { return consumoReal() > 0; }

    private static double[] paraArray(List<Double> l) {
        double[] a = new double[l.size()];
        for (int i = 0; i < a.length; i++) a[i] = l.get(i);
        return a;
    }

    // ---------- os dois custos ----------

    public double custoKm() {
        return calculo.custoKm(consumoUsado(), litroUsado(), get("mV", 300), get("mK", 3000),
                get("pV", 480), get("pK", 12000), get("kV", 300), get("kK", 15000));
    }

    public double fixosMes() {
        return get("seg", 120) + get("ipva", 30) + get("dep", 150) + get("cel", 60) + get("mei", 80);
    }

    public double horasSemana() { return get("hs", 38); }

    public double custoHora() { return calculo.custoHora(fixosMes(), horasSemana()); }
}