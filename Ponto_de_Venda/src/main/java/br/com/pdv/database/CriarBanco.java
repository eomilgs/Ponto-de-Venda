
package br.com.pdv.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class CriarBanco {

    public static void criarTabelas() {

        String sql = """
        CREATE TABLE IF NOT EXISTS Produto (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            nome TEXT NOT NULL,
            codigo TEXT NOT NULL UNIQUE,
            preco REAL NOT NULL,
            quantidade INTEGER NOT NULL DEFAULT 0,
            preco_custo REAL NOT NULL,
            estoque_minimo INTEGER NOT NULL DEFAULT 0,
            categoria TEXT,
            largura REAL,
            altura REAL,
            comprimento REAL,
            peso REAL,
            ativo INTEGER NOT NULL DEFAULT 1
        );
        """;

        String vendasSql = """
        CREATE TABLE IF NOT EXISTS Caixa (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            aberto_em TEXT NOT NULL,
            fechado_em TEXT,
            saldo_inicial REAL NOT NULL DEFAULT 0,
            saldo_final REAL,
            observacao TEXT
        );
        CREATE TABLE IF NOT EXISTS Venda (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            caixa_id INTEGER REFERENCES Caixa(id),
            data_hora TEXT NOT NULL,
            subtotal REAL NOT NULL,
            desconto REAL NOT NULL DEFAULT 0,
            total REAL NOT NULL,
            forma_pagamento TEXT NOT NULL,
            status TEXT NOT NULL DEFAULT 'FINALIZADA'
        );
        CREATE TABLE IF NOT EXISTS ItemVenda (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            venda_id INTEGER NOT NULL REFERENCES Venda(id),
            produto_id INTEGER REFERENCES Produto(id),
            nome_produto TEXT NOT NULL,
            quantidade INTEGER NOT NULL,
            preco_unitario REAL NOT NULL,
            custo_unitario REAL NOT NULL DEFAULT 0
        );
        CREATE INDEX IF NOT EXISTS idx_venda_data_status ON Venda(data_hora, status);
        CREATE INDEX IF NOT EXISTS idx_venda_caixa ON Venda(caixa_id);
        CREATE INDEX IF NOT EXISTS idx_item_venda ON ItemVenda(venda_id);
        """;


        try (Connection conexao = ConexaoSQLite.conectar();
             Statement statement = conexao.createStatement()) {

            statement.execute(sql);

            System.out.println("Tabela Produto criada com sucesso!");

        } catch (SQLException e) {
            System.out.println("Erro ao criar tabela: " + e.getMessage());
        }
    }
}
