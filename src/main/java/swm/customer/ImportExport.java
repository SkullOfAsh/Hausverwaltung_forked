package swm.customer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ImportExport {
    private final CustomerDao customerDao;

    public ImportExport(CustomerDao customerDao){
        this.customerDao = customerDao;
    }

    /*
    //import methods
    public void importCustomers(File file, String format){
        try {
            String json;

            switch (format){
                case "json":
                    json = importCustomersJson(file);
                    break;
                case "xml":
                    json = convertXmlToJson(file);
                    break;
                case "csv":
                    json = convertCsvToJson(file);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown format: " + format);
            }

            ObjectMapper objectMapper = new ObjectMapper();
            List<Customer> addCustomer = objectMapper.readValue(json, new TypeReference<>() {
            });

            for (Customer c : addCustomer){
                if (c.getId() == null){
                    c.setId(UUID.randomUUID());
                }
                customerDao.createCustomer(c);
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String importCustomersJson(File file) throws IOException {
        ObjectMapper jsonMapper = new ObjectMapper();
        JsonNode node = jsonMapper.readTree(file);
        String json = jsonMapper.writeValueAsString(node);
        return json;
    }


    private String convertXmlToJson(File file){
        try {
            XmlMapper xmlMapper = new XmlMapper();
            JsonNode node = xmlMapper.readTree(file);
            ObjectMapper jsonMapper = new ObjectMapper();
            String json = jsonMapper.writeValueAsString(node);
            return json;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String convertCsvToJson(File file){
        try {
            CsvMapper csvMapper = new CsvMapper();
            JsonNode node = csvMapper.readTree(file);
            ObjectMapper jsonMapper = new ObjectMapper();
            String json = jsonMapper.writeValueAsString(node);
            return json;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }*/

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
            return jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(customers);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    private String exportCustomersXml(){
        try{
            List<Customer> customers = customerDao.readAllCustomers();
            XmlMapper xmlMapper = new XmlMapper();

            JavaTimeModule module = new JavaTimeModule();
            //important! otherwise: year, month and day is each a single birthDate -> xml processing error
            xmlMapper.registerModule(module);
            xmlMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

            //with(SerializationFeature.INDENT_OUTPUT): important! Otherwise it can't process ü,ä,ö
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
            csvMapper.registerModule(new JavaTimeModule());

            var schema = csvMapper.schemaFor(Customer.class).withHeader();

            return csvMapper.writer(schema).writeValueAsString(getCustomers);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }



}
