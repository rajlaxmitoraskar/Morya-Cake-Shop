import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/AddToCartServlet")
public class AddToCartServlet extends HttpServlet {
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // Session check karne (Login ahe ki nahi pahanasathi)
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("userEmail") == null) {
            // User login nasel tr login page var pathvne
            response.sendRedirect("login.html?error=login_required");
        } else {
            // Login asel tr data get karne
            String email = (String) session.getAttribute("userEmail");
            String cake = request.getParameter("cake");
            String price = request.getParameter("price");
            String weight = request.getParameter("weight");

            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

                String query = "INSERT INTO cart (user_email, cake_name, price, weight) VALUES (?, ?, ?, ?)";
                PreparedStatement ps = con.prepareStatement(query);
                ps.setString(1, email);
                ps.setString(2, cake);
                ps.setString(3, price);
                ps.setString(4, weight);

                int result = ps.executeUpdate();

                if (result > 0) {
                    // Success message dakhvun punha menu var pathvne
                    response.sendRedirect("menu.html?msg=added&cake=" + java.net.URLEncoder.encode(cake, "UTF-8"));
                } else {
                    response.sendRedirect("menu.html?error=add_failed");
                }

                con.close();
            } catch (Exception e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }
}