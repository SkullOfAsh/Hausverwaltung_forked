package swm.database;

import io.javalin.Javalin;
import io.javalin.http.Context;

public class SetupDB {
    private final IDatabaseConnection iDatabaseConnection;

    public SetupDB(IDatabaseConnection iDatabaseConnection){
        this.iDatabaseConnection = iDatabaseConnection;
    }

    public void registerRoutes(Javalin app){
        app.delete("/setupDB", this::deleteTables);
    }

    private void deleteTables(Context ctx){
        try {
            iDatabaseConnection.getConnection();
            iDatabaseConnection.removeAllTables();
            iDatabaseConnection.createAllTables();

            ctx.status(200);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
