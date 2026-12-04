package br.com.pdv.model;

public record ResultadoDevolucao(int id, int vendaId, double valorReembolsado,
                                 String formaReembolso) { }
