package br.com.pdv.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public class ConexaoSQLite {

    public static Connection conectar() throws SQLException {
        String caminhoConfigurado = System.getProperty("pdv.database.path");
        Path arquivoBanco = (caminhoConfigurado == null || caminhoConfigurado.isBlank())
                ? Path.of(System.getProperty("user.home"), ".pdv", "pdv.db")
                : Path.of(caminhoConfigurado).toAbsolutePath();
        try {
            Files.createDirectories(arquivoBanco.toAbsolutePath().getParent());
        } catch (java.io.IOException e) {
            throw new SQLException("Não foi possível criar a pasta do banco: " + arquivoBanco, e);
        }
        String url = "jdbc:sqlite:" + arquivoBanco.toAbsolutePath().normalize();
        return DriverManager.getConnection(url);
    }
}
