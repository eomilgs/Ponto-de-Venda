package br.com.pdv.model;

import java.time.LocalDate;

public record ResumoVendas(LocalDate inicio, LocalDate fim, int quantidadeVendas,
                           double faturamento, double descontos, double ticketMedio,
                           double lucroEstimado) { }
