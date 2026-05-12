import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/DeleteCartItemServlet")
public class DeleteCartItemServlet extends HttpServlet {
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // URL मधून cartId parameter milvne
        String cartId = request.getParameter("cartId");

        // Session check karne ki user login ahe ki nahi
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userEmail") == null) {
            response.sendRedirect("login.html");
            return;
        }

        // Session madhun user cha email ghene
        String email = (String) session.getAttribute("userEmail");

        try {
            // Database connection chi tyari
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

            // SQL Query: cart_id vaprun unique item delete karne
            PreparedStatement ps = con.prepareStatement("DELETE FROM cart WHERE cart_id=? AND user_email=?");
            ps.setString(1, cartId);
            ps.setString(2, email);

            // Query execute karne
            ps.executeUpdate();

            // Connection close karne
            con.close();

            // Item delete jhalyavar parat Cart chya page var pathvne
            response.sendRedirect("ViewCartServlet");

        } catch (Exception e) {
            // Error alyas ती screen var dakhvne
            response.getWriter().println("Error: " + e.getMessage());
        }
    }
}