package swm.customer;

import com.fasterxml.jackson.core.type.TypeReference;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ImportExport {
    private final CustomerDao customerDao;

    public ImportExport(CustomerDao customerDao){
        this.customerDao = customerDao;
    }


    //import methods
    public void importCustomers(File file, String format) {
        try {
            List<Customer> customers;

            switch (format.toLowerCase()) {
                case "json":
                    customers = importJson(file);
                    break;
                case "xml":
                    customers = importXml(file);
                    break;
                case "csv":
                    customers = importCsv(file);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown format: " + format);
            }

            List<Customer> existingCustomers = customerDao.readAllCustomers();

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

    private List<Customer> importJson(File file) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        //change dates to readable Strings
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return mapper.readValue(file, new TypeReference<List<Customer>>() {});
    }

    private List<Customer> importXml(File file) throws IOException {
        XmlMapper xmlMapper = new XmlMapper();
        xmlMapper.registerModule(new JavaTimeModule());
        xmlMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        return xmlMapper.readValue(file, new TypeReference<List<Customer>>() {});
    }

    private List<Customer> importCsv(File file) throws IOException {
        CsvMapper csvMapper = new CsvMapper();
        csvMapper.registerModule(new JavaTimeModule());

        DateTimeFormatter germanFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        SimpleModule module = new SimpleModule();
        module.addDeserializer(LocalDate.class, new LocalDateDeserializer(germanFormatter));
        csvMapper.registerModule(module);

        //makes sure that jackson knows the columns
        CsvSchema schema = CsvSchema.builder()
                .addColumn("id")
                .addColumn("firstName")
                .addColumn("lastName")
                .addColumn("gender")
                .addColumn("birthDate")
                .setUseHeader(true)
                .setColumnSeparator(';').setReorderColumns(true).build();

        //BufferedReader needed for checking BOM -> reads multiple chars
        try (BufferedReader reader = new BufferedReader(
                //FileInputStream reads bytes --> InputStreamReader converts bytes to chars (UTF-8)
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {

            //remove BOM that was added at export
            //reader.mark(firstChar) --> BOM ist always at the first position
            reader.mark(1);
            int firstChar = reader.read();
            if (firstChar != 0xFEFF) {
                reader.reset();
            }

            //orders to create customer out of csv
            // -> mappingIterator like a normal Iterator for reading csv and creating customer
            MappingIterator<Customer> mappingIterator = csvMapper.readerFor(Customer.class)
                    .with(schema).readValues(reader);

            List<Customer> customers = new ArrayList<>();
            while (mappingIterator.hasNext()) {
                customers.add(mappingIterator.next());
            }
            return customers;
        }

    }





    //export methods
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
            ObjectMapper jsonMapper = new ObjectMapper();
            jsonMapper.registerModule(new JavaTimeModule());
            //PrettyPrinter for better readability
            return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(customers);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    private String exportCustomersXml(){
        try{
            List<Customer> customers = customerDao.readAllCustomers();
            XmlMapper xmlMapper = new XmlMapper();

            //important! otherwise: year, month and day is each a single birthDate -> xml processing error
            xmlMapper.registerModule(new JavaTimeModule());
            xmlMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

            //with(SerializationFeature.INDENT_OUTPUT): important! Otherwise, it can't process ü,ä,ö
            return xmlMapper.writer().withRootName("customers").with(SerializationFeature.INDENT_OUTPUT).
                    writeValueAsString(customers);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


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
                    .addColumn("id")
                    .addColumn("firstName")
                    .addColumn("lastName")
                    .addColumn("gender")
                    .addColumn("birthDate")
                    .setUseHeader(true).setColumnSeparator(';').build();

            //BOM: "\uFEFF" = makes sure that ö,ä,ü can be saved correctly
            return "\uFEFF" + csvMapper.writer(schema).writeValueAsString(getCustomers);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }




}
