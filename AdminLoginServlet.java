import java.io.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/AdminLoginServlet")
public class AdminLoginServlet extends HttpServlet {
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Form madhun password ghene
        String pass = request.getParameter("adminPass");

        // Ithe tumcha swatahcha password set kara (Database chi garaj nahi)
        String mySecretPass = "123";

        if (mySecretPass.equals(pass)) {
            // Jar password barobar asel tar session madhe 'isAdmin' save kara
            HttpSession session = request.getSession();
            session.setAttribute("isAdmin", "true");

            // Direct ViewOrdersServlet kade pathva
            response.sendRedirect("AdminDashboard");
        } else {
            response.sendRedirect("admin_login.html?error=wrong_pass");
        }
    }
}