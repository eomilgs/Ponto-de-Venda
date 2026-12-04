package br.com.pdv.model;

import java.time.LocalDate;

public record ResumoVendas(LocalDate inicio, LocalDate fim, int quantidadeVendas,
                           int quantidadeDevolucoes, double faturamentoBruto,
                           double totalDevolvido, double faturamentoLiquido,
                           double descontos, double ticketMedio,
                           double lucroEstimado) { }
