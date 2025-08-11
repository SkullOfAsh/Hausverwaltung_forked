package swm.Reading;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.json.JSONObject;
import swm.customer.CustomerDao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

import swm.common.SchemaValidator;
import swm.database.IDatabaseConnection;

public class ReadingController {

    private final ReadingDao readingDao;
    private final CustomerDao customerDao;

    public ReadingController(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
        this.readingDao = new ReadingDao(connection);
    }

    public void registerRoutes(Javalin app) {
        app.get("/readings/{uuid}", this::getReadingByUuid);
        app.post("/readings", this::postReading);
        app.put("/readings/{uuid}", this::putReading);
        app.delete("/readings/{uuid}", this::deleteReading);
    }

    private void getReadingByUuid(Context ctx) throws SQLException {
        String uuidStr = ctx.pathParam("uuid");
        UUID uuid = UUID.fromString(uuidStr);
        Reading reading = readingDao.readReading(uuid, customerDao);
        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject(reading), "reading.json", ctx);

        if (reading == null) {
            ctx.status(404);
            ctx.json(new JSONObject().put("error", "Reading not found"));
            return;
        }

        ctx.json(reading);
        ctx.status(200);
    }

    private void postReading(Context ctx) {
        System.out.println(ctx.body());

        Reading reading = ctx.bodyAsClass(Reading.class);

        SchemaValidator schemaValidator = new SchemaValidator();
        schemaValidator.validateSchema(new JSONObject(reading), "reading.json", ctx);

        Reading readingResult = null;
        try {
            readingResult = readingDao.createReading(reading, customerDao);
            ctx.status(201);
            ctx.json(readingResult);
        } catch (SQLException e) {
            ctx.status(400);
            ctx.json(new JSONObject().put("error", "Failed to create reading: " + e.getMessage()));
        }
    }

    private void putReading(Context ctx) throws SQLException {
        String uuidStr = ctx.pathParam("uuid");
        UUID uuid = UUID.fromString(uuidStr);
        Reading existingReading = readingDao.readReading(uuid, customerDao);
        if (existingReading == null) {
            ctx.status(404);
            ctx.json(new JSONObject().put("error", "Reading not found"));
            return;
        }

        Reading reading = ctx.bodyAsClass(Reading.class);

        SchemaValidator schemaValidator = new SchemaValidator();
        schemaValidator.validateSchema(new JSONObject(reading), "reading.json", ctx);

        Reading readingResult = null;
        try {
            readingResult = readingDao.updateReading(uuid, reading, customerDao);
        } catch (SQLException e) {
            ctx.status(400);
            ctx.json(new JSONObject().put("error", "Failed to update reading: " + e.getMessage()));
        }

        ctx.status(200);
        //ctx.json(readingResult);
        ctx.contentType("text/plain");
        ctx.result("Reading updated successfully");
    }

    private void deleteReading(Context ctx) throws SQLException {
        String uuidStr = ctx.pathParam("uuid");
        UUID uuid = UUID.fromString(uuidStr);
        Reading reading = readingDao.readReading(uuid, customerDao);
        if (reading == null) {
            ctx.status(404);
            ctx.json(new JSONObject().put("error", "Reading not found"));
            return;
        }

        try {
            readingDao.deleteReading(uuid);
        } catch (SQLException e) {
            ctx.status(400); //TODO: ???????
            ctx.json(new JSONObject().put("error", "Failed to delete reading: " + e.getMessage()));
            return;
        }
        ctx.json(reading);
        ctx.status(200);
    }
}
