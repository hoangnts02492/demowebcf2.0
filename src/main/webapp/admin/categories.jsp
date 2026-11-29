<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<jsp:include page="common/header.jsp" />

<div class="container-fluid px-0">
    <!-- Header -->
    <div class="row mb-4 align-items-center g-3">
        <div class="col-12 col-md-7">
            <h2 class="page-header-title">Danh Mục Đồ Uống</h2>
            <p class="page-header-subtitle">Quản lý nhóm thực đơn và theo dõi số lượng món thuộc từng danh mục tại The Cow Coffee.</p>
        </div>
        <div class="col-12 col-md-5 text-md-end d-flex flex-wrap justify-content-md-end gap-2">
            <a href="${pageContext.request.contextPath}/admin/drinks" class="btn btn-brand-outline btn-sm">
                <i class="bi bi-arrow-left me-1"></i>Danh sách thức uống
            </a>
            <a href="${pageContext.request.contextPath}/admin/drinks?action=new" class="btn btn-brand-primary btn-sm">
                <i class="bi bi-plus-circle me-1"></i>+ Thêm món mới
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

    <!-- Thống kê nhanh -->
    <div class="row g-4 mb-4">
        <div class="col-12 col-sm-6 col-md-4">
            <div class="stat-card d-flex align-items-center justify-content-between gap-3">
                <div>
                    <div class="stat-title pe-0">Tổng Danh Mục</div>
                    <div class="stat-number">${categories != null ? categories.size() : 0} nhóm</div>
                </div>
                <div class="stat-icon-badge is-emerald" aria-hidden="true">
                    <i class="bi bi-tags"></i>
                </div>
            </div>
        </div>
        <div class="col-12 col-sm-6 col-md-4">
            <div class="stat-card d-flex align-items-center justify-content-between gap-3">
                <div>
                    <div class="stat-title pe-0">Trạng Thái Thực Đơn</div>
                    <div class="stat-number" style="font-size: 1.35rem; color: var(--primary-color);">Đang hoạt động</div>
                </div>
                <div class="stat-icon-badge is-bronze" aria-hidden="true">
                    <i class="bi bi-cup-hot"></i>
                </div>
            </div>
        </div>
    </div>

    <!-- Bảng Danh Mục Đồ Uống -->
    <div class="custom-card mb-0">
        <div class="card-title-container flex-wrap gap-2">
            <h3 class="custom-card-title">Danh Sách Nhóm Thực Đơn</h3>
            <span class="badge rounded-pill px-3 py-1 fw-semibold" style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">
                ${categories != null ? categories.size() : 0} danh mục
            </span>
        </div>

        <div class="table-responsive">
            <table class="table custom-table align-middle">
                <thead>
                    <tr>
                        <th style="width: 110px;">Mã DM</th>
                        <th>Tên Danh Mục</th>
                        <th>Mô Tả</th>
                        <th class="text-center" style="width: 180px;">Số Lượng Món</th>
                        <th class="text-end" style="width: 180px;">Thao Tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:choose>
                        <c:when test="${not empty categories}">
                            <c:forEach var="cat" items="${categories}">
                                <c:set var="itemCount" value="${drinkCountByCategory[cat.maDanhMuc] != null ? drinkCountByCategory[cat.maDanhMuc] : 0}" />
                                <tr>
                                    <td>
                                        <span class="badge bg-light text-dark border fw-semibold">#${cat.maDanhMuc}</span>
                                    </td>
                                    <td>
                                        <div class="fw-bold" style="color: var(--text-dark);">${cat.tenDanhMuc}</div>
                                    </td>
                                    <td class="text-muted">
                                        ${not empty cat.moTa ? cat.moTa : '—'}
                                    </td>
                                    <td class="text-center">
                                        <span class="badge rounded-pill px-3 py-1 fw-semibold"
                                              style="background-color: rgba(0, 112, 74, 0.12); color: var(--primary-color);">
                                            ${itemCount} món
                                        </span>
                                    </td>
                                    <td class="text-end">
                                        <a href="${pageContext.request.contextPath}/admin/drinks"
                                           class="btn btn-sm btn-brand-outline">
                                            <i class="bi bi-list-ul me-1"></i>Xem món
                                        </a>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <tr>
                                <td colspan="5" class="p-0">
                                    <div class="empty-state-box">
                                        <i class="bi bi-tags empty-state-icon" aria-hidden="true"></i>
                                        <p class="mb-3">Chưa có danh mục đồ uống nào trong hệ thống.</p>
                                        <a href="${pageContext.request.contextPath}/admin/drinks" class="btn btn-sm btn-brand-primary">
                                            Quay lại Danh sách thức uống
                                        </a>
                                    </div>
                                </td>
                            </tr>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </div>
    </div>
</div>

<jsp:include page="common/footer.jsp" />
