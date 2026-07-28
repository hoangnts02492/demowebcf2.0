package controller.admin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Servlet xử lý Đăng nhập (Login) và Đăng xuất (Logout) của khu vực quản trị và nhân viên.
 * Hỗ trợ duy trì quyền Admin kể cả khi đăng nhập song song tài khoản Nhân viên trên cùng trình duyệt.
 */
@WebServlet(urlPatterns = {"/admin/login", "/admin/logout"})
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        
        if ("/admin/logout".equals(path)) {
            // Nghiệp vụ đăng xuất: Xóa hoàn toàn session
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            // Chuyển hướng về trang login
            response.sendRedirect(request.getContextPath() + "/admin/login");
        } else {
            // Nếu người dùng đã đăng nhập sẵn trong session hiện tại
            HttpSession session = request.getSession(false);
            if (session != null) {
                boolean hasAdminPrivilege = Boolean.TRUE.equals(session.getAttribute("hasAdminAccess")) ||
                        "ADMIN".equalsIgnoreCase((String) session.getAttribute("userRole")) ||
                        "admin@qrcoffee.com".equalsIgnoreCase((String) session.getAttribute("adminEmail")) ||
                        "admin@qrcoffee.com".equalsIgnoreCase((String) session.getAttribute("adminUser"));

                boolean loggedIn = session.getAttribute("adminUser") != null || session.getAttribute("staffUser") != null;

                if (hasAdminPrivilege) {
                    response.sendRedirect(request.getContextPath() + "/admin/dashboard");
                    return;
                } else if (loggedIn) {
                    response.sendRedirect(request.getContextPath() + "/staff/orders");
                    return;
                }
            }

            // Nghiệp vụ hiển thị trang đăng nhập
            request.getRequestDispatcher("/admin/login.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email != null) {
            email = email.trim();
        }
        if (password != null) {
            password = password.trim();
        }

        dao.UserDao userDao = new dao.UserDao();
        entity.User user = userDao.findByEmail(email);

        // Kiểm tra thông tin đăng nhập từ cơ sở dữ liệu
        if (user != null && user.getMatKhau().equals(password) && "HoatDong".equals(user.getTrangThai())) {
            
            // Lấy session hiện tại hoặc tạo mới
            HttpSession session = request.getSession(true);
            
            String role = "NHANVIEN";
            if (user.getRole() != null && user.getRole().getMaVaiTro() != null) {
                role = user.getRole().getMaVaiTro().trim();
            }
            
            boolean isAdminUser = "admin@qrcoffee.com".equalsIgnoreCase(email) || 
                                  "ADMIN".equalsIgnoreCase(role) || 
                                  "QUANLY".equalsIgnoreCase(role);

            if (isAdminUser) {
                session.setAttribute("hasAdminAccess", true);
                session.setAttribute("adminEmail", email);
                session.setAttribute("adminUser", email);
                session.setAttribute("adminName", user.getHoTen());
                session.setAttribute("adminAvatar", user.getHinhAnh());
                session.setAttribute("userRole", "ADMIN");
                session.setMaxInactiveInterval(-1);

                response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            } else {
                session.setAttribute("staffUser", email);
                session.setAttribute("staffName", user.getHoTen());
                session.setAttribute("staffRole", "NHANVIEN");
                
                // Nếu chưa có quyền Admin trong Session, gán mốc mặc định cho Staff
                if (!Boolean.TRUE.equals(session.getAttribute("hasAdminAccess"))) {
                    session.setAttribute("adminUser", email);
                    session.setAttribute("adminName", user.getHoTen());
                    session.setAttribute("adminAvatar", user.getHinhAnh());
                    session.setAttribute("userRole", "NHANVIEN");
                }
                session.setMaxInactiveInterval(-1);

                response.sendRedirect(request.getContextPath() + "/staff/orders");
            }
        } else {
            // Đăng nhập thất bại: Quay lại trang đăng nhập và hiển thị lỗi
            request.setAttribute("errorMessage", "Email, mật khẩu không chính xác hoặc tài khoản đã bị khóa!");
            request.setAttribute("oldEmail", email); // Giữ lại email đã nhập
            request.getRequestDispatcher("/admin/login.jsp").forward(request, response);
        }
    }
}
