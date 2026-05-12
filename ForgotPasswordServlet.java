import java.io.*;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.security.MessageDigest;

@WebServlet("/ForgotPasswordServlet")
public class ForgotPasswordServlet extends HttpServlet {

    // Password hash check karnyasathi hi method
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

        String email = request.getParameter("email");
        String newPassword = request.getParameter("new_password");

        String hashedNewPassword = hashPassword(newPassword);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/morya_db", "root", "");

            // 1. Check if email exists
            PreparedStatement checkStmt = con.prepareStatement("SELECT * FROM users WHERE email=?");
            checkStmt.setString(1, email);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                // 2. Update password
                PreparedStatement updateStmt = con.prepareStatement("UPDATE users SET password=? WHERE email=?");
                updateStmt.setString(1, hashedNewPassword);
                updateStmt.setString(2, email);
                int result = updateStmt.executeUpdate();

                if (result > 0) {
                    response.sendRedirect("login.html?msg=pwd_reset");
                } else {
                    response.sendRedirect("forgot_password.html?error=update_failed");
                }
            } else {
                // Email not found
                response.sendRedirect("forgot_password.html?error=email_not_found");
            }
            con.close();
        } catch (Exception e) {
            response.sendRedirect("forgot_password.html?error=db_error");
        }
    }
}
