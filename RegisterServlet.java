import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.security.MessageDigest;

@WebServlet("/RegisterServlet")
public class RegisterServlet extends HttpServlet {

    // Password la 'Secure Code' banavnyasathi hi method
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

        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String pass = request.getParameter("password");

        // Password hash karne (Mhanje DB madhe 2828 chya jagi secure code disel)
        String securePass = hashPassword(pass);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

            // Email check karne
            PreparedStatement check = con.prepareStatement("SELECT email FROM users WHERE email=?");
            check.setString(1, email);
            ResultSet rs = check.executeQuery();

            if (rs.next()) {
                response.sendRedirect("Register.html?error=already_registered");
            } else {
                // Secure password DB madhe insert karne
                PreparedStatement ps = con
                        .prepareStatement("INSERT INTO users(username, email, password) VALUES(?,?,?)");
                ps.setString(1, name);
                ps.setString(2, email);
                ps.setString(3, securePass);
                ps.executeUpdate();
                response.sendRedirect("login.html?msg=registered");
            }
            con.close();
        } catch (Exception e) {
            out.println(e);
        }
    }
}