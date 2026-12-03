package br.com.pdv.model;

import java.util.Map;

public record ResumoCaixa(Map<String, Double> vendasPorForma,
                          double entradas, double retiradas,
                          double dinheiroEsperado) { }
