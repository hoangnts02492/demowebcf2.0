<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<style>
    .chat-workspace-shell {
        background-color: #ffffff;
        border: 1px solid rgba(45, 26, 18, 0.10);
        border-radius: 16px;
        box-shadow: 0 4px 18px rgba(45, 26, 18, 0.05);
        overflow: hidden;
        min-height: 620px;
    }

    .chat-sidebar-pane {
        border-right: 1px solid rgba(45, 26, 18, 0.10);
        background-color: #fcfaf7;
        display: flex;
        flex-direction: column;
        height: 640px;
    }

    .chat-thread-pane {
        display: flex;
        flex-direction: column;
        height: 640px;
        background-color: #ffffff;
    }

    .chat-filter-pill {
        border: 1px solid rgba(45, 26, 18, 0.12);
        background-color: #ffffff;
        color: #2d1a12;
        font-size: 0.8rem;
        font-weight: 600;
        border-radius: 999px;
        padding: 5px 12px;
        cursor: pointer;
        transition: all 0.15s ease;
    }

    .chat-filter-pill.active {
        background-color: #00704a;
        border-color: #00704a;
        color: #ffffff;
    }

    .chat-session-list {
        flex: 1 1 auto;
        overflow-y: auto;
    }

    .chat-session-item {
        width: 100%;
        text-align: left;
        background: transparent;
        border: none;
        border-bottom: 1px solid rgba(45, 26, 18, 0.08);
        padding: 13px 16px;
        cursor: pointer;
        transition: background-color 0.15s ease;
    }

    .chat-session-item:hover {
        background-color: #f3efe8;
    }

    .chat-session-item.is-active {
        background-color: #e6f4ee;
        border-left: 4px solid #00704a;
        padding-left: 12px;
    }

    .chat-session-item.has-unread {
        background-color: #fffbf2;
    }

    .chat-messages-box {
        flex: 1 1 auto;
        overflow-y: auto;
        padding: 18px 20px;
        background-color: #f8f6f2;
        display: flex;
        flex-direction: column;
        gap: 12px;
    }

    .staff-msg-row {
        display: flex;
        flex-direction: column;
        max-width: 78%;
    }

    .staff-msg-row.from-customer {
        align-self: flex-start;
        align-items: flex-start;
    }

    .staff-msg-row.from-staff {
        align-self: flex-end;
        align-items: flex-end;
    }

    .staff-msg-meta {
        font-size: 0.74rem;
        color: #6e625e;
        font-weight: 600;
        margin-bottom: 4px;
        padding: 0 4px;
    }

    .staff-msg-bubble {
        padding: 10px 14px;
        border-radius: 16px;
        font-size: 0.93rem;
        line-height: 1.45;
        white-space: pre-wrap;
        word-break: break-word;
        box-shadow: 0 2px 8px rgba(45, 26, 18, 0.05);
    }

    .staff-msg-row.from-customer .staff-msg-bubble {
        background-color: #ffffff;
        color: #2d1a12;
        border: 1px solid rgba(45, 26, 18, 0.10);
        border-bottom-left-radius: 4px;
    }

    .staff-msg-row.from-staff .staff-msg-bubble {
        background-color: #00704a;
        color: #ffffff;
        border-bottom-right-radius: 4px;
    }

    .staff-dish-pill {
        display: inline-flex;
        align-items: center;
        gap: 5px;
        background-color: #e6f4ee;
        color: #134e38;
        border: 1px solid rgba(0, 112, 74, 0.25);
        border-radius: 999px;
        padding: 2px 10px;
        font-size: 0.76rem;
        font-weight: 700;
        margin-bottom: 6px;
    }

    .staff-quick-replies {
        padding: 8px 16px;
        background-color: #ffffff;
        border-top: 1px solid rgba(45, 26, 18, 0.08);
        display: flex;
        gap: 8px;
        overflow-x: auto;
    }

    .staff-quick-btn {
        border: 1px solid rgba(45, 26, 18, 0.14);
        background-color: #f8f6f2;
        color: #2d1a12;
        border-radius: 999px;
        padding: 5px 12px;
        font-size: 0.78rem;
        font-weight: 600;
        white-space: nowrap;
        cursor: pointer;
        transition: all 0.15s ease;
    }

    .staff-quick-btn:hover {
        background-color: #00704a;
        border-color: #00704a;
        color: #ffffff;
    }

    @media (max-width: 991.98px) {
        .chat-sidebar-pane {
            height: 320px;
            border-right: none;
            border-bottom: 1px solid rgba(45, 26, 18, 0.10);
        }
        .chat-thread-pane {
            height: 500px;
        }
    }
</style>

<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
    <div>
        <h1 class="fw-bold mb-1" style="font-size: 1.75rem; color: #2d1a12;">
            <i class="bi bi-chat-dots-fill me-2" style="color: #00704a;"></i>Chat Hỗ Trợ Khách Hàng
        </h1>
        <p class="mb-0" style="color: #6e625e;">
            Trao đổi trực tiếp và giải đáp nhanh mong muốn về món ăn, độ ngọt, đá, topping hoặc dị ứng cho khách hàng.
        </p>
    </div>
    <div class="d-flex align-items-center gap-2">
        <span class="badge rounded-pill px-3 py-2" style="background-color: #e6f4ee; color: #134e38; border: 1px solid rgba(0, 112, 74, 0.25);">
            <i class="bi bi-broadcast me-1"></i>Đang mở: <strong id="chatOpenSessionCount">0</strong>
        </span>
        <span class="badge rounded-pill px-3 py-2 bg-danger-subtle text-danger border border-danger-subtle">
            <i class="bi bi-envelope-exclamation me-1"></i>Chưa đọc: <strong id="chatTotalUnreadHeader">${totalChatUnread != null ? totalChatUnread : 0}</strong>
        </span>
    </div>
</div>

<div class="chat-workspace-shell">
    <div class="row g-0">
        <!-- Cột trái: Danh sách cuộc trò chuyện -->
        <div class="col-12 col-lg-4 chat-sidebar-pane">
            <div class="p-3 border-bottom bg-white" style="border-color: rgba(45, 26, 18, 0.10) !important;">
                <div class="input-group input-group-sm mb-2">
                    <span class="input-group-text bg-light border-end-0"><i class="bi bi-search text-muted"></i></span>
                    <input type="text"
                           id="staffChatSearchInput"
                           class="form-control bg-light border-start-0"
                           placeholder="Tìm theo bàn, tên khách, SĐT, nội dung...">
                </div>
                <div class="d-flex gap-2 flex-wrap">
                    <button type="button" class="chat-filter-pill active" data-status="DangMo" onclick="setStaffChatFilter('DangMo', this)">Đang mở</button>
                    <button type="button" class="chat-filter-pill" data-status="All" onclick="setStaffChatFilter('All', this)">Tất cả</button>
                    <button type="button" class="chat-filter-pill" data-status="DaDong" onclick="setStaffChatFilter('DaDong', this)">Đã xong</button>
                </div>
            </div>

            <div id="staffChatSessionList" class="chat-session-list">
                <div class="text-center py-5 text-muted small">
                    <div class="spinner-border spinner-border-sm text-success mb-2" role="status"></div>
                    <div>Đang tải danh sách trò chuyện...</div>
                </div>
            </div>
        </div>

        <!-- Cột phải: Nội dung cuộc trò chuyện -->
        <div class="col-12 col-lg-8 chat-thread-pane">
            <!-- Trạng thái chưa chọn hội thoại -->
            <div id="staffChatEmptyPane" class="h-100 d-flex flex-column align-items-center justify-content-center text-center p-4">
                <div class="rounded-circle d-flex align-items-center justify-content-center mb-3"
                     style="width: 72px; height: 72px; background-color: #e6f4ee; color: #00704a;">
                    <i class="bi bi-chat-square-text fs-2"></i>
                </div>
                <h5 class="fw-bold mb-1" style="color: #2d1a12;">Chọn một cuộc trò chuyện để bắt đầu</h5>
                <p class="text-muted small mb-0" style="max-width: 360px;">
                    Tin nhắn mới từ khách hàng quét mã QR tại bàn hoặc đặt online sẽ tự động hiển thị tại đây theo thời gian thực.
                </p>
            </div>

            <!-- Khung chat đang hoạt động -->
            <div id="staffChatActivePane" class="h-100 d-none flex-column">
                <div class="p-3 border-bottom bg-white d-flex flex-wrap justify-content-between align-items-center gap-2"
                     style="border-color: rgba(45, 26, 18, 0.10) !important;">
                    <div class="min-w-0">
                        <div class="d-flex align-items-center gap-2 flex-wrap">
                            <h5 id="activeChatTitle" class="fw-bold mb-0 text-truncate" style="color: #2d1a12;">Khách hàng</h5>
                            <span id="activeChatTableBadge" class="badge rounded-pill" style="background-color: #e6f4ee; color: #134e38;"></span>
                            <span id="activeChatStatusBadge" class="badge rounded-pill"></span>
                        </div>
                        <small id="activeChatSubInfo" class="text-muted d-block mt-1"></small>
                    </div>
                    <div class="d-flex align-items-center gap-2">
                        <button type="button" id="toggleChatStatusBtn" class="btn btn-sm btn-outline-secondary rounded-pill px-3" onclick="toggleActiveSessionStatus()">
                            <i class="bi bi-check2-circle me-1"></i>Đánh dấu đã xong
                        </button>
                    </div>
                </div>

                <div id="staffChatMessagesBox" class="chat-messages-box"></div>

                <!-- Câu trả lời nhanh cho nhân viên -->
                <div class="staff-quick-replies" aria-label="Mẫu trả lời nhanh">
                    <button type="button" class="staff-quick-btn" onclick="useStaffQuickReply('Dạ quán có hỗ trợ điều chỉnh ít đá, ít đường theo mong muốn của bạn ạ!')">
                        Hỗ trợ ít đá/ít đường
                    </button>
                    <button type="button" class="staff-quick-btn" onclick="useStaffQuickReply('Dạ món này bên em pha chế khoảng 5 - 7 phút ạ.')">
                        Báo thời gian (5-7p)
                    </button>
                    <button type="button" class="staff-quick-btn" onclick="useStaffQuickReply('Dạ quán đã ghi nhận yêu cầu riêng về món của bạn rồi ạ, mời bạn đặt món trên menu nhé!')">
                        Đã ghi nhận yêu cầu
                    </button>
                    <button type="button" class="staff-quick-btn" onclick="useStaffQuickReply('Dạ nếu bạn thích vị thanh nhẹ ít caffeine thì Trà Đào Cam Sả hoặc Trà Sữa Trân Châu Hoàng Kim rất hợp ạ!')">
                        Gợi ý món thanh nhẹ
                    </button>
                </div>

                <form class="p-3 bg-white border-top d-flex align-items-end gap-2"
                      style="border-color: rgba(45, 26, 18, 0.10) !important;"
                      onsubmit="return sendStaffChatReply(event)">
                    <textarea id="staffChatReplyInput"
                              class="form-control"
                              rows="2"
                              maxlength="1000"
                              style="resize: none; border-radius: 12px; background-color: #f8f6f2;"
                              placeholder="Nhập phản hồi cho khách hàng... (Nhấn Enter để gửi)"></textarea>
                    <button type="submit" id="staffChatSendBtn" class="btn btn-success px-4 fw-bold"
                            style="background-color: #00704a; border-color: #00704a; border-radius: 12px; min-height: 48px;">
                        <i class="bi bi-send-fill me-1"></i>Gửi
                    </button>
                </form>
            </div>
        </div>
    </div>
</div>

<script>
    (function () {
        const CHAT_API_BASE = '${chatApiUrl}';
        const INITIAL_SESSION_ID = parseInt('${initialSessionId != null ? initialSessionId : 0}', 10) || 0;

        let currentStatusFilter = 'DangMo';
        let currentSearch = '';
        let activeSessionId = 0;
        let activeSessionStatus = 'DangMo';
        let lastMessageId = 0;
        let isSendingReply = false;
        let autoPickedInitial = false;

        function updateGlobalUnreadBadges(totalUnread) {
            const count = parseInt(totalUnread, 10) || 0;
            const headerEl = document.getElementById('chatTotalUnreadHeader');
            if (headerEl) headerEl.textContent = String(count);

            document.querySelectorAll('.chat-unread-badge, #staffChatUnreadBadge').forEach(el => {
                el.textContent = count > 99 ? '99+' : String(count);
                el.style.display = count > 0 ? 'inline-block' : 'none';
            });
        }

        function renderSessionList(sessions) {
            const container = document.getElementById('staffChatSessionList');
            if (!container) return;
            container.textContent = '';

            if (!sessions || sessions.length === 0) {
                const empty = document.createElement('div');
                empty.className = 'text-center py-5 px-3 text-muted small';
                const icon = document.createElement('i');
                icon.className = 'bi bi-chat-left fs-2 d-block mb-2 opacity-50';
                empty.appendChild(icon);
                empty.appendChild(document.createTextNode('Chưa có cuộc trò chuyện nào phù hợp.'));
                container.appendChild(empty);
                return;
            }

            sessions.forEach(s => {
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'chat-session-item'
                    + (s.id === activeSessionId ? ' is-active' : '')
                    + (s.unreadStaff > 0 ? ' has-unread' : '');
                btn.addEventListener('click', function () {
                    selectStaffChatSession(s.id);
                });

                const topRow = document.createElement('div');
                topRow.className = 'd-flex justify-content-between align-items-center gap-2 mb-1';

                const title = document.createElement('strong');
                title.className = 'text-truncate';
                title.style.color = '#2d1a12';
                title.style.fontSize = '0.94rem';
                title.textContent = s.displayLabel || ('Khách #' + s.id);

                const timeWrap = document.createElement('div');
                timeWrap.className = 'd-flex align-items-center gap-1 flex-shrink-0';
                if (s.unreadStaff > 0) {
                    const unreadBadge = document.createElement('span');
                    unreadBadge.className = 'badge rounded-pill bg-danger';
                    unreadBadge.textContent = String(s.unreadStaff);
                    timeWrap.appendChild(unreadBadge);
                }
                const timeEl = document.createElement('small');
                timeEl.className = 'text-muted';
                timeEl.style.fontSize = '0.73rem';
                timeEl.textContent = s.updatedTime || '';
                timeWrap.appendChild(timeEl);

                topRow.appendChild(title);
                topRow.appendChild(timeWrap);

                const preview = document.createElement('div');
                preview.className = 'text-muted text-truncate small mb-1';
                preview.textContent = s.lastMessage || 'Chưa có tin nhắn';

                const metaRow = document.createElement('div');
                metaRow.className = 'd-flex align-items-center justify-content-between gap-2';

                const tag = document.createElement('span');
                tag.className = 'badge rounded-pill';
                tag.style.fontSize = '0.7rem';
                if (s.tableName) {
                    tag.style.backgroundColor = '#e6f4ee';
                    tag.style.color = '#134e38';
                    tag.textContent = s.tableName;
                } else {
                    tag.style.backgroundColor = '#f3efe8';
                    tag.style.color = '#6e625e';
                    tag.textContent = 'Đặt Online';
                }

                const statusTag = document.createElement('small');
                statusTag.style.fontSize = '0.72rem';
                statusTag.className = s.status === 'DaDong' ? 'text-muted' : 'text-success fw-semibold';
                statusTag.textContent = s.status === 'DaDong' ? 'Đã xong' : 'Đang mở';

                metaRow.appendChild(tag);
                metaRow.appendChild(statusTag);

                btn.appendChild(topRow);
                btn.appendChild(preview);
                btn.appendChild(metaRow);
                container.appendChild(btn);
            });
        }

        function appendThreadMessage(msg) {
            const box = document.getElementById('staffChatMessagesBox');
            if (!box || !msg) return;
            if (document.getElementById('staff-msg-' + msg.id)) return;

            const isStaff = msg.sender === 'NHANVIEN';
            const row = document.createElement('div');
            row.id = 'staff-msg-' + msg.id;
            row.className = 'staff-msg-row ' + (isStaff ? 'from-staff' : 'from-customer');

            const meta = document.createElement('div');
            meta.className = 'staff-msg-meta';
            meta.textContent = (msg.senderName || (isStaff ? 'Nhân viên' : 'Khách hàng')) + (msg.dateTime ? ' • ' + msg.dateTime : '');
            row.appendChild(meta);

            const bubble = document.createElement('div');
            bubble.className = 'staff-msg-bubble';

            if (msg.dishName) {
                const dishPill = document.createElement('div');
                dishPill.className = 'staff-dish-pill';
                const icon = document.createElement('i');
                icon.className = 'bi bi-cup-hot-fill';
                dishPill.appendChild(icon);
                dishPill.appendChild(document.createTextNode('Hỏi món: ' + msg.dishName));
                bubble.appendChild(dishPill);
                bubble.appendChild(document.createElement('br'));
            }

            bubble.appendChild(document.createTextNode(msg.content || ''));
            row.appendChild(bubble);
            box.appendChild(row);
            box.scrollTop = box.scrollHeight;
        }

        function updateActiveHeader(session) {
            if (!session) return;
            activeSessionStatus = session.status || 'DangMo';

            const emptyPane = document.getElementById('staffChatEmptyPane');
            const activePane = document.getElementById('staffChatActivePane');
            if (emptyPane) emptyPane.classList.add('d-none');
            if (activePane) {
                activePane.classList.remove('d-none');
                activePane.classList.add('d-flex');
            }

            const titleEl = document.getElementById('activeChatTitle');
            const tableBadge = document.getElementById('activeChatTableBadge');
            const statusBadge = document.getElementById('activeChatStatusBadge');
            const subInfo = document.getElementById('activeChatSubInfo');
            const toggleBtn = document.getElementById('toggleChatStatusBtn');

            if (titleEl) titleEl.textContent = session.displayLabel || ('Khách #' + session.id);
            if (tableBadge) tableBadge.textContent = session.tableName ? session.tableName : 'Khách Online';

            if (statusBadge) {
                if (activeSessionStatus === 'DaDong') {
                    statusBadge.className = 'badge rounded-pill bg-secondary-subtle text-secondary';
                    statusBadge.textContent = 'Đã xong';
                } else {
                    statusBadge.className = 'badge rounded-pill bg-success-subtle text-success';
                    statusBadge.textContent = 'Đang mở';
                }
            }

            if (subInfo) {
                const parts = [];
                if (session.customerPhone) parts.push('SĐT: ' + session.customerPhone);
                if (session.staffName) parts.push('Phụ trách gần nhất: ' + session.staffName);
                subInfo.textContent = parts.length > 0 ? parts.join(' • ') : 'Khách chưa cung cấp SĐT';
            }

            if (toggleBtn) {
                toggleBtn.textContent = '';
                const icon = document.createElement('i');
                icon.className = activeSessionStatus === 'DaDong' ? 'bi bi-arrow-counterclockwise me-1' : 'bi bi-check2-circle me-1';
                toggleBtn.appendChild(icon);
                toggleBtn.appendChild(document.createTextNode(activeSessionStatus === 'DaDong' ? 'Mở lại hội thoại' : 'Đánh dấu đã xong'));
            }
        }

        function loadSessions() {
            const params = new URLSearchParams();
            params.set('action', 'sessions');
            params.set('status', currentStatusFilter);
            if (currentSearch) params.set('q', currentSearch);

            fetch(CHAT_API_BASE + '?' + params.toString())
                .then(res => res.json())
                .then(data => {
                    if (!data) return;
                    updateGlobalUnreadBadges(data.totalUnread);
                    const openCountEl = document.getElementById('chatOpenSessionCount');
                    if (openCountEl) openCountEl.textContent = String(data.openCount || 0);

                    const sessions = data.sessions || [];
                    if (!autoPickedInitial) {
                        autoPickedInitial = true;
                        if (INITIAL_SESSION_ID > 0) {
                            selectStaffChatSession(INITIAL_SESSION_ID);
                        } else if (sessions.length > 0 && activeSessionId === 0) {
                            selectStaffChatSession(sessions[0].id);
                        }
                    }
                    renderSessionList(sessions);
                })
                .catch(() => {});
        }

        function loadActiveMessages(resetBox) {
            if (!activeSessionId) return;
            const after = resetBox ? 0 : lastMessageId;
            const params = new URLSearchParams();
            params.set('action', 'messages');
            params.set('sessionId', String(activeSessionId));
            params.set('afterId', String(after));
            params.set('markRead', 'true');

            fetch(CHAT_API_BASE + '?' + params.toString())
                .then(res => res.json())
                .then(data => {
                    if (!data || !data.session) return;
                    updateGlobalUnreadBadges(data.totalUnread);
                    updateActiveHeader(data.session);

                    const box = document.getElementById('staffChatMessagesBox');
                    if (resetBox && box) {
                        box.textContent = '';
                        lastMessageId = 0;
                    }
                    if (Array.isArray(data.messages)) {
                        data.messages.forEach(m => {
                            appendThreadMessage(m);
                            if (m.id > lastMessageId) {
                                lastMessageId = m.id;
                            }
                        });
                    }
                })
                .catch(() => {});
        }

        window.selectStaffChatSession = function (sessionId) {
            if (!sessionId || sessionId === activeSessionId) return;
            activeSessionId = sessionId;
            lastMessageId = 0;
            loadActiveMessages(true);
            loadSessions();
            const replyInput = document.getElementById('staffChatReplyInput');
            if (replyInput) setTimeout(() => replyInput.focus(), 100);
        };

        window.setStaffChatFilter = function (status, btnEl) {
            currentStatusFilter = status;
            document.querySelectorAll('.chat-filter-pill').forEach(p => p.classList.remove('active'));
            if (btnEl) btnEl.classList.add('active');
            loadSessions();
        };

        window.useStaffQuickReply = function (text) {
            const input = document.getElementById('staffChatReplyInput');
            if (!input) return;
            input.value = text;
            input.focus();
        };

        window.toggleActiveSessionStatus = function () {
            if (!activeSessionId) return;
            const nextStatus = activeSessionStatus === 'DaDong' ? 'DangMo' : 'DaDong';
            const body = new URLSearchParams();
            body.set('action', 'toggle-status');
            body.set('sessionId', String(activeSessionId));
            body.set('status', nextStatus);

            fetch(CHAT_API_BASE, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                body: body.toString()
            })
                .then(res => res.json())
                .then(data => {
                    if (data && data.success) {
                        loadActiveMessages(false);
                        loadSessions();
                    }
                })
                .catch(() => {});
        };

        window.sendStaffChatReply = function (event) {
            if (event) event.preventDefault();
            if (isSendingReply || !activeSessionId) return false;

            const input = document.getElementById('staffChatReplyInput');
            const sendBtn = document.getElementById('staffChatSendBtn');
            if (!input) return false;

            const message = input.value.trim();
            if (!message) {
                input.focus();
                return false;
            }

            isSendingReply = true;
            if (sendBtn) sendBtn.disabled = true;

            const body = new URLSearchParams();
            body.set('action', 'send');
            body.set('sessionId', String(activeSessionId));
            body.set('message', message);

            fetch(CHAT_API_BASE, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                body: body.toString()
            })
                .then(res => res.json())
                .then(data => {
                    if (data && data.success && data.message) {
                        appendThreadMessage(data.message);
                        if (data.message.id > lastMessageId) {
                            lastMessageId = data.message.id;
                        }
                        input.value = '';
                        updateGlobalUnreadBadges(data.totalUnread);
                        loadSessions();
                    } else {
                        alert((data && data.error) ? data.error : 'Không thể gửi phản hồi.');
                    }
                })
                .catch(() => {
                    alert('Lỗi kết nối mạng, vui lòng thử lại.');
                })
                .finally(() => {
                    isSendingReply = false;
                    if (sendBtn) sendBtn.disabled = false;
                    input.focus();
                });

            return false;
        };

        document.addEventListener('DOMContentLoaded', function () {
            const searchInput = document.getElementById('staffChatSearchInput');
            let searchTimeout = null;
            if (searchInput) {
                searchInput.addEventListener('input', function () {
                    clearTimeout(searchTimeout);
                    const val = this.value.trim();
                    searchTimeout = setTimeout(function () {
                        currentSearch = val;
                        loadSessions();
                    }, 220);
                });
            }

            const replyInput = document.getElementById('staffChatReplyInput');
            if (replyInput) {
                replyInput.addEventListener('keydown', function (e) {
                    if (e.key === 'Enter' && !e.shiftKey) {
                        e.preventDefault();
                        window.sendStaffChatReply(e);
                    }
                });
            }

            loadSessions();
            setInterval(loadSessions, 3000);
            setInterval(function () {
                if (activeSessionId > 0) {
                    loadActiveMessages(false);
                }
            }, 2000);
        });
    })();
</script>
