<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<jsp:include page="common/header.jsp" />

<div class="container-fluid px-0">
    <!-- Header -->
    <div class="row mb-4 align-items-center g-3">
        <div class="col-12 col-md-7">
            <h2 class="page-header-title">
                <c:choose>
                    <c:when test="${isEdit}">Cập Nhật Món Đồ Uống</c:when>
                    <c:otherwise>Thêm Món Nước Mới</c:otherwise>
                </c:choose>
            </h2>
            <p class="page-header-subtitle">
                Điền đầy đủ thông tin, chọn danh mục, giá bán và hình ảnh hiển thị trên thực đơn QR.
            </p>
        </div>
        <div class="col-12 col-md-5 text-md-end d-flex flex-wrap justify-content-md-end gap-2">
            <a href="${pageContext.request.contextPath}/admin/drinks?view=categories" class="btn btn-brand-outline btn-sm">
                <i class="bi bi-tags me-1"></i>Danh mục đồ uống
            </a>
            <a href="${pageContext.request.contextPath}/admin/drinks" class="btn btn-brand-outline btn-sm">
                <i class="bi bi-arrow-left me-1"></i>Quay lại danh sách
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

    <div class="custom-card mb-0">
        <form id="drinkStandaloneForm" action="${pageContext.request.contextPath}/admin/drinks" method="post">
            <input type="hidden" name="view" value="form">
            <c:choose>
                <c:when test="${isEdit}">
                    <input type="hidden" name="action" value="update">
                    <input type="hidden" name="id" value="${selectedDrink.maSanPham}">
                </c:when>
                <c:otherwise>
                    <input type="hidden" name="action" value="insert">
                </c:otherwise>
            </c:choose>

            <div class="row g-4">
                <!-- Cột Trái: Thông tin cơ bản -->
                <div class="col-12 col-lg-7">
                    <div class="mb-3">
                        <label for="tenSanPham" class="form-label">Tên món nước <span class="text-danger">*</span></label>
                        <input type="text"
                               class="form-control"
                               id="tenSanPham"
                               name="tenSanPham"
                               placeholder="Ví dụ: Cà Phê Sữa Đá"
                               value="${selectedDrink.tenSanPham}"
                               required>
                    </div>

                    <div class="row g-3 mb-3">
                        <div class="col-12 col-md-6">
                            <label for="maDanhMuc" class="form-label">Danh mục thực đơn <span class="text-danger">*</span></label>
                            <select class="form-select" id="maDanhMuc" name="maDanhMuc" required>
                                <option value="" disabled ${empty selectedDrink ? 'selected' : ''}>-- Chọn danh mục --</option>
                                <c:forEach var="cat" items="${categories}">
                                    <option value="${cat.maDanhMuc}" ${selectedDrink.category.maDanhMuc == cat.maDanhMuc ? 'selected' : ''}>
                                        ${cat.tenDanhMuc}
                                    </option>
                                </c:forEach>
                            </select>
                        </div>

                        <div class="col-12 col-md-6">
                            <label for="giaCoBan" class="form-label">Giá cơ bản (đ) <span class="text-danger">*</span></label>
                            <input type="number"
                                   class="form-control"
                                   id="giaCoBan"
                                   name="giaCoBan"
                                   min="0"
                                   step="500"
                                   placeholder="Ví dụ: 29000"
                                   value="${isEdit ? String.format('%.0f', selectedDrink.giaCoBan) : ''}"
                                   required>
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="trangThai" class="form-label">Trạng thái bán</label>
                        <select class="form-select" id="trangThai" name="trangThai">
                            <option value="DangBan" ${empty selectedDrink || selectedDrink.trangThai == 'DangBan' ? 'selected' : ''}>Đang bán</option>
                            <option value="NgungBan" ${selectedDrink.trangThai == 'NgungBan' ? 'selected' : ''}>Ngừng bán</option>
                        </select>
                    </div>

                    <div class="mb-3">
                        <label for="moTa" class="form-label">Mô tả sản phẩm</label>
                        <textarea class="form-control"
                                  id="moTa"
                                  name="moTa"
                                  rows="4"
                                  placeholder="Mô tả nguyên liệu, hương vị món...">${selectedDrink.moTa}</textarea>
                    </div>
                </div>

                <!-- Cột Phải: Hình ảnh & Ảnh mẫu -->
                <div class="col-12 col-lg-5">
                    <div class="p-3 rounded-4 border h-100" style="background-color: var(--bg-canvas); border-color: var(--border-hairline) !important;">
                        <label for="hinhAnh" class="form-label d-block mb-2">
                            <i class="bi bi-image me-1" style="color: var(--primary-color);"></i>Hình ảnh đồ uống (.JPG, .PNG)
                        </label>

                        <div class="text-center p-3 mb-3 bg-white rounded-3 border">
                            <c:set var="previewSrc" value="https://images.unsplash.com/photo-1541167760496-1628856ab772?w=500" />
                            <c:if test="${not empty selectedDrink.hinhAnh}">
                                <c:choose>
                                    <c:when test="${selectedDrink.hinhAnh.startsWith('http') || selectedDrink.hinhAnh.startsWith('data:') || selectedDrink.hinhAnh.startsWith('/')}">
                                        <c:set var="previewSrc" value="${selectedDrink.hinhAnh}" />
                                    </c:when>
                                    <c:otherwise>
                                        <c:set var="previewSrc" value="${pageContext.request.contextPath}/admin/images/${selectedDrink.hinhAnh}" />
                                    </c:otherwise>
                                </c:choose>
                            </c:if>
                            <img id="drinkImagePreview"
                                 src="${previewSrc}"
                                 class="rounded-3 border shadow-sm mb-2"
                                 style="height: 150px; width: 150px; object-fit: cover;"
                                 alt="Xem trước ảnh món"
                                 onerror="this.onerror=null; this.src='${pageContext.request.contextPath}/images/${selectedDrink.hinhAnh}'; if(this.naturalWidth===0){this.src='https://images.unsplash.com/photo-1541167760496-1628856ab772?w=500';}">
                            <small class="d-block text-muted">Hiển thị trên thực đơn QR của khách hàng</small>
                        </div>

                        <div class="mb-3">
                            <label for="imageFileInput" class="form-label small text-muted mb-1">
                                1. Tải ảnh từ máy tính (.jpg, .png):
                            </label>
                            <input type="file"
                                   id="imageFileInput"
                                   accept="image/*"
                                   class="form-control form-control-sm"
                                   onchange="handleFileUpload(this)">
                        </div>

                        <div class="mb-3">
                            <label for="hinhAnh" class="form-label small text-muted mb-1">
                                2. Hoặc nhập tên file / dán URL ảnh:
                            </label>
                            <input type="text"
                                   class="form-control form-control-sm"
                                   id="hinhAnh"
                                   name="hinhAnh"
                                   placeholder="VD: caphasua.jpg, caphe_den.jpg"
                                   value="${selectedDrink.hinhAnh}"
                                   oninput="updateImagePreview(this.value)">
                        </div>

                        <div>
                            <span class="form-label small text-muted d-block mb-2">
                                3. Chọn nhanh ảnh mẫu có sẵn:
                            </span>
                            <div class="d-flex flex-wrap gap-2 p-2 bg-white rounded-3 border">
                                <button type="button" class="preset-img-card btn p-1 border rounded bg-white text-center"
                                        onclick="selectPresetImage('caphasua.jpg')" title="Cà phê sữa (caphasua.jpg)">
                                    <img src="${pageContext.request.contextPath}/admin/images/caphasua.jpg" alt="Cà phê sữa" class="rounded" style="width: 48px; height: 48px; object-fit: cover;" onerror="this.src='${pageContext.request.contextPath}/images/caphasua.jpg'">
                                    <small class="d-block text-truncate fw-semibold mt-1" style="max-width: 60px; font-size: 0.68rem;">caphasua.jpg</small>
                                </button>
                                <button type="button" class="preset-img-card btn p-1 border rounded bg-white text-center"
                                        onclick="selectPresetImage('caphe_den.jpg')" title="Cà phê đen">
                                    <img src="${pageContext.request.contextPath}/admin/images/caphe_den.jpg" alt="Cà phê đen" class="rounded" style="width: 48px; height: 48px; object-fit: cover;" onerror="this.src='${pageContext.request.contextPath}/images/caphe_den.jpg'">
                                    <small class="d-block text-truncate fw-semibold mt-1" style="max-width: 60px; font-size: 0.68rem;">caphe_den.jpg</small>
                                </button>
                                <button type="button" class="preset-img-card btn p-1 border rounded bg-white text-center"
                                        onclick="selectPresetImage('caphe_sua_da.jpg')" title="Cà phê sữa đá">
                                    <img src="${pageContext.request.contextPath}/admin/images/caphe_sua_da.jpg" alt="Cà phê sữa đá" class="rounded" style="width: 48px; height: 48px; object-fit: cover;" onerror="this.src='${pageContext.request.contextPath}/images/caphe_sua_da.jpg'">
                                    <small class="d-block text-truncate fw-semibold mt-1" style="max-width: 60px; font-size: 0.68rem;">caphe_sua.jpg</small>
                                </button>
                                <button type="button" class="preset-img-card btn p-1 border rounded bg-white text-center"
                                        onclick="selectPresetImage('tra_sua.jpg')" title="Trà sữa">
                                    <img src="${pageContext.request.contextPath}/admin/images/tra_sua.jpg" alt="Trà sữa" class="rounded" style="width: 48px; height: 48px; object-fit: cover;" onerror="this.src='${pageContext.request.contextPath}/images/tra_sua.jpg'">
                                    <small class="d-block text-truncate fw-semibold mt-1" style="max-width: 60px; font-size: 0.68rem;">tra_sua.jpg</small>
                                </button>
                                <button type="button" class="preset-img-card btn p-1 border rounded bg-white text-center"
                                        onclick="selectPresetImage('tra_dao.jpg')" title="Trà đào">
                                    <img src="${pageContext.request.contextPath}/admin/images/tra_dao.jpg" alt="Trà đào" class="rounded" style="width: 48px; height: 48px; object-fit: cover;" onerror="this.src='${pageContext.request.contextPath}/images/tra_dao.jpg'">
                                    <small class="d-block text-truncate fw-semibold mt-1" style="max-width: 60px; font-size: 0.68rem;">tra_dao.jpg</small>
                                </button>
                                <button type="button" class="preset-img-card btn p-1 border rounded bg-white text-center"
                                        onclick="selectPresetImage('caphe_sua_da.png')" title="Cà phê sữa đá PNG">
                                    <img src="${pageContext.request.contextPath}/admin/images/caphe_sua_da.png" alt="Cà phê sữa đá PNG" class="rounded" style="width: 48px; height: 48px; object-fit: cover;">
                                    <small class="d-block text-truncate fw-semibold mt-1" style="max-width: 60px; font-size: 0.68rem;">caphe_sua.png</small>
                                </button>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="d-flex flex-wrap justify-content-end gap-2 mt-4 pt-3 border-top">
                <a href="${pageContext.request.contextPath}/admin/drinks" class="btn btn-brand-outline px-4">
                    Hủy bỏ
                </a>
                <button type="submit" id="saveDrinkBtn" class="btn btn-brand-primary px-4">
                    <i class="bi bi-check2-circle me-1"></i>
                    <span id="saveDrinkBtnText">${isEdit ? 'Lưu cập nhật món' : 'Thêm món vào thực đơn'}</span>
                </button>
            </div>
        </form>
    </div>
</div>

<script>
    function handleFileUpload(input) {
        if (input.files && input.files[0]) {
            const file = input.files[0];
            const reader = new FileReader();
            reader.onload = function (e) {
                const img = new Image();
                img.onload = function () {
                    const canvas = document.createElement('canvas');
                    let width = img.width;
                    let height = img.height;
                    const maxDim = 600;

                    if (width > maxDim || height > maxDim) {
                        if (width > height) {
                            height = Math.round((height * maxDim) / width);
                            width = maxDim;
                        } else {
                            width = Math.round((width * maxDim) / height);
                            height = maxDim;
                        }
                    }

                    canvas.width = width;
                    canvas.height = height;
                    const ctx = canvas.getContext('2d');
                    ctx.drawImage(img, 0, 0, width, height);

                    const compressedDataUrl = canvas.toDataURL('image/jpeg', 0.85);
                    document.getElementById('hinhAnh').value = compressedDataUrl;
                    updateImagePreview(compressedDataUrl);
                };
                img.src = e.target.result;
            };
            reader.readAsDataURL(file);
        }
    }

    function selectPresetImage(url) {
        document.getElementById('hinhAnh').value = url;
        updateImagePreview(url);
    }

    function updateImagePreview(val) {
        const preview = document.getElementById('drinkImagePreview');
        if (!preview) return;
        if (!val || val.trim() === '') {
            preview.src = 'https://images.unsplash.com/photo-1541167760496-1628856ab772?w=500';
        } else if (val.startsWith('http') || val.startsWith('data:') || val.startsWith('/')) {
            preview.src = val;
        } else {
            preview.src = '${pageContext.request.contextPath}/admin/images/' + val;
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        const form = document.getElementById('drinkStandaloneForm');
        const submitBtn = document.getElementById('saveDrinkBtn');
        const btnText = document.getElementById('saveDrinkBtnText');
        if (form && submitBtn && btnText) {
            form.addEventListener('submit', function () {
                submitBtn.disabled = true;
                btnText.innerHTML = '<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span>Đang lưu...';
            });
        }
    });
</script>

<jsp:include page="common/footer.jsp" />
