
package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.Pagamento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class PagamentoDAO {

    public boolean salvar(Pagamento pagamento) {

        String sql = """
            INSERT INTO Pagamento (
                venda_id,
                forma_pagamento,
                valor,
                valor_recebido,
                troco,
                parcelas,
                status,
                data_hora
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conexao = ConexaoSQLite.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, pagamento.getVendaId());
            stmt.setString(2, pagamento.getFormaPagamento());
            stmt.setDouble(3, pagamento.getValor());
            stmt.setDouble(4, pagamento.getValorRecebido());
            stmt.setDouble(5, pagamento.getTroco());
            stmt.setInt(6, pagamento.getParcelas());
            stmt.setString(7, pagamento.getStatus());
            stmt.setString(8, pagamento.getDataHora());

            stmt.executeUpdate();

            return true;

        } catch (SQLException e) {
            System.out.println("Erro ao salvar pagamento: " + e.getMessage());
            return false;
        }
    }

    public boolean salvar(Pagamento pagamento, Connection conexao) {

        String sql = """
        
                INSERT INTO Pagamento (
            venda_id,
            forma_pagamento,
            valor,
            valor_recebido,
            troco,
            parcelas,
            status,
            data_hora
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, pagamento.getVendaId());
            stmt.setString(2, pagamento.getFormaPagamento());
            stmt.setDouble(3, pagamento.getValor());
            stmt.setDouble(4, pagamento.getValorRecebido());
            stmt.setDouble(5, pagamento.getTroco());
            stmt.setInt(6, pagamento.getParcelas());
            stmt.setString(7, pagamento.getStatus());
            stmt.setString(8, pagamento.getDataHora());

            stmt.executeUpdate();

            return true;

        } catch (SQLException e) {
            System.out.println("Erro ao salvar pagamento: " + e.getMessage());
            return false;
        }
    }

}
