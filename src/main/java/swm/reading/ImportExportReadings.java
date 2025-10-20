package swm.reading;

import swm.customer.Customer;
import swm.customer.CustomerDao;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ImportExportReadings {
    private final ReadingDao readingDao;
    private final CustomerDao customerDao;

    public ImportExportReadings(ReadingDao readingDao, CustomerDao customerDao) {
        this.readingDao = readingDao;
        this.customerDao = customerDao;
    }

    public void importReadings(File file, String format) {
        try {
            List<Reading> readings;

            if ("csv".equalsIgnoreCase(format)) {
                String filename = file.getName().toLowerCase();
                if (filename.contains("heizung")) {
                    readings = importMeterCsv(file, Reading.KindOfMeter.HEIZUNG);
                } else if (filename.contains("strom")) {
                    readings = importMeterCsv(file, Reading.KindOfMeter.STROM);
                } else if (filename.contains("wasser")) {
                    readings = importMeterCsv(file, Reading.KindOfMeter.WASSER);
                } else {
                    throw new IllegalArgumentException("Unknown meter type in file name: " + filename);
                }
            } else {
                throw new IllegalArgumentException("Unknown format: " + format);
            }

            List<Reading> existingReadings = readingDao.readAllReadings(customerDao);

            for (Reading r : readings) {
                boolean exist = false;

                //check for existing IDs
                for (Reading er : existingReadings) {
                    if (er.getCustomer() != null && r.getCustomer() != null) {
                        if (er.getCustomer().getId().equals(r.getCustomer().getId()) &&
                                er.getMeterId().equals(r.getMeterId()) &&
                                er.getDateOfReading().equals(r.getDateOfReading())) {
                            exist = true;
                            break;
                        }
                    }
                }

                if(!exist){
                    readingDao.createReading(r, customerDao);
                }else {
                    System.out.println("Reading with id: " + r.getId() + "was skipped");
                }

            }
        } catch (Exception e) {
            throw new RuntimeException("Import failed", e);
        }
    }

    private List<Reading> importMeterCsv(File file, Reading.KindOfMeter kindOfMeter) {
        List<Reading> readings = new ArrayList<>();
        UUID customerId = null;
        String meterId = null;
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {

            String line;
            boolean dataSection = false;

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.equals(";;")) continue;

                if (line.startsWith("\"Kunde\"")) {
                    String[] parts = line.split(";");
                    if (parts.length > 1) customerId = UUID.fromString(parts[1].replace("\"", ""));
                    continue;
                }

                if (line.startsWith("\"Zählernummer\"")) {
                    String[] parts = line.split(";");
                    if (parts.length > 1) meterId = parts[1].replace("\"", "");
                    continue;
                }

                if (line.startsWith("\"Datum\"")) {
                    dataSection = true;
                    continue;
                }
                if (!dataSection) continue;

                String[] parts = line.split(";", -1);
                if (parts.length < 2) continue;

                try {
                    String dateStr = parts[0].replace("\"", "");
                    LocalDate date = LocalDate.parse(dateStr, dateFormatter);
                    double meterCount = Double.parseDouble(parts[1].replace(",", ".").replace("\"", ""));
                    String comment = (parts.length > 2) ? parts[2].replace("\"", "") : "";

                    // Prüfen, ob ein Zählerwechsel-Kommentar vorhanden ist
                    if (comment != null && comment.toLowerCase().contains("zählertausch")) {
                        // Neue Zählernummer aus Kommentar extrahieren
                        String newMeterId = comment.replaceAll(".*neue Nummer\\s*", "").trim();
                        meterId = newMeterId;  // ab jetzt für alle nachfolgenden Zeilen
                    }

                    Reading r = new Reading();
                    r.setId(UUID.randomUUID());
                    r.setDateOfReading(date);
                    r.setMeterCount(meterCount);
                    r.setMeterId(meterId);
                    r.setComment(comment);
                    r.setSubstitute(comment != null && comment.toLowerCase().contains("zählertausch"));
                    r.setKindOfMeter(kindOfMeter);

                    if (customerId != null) {
                        Customer c = new Customer();
                        c.setId(customerId);
                        r.setCustomer(c);
                    }

                    readings.add(r);
                } catch (Exception ex) {
                    System.out.println("Skipping line: " + line + " (" + ex.getMessage() + ")");
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Error reading file", e);
        }

        return readings;
    }


//    public String exportReadings(String format) {
//        try {
//            switch (format.toLowerCase()) {
//                case "json": return exportReadingsJson();
//                case "xml": return exportReadingsXml();
//                case "csv": return exportReadingsCsv();
//                default: throw new IllegalArgumentException("Unknown format: " + format);
//            }
//        } catch (Exception e) {
//            throw new RuntimeException("Error exporting readings: " + e);
//        }
//    }
//
//    private String exportReadingsJson() {
//        throw new UnsupportedOperationException("Not yet implemented");
//    }
//
//    private String exportReadingsXml() {
//        throw new UnsupportedOperationException("Not yet implemented");
//    }
//
//    private String exportReadingsCsv() {
//        throw new UnsupportedOperationException("Not yet implemented");
//    }
}
