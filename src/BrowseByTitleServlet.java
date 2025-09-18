import com.google.gson.JsonArray;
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
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

@WebServlet(name = "BrowseByTitleServlet", urlPatterns = "/api/movies-by-character")
public class BrowseByTitleServlet extends HttpServlet {

    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");

        PrintWriter out = response.getWriter();

        try (Connection connection = dataSource.getConnection()) {

            Statement statement = connection.createStatement();

            String character = request.getParameter("startsWith");
            String sort1 = request.getParameter("sort1");
            String order1 = request.getParameter("order1");
            String sort2 = request.getParameter("sort2");
            String order2 = request.getParameter("order2");
            String limitParam = request.getParameter("limit");
            String pageParam = request.getParameter("page");

            request.getServletContext().log("getting sort1: " + sort1);
            request.getServletContext().log("getting order1: " + order1);
            request.getServletContext().log("getting sort2: " + sort2);
            request.getServletContext().log("getting order2: " + order2);
            request.getServletContext().log("getting limit: " + limitParam);
            request.getServletContext().log("getting page: " + pageParam);
            request.getServletContext().log("getting character: " + character);

            int limit = 10;
            int page = 1;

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

            if (limitParam != null) {
                limit = Integer.parseInt(limitParam);
            }

            if (pageParam != null) {
                page = Integer.parseInt(pageParam);
            }

            int offset = (page - 1) * limit;


            StringBuilder queryBuilder = new StringBuilder();

            if ("*".equals(character)) {
                // Use REGEXP to match titles that start with a non-alphanumeric character

                queryBuilder.append(
                        "SELECT m.id, m.title, m.year, m.director, r.rating, " +
                                "GROUP_CONCAT(DISTINCT g.name SEPARATOR ', ') AS genres, " +
                                "GROUP_CONCAT(DISTINCT CONCAT(s.name, ':', s.id) " +
                                "ORDER BY (SELECT COUNT(*) FROM stars_in_movies sim2 WHERE sim2.starId = s.id) DESC, s.name " +
                                "SEPARATOR ', ') AS star_pairs " +
                                "FROM movies m " +
                                "JOIN ratings r ON m.id = r.movieId " +
                                "LEFT JOIN genres_in_movies gim ON m.id = gim.movieId " +
                                "LEFT JOIN genres g ON gim.genreId = g.id " +
                                "LEFT JOIN stars_in_movies sim ON m.id = sim.movieId " +
                                "LEFT JOIN stars s ON sim.starId = s.id " +
                                "WHERE m.title REGEXP '^[^a-zA-Z0-9]' " +
                                "GROUP BY m.id, m.title, m.year, m.director, r.rating "
                );

            } else {
                // Normal startsWith filter

                queryBuilder.append(
                        "SELECT m.id, m.title, m.year, m.director, " +
                                "IFNULL(r.rating, 0) AS rating, " +
                                "GROUP_CONCAT(DISTINCT g.name SEPARATOR ', ') AS genres, " +
                                "GROUP_CONCAT(DISTINCT CONCAT(s.name, ':', s.id) " +
                                "ORDER BY (SELECT COUNT(*) FROM stars_in_movies sim2 WHERE sim2.starId = s.id) DESC, s.name " +
                                "SEPARATOR ', ') AS star_pairs " +
                                "FROM movies m " +
                                "LEFT JOIN ratings r ON m.id = r.movieId " +
                                "LEFT JOIN genres_in_movies gim ON m.id = gim.movieId " +
                                "LEFT JOIN genres g ON gim.genreId = g.id " +
                                "LEFT JOIN stars_in_movies sim ON m.id = sim.movieId " +
                                "LEFT JOIN stars s ON sim.starId = s.id " +
                                "WHERE m.title LIKE ? " +
                                "GROUP BY m.id, m.title, m.year, m.director, r.rating"
                );
            }

            if (orderClause.length() > 0) {
                queryBuilder.append(" ORDER BY ").append(orderClause.toString());
            } else {
                queryBuilder.append(" ORDER BY r.rating DESC"); // default sort if none selected
            }
            queryBuilder.append(" LIMIT ? OFFSET ?");

            PreparedStatement preparedStatement = connection.prepareStatement(queryBuilder.toString());



            if (!"*".equals(character)) {
                preparedStatement.setString(1, character + "%"); // e.g. "A%" for titles that start with "A"
                preparedStatement.setInt(2, limit);
                preparedStatement.setInt(3, offset);
            } else {
                preparedStatement.setInt(1, limit);
                preparedStatement.setInt(2, offset);
            }

            ResultSet resultSet = preparedStatement.executeQuery();

            JsonArray jsonArray = new JsonArray();

            while (resultSet.next()) {
                JsonObject movieJson = new JsonObject();
                movieJson.addProperty("movie_id", resultSet.getString("id"));
                movieJson.addProperty("title", resultSet.getString("title"));
                movieJson.addProperty("year", resultSet.getInt("year"));
                movieJson.addProperty("director", resultSet.getString("director"));
                movieJson.addProperty("rating", resultSet.getFloat("rating"));

                String [] genres = resultSet.getString("genres").split(",");
                JsonArray genresJsonArray = new JsonArray();
                for (String genre : genres) {
                    genresJsonArray.add(genre);
                }
                movieJson.add("genres", genresJsonArray);

                String [] starPairs = resultSet.getString("star_pairs").split(",\\s*");
                JsonArray starNames = new JsonArray();
                JsonArray starIds = new JsonArray();

                for (String starPair : starPairs) {
                    String [] parts = starPair.split(":");
                    if (parts.length == 2) {
                        starNames.add(parts[0]);
                        starIds.add(parts[1]);
                    }
                }

                movieJson.add("stars", starNames);
                movieJson.add("star_ids", starIds);

                jsonArray.add(movieJson);
            }

            resultSet.close();
            statement.close();

            out.write(jsonArray.toString());

            response.setStatus(200);
        } catch (Exception e) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("errorMessage", e.getMessage());
            out.println(jsonObject.toString());

            response.setStatus(500);

        } finally {
            out.close();
        }
    }


}
