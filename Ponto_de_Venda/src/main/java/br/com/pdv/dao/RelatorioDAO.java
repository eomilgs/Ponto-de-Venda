package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.ResumoVendas;
import br.com.pdv.model.VendaRelatorio;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;


public class RelatorioDAO {
    private static final DateTimeFormatter DATA_BANCO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public ResumoVendas resumir(LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = """
            SELECT COUNT(*) vendas, COALESCE(SUM(v.total),0) faturamento,
                   COALESCE(SUM(v.desconto),0) descontos, COALESCE(SUM(v.lucro),0) lucro
              FROM (SELECT v.id, v.total, v.desconto,
                           COALESCE((SELECT SUM(i.quantidade * (i.preco_unitario - i.custo_unitario))
                                       FROM ItemVenda i WHERE i.venda_id = v.id),0) lucro
                      FROM Venda v
                     WHERE v.status = 'FINALIZADA' AND v.data_hora >= ? AND v.data_hora < ?) v
            """;
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, inicio.atStartOfDay().format(DATA_BANCO));
            p.setString(2, fim.plusDays(1).atStartOfDay().format(DATA_BANCO));
            try (ResultSet r = p.executeQuery()) {
                r.next(); int qtd = r.getInt("vendas"); double total = r.getDouble("faturamento");
                return new ResumoVendas(inicio, fim, qtd, total, r.getDouble("descontos"),
                        qtd == 0 ? 0 : total / qtd, r.getDouble("lucro"));
            }
        }
    }

    public List<VendaRelatorio> listar(LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = """
            SELECT v.id, v.data_hora, v.forma_pagamento, v.total,
                   COALESCE(SUM(iv.quantidade * (iv.preco_unitario - iv.custo_unitario)),0) lucro
              FROM Venda v LEFT JOIN ItemVenda iv ON iv.venda_id = v.id
             WHERE v.status = 'FINALIZADA' AND v.data_hora >= ? AND v.data_hora < ?
             GROUP BY v.id ORDER BY v.data_hora DESC
            """;
        List<VendaRelatorio> vendas = new ArrayList<>();
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, inicio.atStartOfDay().format(DATA_BANCO));
            p.setString(2, fim.plusDays(1).atStartOfDay().format(DATA_BANCO));
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) vendas.add(new VendaRelatorio(r.getInt("id"),
                        LocalDateTime.parse(r.getString("data_hora"), DATA_BANCO), r.getString("forma_pagamento"),
                        r.getDouble("total"), r.getDouble("lucro")));
            }
        }
        return vendas;
    }
}
