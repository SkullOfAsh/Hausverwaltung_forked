package swm.common;

import org.everit.json.schema.Schema;
import org.everit.json.schema.ValidationException;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.json.JSONTokener;
import io.javalin.http.Context;

import java.io.InputStream;

public class SchemaValidator {

    /**
     * Validates a JSON object against a schema file and sets HTTP status to 400 on validation failure.
     *
     * @param validateObject JSON object to validate
     * @param schemaFile     Name of the schema file in /schemas/
     * @param ctx            Javalin context for error response
     * @return Loaded JSON schema
     * @throws RuntimeException if the schema file cannot be loaded
     */
    public Schema validateSchema(JSONObject validateObject, String schemaFile, Context ctx) {
        try (InputStream inputStream = getClass().getResourceAsStream("/schemas/" + schemaFile)) {
            //Tokener -> reads raw data from input stream (Schema)
            JSONObject rawSchema = new JSONObject(new JSONTokener(inputStream));
            Schema schema = SchemaLoader.load(rawSchema);
            try {
                schema.validate(validateObject);
            } catch (ValidationException e) {
                ctx.status(400);
                ctx.json(new JSONObject().put("error", "Validation failed for schema: " + schemaFile + " - " + e.getMessage()));
            }
            return schema;
        } catch (Exception e) {
            throw new RuntimeException("Error loading JSON Schema: " + e.getMessage());
        }
    }
}
