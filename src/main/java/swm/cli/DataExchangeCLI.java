package swm.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.Scanner;
import java.util.concurrent.Callable;

@Command(name = "data-exchange", mixinStandardHelpOptions = true, version = "1.0",
        description = "Exportiert und Importiert Kunden- und Belegdaten (JSON,XML,CSV)")
public class DataExchangeCLI implements Callable<Integer> {
    public static void main(String[] args) {
        final Scanner sc = new Scanner(System.in);
        final String input = sc.nextLine();
        System.out.println("Data-Exchange wurde gestartet. 'exit' zum Beenden.");

        while (true) {
            if (input.trim().equalsIgnoreCase("help") || input.trim().equalsIgnoreCase("-h") ||
                    input.trim().equalsIgnoreCase("--help")) {
                new CommandLine(new DataExchangeCLI()).usage(System.out);

                continue;
            }

            if (input.trim().equalsIgnoreCase("exit")) {
                System.out.println("Programm beendet");
                break;
            }

            final String[] commandArgs = input.split("\\s+");

            final int exitCode;

            if (args.length != 0) {
                exitCode = new CommandLine(new DataExchangeCLI()).execute(args);
            } else  {
                exitCode = new CommandLine(new DataExchangeCLI()).execute(commandArgs);
            }

            if (exitCode == 0) {
                System.exit(exitCode);
            }
        }
    }

    @Option(names = {"-d", "--data"}, description = "Data: customers, readings", help = true)
    private String data;

    @Option(names = {"-p", "--path"}, description = "Path: Filepath", required = true)
    private String path;

    @Option(names = {"-f", "--format"}, description = "Format: xml, csv, json", required = true)
    private String format;

    @Option(names = {"-m", "--mode"}, description = "Mode: import, export", required = true)
    private String mode;

    @Option(names = {"-q", "--quit"}, description = "Close the Application")
    boolean optQuit = false;

    @Override
    public Integer call() throws Exception {
        switch (mode) {
            case "import":
                System.out.printf("Import: %s als %s%n", path, format);
                break;
            case "export":
                System.out.printf("Export: %s als %s%n", path, format);
                break;
            default:
                System.out.printf("Mode " + mode + " is not a valid mode");
                break;
        }
        System.out.println("Data-Exchange successfully!");
        return 0;
    }

    private void importData() {

    }
    private void exportData() {

    }
}
