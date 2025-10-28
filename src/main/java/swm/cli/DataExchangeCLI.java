package swm.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import swm.customer.CustomerDao;
import swm.customer.ImportExportCustomer;
import swm.database.DatabaseConnection;
import swm.database.IDatabaseConnection;
import swm.reading.ImportExportReadings;
import swm.reading.ReadingDao;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;
import java.util.concurrent.Callable;

@Command(
        name = "data-exchange",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "Importiert und exportiert Kunden- und Zählerdaten (CSV, JSON, XML)."
)
public class DataExchangeCLI implements Callable<Integer> {

    // CLI-Parameter
    @Option(names = {"-m", "--mode"}, description = "Modus: import oder export", required = true)
    private String mode;

    @Option(names = {"-d", "--data"}, description = "Datenart: customers oder readings", required = true)
    private String data;

    @Option(names = {"-p", "--path"}, description = "Pfad zur Datei", required = true)
    private String path;

    @Option(names = {"-f", "--format"}, description = "Dateiformat: csv, json oder xml", required = true)
    private String format;

    private static IDatabaseConnection dbConnection;
    private static CustomerDao customerDao;
    private static ReadingDao readingDao;

    public static void startCli(IDatabaseConnection connectionProvider) {
        try {
            dbConnection = connectionProvider;
            Connection connection = dbConnection.getConnection();

            customerDao = new CustomerDao(connection);
            readingDao = new ReadingDao(connection);

            System.out.println("🟢 DataExchangeCLI gestartet. Tippe 'help' oder 'exit'.");

            Scanner scanner = new Scanner(System.in);
            CommandLine cmd = new CommandLine(new DataExchangeCLI());

            while (true) {
                System.out.print("> ");
                String input = scanner.nextLine().trim();

                if (input.isEmpty()) continue;
                if (input.equalsIgnoreCase("exit")) {
                    System.out.println("👋 CLI beendet.");
                    break;
                }
                if (input.equalsIgnoreCase("help") ||
                        input.equalsIgnoreCase("-h") ||
                        input.equalsIgnoreCase("--help")) {
                    cmd.usage(System.out);
                    continue;
                }

                String[] args = input.split("\\s+");
                try {
                    cmd.execute(args);
                } catch (Exception e) {
                    System.err.println("❌ Fehler: " + e.getMessage());
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ Fehler beim Zugriff auf Datenbank: " + e.getMessage());
        }
    }


    @Override
    public Integer call() {
        try {
            switch (mode.toLowerCase()) {
                case "import" -> importData();
                case "export" -> exportData();
                default -> {
                    System.err.println("❌ Ungültiger Modus: " + mode);
                    return 1;
                }
            }
            System.out.println("✅ Vorgang abgeschlossen.");
            return 0;
        } catch (Exception e) {
            System.err.println("❌ Fehler: " + e.getMessage());
            e.printStackTrace();
            return 1;
        }
    }


    private void importData() {
        File file = new File(path);
        if (!file.exists())
            throw new RuntimeException("Datei nicht gefunden: " + path);

        switch (data.toLowerCase()) {
            case "customers" -> {
                System.out.printf("➡️ Importiere Kunden aus %s (%s)%n", path, format);
                new ImportExportCustomer(customerDao).importCustomers(file, format);
            }
            case "readings" -> {
                System.out.printf("➡️ Importiere Zählerstände aus %s (%s)%n", path, format);
                new ImportExportReadings(readingDao, customerDao).importReadings(file, format);
            }
            default -> throw new RuntimeException("Unbekannte Datenart: " + data);
        }
    }

    private void exportData() throws Exception {
        File file = new File(path);

        switch (data.toLowerCase()) {
            case "customers" -> {
                System.out.printf("⬅️ Exportiere Kunden nach %s (%s)%n", path, format);
                String out = new ImportExportCustomer(customerDao).exportCustomers(format);
                writeFile(out, file);
            }
            case "readings" -> {
                System.out.printf("⬅️ Exportiere Kunden nach %s (%s)%n", path, format);
                String out = new ImportExportReadings(readingDao, customerDao).exportReadings(format);
                writeFile(out, file);
            }
            default -> throw new RuntimeException("Unbekannte Datenart: " + data);
        }
    }

    private void writeFile(String content, File file) throws Exception {
        try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
            writer.write(content);
        }
        System.out.println("💾 Datei gespeichert: " + file.getAbsolutePath());
    }

    public static void main(String[] args) {
        try {
            IDatabaseConnection dbConnection = new DatabaseConnection();
            dbConnection.openConnection("src/main/resources/db.properties");

            DataExchangeCLI.startCli(dbConnection);

        } catch (Exception e) {
            System.err.println("❌ Fehler beim Starten der CLI: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
