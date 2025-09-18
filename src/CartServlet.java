import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

@WebServlet(name = "CartServlet", urlPatterns = "/api/shopping-cart")
public class CartServlet extends HttpServlet {

    private DataSource dataSource;

    public void init() {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/moviedb");
        } catch (NamingException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        String movieId = request.getParameter("movieId");
        String deltaParam = request.getParameter("delta");
        String remove = request.getParameter("remove");

        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
        }
        if (remove != null && remove.equals("true")) {
            cart.remove(movieId);
        } else {
            int delta = (deltaParam != null) ? Integer.parseInt(deltaParam) : 1;
            int newQuantity = cart.getOrDefault(movieId, 0) + delta;
            if (newQuantity <= 0) {
                cart.remove(movieId);
            } else {
                cart.put(movieId, newQuantity);
            }
        }

        session.setAttribute("cart", cart);

        System.out.println("------ CartServlet Debugging ------");
        System.out.println("Current Cart: " + cart.toString());
        System.out.println("-----------------------------------");

        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("status", "success");
        response.setContentType("application/json");
        response.getWriter().write(jsonObject.toString());
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");

        if (cart == null) {
            cart = new HashMap<>();
        }

        System.out.println("------ CartServlet Debugging ------");
        System.out.println("Current Cart: " + cart.toString());
        System.out.println("-----------------------------------");

        JsonArray cartArray = new JsonArray();

        try (Connection connection = dataSource.getConnection()) {
            for (Map.Entry<String, Integer> entry : cart.entrySet()) {
                String movieId = entry.getKey();
                int quantity = entry.getValue();

                String query = "SELECT id, title, price FROM movies WHERE id = ?";
                PreparedStatement preparedStatement = connection.prepareStatement(query);
                preparedStatement.setString(1, movieId);

                ResultSet resultSet = preparedStatement.executeQuery();

                if (resultSet.next()) {
                    JsonObject movie = new JsonObject();
                    movie.addProperty("id", resultSet.getString("id"));
                    movie.addProperty("title", resultSet.getString("title"));
                    movie.addProperty("price", resultSet.getFloat("price"));
                    movie.addProperty("quantity", quantity);
                    cartArray.add(movie);
                }

                resultSet.close();
                preparedStatement.close();
            }

            response.setContentType("application/json");
            PrintWriter out = response.getWriter();
            out.write(cartArray.toString());
            response.setStatus(200);
            out.close();
        } catch (Exception e) {
            response.setStatus(500);
            JsonObject error = new JsonObject();
            error.addProperty("errorMessage", e.getMessage());
            response.getWriter().write(error.toString());
        }
    }

}
