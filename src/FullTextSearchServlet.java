import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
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
import java.util.List;

@WebServlet(name = "FullTextSearchServlet", urlPatterns = "/api/fulltext")
public class FullTextSearchServlet extends HttpServlet {
    // Create a dataSource registered in web.xml
    private DataSource dataSource;

    public void init(ServletConfig config) {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json");
        PrintWriter out = response.getWriter();

        String query = request.getParameter("query");
        String sort1 = request.getParameter("sort1");
        String order1 = request.getParameter("order1");
        String sort2 = request.getParameter("sort2");
        String order2 = request.getParameter("order2");
        String limitParam = request.getParameter("limit");
        String pageParam = request.getParameter("page");

        int limit = limitParam != null ? Integer.parseInt(limitParam) : 10;
        int page = pageParam != null ? Integer.parseInt(pageParam) : 1;
        int offset = (page - 1) * limit;

        List<String> validColumns = List.of("title", "rating");
        List<String> validOrders = List.of("asc", "desc");
        StringBuilder orderClause = new StringBuilder();

        if (sort1 != null && validColumns.contains(sort1) && validOrders.contains(order1)) {
            String sort1Alias = sort1.equals("rating") ? "r." : "m.";
            orderClause.append(sort1Alias).append(sort1).append(" ").append(order1.toUpperCase());
        }
        if (sort2 != null && validColumns.contains(sort2) && validOrders.contains(order2)) {
            if (orderClause.length() > 0) orderClause.append(", ");
            String sort2Alias = sort2.equals("rating") ? "r." : "m.";
            orderClause.append(sort2Alias).append(sort2).append(" ").append(order2.toUpperCase());
        }

        try (Connection connection = dataSource.getConnection()) {
            String[] keywords = query == null ? new String[]{} : query.trim().split("\\s+|-");

            StringBuilder matchBuilder = new StringBuilder();
            for (int i = 0; i < keywords.length; i++) {
                matchBuilder.append("+").append(keywords[i]).append("*");
                if (i < keywords.length - 1) matchBuilder.append(" ");
            }

            String sql = """
                SELECT m.id, m.title, m.year, m.director, IFNULL(r.rating, 0) AS rating,
                       GROUP_CONCAT(DISTINCT g.name SEPARATOR ', ') AS genres,
                       GROUP_CONCAT(DISTINCT CONCAT(s.name, ':', s.id) ORDER BY s.name SEPARATOR ', ') AS star_pairs
                FROM movies m
                LEFT JOIN ratings r ON m.id = r.movieId
                LEFT JOIN genres_in_movies gim ON m.id = gim.movieId
                LEFT JOIN genres g ON gim.genreId = g.id
                LEFT JOIN stars_in_movies sim ON m.id = sim.movieId
                LEFT JOIN stars s ON sim.starId = s.id
                WHERE MATCH (m.title) AGAINST (? IN BOOLEAN MODE)
                GROUP BY m.id, m.title, m.year, m.director, r.rating
            """;

            if (orderClause.length() > 0) {
                sql += " ORDER BY " + orderClause.toString();
            } else {
                sql += " ORDER BY m.title ASC, r.rating ASC";
            }
            sql += " LIMIT ? OFFSET ?";

            System.out.println("THE SQL QUERY IS: " +sql);

            PreparedStatement ps = connection.prepareStatement(sql);
            ps.setString(1, matchBuilder.toString());
            ps.setInt(2, limit);
            ps.setInt(3, offset);

            ResultSet rs = ps.executeQuery();
            JsonArray results = new JsonArray();

            while (rs.next()) {
                JsonObject movieJson = new JsonObject();
                movieJson.addProperty("movie_id", rs.getString("id"));
                movieJson.addProperty("title", rs.getString("title"));
                movieJson.addProperty("year", rs.getInt("year"));
                movieJson.addProperty("director", rs.getString("director"));
                movieJson.addProperty("rating", rs.getFloat("rating"));

                if (rs.getString("genres") != null) {
                    String[] genres = rs.getString("genres").split(",");
                    JsonArray genreArray = new JsonArray();
                    for (String genre : genres) genreArray.add(genre.trim());
                    movieJson.add("genres", genreArray);
                }

                if (rs.getString("star_pairs") != null) {
                    String[] starPairs = rs.getString("star_pairs").split(",\s*");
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

                results.add(movieJson);
            }

            rs.close();
            ps.close();

            // Log to localhost log
            request.getServletContext().log("getting " + results.size() + " movies");

            // Write JSON string to output
            out.write(results.toString());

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
