
package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.Venda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VendaDAO {

    public int salvar(Venda venda) {

        String sql = """
            INSERT INTO Venda (
                caixa_id,
                data_hora,
                subtotal,
                desconto,
                total,
                forma_pagamento,
                status
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conexao = ConexaoSQLite.conectar();
             PreparedStatement stmt = conexao.prepareStatement(
                     sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            if (venda.getCaixaId() == null) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, venda.getCaixaId());
            }

            stmt.setString(2, venda.getDataHora());
            stmt.setDouble(3, venda.getSubtotal());
            stmt.setDouble(4, venda.getDesconto());
            stmt.setDouble(5, venda.getTotal());
            stmt.setString(6, venda.getFormaPagamento());
            stmt.setString(7, venda.getStatus());

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro ao salvar venda: " + e.getMessage());
        }

        return -1;
    }

    public int salvar(Venda venda, Connection conexao) {

        String sql = """
        INSERT INTO Venda (
            caixa_id,
            data_hora,
            subtotal,
            desconto,
            total,
            forma_pagamento,
            status
        ) VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conexao.prepareStatement(
                sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            if (venda.getCaixaId() == null) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, venda.getCaixaId());
            }

            stmt.setString(2, venda.getDataHora());
            stmt.setDouble(3, venda.getSubtotal());
            stmt.setDouble(4, venda.getDesconto());
            stmt.setDouble(5, venda.getTotal());
            stmt.setString(6, venda.getFormaPagamento());
            stmt.setString(7, venda.getStatus());

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro ao salvar venda: " + e.getMessage());
        }

        return -1;
    }

}
