package swm.common;

import org.everit.json.schema.Schema;
import org.everit.json.schema.ValidationException;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.json.JSONTokener;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;

public class SchemaValidator {
    public Schema validateSchema(JSONObject validateObject, String schemaFile, Context ctx) {
        try (InputStream inputStream = getClass().getResourceAsStream("/schemas/" + schemaFile)) {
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
