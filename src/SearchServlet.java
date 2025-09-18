import javax.naming.InitialContext;
import javax.naming.NamingException;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * A servlet that takes input from a html <form> and talks to MySQL moviedb,
 * generates output as a Json Object.
 */

@WebServlet(name = "SearchServlet", urlPatterns = "/api/search")
public class SearchServlet extends HttpServlet {
    // Create a dataSource registered in web.xml
    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    // Use HTTP GET
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");

        // Output stream to STDOUT
        PrintWriter out = response.getWriter();

        // Get a connection from dataSource and let resource manager close the connection after usage.
        try (Connection connection = dataSource.getConnection()) {
            // Declare out statement
            Statement statement = connection.createStatement();

            String title = request.getParameter("title");
            String year = request.getParameter("year");
            String director = request.getParameter("director");
            String starName = request.getParameter("starName");
            String sort1 = request.getParameter("sort1");
            String order1 = request.getParameter("order1");
            String sort2 = request.getParameter("sort2");
            String order2 = request.getParameter("order2");
            String limitParam = request.getParameter("limit");
            String pageParam = request.getParameter("page");

            int limit = 10; // Default
            int page = 1; // Default

            List<String> conditions = new ArrayList<>();
            List<Object> parameters = new ArrayList<>();
            List<String> validColumns = List.of("title", "rating");
            List<String> validOrders = List.of("asc", "desc");

            StringBuilder orderClause = new StringBuilder();

            if (sort1 != null && validColumns.contains(sort1) && validOrders.contains(order1)) {
                String sort1Alias = sort1.equals("rating") ? "r." : "m.";
                orderClause.append(sort1Alias).append(sort1).append(" ").append(order1.toUpperCase());
            }

            if (sort2 != null && validColumns.contains(sort2) && validOrders.contains(order2)) {
                if (orderClause.length() > 0) {
                    orderClause.append(", ");
                }
                String sort2Alias = sort2.equals("rating") ? "r." : "m.";
                orderClause.append(sort2Alias).append(sort2).append(" ").append(order2.toUpperCase());
            }

            if (title != null && !title.trim().isEmpty()) {
                conditions.add("m.title LIKE ?");
                parameters.add("%" + title.trim() + "%");
            }

            if (year != null && !year.trim().isEmpty()) {
                conditions.add("m.year LIKE ?");
                parameters.add(Integer.parseInt(year.trim()));
            }

            if (director != null && !director.trim().isEmpty()) {
                conditions.add("m.director LIKE ?");
                parameters.add("%" + director.trim() + "%");
            }

            if (starName != null && !starName.trim().isEmpty()) {
                conditions.add("EXISTS (" +
                        "SELECT 1 FROM stars_in_movies sim3 " +
                        "JOIN stars s2 ON sim3.starId = s2.id " +
                        "WHERE sim3.movieId = m.id AND s2.name LIKE ?)");
                parameters.add("%" + starName.trim() + "%");
            }

            if (limitParam != null) {
                limit = Integer.parseInt(limitParam);
            }

            if (pageParam != null) {
                page = Integer.parseInt(pageParam);
            }

            int offset = (page - 1) * limit;

            StringBuilder queryBuilder = new StringBuilder(
                    "SELECT " +
                    "m.id, " +
                    "m.title, " +
                    "m.year, " +
                    "m.director, " +
                    "IFNULL(r.rating, 0) AS rating, " +
                    "GROUP_CONCAT(DISTINCT g.name SEPARATOR ', ') AS genres, " +
                    "GROUP_CONCAT(DISTINCT CONCAT(s.name, ':', s.id) " +
                        "ORDER BY (SELECT COUNT(*) FROM stars_in_movies sim2 WHERE sim2.starId = s.id) DESC, s.name " + "SEPARATOR ', ') AS star_pairs " +
                    "FROM movies m " +
                    "LEFT JOIN ratings r ON m.id = r.movieId " +
                    "LEFT JOIN genres_in_movies gim ON m.id = gim.movieId " +
                    "LEFT JOIN genres g ON gim.genreId = g.id " +
                    "LEFT JOIN stars_in_movies sim ON m.id = sim.movieId " +
                    "LEFT JOIN stars s ON sim.starId = s.id "
            );

            // Add Where Clause if there are conditions

            if (!conditions.isEmpty()) {
                queryBuilder.append(" WHERE ").append(String.join(" AND ", conditions));
            }

            queryBuilder.append(" GROUP BY m.id, m.title, m.year, m.director, r.rating ");

            if (orderClause.length() > 0) {
                queryBuilder.append(" ORDER BY ").append(orderClause.toString());
            } else {
                queryBuilder.append(" ORDER BY m.title ASC, r.rating ASC"); // default sort if none selected
            }
            queryBuilder.append(" LIMIT ? OFFSET ?");


            PreparedStatement preparedStatement = connection.prepareStatement(queryBuilder.toString());

            int i = 0;
            for (; i < parameters.size(); i++) {
                preparedStatement.setString(i + 1, parameters.get(i).toString());
            }

            preparedStatement.setInt(i + 1, limit);
            preparedStatement.setInt(i + 2, offset);

            ResultSet resultSet = preparedStatement.executeQuery();

            JsonArray jsonArray = new JsonArray();

            // Iterate through each row of resultSet

            while (resultSet.next()) {
                JsonObject movieJson = new JsonObject();

                movieJson.addProperty("movie_id", resultSet.getString("id"));
                movieJson.addProperty("title", resultSet.getString("title"));
                movieJson.addProperty("year", resultSet.getInt("year"));
                movieJson.addProperty("director", resultSet.getString("director"));
                movieJson.addProperty("rating", resultSet.getFloat("rating"));

                if (resultSet.getString("genres") != null) {
                    String[] genres = resultSet.getString("genres").split(",");
                    JsonArray genreArray = new JsonArray();
                    for (String genre : genres) {
                        genreArray.add(genre);
                    }
                    movieJson.add("genres", genreArray);
                }

                if (resultSet.getString("star_pairs") != null) {
                    String[] starPairs = resultSet.getString("star_pairs").split(",\\s*");
                    JsonArray starNames = new JsonArray();
                    JsonArray starIds = new JsonArray();

                    for (String pair : starPairs) {
                        String[] parts = pair.split(":");
                        if (parts.length == 2) {
                            starNames.add(parts[0]);
                            starIds.add(parts[1]);
                        }
                    }

                    movieJson.add("stars", starNames);
                    movieJson.add("star_ids", starIds);
                }

                jsonArray.add(movieJson);
            }

            resultSet.close();
            statement.close();

            // Log to localhost log
            request.getServletContext().log("getting " + jsonArray.size() + " movies");

            // Write JSON string to output
            out.write(jsonArray.toString());

            // Set response status to 200 (OK)
            response.setStatus(200);

        } catch (Exception e) {
            // Write error message JSON object to output
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("errorMessage", e.getMessage());
            out.write(jsonObject.toString());

            // Set response status to 500 (Internal Server Error)
            response.setStatus(500);
        } finally {
            out.close();
        }
    }
}