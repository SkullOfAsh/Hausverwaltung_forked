package swm.customer;

import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ImportExportCustomer {
    private final CustomerDao customerDao;

    public ImportExportCustomer(CustomerDao customerDao){
        this.customerDao = customerDao;
    }


    /**
     * Imports customer data from a file in the specified format.
     * Currently, supports CSV import and prevents duplicate entries based on UUID.
     *
     * @param file   the input file to import
     * @param format the format of the file (e.g. "csv")
     */
    public void importCustomers(File file, String format) {
        try {
            List<Customer> customers;

            //choose the import method based on file format
            switch (format.toLowerCase()) {
//                case "json":
//                    customers = importJson(file);
//                    break;
//                case "xml":
//                    customers = importXml(file);
//                    break;
                case "csv":
                    customers = importCsv(file);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown format: " + format);
            }

            //load all existing customers from the database for duplicate check
            List<Customer> existingCustomers = customerDao.readAllCustomers();

            //check for existing customer with the same UUID
            for (Customer c : customers) {
                if (c.getId() == null) {
                    c.setId(UUID.randomUUID());
                }

                boolean exist = false;

                //check for existing IDs
                for (Customer ec : existingCustomers){
                    if (ec.getId().equals(c.getId())){
                        exist = true;
                        break;
                    }
                }

                if (!exist){
                    customerDao.createCustomer(c);
                }else {
                    System.out.println("Customer with id: " + c.getId() + " was skipped");
                }

            }

        } catch (Exception e) {
            throw new RuntimeException("Import failed", e);
        }
    }

//    private List<Customer> importJson(File file) throws IOException {
//        ObjectMapper mapper = new ObjectMapper();
//        mapper.registerModule(new JavaTimeModule());
//        //change dates to readable Strings
//        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
//        return mapper.readValue(file, new TypeReference<List<Customer>>() {});
//    }
//
//    private List<Customer> importXml(File file) throws IOException {
//        XmlMapper xmlMapper = new XmlMapper();
//        xmlMapper.registerModule(new JavaTimeModule());
//        xmlMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
//        return xmlMapper.readValue(file, new TypeReference<List<Customer>>() {});
//    }

    /**
     * Imports customers from a CSV file with German date format (dd.MM.yyyy).
     * Handles gender conversion ("Herr", "Frau", "Divers") and ensures UTF-8 compatibility.
     *
     * @param file the input CSV file
     * @return list of Customer objects parsed from the file
     */
    private List<Customer> importCsv(File file) throws IOException {
        //initialize the CSV mapper and register modules for date handling
        CsvMapper csvMapper = new CsvMapper();
        csvMapper.registerModule(new JavaTimeModule());

        //define German date format and register a custom LocalDate deserializer
        DateTimeFormatter germanFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        SimpleModule module = new SimpleModule();
        module.addDeserializer(LocalDate.class, new LocalDateDeserializer(germanFormatter));
        csvMapper.registerModule(module);

        //define the CSV schema with expected column names
        CsvSchema schema = CsvSchema.builder()
                .addColumn("UUID")
                .addColumn("Anrede")
                .addColumn("Vorname")
                .addColumn("Nachname")
                .addColumn("Geburtsdatum")
                .setUseHeader(true)
                .setColumnSeparator(',')
                .setReorderColumns(true)
                .build();

        //read the file content line by line (UTF-8 encoded)
        String content;
        try (InputStreamReader isr = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
             BufferedReader br = new BufferedReader(isr)) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            content = sb.toString();
        }

        //remove BOM (Byte Order Mark) if present to avoid parsing errors
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }

        //read each row of the CSV file as a key-value map
        MappingIterator<Map<String, String>> mappingIterator =
                csvMapper.readerFor(Map.class).with(schema).readValues(content);

        List<Customer> customers = new ArrayList<>();
        while (mappingIterator.hasNext()) {
            Map<String, String> row = mappingIterator.next();
            Customer c = new Customer();

            //parse and assign UUID
            String uuidStr = row.get("UUID");
            if (uuidStr != null && !uuidStr.isEmpty()) {
                c.setId(UUID.fromString(uuidStr));
            } else {
                c.setId(UUID.randomUUID());
            }

            //convert German salutation to gender enum
            String formOfAddress = row.get("Anrede");
            if ("Herr".equalsIgnoreCase(formOfAddress)) {
                c.setGender(Customer.Gender.M);
            } else if ("Frau".equalsIgnoreCase(formOfAddress)) {
                c.setGender(Customer.Gender.W);
            } else if ("Divers".equalsIgnoreCase(formOfAddress)) {
                c.setGender(Customer.Gender.D);
            } else {
                c.setGender(Customer.Gender.U);
            }

            //assign first name and last name
            c.setFirstName(row.get("Vorname"));
            c.setLastName(row.get("Nachname"));

            //parse and assign birthdate
            String birthDateStr = row.get("Geburtsdatum");
            if (birthDateStr != null && !birthDateStr.isEmpty()) {
                c.setBirthDate(LocalDate.parse(birthDateStr, germanFormatter));
            }

            customers.add(c);
        }

        return customers;
    }



    /**
     * Exports all customers into the specified format (JSON, XML, CSV).
     *
     * @param format export format ("json", "xml", "csv")
     * @return the exported data as a string
     */
    public String exportCustomers(String format){
        try {
            switch (format.toLowerCase()) {
                case "json":
                    return exportCustomersJson();
                case "xml":
                    return exportCustomersXml();
                case "csv":
                    return exportCustomersCsv();
                default:
                    throw new IllegalArgumentException("Unknown format: " + format);
            }
        } catch (Exception e) {
            throw new RuntimeException("Error exporting customers: " + e);
        }
    }

    private String exportCustomersJson(){
        try {
            List<Customer> customers = customerDao.readAllCustomers();
            List<Map<String, Object>> jsonRows = new ArrayList<>();
            for (Customer c : customers) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("UUID", c.getId() != null ? c.getId().toString() : "");
                row.put("Anrede", switch (c.getGender()) {
                    case M -> "Herr";
                    case W -> "Frau";
                    case D -> "Divers";
                    case U -> "k.A.";
                });
                row.put("Vorname", c.getFirstName());
                row.put("Nachname", c.getLastName());
                row.put("Geburtsdatum", c.getBirthDate() != null ?
                        c.getBirthDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "");
                jsonRows.add(row);
            }

            //configure ObjectMapper with proper date handling and pretty-printing
            //objectMapper converts Java objects into JSON format.
            ObjectMapper jsonMapper = new ObjectMapper();
            jsonMapper.registerModule(new JavaTimeModule());
            //PrettyPrinter for better readability
            return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonRows);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Exports customer data as formatted JSON.
     * Converts gender enums and formats dates in German style (dd.MM.yyyy).
     */
    private String exportCustomersXml(){
        try{
            List<Customer> customers = customerDao.readAllCustomers();
            List<Map<String, Object>> xmlRows = new ArrayList<>();
            for (Customer c : customers) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("UUID", c.getId() != null ? c.getId().toString() : "");
                row.put("Anrede", switch (c.getGender()) {
                    case M -> "Herr";
                    case W -> "Frau";
                    case D -> "Divers";
                    case U -> "k.A.";
                });
                row.put("Vorname", c.getFirstName());
                row.put("Nachname", c.getLastName());
                row.put("Geburtsdatum", c.getBirthDate() != null ?
                        c.getBirthDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "");
                xmlRows.add(row);
            }

            XmlMapper xmlMapper = new XmlMapper();

            //important! otherwise: year, month and day is each a single birthDate -> xml processing error
            xmlMapper.registerModule(new JavaTimeModule());
            xmlMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

            //with(SerializationFeature.INDENT_OUTPUT): important! Otherwise, it can't process ü,ä,ö
            return xmlMapper.writer().withRootName("customers").with(SerializationFeature.INDENT_OUTPUT).
                    writeValueAsString(xmlRows);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    /**
     * Exports customer data as CSV (UTF-8 + BOM) with German date format.
     * Ensures correct column headers and special character handling.
     */
    private String exportCustomersCsv(){
        try {
            List<Customer> getCustomers = customerDao.readAllCustomers();
            CsvMapper csvMapper = new CsvMapper();

            JavaTimeModule module = new JavaTimeModule();
            //german format for export
            module.addSerializer(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            csvMapper.registerModule(module);

            //make sure that each header has a separate column
            CsvSchema schema = CsvSchema.builder()
                    .addColumn("UUID")
                    .addColumn("Anrede")
                    .addColumn("Vorname")
                    .addColumn("Nachname")
                    .addColumn("Geburtsdatum")
                    .setUseHeader(true).setColumnSeparator(',').build();

            List<Map<String, String>> csvRows = new ArrayList<>();
            for (Customer c : getCustomers) {
                Map<String, String> row = new LinkedHashMap<>();
                row.put("UUID", c.getId() != null ? c.getId().toString() : "");
                row.put("Anrede", switch (c.getGender()) {
                    case M -> "Herr";
                    case W -> "Frau";
                    case D -> "Divers";
                    case U -> "k.A.";
                });
                row.put("Vorname", c.getFirstName());
                row.put("Nachname", c.getLastName());
                row.put("Geburtsdatum", c.getBirthDate() != null ? c.getBirthDate()
                        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "");
                csvRows.add(row);
            }


            //BOM: "\uFEFF" = makes sure that ö,ä,ü can be saved correctly
            return "\uFEFF" + csvMapper.writer(schema).writeValueAsString(csvRows);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
