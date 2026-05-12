import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/LogoutServlet")
public class LogoutServlet extends HttpServlet {
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // 1. Session get karne
        HttpSession session = request.getSession(false);
        
        if (session != null) {
            // 2. Session poornpane band/delete karne
            session.invalidate(); 
        }
        
        // 3. Login page var parat pathvne
        response.sendRedirect("login.html"); 
    }
}