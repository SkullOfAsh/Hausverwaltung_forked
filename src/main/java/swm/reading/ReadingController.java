package swm.reading;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.json.JSONObject;
import swm.customer.CustomerDao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

import swm.common.SchemaValidator;
import swm.database.IDatabaseConnection;

public class ReadingController {

    private final ReadingDao readingDao;
    private final CustomerDao customerDao;

    /**
     * Initializes the controller with DAOs using a database connection.
     *
     * @param dbConnection Database connection provider
     * @throws SQLException if the connection is invalid
     */
    public ReadingController(IDatabaseConnection dbConnection) throws SQLException {
        Connection connection = dbConnection.getConnection();
        this.customerDao = new CustomerDao(connection);
        this.readingDao = new ReadingDao(connection);
    }

    /**
     * Registers all REST endpoints for Reading operations.
     *
     * @param app Javalin application instance
     */
    public void registerRoutes(Javalin app) {
        app.get("/readings/{uuid}", this::getReadingByUuid);
        //app.get("/readings", this::getAllReadings);
        app.get("/readings", this::getReadingsByFilters);
        app.post("/readings", this::postReading);
        app.put("/readings/{uuid}", this::putReading);
        app.delete("/readings/{uuid}", this::deleteReading);
    }

    /**
     * Parses UUID from path parameter.
     *
     * @param ctx Javalin context
     * @return UUID from path
     * @throws IllegalArgumentException if format is invalid
     */
    private UUID parseUuid(Context ctx) {
        return UUID.fromString(ctx.pathParam("uuid"));
    }

    /**
     * Parses date from query parameter or returns default.
     *
     * @param ctx          Javalin context
     * @param paramName    Name of query parameter
     * @param defaultValue Default date if missing
     * @return Parsed LocalDate
     * @throws IllegalArgumentException if format is invalid
     */
    private LocalDate parseDate(Context ctx, String paramName, LocalDate defaultValue) {
        String dateParam = ctx.queryParam(paramName);
        if (dateParam == null || dateParam.isEmpty()) {
            return defaultValue;
        }
        try {
            return LocalDate.parse(dateParam);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid date format for " + paramName + ", expected yyyy-MM-dd"
            );
        }
    }

    /**
     * Validates object against JSON schema.
     *
     * @param obj        Object to validate
     * @param schemaName Name of schema file
     * @param ctx        Javalin context
     */
    private void validateJsonSchema(Object obj, String schemaName, Context ctx) {
        SchemaValidator validator = new SchemaValidator();
        validator.validateSchema(new JSONObject(obj), schemaName, ctx);
    }

    /**
     * Handles 404 error if Reading not found.
     *
     * @param ctx     Javalin context
     * @param reading Reading object
     * @return true if not found, false otherwise
     */
    private boolean handleReadingNotFound(Context ctx, Reading reading) {
        if (reading == null) {
            ctx.status(404);
            ctx.json(new JSONObject().put("error", "Reading not found"));
            return true;
        }
        return false;
    }

    /**
     * Handles GET /readings/{uuid}: Returns a single Reading by UUID.
     *
     * @param ctx Javalin context
     * @throws SQLException if database error occurs
     */
    private void getReadingByUuid(Context ctx) throws SQLException {
        UUID uuid = parseUuid(ctx);
        Reading reading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, reading)) return;
        validateJsonSchema(reading, "reading.json", ctx);
        ctx.json(reading);
        ctx.status(200);
    }

    /**
     * Handles GET /readings: Returns filtered list of Readings.
     *
     * @param ctx Javalin context
     * @throws SQLException if database error occurs
     */
    private void getReadingsByFilters(Context ctx) throws SQLException {
        UUID customerId = null;
        String customerParam = ctx.queryParam("customer");
        if (customerParam != null && !customerParam.isEmpty()) {
            try {
                customerId = UUID.fromString(customerParam);
            } catch (IllegalArgumentException e) {
                ctx.status(400).json(new JSONObject().put("error", "Invalid customer UUID format"));
                return;
            }
        }

        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = parseDate(ctx, "start", null);
            endDate = parseDate(ctx, "end", LocalDate.now());
        } catch (IllegalArgumentException e) {
            ctx.status(400).json(new JSONObject().put("error", e.getMessage()));
            return;
        }

        String kindOfMeter = ctx.queryParam("kindOfMeter");
        List<Reading> readings = readingDao.getFilteredReadings(customerDao, customerId, startDate, endDate, kindOfMeter);
        validateJsonSchema(readings, "readings.json", ctx);
        ctx.json(readings);
        ctx.status(200);
    }

    /**
     * Handles POST /readings: Creates a new Reading.
     *
     * @param ctx Javalin context
     */
    private void postReading(Context ctx) {
        Reading reading = ctx.bodyAsClass(Reading.class);
        validateJsonSchema(reading, "reading.json", ctx);

        try {
            Reading readingResult = readingDao.createReading(reading, customerDao);
            ctx.status(201);
            ctx.json(readingResult);
        } catch (SQLException e) {
            ctx.status(400);
            ctx.json(new JSONObject().put("error", "Failed to create reading: " + e.getMessage()));
        }
    }

    /**
     * Handles PUT /readings/{uuid}: Updates an existing Reading.
     *
     * @param ctx Javalin context
     * @throws SQLException if database error occurs
     */
    private void putReading(Context ctx) throws SQLException {
        UUID uuid = parseUuid(ctx);
        Reading existingReading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, existingReading)) return;

        Reading reading = ctx.bodyAsClass(Reading.class);
        validateJsonSchema(reading, "reading.json", ctx);

        Reading readingResult = null;
        try {
            readingResult = readingDao.updateReading(uuid, reading, customerDao);
        } catch (SQLException e) {
            ctx.status(400);
            ctx.json(new JSONObject().put("error", "Failed to update reading: " + e.getMessage()));
            return;
        }

        ctx.status(200);
        //ctx.json(readingResult);
        ctx.contentType("text/plain");
        ctx.result("Reading updated successfully");
    }

    /**
     * Handles DELETE /readings/{uuid}: Deletes a Reading by UUID.
     *
     * @param ctx Javalin context
     * @throws SQLException if database error occurs
     */
    private void deleteReading(Context ctx) throws SQLException {
        UUID uuid = parseUuid(ctx);
        Reading reading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, reading)) return;
        validateJsonSchema(reading, "reading.json", ctx);

        try {
            readingDao.deleteReading(uuid);
        } catch (SQLException e) {
            ctx.status(400);
            ctx.json(new JSONObject().put("error", "Failed to delete reading: " + e.getMessage()));
            return;
        }
        ctx.json(reading);
        ctx.status(200);
    }
}
