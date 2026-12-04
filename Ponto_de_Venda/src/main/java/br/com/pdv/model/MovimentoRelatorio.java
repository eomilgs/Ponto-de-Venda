package br.com.pdv.model;

import java.time.LocalDateTime;

public record MovimentoRelatorio(String tipo, int id, LocalDateTime dataHora,
                                 String pagamento, String motivo, String itens, double valorImpacto,
                                 double lucroImpacto) { }
