import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

@WebServlet("/api/add-movie")
public class AddMovieServlet extends HttpServlet {

    private DataSource dataSource;

    public void init(ServletConfig config) throws ServletException {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String title = request.getParameter("title");
        Integer year = Integer.parseInt(request.getParameter("year"));
        String director = request.getParameter("director");
        String star = request.getParameter("star");
        String genre = request.getParameter("genre");

        JsonObject jsonResponse = new JsonObject();

        try (Connection connection = dataSource.getConnection()) {
            try {
                connection.setAutoCommit(false);
                String movieQuery = "CALL add_movie(?, ?, ?, ?, ?, @temp_movie, @temp_star, @temp_genre)";
                PreparedStatement movieStatement = connection.prepareStatement(movieQuery);
                movieStatement.setString(1, title);
                movieStatement.setInt(2, year);
                movieStatement.setString(3, director);
                movieStatement.setString(4, star);
                movieStatement.setString(5, genre);

                movieStatement.executeUpdate();
                connection.commit();

                Statement movieIdStatement = connection.createStatement();
                ResultSet movieIdSet = movieIdStatement.executeQuery("SELECT @temp_movie AS temp_movie");
                if (movieIdSet.next()) {
                    String movieId = movieIdSet.getString("temp_movie");
                    jsonResponse.addProperty("movieId", movieId);
                }
                movieIdSet.close();
                movieIdStatement.close();

                Statement starIdStatement = connection.createStatement();
                ResultSet starIdSet = starIdStatement.executeQuery("SELECT @temp_star AS temp_star");
                if (starIdSet.next()) {
                    String starId =  starIdSet.getString("temp_star");
                    jsonResponse.addProperty("starId", starId);
                }
                starIdSet.close();
                starIdStatement.close();

                Statement genreIdStatement = connection.createStatement();
                ResultSet genreIdSet = genreIdStatement.executeQuery("SELECT @temp_genre AS temp_genre");
                if (genreIdSet.next()) {
                    String genreId = genreIdSet.getString("temp_genre");
                    jsonResponse.addProperty("genreId", genreId);
                }
                genreIdSet.close();
                genreIdStatement.close();

                movieStatement.close();

                jsonResponse.addProperty("status", "success");
                jsonResponse.addProperty("message", "success");
            } catch (SQLException e) {
                request.getServletContext().log("Error: ", e);
                request.getServletContext().log("Transaction is being rolled back");
                connection.rollback();
                jsonResponse.addProperty("status", "fail");
                jsonResponse.addProperty("message", e.getMessage());
            }
            connection.close();
        } catch (Exception e) {
            request.getServletContext().log("Error: ", e);
            jsonResponse.addProperty("success", "fail");
            jsonResponse.addProperty("message", "Failed to connect to database");
        }

        response.getWriter().write(jsonResponse.toString());
    }
}
