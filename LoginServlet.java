import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.security.MessageDigest;

@WebServlet("/LoginServlet")
public class LoginServlet extends HttpServlet {

    // Login chya veli password hash check karnyasathi hi method
    public String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                    hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return null;
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String email = request.getParameter("username"); // HTML madhil email field
        String pass = request.getParameter("password");

        // Input password hash karne match karnyaysathi
        String hashedInputPass = hashPassword(pass);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Connection string madhe tumcha password asel tr to "" chya jagi taka
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

            PreparedStatement ps = con.prepareStatement("SELECT * FROM users WHERE email=?");
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                // Database madhla hashed password ani input password match karne
                if (rs.getString("password").equals(hashedInputPass)) {

                    // SESSION START KARNE
                    HttpSession session = request.getSession();

                    // AddToCartServlet sathi email session madhe save karne
                    session.setAttribute("userEmail", email);
                    session.setAttribute("user", rs.getString("username"));

                    // Login nantar menu page var pathvne जेणेकरून user खरेदी करू शकेल
                    response.sendRedirect("menu.html");

                } else {
                    response.sendRedirect("login.html?error=incorrect_password");
                }
            } else {
                // User register nasel tr Register.html var pathvne
                response.sendRedirect("login.html?error=user_not_found");
            }
            con.close();
        } catch (Exception e) {
            out.println(e);
        }
    }
}