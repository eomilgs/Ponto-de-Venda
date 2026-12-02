
package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.ItemVenda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ItemVendaDAO {

    public boolean salvar(ItemVenda item) {

        String sql = """
            INSERT INTO ItemVenda (
                venda_id,
                produto_id,
                nome_produto,
                quantidade,
                preco_unitario,
                custo_unitario
            ) VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (Connection conexao = ConexaoSQLite.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, item.getVendaId());

            if (item.getProdutoId() == null) {
                stmt.setNull(2, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(2, item.getProdutoId());
            }

            stmt.setString(3, item.getNomeProduto());
            stmt.setInt(4, item.getQuantidade());
            stmt.setDouble(5, item.getPrecoUnitario());
            stmt.setDouble(6, item.getCustoUnitario());

            stmt.executeUpdate();

            return true;

        } catch (SQLException e) {
            System.out.println("Erro ao salvar item da venda: " + e.getMessage());
            return false;
        }
    }

    public boolean salvar(ItemVenda item, Connection conexao) {

        String sql = """
        INSERT INTO ItemVenda (
            venda_id,
            produto_id,
            nome_produto,
            quantidade,
            preco_unitario,
            custo_unitario
        ) VALUES (?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, item.getVendaId());

            if (item.getProdutoId() == null) {
                stmt.setNull(2, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(2, item.getProdutoId());
            }

            stmt.setString(3, item.getNomeProduto());
            stmt.setInt(4, item.getQuantidade());
            stmt.setDouble(5, item.getPrecoUnitario());
            stmt.setDouble(6, item.getCustoUnitario());

            stmt.executeUpdate();

            return true;

        } catch (SQLException e) {
            System.out.println("Erro ao salvar item da venda: " + e.getMessage());
            return false;
        }
    }

}
