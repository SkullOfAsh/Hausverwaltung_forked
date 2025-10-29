package swm.reading;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import swm.customer.Customer;
import swm.customer.CustomerDao;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ImportExportReadings {
    private final ReadingDao readingDao;
    private final CustomerDao customerDao;

    public ImportExportReadings(ReadingDao readingDao, CustomerDao customerDao) {
        this.readingDao = readingDao;
        this.customerDao = customerDao;
    }

    /**
     * Imports meter readings from a CSV file.
     * Determines the meter type (e.g. Strom, Wasser, Heizung) from the file name.
     * Avoids duplicate entries based on customer ID, meter ID, and date of reading.
     *
     * @param file   the CSV file to import
     * @param format expected format, currently only "csv" supported
     */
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

                if (!exist) {
                    readingDao.createReading(r, customerDao);
                } else {
                    System.out.println("Reading with id: " + r.getId() + "was skipped");
                }

            }
        } catch (Exception e) {
            throw new RuntimeException("Import failed", e);
        }
    }

    /**
     * Parses a CSV file containing meter readings for a specific type (e.g. Strom, Wasser).
     * Handles meter replacements ("Zählertausch") by updating the meter ID from comments.
     *
     * @param file         the input CSV file
     * @param kindOfMeter  the meter type (HEIZUNG, STROM, WASSER)
     * @return list of Reading objects extracted from the file
     */
    private List<Reading> importMeterCsv(File file, Reading.KindOfMeter kindOfMeter) {
        //create a list to store all readings imported from the CSV file
        List<Reading> readings = new ArrayList<>();
        UUID customerId = null;
        String meterId = null;
        //define the date format pattern used in the CSV (German format: dd.MM.yyyy)
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        // BufferedReader wraps the InputStreamReader for efficient line-by-line reading of the CSV file
        // InputStreamReader converts the byte stream into characters using UTF-8 encoding
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {

            String line;
            boolean dataSection = false;

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.equals(";;")) continue;

                //detect and extract the customer ID from the line starting with "Kunde"
                if (line.startsWith("\"Kunde\"")) {
                    //split the line by semicolons; -1 keeps empty fields instead of discarding them
                    String[] parts = line.split(";");
                    if (parts.length > 1) customerId = UUID.fromString(parts[1].replace("\"", ""));
                    continue;
                }

                //detect and extract the meter ID from the line starting with "Zählernummer"
                if (line.startsWith("\"Zählernummer\"")) {
                    String[] parts = line.split(";");
                    if (parts.length > 1) meterId = parts[1].replace("\"", "");
                    continue;
                }

                //start reading actual meter data after the "Datum" line
                if (line.startsWith("\"Datum\"")) {
                    dataSection = true;
                    continue;
                }
                if (!dataSection) continue;

                String[] parts = line.split(";", -1);
                if (parts.length < 2) continue;

                try {
                    //parse the reading date, meter value, and optional comment from the current CSV line
                    String dateStr = parts[0].replace("\"", "");
                    LocalDate date = LocalDate.parse(dateStr, dateFormatter);
                    double meterCount = Double.parseDouble(parts[1].replace(",", ".").replace("\"", ""));
                    String comment = (parts.length > 2) ? parts[2].replace("\"", "") : "";

                    //Check if a meter replacement comment is present
                    if (comment != null && comment.toLowerCase().contains("zählertausch")) {
                        //Extract the new meter number from the comment
                        String newMeterId = comment.replaceAll(".*neue Nummer\\s*", "").trim();
                        meterId = newMeterId;  //from now on, use this for all following lines
                    }

                    //create a new Reading object and populate its fields
                    Reading r = new Reading();
                    r.setId(UUID.randomUUID());
                    r.setDateOfReading(date);
                    r.setMeterCount(meterCount);
                    r.setMeterId(meterId);
                    r.setComment(comment);
                    r.setSubstitute(comment != null && comment.toLowerCase().contains("zählertausch"));
                    r.setKindOfMeter(kindOfMeter);

                    //link the reading to the corresponding customer if available
                    if (customerId != null) {
                        Customer c = new Customer();
                        c.setId(customerId);
                        r.setCustomer(c);
                    }

                    readings.add(r);
                } catch (Exception ex) {
                    //skip malformed lines and print the reason for debugging
                    System.out.println("Skipping line: " + line + " (" + ex.getMessage() + ")");
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Error reading file", e);
        }

        return readings;
    }


    public String exportReadings(String format) {
        try {
            List<Reading> readings = readingDao.getFilteredReadings(customerDao, null, null, null, null);

            return switch (format.toLowerCase()) {
                case "json" -> exportReadingsJson(readings);
                case "xml" -> exportReadingsXml(readings);
                case "csv" -> exportReadingsCsv(readings);
                default -> throw new IllegalArgumentException("Unknown format: " + format);
            };
        } catch (Exception e) {
            throw new RuntimeException("Error exporting readings", e);
        }
    }

    private String exportReadingsJson(List<Reading> readings) throws IOException {
        List<Map<String, Object>> jsonRows = new ArrayList<>();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (Reading r : readings) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("UUID", r.getId() != null ? r.getId().toString() : "");
            row.put("CustomerId", r.getCustomer() != null ? r.getCustomer().getId().toString() : "");
            row.put("MeterId", r.getMeterId());
            row.put("DateOfReading", r.getDateOfReading() != null ? r.getDateOfReading().format(dateFormatter) : "");
            row.put("MeterCount", r.getMeterCount());
            row.put("Comment", r.getComment());
            row.put("KindOfMeter", r.getKindOfMeter() != null ? r.getKindOfMeter().name() : "");
            jsonRows.add(row);
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonRows);
    }

    private String exportReadingsXml(List<Reading> readings) throws IOException {
        List<Map<String, Object>> xmlRows = new ArrayList<>();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (Reading r : readings) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("UUID", r.getId() != null ? r.getId().toString() : "");
            row.put("CustomerId", r.getCustomer() != null ? r.getCustomer().getId().toString() : "");
            row.put("MeterId", r.getMeterId());
            row.put("DateOfReading", r.getDateOfReading() != null ? r.getDateOfReading().format(dateFormatter) : "");
            row.put("MeterCount", r.getMeterCount());
            row.put("Comment", r.getComment());
            row.put("KindOfMeter", r.getKindOfMeter() != null ? r.getKindOfMeter().name() : "");
            xmlRows.add(row);
        }

        XmlMapper mapper = new XmlMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return mapper.writer().withRootName("readings").with(SerializationFeature.INDENT_OUTPUT).writeValueAsString(xmlRows);
    }

    private String exportReadingsCsv(List<Reading> readings) throws IOException {
        CsvMapper mapper = new CsvMapper();
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        mapper.registerModule(javaTimeModule);

        CsvSchema schema = CsvSchema.builder()
                .addColumn("UUID")
                .addColumn("CustomerId")
                .addColumn("MeterId")
                .addColumn("DateOfReading")
                .addColumn("MeterCount")
                .addColumn("Comment")
                .addColumn("KindOfMeter")
                .setUseHeader(true)
                .setColumnSeparator(',')
                .build();

        List<Map<String, String>> rows = new ArrayList<>();
        if (readings.isEmpty()) {
            rows.add(new LinkedHashMap<>()); // Dummy-Zeile für Header
        }

        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (Reading r : readings) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("UUID", r.getId() != null ? r.getId().toString() : "");
            row.put("CustomerId", r.getCustomer() != null ? r.getCustomer().getId().toString() : "");
            row.put("MeterId", r.getMeterId());
            row.put("DateOfReading", r.getDateOfReading() != null ? r.getDateOfReading().format(df) : "");
            row.put("MeterCount", String.valueOf(r.getMeterCount()));
            row.put("Comment", r.getComment() != null ? r.getComment() : "");
            row.put("KindOfMeter", r.getKindOfMeter() != null ? r.getKindOfMeter().name() : "");
            rows.add(row);
        }

        return "\uFEFF" + mapper.writer(schema).writeValueAsString(rows);
    }
}
