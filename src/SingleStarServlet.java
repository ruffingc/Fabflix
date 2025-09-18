import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;


@WebServlet(name = "SingleStarServlet", urlPatterns = "/api/single-star")
public class SingleStarServlet extends HttpServlet {
    private static final long serialVersionUID = 3L;

    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    /**
     * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse
     * response)
     */
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {

        response.setContentType("application/json"); //Response mime type

        // Retrieve parameter id from url request.
        String id = request.getParameter("id");

        // The log message can be found in localhost log
        request.getServletContext().log("getting id: " + id);

        // Output stream to STDOUT
        PrintWriter out = response.getWriter();

        // Get a connection from dataSource and let resource manager close the connection after usage.
        try (Connection conn = dataSource.getConnection()) {
            // Get a connection from dataSource

            // Construct a query with parameter represented by "?"
            String query = "SELECT s.id, s.name, s.birthyear, " +
                    "GROUP_CONCAT(DISTINCT CONCAT(m.title, ':', m.id) " +
                    "ORDER BY m.year DESC, m.title ASC SEPARATOR ', ') AS movie_pairs " +
                    "FROM stars s " +
                    "JOIN stars_in_movies sim ON s.id = sim.starId " +
                    "JOIN movies m ON m.id = sim.movieId " +
                    "WHERE s.id = ? " +
                    "GROUP BY s.id, s.name, s.birthyear;";

            // Declare our statement
            PreparedStatement statement = conn.prepareStatement(query);

            // Set the parameter represented by "?" in the query to the id we get from url,
            // num 1 indicates the first "?" in the query
            statement.setString(1, id);

            ResultSet rs = statement.executeQuery();

            JsonArray jsonArray = new JsonArray();

            while (rs.next()) {
                JsonObject starJson = new JsonObject();
                starJson.addProperty("star_id", rs.getString("id"));
                starJson.addProperty("star_name", rs.getString("name"));
                starJson.addProperty("star_dob", rs.getInt("birthYear"));
                starJson.addProperty("test", rs.getString("movie_pairs"));

                String[] moviePairs = rs.getString("movie_pairs").split(",\\s*");
                JsonArray movieTitles = new JsonArray();
                JsonArray movieIds = new JsonArray();

                for (String pair : moviePairs) {
                    String[] parts = pair.split(":");
                    if (parts.length == 2) {
                        movieTitles.add(parts[0]);
                        movieIds.add(parts[1]);
                    }
                }

                starJson.add("movie", movieTitles);
                starJson.add("movie_ids", movieIds);

                jsonArray.add(starJson);
            }

            rs.close();
            statement.close();

            // Write JSON string to output
            out.write(jsonArray.toString());
            // Set response status to 200 (OK)
            response.setStatus(200);

        } catch (Exception e) {
            // Write error message JSON object to output
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("errorMessage", e.getMessage());
            out.write(jsonObject.toString());

            // Log error to localhost log
            request.getServletContext().log("Error:", e);
            // Set response status to 500 (Internal Server Error)
            response.setStatus(500);
        } finally {
            out.close();
        }
    }

    }

