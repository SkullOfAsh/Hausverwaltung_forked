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

    private void sendError(Context ctx, int status, String message) {
        ctx.status(status);
        ctx.contentType("application/json");
        ctx.result(new JSONObject().put("error", message).toString());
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
            sendError(ctx, 404, "Reading not found");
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
        UUID uuid;
        try {
            uuid = parseUuid(ctx);
        } catch (IllegalArgumentException e) {
            sendError(ctx, 400, "Invalid UUID format");
            return;
        }

        Reading reading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, reading)) return;

        validateJsonSchema(reading, "reading.json", ctx);
        ctx.status(200);
        ctx.contentType("application/json");
        ctx.json(reading);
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
                sendError(ctx, 400, "Invalid customer UUID format");
                return;
            }
        }

        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = parseDate(ctx, "start", null);
            endDate = parseDate(ctx, "end", LocalDate.now());
        } catch (IllegalArgumentException e) {
            sendError(ctx, 400, "Invalid date format");
            return;
        }

        String kindOfMeter = ctx.queryParam("kindOfMeter");
        List<Reading> readings = readingDao.getFilteredReadings(customerDao, customerId, startDate, endDate, kindOfMeter);

        validateJsonSchema(readings, "readings.json", ctx);
        ctx.status(200);
        ctx.contentType("application/json");
        ctx.json(readings);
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
            Reading result = readingDao.createReading(reading, customerDao);
            ctx.status(201);
            ctx.contentType("application/json");
            ctx.json(result);
        } catch (SQLException e) {
            sendError(ctx, 400, "Failed to create reading: " + e.getMessage());
        }
    }

    /**
     * Handles PUT /readings/{uuid}: Updates an existing Reading.
     *
     * @param ctx Javalin context
     * @throws SQLException if database error occurs
     */
    private void putReading(Context ctx) throws SQLException {
        UUID uuid;
        try {
            uuid = parseUuid(ctx);
        } catch (IllegalArgumentException e) {
            sendError(ctx, 400, "Invalid UUID format");
            return;
        }

        Reading existing = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, existing)) return;

        Reading reading = ctx.bodyAsClass(Reading.class);
        validateJsonSchema(reading, "reading.json", ctx);

        try {
            readingDao.updateReading(uuid, reading, customerDao);
            ctx.status(200);
            ctx.contentType("text/plain");
            ctx.result("Reading updated successfully");
        } catch (SQLException e) {
            sendError(ctx, 400, "Failed to update reading: " + e.getMessage());
        }
    }

    /**
     * Handles DELETE /readings/{uuid}: Deletes a Reading by UUID.
     *
     * @param ctx Javalin context
     * @throws SQLException if database error occurs
     */
    private void deleteReading(Context ctx) throws SQLException {
        UUID uuid;
        try {
            uuid = parseUuid(ctx);
        } catch (IllegalArgumentException e) {
            sendError(ctx, 400, "Invalid UUID format");
            return;
        }

        Reading reading = readingDao.readReading(uuid, customerDao);
        if (handleReadingNotFound(ctx, reading)) return;

        validateJsonSchema(reading, "reading.json", ctx);

        try {
            readingDao.deleteReading(uuid);
            ctx.status(200);
            ctx.contentType("application/json");
            ctx.result(new JSONObject().put("message", "Reading deleted successfully").toString());
        } catch (SQLException e) {
            sendError(ctx, 400, "Failed to delete reading: " + e.getMessage());
        }
    }
}
