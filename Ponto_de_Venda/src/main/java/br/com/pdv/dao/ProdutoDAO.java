
package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.Produto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class ProdutoDAO {

    public boolean baixarEstoque(int produtoId, int quantidade, Connection conexao) throws SQLException {
        String sql = "UPDATE Produto SET quantidade = quantidade - ? WHERE id = ? AND ativo = 1 AND quantidade >= ?";
        try (PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setInt(1, quantidade);
            stmt.setInt(2, produtoId);
            stmt.setInt(3, quantidade);
            return stmt.executeUpdate() == 1;
        }
    }

    public void cadastrar(Produto produto) throws SQLException {

        String sql = """
                INSERT INTO Produto
                (nome, codigo, preco, quantidade, preco_custo,
                 estoque_minimo, categoria, largura, altura,
                 comprimento, peso, caminho_imagem, ativo)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conexao = ConexaoSQLite.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {

            statement.setString(1, produto.getNome());
            statement.setString(2, produto.getCodigo());
            statement.setDouble(3, produto.getPreco());
            statement.setInt(4, produto.getQuantidade());
            statement.setDouble(5, produto.getPrecoCusto());
            statement.setInt(6, produto.getEstoqueMinimo());
            statement.setString(7, produto.getCategoria());

            if (produto.getLargura() != null) {
                statement.setDouble(8, produto.getLargura());
            } else {
                statement.setNull(8, Types.REAL);
            }

            if (produto.getAltura() != null) {
                statement.setDouble(9, produto.getAltura());
            } else {
                statement.setNull(9, Types.REAL);
            }

            if (produto.getComprimento() != null) {
                statement.setDouble(10, produto.getComprimento());
            } else {
                statement.setNull(10, Types.REAL);
            }

            if (produto.getPeso() != null) {
                statement.setDouble(11, produto.getPeso());
            } else {
                statement.setNull(11, Types.REAL);
            }

            statement.setString(12, produto.getCaminhoImagem());
            statement.setInt(13, produto.isAtivo() ? 1 : 0);

            statement.executeUpdate();
        }


    }
    public List<Produto> listarTodos() throws SQLException {

        List<Produto> produtos = new ArrayList<>();

        String sql = "SELECT * FROM Produto";

        try (Connection conexao = ConexaoSQLite.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql);
             ResultSet resultado = statement.executeQuery()) {

            while (resultado.next()) {

                Produto produto = mapearProduto(resultado);

                produtos.add(produto);
            }
        }

        return produtos;
    }
    public List<Produto> buscarPorNomeOuCodigo(String pesquisa)
            throws SQLException {

        List<Produto> produtos = new ArrayList<>();

        String sql = """
            SELECT * FROM Produto
            WHERE nome LIKE ?
               OR codigo LIKE ?
            """;

        try (Connection conexao = ConexaoSQLite.conectar();
             PreparedStatement statement = conexao.prepareStatement(sql)) {

            String termo = "%" + pesquisa + "%";

            statement.setString(1, termo);
            statement.setString(2, termo);

            try (ResultSet resultado = statement.executeQuery()) {

                while (resultado.next()) {

                    Produto produto = mapearProduto(resultado);

                    produtos.add(produto);
                }
            }
        }

        return produtos;
    }
    private Produto mapearProduto(ResultSet resultado)
            throws SQLException {

        Produto produto = new Produto();

        produto.setId(resultado.getInt("id"));
        produto.setNome(resultado.getString("nome"));
        produto.setCodigo(resultado.getString("codigo"));
        produto.setPreco(resultado.getDouble("preco"));
        produto.setQuantidade(resultado.getInt("quantidade"));
        produto.setPrecoCusto(resultado.getDouble("preco_custo"));
        produto.setEstoqueMinimo(resultado.getInt("estoque_minimo"));
        produto.setCategoria(resultado.getString("categoria"));

        produto.setLargura(getDoubleNullable(resultado, "largura"));
        produto.setAltura(getDoubleNullable(resultado, "altura"));
        produto.setComprimento(getDoubleNullable(resultado, "comprimento"));
        produto.setPeso(getDoubleNullable(resultado, "peso"));
        produto.setCaminhoImagem(resultado.getString("caminho_imagem"));

        produto.setAtivo(resultado.getInt("ativo") == 1);

        return produto;
    }
    private Double getDoubleNullable(ResultSet resultado, String coluna)
            throws SQLException {

        double valor = resultado.getDouble(coluna);

        if (resultado.wasNull()) {
            return null;
        }

        return valor;
    }
    public List<Produto> listarAtivos() throws SQLException {
        return listarPorSql("SELECT * FROM Produto WHERE ativo=1 ORDER BY nome COLLATE NOCASE", null);
    }
    public List<String> listarCategorias() throws SQLException {
        List<String> categorias = new ArrayList<>();
        String sql = "SELECT DISTINCT categoria FROM Produto WHERE categoria IS NOT NULL AND TRIM(categoria)<>'' ORDER BY categoria COLLATE NOCASE";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement s = c.prepareStatement(sql); ResultSet r = s.executeQuery()) {
            while (r.next()) categorias.add(r.getString(1));
        }
        return categorias;
    }
    public List<Produto> pesquisar(String termo, String categoria) throws SQLException {
        String sql = "SELECT * FROM Produto WHERE ativo=1 AND (?='' OR nome LIKE ? OR codigo LIKE ?) AND (?='' OR categoria=?) ORDER BY nome COLLATE NOCASE";
        String q = termo == null ? "" : termo.trim(); String cat = categoria == null ? "" : categoria;
        return listarPorSql(sql, s -> { s.setString(1,q); s.setString(2,"%"+q+"%"); s.setString(3,"%"+q+"%"); s.setString(4,cat); s.setString(5,cat); });
    }
    private List<Produto> listarPorSql(String sql, SqlBinder binder) throws SQLException {
        List<Produto> produtos = new ArrayList<>();
        try (Connection c=ConexaoSQLite.conectar(); PreparedStatement s=c.prepareStatement(sql)) {
            if (binder != null) binder.bind(s);
            try (ResultSet r=s.executeQuery()) { while (r.next()) produtos.add(mapearProduto(r)); }
        }
        return produtos;
    }
    @FunctionalInterface private interface SqlBinder { void bind(PreparedStatement statement) throws SQLException; }
    public void atualizar(Produto produto) throws SQLException {
        String sql = """
                UPDATE Produto SET nome=?, codigo=?, preco=?, quantidade=?, preco_custo=?,
                    estoque_minimo=?, categoria=?, largura=?, altura=?, comprimento=?, peso=?,
                    caminho_imagem=?, ativo=?
                    WHERE id=?
                """;
        try (Connection conexao = ConexaoSQLite.conectar(); PreparedStatement s = conexao.prepareStatement(sql)) {
            s.setString(1, produto.getNome()); s.setString(2, produto.getCodigo());
            s.setDouble(3, produto.getPreco()); s.setInt(4, produto.getQuantidade());
            s.setDouble(5, produto.getPrecoCusto()); s.setInt(6, produto.getEstoqueMinimo());
            s.setString(7, produto.getCategoria());
            setDoubleNullable(s, 8, produto.getLargura()); setDoubleNullable(s, 9, produto.getAltura());
            setDoubleNullable(s, 10, produto.getComprimento());
            setDoubleNullable(s, 11, produto.getPeso());
            s.setString(12, produto.getCaminhoImagem());
            s.setInt(13, produto.isAtivo() ? 1 : 0);
            s.setInt(14, produto.getId());
            s.executeUpdate();
        }
    }
    public void inativar(int id) throws SQLException {
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement s = c.prepareStatement("UPDATE Produto SET ativo=0 WHERE id=?")) {
            s.setInt(1, id); s.executeUpdate();
        }
    }
    private void setDoubleNullable(PreparedStatement s, int indice, Double valor) throws SQLException {
        if (valor == null) s.setNull(indice, Types.REAL); else s.setDouble(indice, valor);
    }

}

