package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.MovimentoRelatorio;
import br.com.pdv.model.ResumoVendas;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;

public class RelatorioDAO {
    private static final DateTimeFormatter DATA_BANCO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String ctes() {
        return """
            WITH vendas AS (
                SELECT v.id, v.data_hora, v.forma_pagamento, v.total, v.desconto,
                       COALESCE((SELECT group_concat(i.nome_produto || ' x' || i.quantidade, ', ')
                                   FROM ItemVenda i WHERE i.venda_id=v.id),'') itens,
                       v.total - COALESCE((SELECT SUM(i.quantidade * i.custo_unitario)
                                             FROM ItemVenda i WHERE i.venda_id=v.id),0) lucro
                  FROM Venda v
                 WHERE v.status='FINALIZADA' AND v.data_hora>=? AND v.data_hora<?
            ), devolucoes AS (
                SELECT d.id, d.data_hora, d.forma_reembolso, d.motivo, d.valor_reembolsado,
                       COALESCE(group_concat(di.nome_produto || ' x' || di.quantidade, ', '),'') itens,
                       COALESCE(SUM(di.quantidade * COALESCE(iv.custo_unitario,0)),0)-d.valor_reembolsado lucro
                  FROM Devolucao d
                  LEFT JOIN ItemDevolucao di ON di.devolucao_id=d.id
                  LEFT JOIN ItemVenda iv ON iv.id=di.item_venda_id
                 WHERE d.data_hora>=? AND d.data_hora<?
                 GROUP BY d.id
            )
            """;
    }

    public ResumoVendas resumir(LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = ctes() + """
            SELECT (SELECT COUNT(*) FROM vendas) quantidade_vendas,
                   (SELECT COUNT(*) FROM devolucoes) quantidade_devolucoes,
                   (SELECT COALESCE(SUM(total),0) FROM vendas) faturamento_bruto,
                   (SELECT COALESCE(SUM(valor_reembolsado),0) FROM devolucoes) total_devolvido,
                   (SELECT COALESCE(SUM(desconto),0) FROM vendas) descontos,
                   (SELECT COALESCE(SUM(lucro),0) FROM vendas) lucro_vendas,
                   (SELECT COALESCE(SUM(lucro),0) FROM devolucoes) impacto_devolucoes
            """;
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            aplicarPeriodo(p, inicio, fim);
            try (ResultSet r = p.executeQuery()) {
                r.next();
                int qtdVendas = r.getInt("quantidade_vendas");
                int qtdDevolucoes = r.getInt("quantidade_devolucoes");
                double bruto = r.getDouble("faturamento_bruto");
                double devolvido = r.getDouble("total_devolvido");
                double liquido = bruto - devolvido;
                double lucro = r.getDouble("lucro_vendas") + r.getDouble("impacto_devolucoes");
                return new ResumoVendas(inicio, fim, qtdVendas, qtdDevolucoes, bruto,
                        devolvido, liquido, r.getDouble("descontos"),
                        qtdVendas == 0 ? 0 : bruto / qtdVendas, lucro);
            }
        }
    }

    public List<MovimentoRelatorio> listar(LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = ctes() + """
            SELECT tipo, id, data_hora, pagamento, motivo, itens, valor_impacto, lucro_impacto
              FROM (
                    SELECT 'VENDA' tipo, id, data_hora, forma_pagamento pagamento, '' motivo, itens,
                           total valor_impacto, lucro lucro_impacto FROM vendas
                    UNION ALL
                    SELECT 'DEVOLUCAO' tipo, id, data_hora, forma_reembolso pagamento, motivo, itens,
                           -valor_reembolsado valor_impacto, lucro lucro_impacto FROM devolucoes
              ) movimentos
             ORDER BY data_hora DESC, tipo, id DESC
            """;
        List<MovimentoRelatorio> movimentos = new ArrayList<>();
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            aplicarPeriodo(p, inicio, fim);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) movimentos.add(new MovimentoRelatorio(r.getString("tipo"), r.getInt("id"),
                        LocalDateTime.parse(r.getString("data_hora"), DATA_BANCO), r.getString("pagamento"), r.getString("motivo"), r.getString("itens"),
                        r.getDouble("valor_impacto"), r.getDouble("lucro_impacto")));
            }
        }
        return movimentos;
    }

    private void aplicarPeriodo(PreparedStatement p, LocalDate inicio, LocalDate fim) throws SQLException {
        String de = inicio.atStartOfDay().format(DATA_BANCO);
        String ate = fim.plusDays(1).atStartOfDay().format(DATA_BANCO);
        p.setString(1, de); p.setString(2, ate); p.setString(3, de); p.setString(4, ate);
    }
}
