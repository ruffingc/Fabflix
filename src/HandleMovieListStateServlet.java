import com.google.gson.JsonObject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet(name = "HandleMovieListStateServlet", urlPatterns = "/api/handle-movie-list-state")
public class HandleMovieListStateServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        HttpSession session = request.getSession();

        // Retrieve and store the movie list query in session
        String movieListQuery = request.getParameter("movieListQuery");
        if (movieListQuery != null) {
            session.setAttribute("movieListQuery", movieListQuery);
            System.out.println("POST: Stored movieListQuery = " + movieListQuery);
        }

        // Send a confirmation JSON
        JsonObject jsonResponse = new JsonObject();
        jsonResponse.addProperty("status", "saved");
        response.getWriter().write(jsonResponse.toString());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json");
        HttpSession session = request.getSession();

        // Retrieve the stored query from session
        String movieListQuery = (String) session.getAttribute("movieListQuery");
        if (movieListQuery == null) {
            movieListQuery = "";
        }
        System.out.println("GET: Retrieved movieListQuery = " + movieListQuery);

        // Return it as JSON
        JsonObject jsonResponse = new JsonObject();
        jsonResponse.addProperty("movieListQuery", movieListQuery);
        response.getWriter().write(jsonResponse.toString());
    }
}
