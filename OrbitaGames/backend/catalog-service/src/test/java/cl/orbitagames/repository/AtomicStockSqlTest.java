package cl.orbitagames.repository;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Comprueba la propiedad SQL esencial: una única unidad no se vende dos veces. */
class AtomicStockSqlTest {

    @Test
    void unaSolaSolicitudPuedeAsegurarLaUltimaUnidad() throws Exception {
        Path temporaryDatabase = Files.createTempFile("orbita-stock-", ".db");
        String url = "jdbc:sqlite:" + temporaryDatabase;

        try {
            try (Connection connection = DriverManager.getConnection(url);
                 Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE products (id INTEGER PRIMARY KEY, available_stock INTEGER NOT NULL, active INTEGER NOT NULL)");
                statement.execute("INSERT INTO products VALUES (1, 1, 1)");
            }

            ExecutorService executor = Executors.newFixedThreadPool(2);
            try {
                Callable<Integer> reserve = () -> {
                    try (Connection connection = DriverManager.getConnection(url);
                         PreparedStatement statement = connection.prepareStatement(
                                 "UPDATE products SET available_stock = available_stock - 1 " +
                                 "WHERE id = 1 AND active = 1 AND available_stock >= 1")) {
                        return statement.executeUpdate();
                    }
                };
                Future<Integer> firstAttempt = executor.submit(reserve);
                Future<Integer> secondAttempt = executor.submit(reserve);
                assertEquals(1, firstAttempt.get(10, TimeUnit.SECONDS) + secondAttempt.get(10, TimeUnit.SECONDS));
            } finally {
                executor.shutdownNow();
            }
        } finally {
            Files.deleteIfExists(temporaryDatabase);
        }
    }
}
