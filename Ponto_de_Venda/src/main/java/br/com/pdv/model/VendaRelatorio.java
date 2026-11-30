package br.com.pdv.model;

import java.time.LocalDateTime;

public record VendaRelatorio(int id, LocalDateTime dataHora, String pagamento,
                             double total, double lucroEstimado) { }
