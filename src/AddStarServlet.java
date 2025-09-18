import com.google.gson.JsonObject;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.sql.Types.*;

@WebServlet("/api/add-star")
public class AddStarServlet extends HttpServlet {

    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String starName = request.getParameter("starName");
        String birthYear = request.getParameter("birthYear");

        JsonObject jsonResponse = new JsonObject();

        try (Connection connection = dataSource.getConnection()) {
            PreparedStatement maxStatement = connection.prepareStatement("SELECT MAX(id) AS maxId FROM stars;");
            ResultSet maxSet = maxStatement.executeQuery();
            maxSet.next();
            String maxId = maxSet.getString("maxId");
            maxSet.close();
            String letterPrefix = maxId.substring(0, 2);
            int numericPart = Integer.parseInt(maxId.substring(2));
            numericPart++;
            String numericFormatted = String.format("%07d", numericPart);
            String newId = letterPrefix + numericFormatted;

            try {
                connection.setAutoCommit(false);
                String starQuery = "INSERT INTO stars VALUES (?, ?, ?)";
                PreparedStatement starsStatement = connection.prepareStatement(starQuery);
                starsStatement.setString(1, newId);
                starsStatement.setString(2, starName);
                if (birthYear == null){
                    starsStatement.setNull(3, java.sql.Types.VARCHAR);
                }
                else if (birthYear == "") {
                    starsStatement.setNull(3, java.sql.Types.VARCHAR);
                }
                else {
                    starsStatement.setInt(3, Integer.parseInt(birthYear));
                }
                starsStatement.executeUpdate();
                starsStatement.close();
                connection.commit();
                jsonResponse.addProperty("starId", newId);
            } catch (SQLException e) {
                request.getServletContext().log("Error: " + e);
                request.getServletContext().log("Transaction is being rolled back");
                connection.rollback();
                connection.close();
                jsonResponse.addProperty("status", "fail");
                jsonResponse.addProperty("message", "SQL Error");
                response.getWriter().write(jsonResponse.toString());
                return;
            }
            jsonResponse.addProperty("status", "success");
            jsonResponse.addProperty("message", "success");
            connection.close();
        }
        catch (Exception e) {
            request.getServletContext().log("Error: " + e);
            jsonResponse.addProperty("status", "fail");
            jsonResponse.addProperty("message", "Failed to connect to db");
        }
        response.getWriter().write(jsonResponse.toString());
        System.out.println(jsonResponse.toString());
    }
}
