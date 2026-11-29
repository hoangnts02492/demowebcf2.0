<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<jsp:include page="common/header.jsp" />

<div class="container-fluid px-0">
    <!-- Header -->
    <div class="row mb-4 align-items-center g-3">
        <div class="col-12 col-md-7">
            <h2 class="page-header-title">Phân Quyền Vai Trò</h2>
            <p class="page-header-subtitle">Theo dõi danh sách vai trò, số lượng nhân sự được gán quyền và phạm vi truy cập hệ thống.</p>
        </div>
        <div class="col-12 col-md-5 text-md-end d-flex flex-wrap justify-content-md-end gap-2">
            <a href="${pageContext.request.contextPath}/admin/attendance" class="btn btn-brand-outline btn-sm">
                <i class="bi bi-calendar-check me-1"></i>Chấm công &amp; Ca làm
            </a>
            <a href="${pageContext.request.contextPath}/admin/employees" class="btn btn-brand-primary btn-sm">
                <i class="bi bi-people me-1"></i>Quản lý nhân sự
            </a>
        </div>
    </div>

    <!-- Thông báo lỗi nếu có -->
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger alert-dismissible fade show border-0 shadow-sm mb-4" role="alert" style="border-radius: 12px;">
            <i class="bi bi-exclamation-triangle-fill me-2"></i>${errorMessage}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
        </div>
    </c:if>

    <!-- Thẻ tổng hợp theo từng vai trò -->
    <c:choose>
        <c:when test="${not empty roles}">
            <div class="row g-4 mb-4">
                <c:forEach var="role" items="${roles}">
                    <c:set var="staffCount" value="${userCountByRole[role.maVaiTro] != null ? userCountByRole[role.maVaiTro] : 0}" />
                    <div class="col-12 col-md-6">
                        <div class="stat-card d-flex align-items-center justify-content-between gap-3">
                            <div>
                                <div class="d-flex align-items-center gap-2 mb-2">
                                    <span class="badge rounded-pill px-3 py-1 fw-bold"
                                          style="${role.maVaiTro == 'ADMIN' ? 'background-color: rgba(181, 131, 90, 0.16); color: var(--text-dark);' : 'background-color: rgba(0, 112, 74, 0.12); color: var(--primary-color);'}">
                                        ${role.maVaiTro}
                                    </span>
                                    <span class="text-muted small fw-semibold">${role.tenVaiTro}</span>
                                </div>
                                <div class="stat-number">${staffCount} nhân sự</div>
                                <small class="text-muted d-block mt-1">
                                    <c:choose>
                                        <c:when test="${role.maVaiTro == 'ADMIN'}">Toàn quyền quản trị hệ thống, thực đơn, nhân sự và doanh thu.</c:when>
                                        <c:otherwise>Quyền xử lý đơn hàng tại quầy/bếp và điểm danh chấm công.</c:otherwise>
                                    </c:choose>
                                </small>
                            </div>
                            <div class="stat-icon-badge ${role.maVaiTro == 'ADMIN' ? 'is-bronze' : 'is-emerald'}" aria-hidden="true">
                                <i class="bi ${role.maVaiTro == 'ADMIN' ? 'bi-shield-lock' : 'bi-person-badge'}"></i>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:when>
        <c:otherwise>
            <div class="custom-card mb-4">
                <div class="empty-state-box">
                    <i class="bi bi-shield-exclamation empty-state-icon" aria-hidden="true"></i>
                    <p class="mb-3">Chưa có vai trò phân quyền nào được cấu hình trong hệ thống.</p>
                    <a href="${pageContext.request.contextPath}/admin/employees" class="btn btn-sm btn-brand-primary">
                        Quay lại Danh sách nhân viên
                    </a>
                </div>
            </div>
        </c:otherwise>
    </c:choose>

    <!-- Ma trận quyền hạn chi tiết -->
    <div class="custom-card mb-0">
        <div class="card-title-container flex-wrap gap-2">
            <h3 class="custom-card-title">Ma Trận Phân Quyền Hệ Thống</h3>
            <span class="badge rounded-pill px-3 py-1 fw-semibold" style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">
                Chuẩn kiểm soát truy cập theo vai trò
            </span>
        </div>

        <div class="table-responsive">
            <table class="table custom-table align-middle">
                <thead>
                    <tr>
                        <th>Phân Hệ / Chức Năng</th>
                        <th>Đường Dẫn</th>
                        <th class="text-center" style="width: 170px;">ADMIN (Quản Trị)</th>
                        <th class="text-center" style="width: 170px;">NHANVIEN (Nhân Viên)</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td class="fw-semibold">Tổng quan &amp; Thống kê doanh thu</td>
                        <td><code>/admin/dashboard</code>, <code>/admin/revenue</code></td>
                        <td class="text-center"><span class="badge-active">Toàn quyền</span></td>
                        <td class="text-center"><span class="badge-inactive">Không truy cập</span></td>
                    </tr>
                    <tr>
                        <td class="fw-semibold">Quản lý thức uống, danh mục &amp; bàn QR</td>
                        <td><code>/admin/drinks</code>, <code>/admin/tables</code></td>
                        <td class="text-center"><span class="badge-active">Toàn quyền</span></td>
                        <td class="text-center"><span class="badge-inactive">Không truy cập</span></td>
                    </tr>
                    <tr>
                        <td class="fw-semibold">Quản lý nhân sự, chấm công &amp; khách hàng</td>
                        <td><code>/admin/employees</code>, <code>/admin/attendance</code>, <code>/admin/customers</code></td>
                        <td class="text-center"><span class="badge-active">Toàn quyền</span></td>
                        <td class="text-center"><span class="badge-inactive">Không truy cập</span></td>
                    </tr>
                    <tr>
                        <td class="fw-semibold">Quản lý hóa đơn chi tiết</td>
                        <td><code>/admin/invoices</code></td>
                        <td class="text-center"><span class="badge-active">Toàn quyền</span></td>
                        <td class="text-center"><span class="badge-inactive">Không truy cập</span></td>
                    </tr>
                    <tr>
                        <td class="fw-semibold">Nhận &amp; xử lý đơn hàng khách đặt qua QR</td>
                        <td><code>/staff/orders</code>, <code>/staff/history</code></td>
                        <td class="text-center"><span class="badge-active">Cho phép</span></td>
                        <td class="text-center"><span class="badge-active">Toàn quyền nghiệp vụ</span></td>
                    </tr>
                    <tr>
                        <td class="fw-semibold">Điểm danh &amp; chấm công ca làm cá nhân</td>
                        <td><code>/staff/attendance</code></td>
                        <td class="text-center"><span class="badge-active">Cho phép</span></td>
                        <td class="text-center"><span class="badge-active">Toàn quyền cá nhân</span></td>
                    </tr>
                </tbody>
            </table>
        </div>
    </div>
</div>

<jsp:include page="common/footer.jsp" />
