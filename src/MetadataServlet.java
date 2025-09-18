import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.sql.DataSource;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@WebServlet("/api/metadata")
public class MetadataServlet extends HttpServlet {
    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        JsonObject jsonResponse = new JsonObject();

        try (Connection connection = dataSource.getConnection()) {
            Statement statement = connection.createStatement();
            ResultSet tableSet = statement.executeQuery("SHOW TABLES;");
            System.out.println("Query: SHOW TABLES;");

            JsonArray tables = new JsonArray();
            while (tableSet.next()) {
                tables.add(tableSet.getString(1));
            }
            jsonResponse.add("tables", tables);
            tableSet.close();

            for (int i = 0; i < tables.size(); i++) {
                String table = tables.get(i).getAsString();
                ResultSet describeSet = statement.executeQuery(String.format("DESCRIBE `%s`", table));
                JsonArray describeObjects = new JsonArray();
                while (describeSet.next()) {
                    JsonObject tableObject = new JsonObject();
                    tableObject.addProperty("Field", describeSet.getString("Field"));
                    tableObject.addProperty("Type", describeSet.getString("Type"));
                    tableObject.addProperty("Null", describeSet.getString("Null"));
                    tableObject.addProperty("Key", describeSet.getString("Key"));
                    tableObject.addProperty("Default", describeSet.getString("Default"));
                    tableObject.addProperty("Extra", describeSet.getString("Extra"));
                    describeObjects.add(tableObject);
                }
                jsonResponse.add(table, describeObjects);
                describeSet.close();
            }

            jsonResponse.addProperty("status", "success");
            jsonResponse.addProperty("message", "success");

            statement.close();
            connection.close();

        } catch (SQLException e) {
            request.getServletContext().log("Error: ", e);
            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Error: " + e.getMessage());
        } catch (Exception e) {
            request.getServletContext().log("Error: ", e);
            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Error: failed to connect to database");
        }

        response.getWriter().write(jsonResponse.toString());
    }
}
