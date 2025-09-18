import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Servlet Filter implementation class LoginFilter
 */
@WebFilter(filterName = "LoginFilter", urlPatterns = "/*")
public class LoginFilter implements Filter {
    private final ArrayList<String> allowedURIs = new ArrayList<>();
    private final ArrayList<String> employeeURIS = new ArrayList<>();

    /**
     * @see Filter#doFilter(ServletRequest, ServletResponse, FilterChain)
     */
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Check if this URL is allowed to access without logging in
        if (this.isUrlAllowedWithoutLogin(httpRequest.getRequestURI())) {
            // Keep default action: pass along the filter chain
            chain.doFilter(request, response);
            return;
        }

        // Redirect to login page if the "user" attribute doesn't exist in session
//        if (httpRequest.getSession().getAttribute("user") == null) {
//            httpResponse.sendRedirect("login.html");
//            System.out.println("Login Failed cause of Wrong Condition");
//            System.out.println(this.isEmployeeUrl(httpRequest.getRequestURI()));
//        } else if (this.isEmployeeUrl(httpRequest.getRequestURI()) && httpRequest.getSession().getAttribute("employee") == null){
//            httpResponse.sendRedirect("/_dashboard/login.html");
//            System.out.println("Correct Login Failed cause of Wrong Condition");
//        } else {
//            chain.doFilter(request, response);
//        }

        if (this.isEmployeeUrl(httpRequest.getRequestURI())) {
            if (httpRequest.getSession().getAttribute("employee") == null) {
                System.out.println("Not an employee. Redirecting to employee login page.");
                httpResponse.sendRedirect("/_dashboard/login.html");
                return;
            }
        }
        else {
            if (httpRequest.getSession().getAttribute("user") == null) {
                httpResponse.sendRedirect("login.html");
                return;
            }
        }
        chain.doFilter(request, response);


    }

    private boolean isUrlAllowedWithoutLogin(String requestURI) {
        /*
         Setup your own rules here to allow accessing some resources without logging in
         Always allow your own login related requests(html, js, servlet, etc..)
         You might also want to allow some CSS files, etc..
         */
        return allowedURIs.stream().anyMatch(requestURI.toLowerCase()::endsWith);
    }

    private boolean isEmployeeUrl(String requestURI) {
        return employeeURIS.stream().anyMatch(requestURI.toLowerCase()::endsWith);
    }

    public void init(FilterConfig fConfig) {
        allowedURIs.add("login.html");
        allowedURIs.add("login.js");
        allowedURIs.add("api/login");

        allowedURIs.add("_dashboard/login.html");
        allowedURIs.add("_dashboard/login.js");
        allowedURIs.add("api/dashboard-login");

        employeeURIS.add("_dashboard/operations.html");
        employeeURIS.add("_dashboard/operations.js");

        employeeURIS.add("/api/metadata");
        employeeURIS.add("/api/add-star");
        employeeURIS.add("/api/add-movie");
    }

    public void destroy() {
        // ignored.
    }

}