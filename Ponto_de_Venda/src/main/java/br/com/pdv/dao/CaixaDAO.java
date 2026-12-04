package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.Caixa;
import br.com.pdv.model.ResumoCaixa;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public class CaixaDAO {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Caixa caixaAberto() throws SQLException {
        String sql = "SELECT id, aberto_em, saldo_inicial FROM Caixa WHERE fechado_em IS NULL ORDER BY id DESC LIMIT 1";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            return r.next() ? new Caixa(r.getInt("id"), r.getString("aberto_em"), r.getDouble("saldo_inicial")) : null;
        }
    }

    public boolean abrir(double saldoInicial) throws SQLException {
        String sql = "INSERT INTO Caixa (aberto_em, saldo_inicial) SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM Caixa WHERE fechado_em IS NULL)";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, LocalDateTime.now().format(DATA));
            p.setDouble(2, saldoInicial);
            return p.executeUpdate() == 1;
        }
    }

    public boolean movimentar(int caixaId, String tipo, double valor, String motivo) throws SQLException {
        String sql = "INSERT INTO MovimentacaoCaixa (caixa_id, tipo, valor, motivo, data_hora) SELECT ?, ?, ?, ?, ? WHERE EXISTS (SELECT 1 FROM Caixa WHERE id=? AND fechado_em IS NULL)";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, caixaId); p.setString(2, tipo); p.setDouble(3, valor); p.setString(4, motivo);
            p.setString(5, LocalDateTime.now().format(DATA)); p.setInt(6, caixaId);
            return p.executeUpdate() == 1;
        }
    }

    public ResumoCaixa resumir(int caixaId, double saldoInicial) throws SQLException {
        Map<String, Double> porForma = new LinkedHashMap<>();
        String pagamentos = "SELECT p.forma_pagamento, COALESCE(SUM(p.valor),0) total FROM Pagamento p JOIN Venda v ON v.id=p.venda_id WHERE v.caixa_id=? AND v.status='FINALIZADA' GROUP BY p.forma_pagamento";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(pagamentos)) {
            p.setInt(1, caixaId);
            try (ResultSet r = p.executeQuery()) { while (r.next()) porForma.put(r.getString(1), r.getDouble(2)); }
        }
        String reembolsos = "SELECT d.forma_reembolso, COALESCE(SUM(d.valor_reembolsado),0) total FROM Devolucao d WHERE d.caixa_id=? GROUP BY d.forma_reembolso";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(reembolsos)) {
            p.setInt(1, caixaId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) porForma.merge(r.getString(1), -r.getDouble(2), Double::sum);
            }
        }
        double entradas = somarMovimentos(caixaId, "ENTRADA");
        double retiradas = somarMovimentos(caixaId, "RETIRADA");
        double esperado = saldoInicial + porForma.getOrDefault("DINHEIRO", 0.0) + entradas - retiradas;
        return new ResumoCaixa(Map.copyOf(porForma), entradas, retiradas, esperado);
    }

    private double somarMovimentos(int caixaId, String tipo) throws SQLException {
        String sql = "SELECT COALESCE(SUM(valor),0) FROM MovimentacaoCaixa WHERE caixa_id=? AND tipo=?";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, caixaId); p.setString(2, tipo);
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getDouble(1) : 0; }
        }
    }

    public boolean fechar(int caixaId, double valorContado, String observacao) throws SQLException {
        String sql = "UPDATE Caixa SET fechado_em=?, saldo_final=?, observacao=? WHERE id=? AND fechado_em IS NULL";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, LocalDateTime.now().format(DATA)); p.setDouble(2, valorContado);
            p.setString(3, observacao); p.setInt(4, caixaId);
            return p.executeUpdate() == 1;
        }
    }
}
