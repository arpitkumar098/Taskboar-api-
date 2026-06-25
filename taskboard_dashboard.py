"""
TaskBoard API — Streamlit Dashboard
A visual frontend for the Spring Boot TaskBoard API running on localhost:3000.
"""

import streamlit as st
import requests
import json
from datetime import datetime

# ===================== CONFIG =====================
API_BASE = "http://localhost:3000"

# ===================== PAGE CONFIG =====================
st.set_page_config(
    page_title="TaskBoard Dashboard",
    page_icon="📋",
    layout="wide",
    initial_sidebar_state="expanded",
)

# ===================== CUSTOM CSS =====================
st.markdown("""
<style>
    @import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap');

    * { font-family: 'Inter', sans-serif; }

    .main { background: linear-gradient(135deg, #0f0c29 0%, #1a1a2e 50%, #16213e 100%); }

    .stApp { background: linear-gradient(135deg, #0f0c29 0%, #1a1a2e 50%, #16213e 100%); }

    [data-testid="stSidebar"] {
        background: linear-gradient(180deg, #1a1a2e 0%, #0f0c29 100%);
        border-right: 1px solid rgba(255,255,255,0.06);
    }

    .hero-title {
        font-size: 2.8rem;
        font-weight: 800;
        background: linear-gradient(135deg, #667eea, #764ba2, #f093fb);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        margin-bottom: 0;
        letter-spacing: -1px;
    }

    .hero-sub {
        color: #8892b0;
        font-size: 1.1rem;
        margin-top: -8px;
    }

    .metric-card {
        background: rgba(255,255,255,0.04);
        border: 1px solid rgba(255,255,255,0.08);
        border-radius: 16px;
        padding: 24px;
        backdrop-filter: blur(10px);
        transition: all 0.3s ease;
    }

    .metric-card:hover {
        border-color: rgba(102,126,234,0.4);
        transform: translateY(-2px);
        box-shadow: 0 8px 32px rgba(102,126,234,0.1);
    }

    .metric-value {
        font-size: 2.2rem;
        font-weight: 700;
        color: #667eea;
    }

    .metric-label {
        color: #8892b0;
        font-size: 0.85rem;
        text-transform: uppercase;
        letter-spacing: 1px;
    }

    .kanban-column {
        background: rgba(255,255,255,0.03);
        border: 1px solid rgba(255,255,255,0.06);
        border-radius: 12px;
        padding: 16px;
        min-height: 300px;
    }

    .kanban-column-title {
        font-weight: 700;
        font-size: 0.95rem;
        color: #ccd6f6;
        text-transform: uppercase;
        letter-spacing: 1px;
        padding-bottom: 12px;
        border-bottom: 2px solid rgba(102,126,234,0.3);
        margin-bottom: 12px;
    }

    .card-item {
        background: rgba(255,255,255,0.06);
        border: 1px solid rgba(255,255,255,0.08);
        border-radius: 10px;
        padding: 14px;
        margin-bottom: 10px;
        transition: all 0.2s ease;
    }

    .card-item:hover {
        border-color: rgba(102,126,234,0.5);
        background: rgba(255,255,255,0.08);
    }

    .card-title { font-weight: 600; color: #e6f1ff; font-size: 0.95rem; }

    .card-desc { color: #8892b0; font-size: 0.82rem; margin-top: 4px; }

    .priority-HIGH { color: #ff6b6b; }
    .priority-URGENT { color: #ff4757; font-weight: 700; }
    .priority-MEDIUM { color: #ffa502; }
    .priority-LOW { color: #2ed573; }

    .badge {
        display: inline-block;
        padding: 2px 10px;
        border-radius: 20px;
        font-size: 0.72rem;
        font-weight: 600;
        letter-spacing: 0.5px;
    }

    .badge-high { background: rgba(255,107,107,0.15); color: #ff6b6b; }
    .badge-urgent { background: rgba(255,71,87,0.2); color: #ff4757; }
    .badge-medium { background: rgba(255,165,2,0.15); color: #ffa502; }
    .badge-low { background: rgba(46,213,115,0.15); color: #2ed573; }

    .success-box {
        background: rgba(46,213,115,0.08);
        border: 1px solid rgba(46,213,115,0.3);
        border-radius: 10px;
        padding: 16px;
        color: #2ed573;
    }

    .error-box {
        background: rgba(255,71,87,0.08);
        border: 1px solid rgba(255,71,87,0.3);
        border-radius: 10px;
        padding: 16px;
        color: #ff4757;
    }

    .status-dot {
        display: inline-block;
        width: 8px;
        height: 8px;
        border-radius: 50%;
        margin-right: 6px;
    }

    .status-online { background: #2ed573; box-shadow: 0 0 8px rgba(46,213,115,0.5); }
    .status-offline { background: #ff4757; box-shadow: 0 0 8px rgba(255,71,87,0.5); }

    .stButton > button {
        background: linear-gradient(135deg, #667eea, #764ba2) !important;
        color: white !important;
        border: none !important;
        border-radius: 8px !important;
        font-weight: 600 !important;
        padding: 8px 24px !important;
        transition: all 0.3s ease !important;
    }

    .stButton > button:hover {
        transform: translateY(-1px) !important;
        box-shadow: 0 4px 20px rgba(102,126,234,0.4) !important;
    }

    div[data-testid="stExpander"] {
        background: rgba(255,255,255,0.02);
        border: 1px solid rgba(255,255,255,0.06);
        border-radius: 12px;
    }

    .section-header {
        font-size: 1.4rem;
        font-weight: 700;
        color: #ccd6f6;
        margin: 24px 0 12px 0;
    }
</style>
""", unsafe_allow_html=True)


# ===================== API HELPERS =====================
def api_call(method, endpoint, data=None, token=None):
    """Make an API call and return the response."""
    url = f"{API_BASE}{endpoint}"
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    try:
        if method == "GET":
            r = requests.get(url, headers=headers, timeout=5)
        elif method == "POST":
            r = requests.post(url, json=data, headers=headers, timeout=5)
        elif method == "PUT":
            r = requests.put(url, json=data, headers=headers, timeout=5)
        elif method == "PATCH":
            r = requests.patch(url, json=data, headers=headers, timeout=5)
        elif method == "DELETE":
            r = requests.delete(url, headers=headers, timeout=5)
        return r.json(), r.status_code
    except requests.exceptions.ConnectionError:
        return {"success": False, "message": "Cannot connect to API at localhost:3000"}, 0
    except Exception as e:
        return {"success": False, "message": str(e)}, 0


def get_priority_badge(priority):
    """Return HTML badge for priority."""
    colors = {
        "URGENT": "badge-urgent",
        "HIGH": "badge-high",
        "MEDIUM": "badge-medium",
        "LOW": "badge-low",
    }
    cls = colors.get(priority, "badge-medium")
    return f'<span class="badge {cls}">{priority}</span>'


# ===================== SESSION STATE =====================
if "token" not in st.session_state:
    st.session_state.token = None
if "user" not in st.session_state:
    st.session_state.user = None
if "current_workspace" not in st.session_state:
    st.session_state.current_workspace = None
if "current_board" not in st.session_state:
    st.session_state.current_board = None


# ===================== SIDEBAR =====================
with st.sidebar:
    st.markdown('<p class="hero-title" style="font-size:1.8rem;">📋 TaskBoard</p>', unsafe_allow_html=True)
    st.markdown('<p class="hero-sub" style="font-size:0.85rem;">Spring Boot 3.4 + PostgreSQL</p>', unsafe_allow_html=True)
    st.divider()

    # Server status
    health, status_code = api_call("GET", "/health")
    if status_code == 200:
        st.markdown('<span class="status-dot status-online"></span> **API Online** — Port 3000', unsafe_allow_html=True)
        if health.get("data"):
            st.caption(f"⏱ Uptime: {health['data'].get('uptime', 'N/A')}")
    else:
        st.markdown('<span class="status-dot status-offline"></span> **API Offline**', unsafe_allow_html=True)
        st.error("Start the API: `mvn spring-boot:run`")
        st.stop()

    st.divider()

    # Auth section
    if st.session_state.token:
        st.markdown(f"👤 **{st.session_state.user['name']}**")
        st.caption(st.session_state.user['email'])
        if st.button("🚪 Logout", use_container_width=True):
            st.session_state.token = None
            st.session_state.user = None
            st.session_state.current_workspace = None
            st.session_state.current_board = None
            st.rerun()
    else:
        st.markdown("### 🔐 Authentication")
        auth_tab = st.radio("Action", ["Login", "Register"], horizontal=True, label_visibility="collapsed")

        if auth_tab == "Login":
            email = st.text_input("Email", placeholder="arpit@test.com", key="login_email")
            password = st.text_input("Password", type="password", placeholder="••••••••", key="login_pass")
            if st.button("Login", use_container_width=True):
                res, code = api_call("POST", "/api/v1/auth/login", {"email": email, "password": password})
                if code == 200 and res.get("success"):
                    st.session_state.token = res["data"]["accessToken"]
                    st.session_state.user = res["data"]["user"]
                    st.rerun()
                else:
                    st.error(res.get("message", "Login failed"))
        else:
            name = st.text_input("Name", placeholder="Your Name", key="reg_name")
            email = st.text_input("Email", placeholder="you@example.com", key="reg_email")
            password = st.text_input("Password", type="password", placeholder="Min 8 chars, 1 upper, 1 number", key="reg_pass")
            if st.button("Register", use_container_width=True):
                res, code = api_call("POST", "/api/v1/auth/register", {"name": name, "email": email, "password": password})
                if code == 201 and res.get("success"):
                    st.session_state.token = res["data"]["accessToken"]
                    st.session_state.user = res["data"]["user"]
                    st.rerun()
                else:
                    st.error(res.get("message", "Registration failed"))


# ===================== MAIN CONTENT =====================
if not st.session_state.token:
    # Landing page
    st.markdown('<p class="hero-title">TaskBoard Dashboard</p>', unsafe_allow_html=True)
    st.markdown('<p class="hero-sub">A real-time collaborative task management system — powered by Spring Boot 3.4</p>', unsafe_allow_html=True)
    st.markdown("---")

    col1, col2, col3, col4 = st.columns(4)
    features = [
        ("🔐", "JWT Auth", "Token rotation, bcrypt, RBAC"),
        ("📊", "Kanban Boards", "Columns, cards, drag & drop"),
        ("💬", "Comments", "Real-time discussions"),
        ("⚡", "WebSocket", "STOMP real-time updates"),
    ]
    for col, (icon, title, desc) in zip([col1, col2, col3, col4], features):
        with col:
            st.markdown(f"""
            <div class="metric-card" style="text-align:center;">
                <div style="font-size:2.5rem;">{icon}</div>
                <div class="metric-value" style="font-size:1.2rem;">{title}</div>
                <div class="metric-label">{desc}</div>
            </div>
            """, unsafe_allow_html=True)

    st.markdown("---")
    st.info("👈 **Login or Register** in the sidebar to get started!")
    st.stop()


# ===================== AUTHENTICATED VIEW =====================
token = st.session_state.token

# Navigation
page = st.sidebar.radio(
    "Navigation",
    ["🏠 Dashboard", "🏢 Workspaces", "📋 Boards", "🃏 Cards"],
    label_visibility="collapsed"
)


# ==================== DASHBOARD ====================
if page == "🏠 Dashboard":
    st.markdown('<p class="hero-title">Dashboard</p>', unsafe_allow_html=True)
    st.markdown(f'<p class="hero-sub">Welcome back, {st.session_state.user["name"]}!</p>', unsafe_allow_html=True)
    st.markdown("---")

    # Profile
    profile, _ = api_call("GET", "/api/v1/auth/profile", token=token)
    if profile.get("success"):
        pdata = profile["data"]["user"]
        col1, col2, col3 = st.columns(3)
        with col1:
            st.markdown(f"""
            <div class="metric-card">
                <div class="metric-label">User</div>
                <div class="metric-value" style="font-size:1.5rem;">{pdata.get('name','N/A')}</div>
                <div style="color:#8892b0;">{pdata.get('email','')}</div>
            </div>
            """, unsafe_allow_html=True)
        with col2:
            st.markdown(f"""
            <div class="metric-card">
                <div class="metric-label">Owned Workspaces</div>
                <div class="metric-value">{pdata.get('ownedWorkspacesCount', 0)}</div>
            </div>
            """, unsafe_allow_html=True)
        with col3:
            st.markdown(f"""
            <div class="metric-card">
                <div class="metric-label">Memberships</div>
                <div class="metric-value">{pdata.get('membershipsCount', 0)}</div>
            </div>
            """, unsafe_allow_html=True)

    st.markdown("---")

    # Quick Actions
    st.markdown('<p class="section-header">⚡ Quick Actions</p>', unsafe_allow_html=True)
    qcol1, qcol2 = st.columns(2)
    with qcol1:
        with st.expander("➕ Create Workspace", expanded=False):
            ws_name = st.text_input("Workspace Name", key="q_ws_name")
            ws_desc = st.text_input("Description (optional)", key="q_ws_desc")
            if st.button("Create", key="q_ws_create"):
                res, code = api_call("POST", "/api/v1/workspaces", {"name": ws_name, "description": ws_desc}, token)
                if code == 201:
                    st.success(f"✅ Workspace '{ws_name}' created!")
                    st.rerun()
                else:
                    st.error(res.get("message", "Failed"))

    with qcol2:
        with st.expander("📊 Server Health", expanded=False):
            h, _ = api_call("GET", "/health")
            if h.get("success"):
                st.json(h["data"])

    # Workspaces overview
    st.markdown("---")
    st.markdown('<p class="section-header">🏢 Your Workspaces</p>', unsafe_allow_html=True)
    ws_list, _ = api_call("GET", "/api/v1/workspaces", token=token)
    if ws_list.get("success") and ws_list.get("data", {}).get("workspaces"):
        for ws in ws_list["data"]["workspaces"]:
            counts = ws.get("_count", {})
            col1, col2, col3, col4 = st.columns([3, 1, 1, 1])
            with col1:
                st.markdown(f"**{ws['name']}** — {ws.get('description','') or '*No description*'}")
            with col2:
                st.caption(f"📋 {counts.get('boards', 0)} boards")
            with col3:
                st.caption(f"👥 {counts.get('members', 0)} members")
            with col4:
                st.caption(f"🎭 {ws.get('myRole', 'MEMBER')}")
    else:
        st.info("No workspaces yet. Create one above! ☝️")


# ==================== WORKSPACES ====================
elif page == "🏢 Workspaces":
    st.markdown('<p class="hero-title">Workspaces</p>', unsafe_allow_html=True)
    st.markdown('<p class="hero-sub">Manage your team workspaces</p>', unsafe_allow_html=True)
    st.markdown("---")

    # Create workspace
    with st.expander("➕ Create New Workspace", expanded=False):
        col1, col2 = st.columns(2)
        with col1:
            ws_name = st.text_input("Name", key="ws_name")
        with col2:
            ws_desc = st.text_input("Description", key="ws_desc")
        if st.button("Create Workspace"):
            res, code = api_call("POST", "/api/v1/workspaces", {"name": ws_name, "description": ws_desc}, token)
            if code == 201:
                st.success(f"✅ Created '{ws_name}'!")
                st.rerun()
            else:
                st.error(res.get("message", "Failed"))

    # List workspaces
    ws_list, _ = api_call("GET", "/api/v1/workspaces", token=token)
    if ws_list.get("success") and ws_list.get("data", {}).get("workspaces"):
        for ws in ws_list["data"]["workspaces"]:
            with st.expander(f"🏢 {ws['name']} — {ws.get('myRole','MEMBER')}", expanded=False):
                st.write(f"**ID:** `{ws['id']}`")
                st.write(f"**Description:** {ws.get('description', '') or 'N/A'}")

                counts = ws.get("_count", {})
                c1, c2 = st.columns(2)
                with c1:
                    st.metric("Boards", counts.get("boards", 0))
                with c2:
                    st.metric("Members", counts.get("members", 0))

                # Get workspace details with member list
                detail, _ = api_call("GET", f"/api/v1/workspaces/{ws['id']}", token=token)
                if detail.get("success") and detail.get("data", {}).get("workspace", {}).get("members"):
                    st.markdown("**Members:**")
                    for m in detail["data"]["workspace"]["members"]:
                        user = m.get("user", {})
                        st.write(f"- {user.get('name','')} ({user.get('email','')}) — `{m.get('role','')}`")

                # Add member
                st.markdown("---")
                acol1, acol2 = st.columns(2)
                with acol1:
                    add_email = st.text_input("Add member by email", key=f"add_{ws['id']}")
                with acol2:
                    add_role = st.selectbox("Role", ["MEMBER", "ADMIN", "VIEWER"], key=f"role_{ws['id']}")
                if st.button("Add Member", key=f"addbtn_{ws['id']}"):
                    res, code = api_call("POST", f"/api/v1/workspaces/{ws['id']}/members",
                                         {"email": add_email, "role": add_role}, token)
                    if code == 201:
                        st.success(f"✅ Added {add_email}")
                        st.rerun()
                    else:
                        st.error(res.get("message", "Failed"))

                # Delete workspace
                if ws.get("myRole") == "ADMIN":
                    st.markdown("---")
                    if st.button(f"🗑️ Delete Workspace", key=f"del_{ws['id']}"):
                        res, code = api_call("DELETE", f"/api/v1/workspaces/{ws['id']}", token=token)
                        if code == 200:
                            st.success("Deleted!")
                            st.rerun()
                        else:
                            st.error(res.get("message", "Failed"))
    else:
        st.info("No workspaces yet. Create one above! ☝️")


# ==================== BOARDS ====================
elif page == "📋 Boards":
    st.markdown('<p class="hero-title">Boards</p>', unsafe_allow_html=True)
    st.markdown('<p class="hero-sub">Kanban boards for your projects</p>', unsafe_allow_html=True)
    st.markdown("---")

    # Get workspaces for board creation
    ws_list, _ = api_call("GET", "/api/v1/workspaces", token=token)
    workspaces = ws_list.get("data", {}).get("workspaces", []) if ws_list.get("success") else []

    if not workspaces:
        st.warning("Create a workspace first before creating boards.")
        st.stop()

    # Select workspace
    ws_options = {ws["name"]: ws["id"] for ws in workspaces}
    selected_ws_name = st.selectbox("Select Workspace", list(ws_options.keys()))
    selected_ws_id = ws_options[selected_ws_name]

    # Create board
    with st.expander("➕ Create New Board", expanded=False):
        b_name = st.text_input("Board Name", key="board_name")
        b_desc = st.text_input("Description", key="board_desc")
        if st.button("Create Board"):
            res, code = api_call("POST", "/api/v1/boards",
                                 {"name": b_name, "description": b_desc, "workspaceId": selected_ws_id}, token)
            if code == 201:
                st.success(f"✅ Board '{b_name}' created with 4 default columns!")
                st.rerun()
            else:
                st.error(res.get("message", "Failed"))

    # List boards
    boards, _ = api_call("GET", f"/api/v1/boards/workspace/{selected_ws_id}", token=token)
    if boards.get("success") and boards.get("data", {}).get("boards"):
        for board in boards["data"]["boards"]:
            board_id = board["id"]

            with st.expander(f"📋 {board['name']}", expanded=True):
                # Get full board with columns & cards
                full, _ = api_call("GET", f"/api/v1/boards/{board_id}", token=token)

                if full.get("success") and full.get("data", {}).get("board"):
                    bdata = full["data"]["board"]
                    columns = bdata.get("columns", [])

                    if columns:
                        cols = st.columns(len(columns))
                        for i, column in enumerate(columns):
                            with cols[i]:
                                cards = column.get("cards", [])
                                count = len(cards)
                                st.markdown(f"""
                                <div class="kanban-column">
                                    <div class="kanban-column-title">{column['name']} ({count})</div>
                                """, unsafe_allow_html=True)

                                if cards:
                                    for card in cards:
                                        priority = card.get("priority", "MEDIUM")
                                        desc = card.get("description", "") or ""
                                        desc_short = (desc[:60] + "...") if len(desc) > 60 else desc
                                        st.markdown(f"""
                                        <div class="card-item">
                                            <div class="card-title">{card['title']}</div>
                                            <div class="card-desc">{desc_short}</div>
                                            <div style="margin-top:8px;">{get_priority_badge(priority)}</div>
                                        </div>
                                        """, unsafe_allow_html=True)
                                else:
                                    st.markdown('<div style="color:#4a5568; text-align:center; padding:20px;">No cards</div>', unsafe_allow_html=True)

                                st.markdown('</div>', unsafe_allow_html=True)

                    # Add card form
                    st.markdown("---")
                    st.markdown("**➕ Add Card**")
                    acol1, acol2, acol3 = st.columns([3, 2, 1])
                    with acol1:
                        card_title = st.text_input("Title", key=f"ct_{board_id}")
                    with acol2:
                        if columns:
                            col_options = {c["name"]: c["id"] for c in columns}
                            target_col = st.selectbox("Column", list(col_options.keys()), key=f"cc_{board_id}")
                        else:
                            target_col = None
                    with acol3:
                        card_priority = st.selectbox("Priority", ["MEDIUM", "HIGH", "URGENT", "LOW"], key=f"cp_{board_id}")

                    card_desc = st.text_area("Description (optional)", key=f"cd_{board_id}", height=68)

                    if st.button("Create Card", key=f"cb_{board_id}"):
                        if card_title and target_col:
                            res, code = api_call("POST", "/api/v1/cards", {
                                "title": card_title,
                                "description": card_desc,
                                "columnId": col_options[target_col],
                                "priority": card_priority,
                            }, token)
                            if code == 201:
                                st.success(f"✅ Card '{card_title}' created!")
                                st.rerun()
                            else:
                                st.error(res.get("message", "Failed"))
                        else:
                            st.warning("Enter a title and select a column")
    else:
        st.info("No boards in this workspace. Create one above! ☝️")


# ==================== CARDS ====================
elif page == "🃏 Cards":
    st.markdown('<p class="hero-title">Card Manager</p>', unsafe_allow_html=True)
    st.markdown('<p class="hero-sub">View, move, comment, and manage cards</p>', unsafe_allow_html=True)
    st.markdown("---")

    # Get workspaces → boards → cards
    ws_list, _ = api_call("GET", "/api/v1/workspaces", token=token)
    workspaces = ws_list.get("data", {}).get("workspaces", []) if ws_list.get("success") else []

    if not workspaces:
        st.warning("Create a workspace first.")
        st.stop()

    ws_options = {ws["name"]: ws["id"] for ws in workspaces}
    sel_ws = st.selectbox("Workspace", list(ws_options.keys()), key="card_ws")
    sel_ws_id = ws_options[sel_ws]

    boards, _ = api_call("GET", f"/api/v1/boards/workspace/{sel_ws_id}", token=token)
    board_list = boards.get("data", {}).get("boards", []) if boards.get("success") else []

    if not board_list:
        st.info("No boards in this workspace.")
        st.stop()

    board_options = {b["name"]: b["id"] for b in board_list}
    sel_board = st.selectbox("Board", list(board_options.keys()), key="card_board")
    sel_board_id = board_options[sel_board]

    # Get full board
    full, _ = api_call("GET", f"/api/v1/boards/{sel_board_id}", token=token)
    if not full.get("success"):
        st.error("Failed to load board")
        st.stop()

    bdata = full["data"]["board"]
    columns = bdata.get("columns", [])

    # Collect all cards
    all_cards = []
    col_map = {}
    for col in columns:
        col_map[col["id"]] = col["name"]
        for card in col.get("cards", []):
            card["_columnName"] = col["name"]
            card["_columnId"] = col["id"]
            all_cards.append(card)

    if not all_cards:
        st.info("No cards on this board yet. Go to Boards tab to create one!")
        st.stop()

    # Card selector
    card_options = {f"{c['title']} [{c['_columnName']}]": c["id"] for c in all_cards}
    sel_card_label = st.selectbox("Select Card", list(card_options.keys()), key="sel_card")
    sel_card_id = card_options[sel_card_label]

    # Get card details
    card_detail, _ = api_call("GET", f"/api/v1/cards/{sel_card_id}", token=token)
    if card_detail.get("success"):
        cdata = card_detail["data"]["card"]

        st.markdown("---")

        # Card info
        col1, col2 = st.columns([2, 1])
        with col1:
            st.markdown(f"### {cdata['title']}")
            st.write(cdata.get("description", "") or "*No description*")
            priority = cdata.get("priority", "MEDIUM")
            st.markdown(f"**Priority:** {get_priority_badge(priority)}", unsafe_allow_html=True)
            col_info = cdata.get("column", {})
            st.write(f"**Column:** {col_info.get('name', 'N/A')}")

        with col2:
            # Assignees
            st.markdown("**👥 Assignees**")
            assignees = cdata.get("assignees", [])
            if assignees:
                for a in assignees:
                    user = a.get("user", {})
                    st.write(f"• {user.get('name', 'N/A')}")
            else:
                st.caption("No assignees")

            # Checklist
            st.markdown("**✅ Checklist**")
            checklist = cdata.get("checklist", [])
            if checklist:
                for item in checklist:
                    icon = "✅" if item.get("completed") else "⬜"
                    st.write(f"{icon} {item.get('text', '')}")
            else:
                st.caption("No checklist items")

        # Comments
        st.markdown("---")
        st.markdown("**💬 Comments**")
        comments = cdata.get("comments", [])
        if comments:
            for c in comments:
                user = c.get("user", {})
                st.markdown(f"**{user.get('name', 'Anonymous')}** — {c.get('content', '')}")
        else:
            st.caption("No comments yet")

        # Actions
        st.markdown("---")
        st.markdown('<p class="section-header">⚡ Actions</p>', unsafe_allow_html=True)

        act1, act2, act3 = st.columns(3)

        with act1:
            st.markdown("**🔄 Move Card**")
            move_col = st.selectbox("Target Column", list(col_map.values()), key="move_col")
            move_pos = st.number_input("Position", min_value=0, value=0, key="move_pos")
            if st.button("Move", key="move_btn"):
                target_col_id = [k for k, v in col_map.items() if v == move_col][0]
                res, code = api_call("PUT", f"/api/v1/cards/{sel_card_id}/move",
                                     {"targetColumnId": target_col_id, "targetPosition": move_pos}, token)
                if code == 200:
                    st.success(f"✅ Moved to {move_col}!")
                    st.rerun()
                else:
                    st.error(res.get("message", "Failed"))

        with act2:
            st.markdown("**💬 Add Comment**")
            comment_text = st.text_area("Comment", key="comment_text", height=100)
            if st.button("Post Comment", key="comment_btn"):
                if comment_text:
                    res, code = api_call("POST", f"/api/v1/cards/{sel_card_id}/comments",
                                         {"content": comment_text}, token)
                    if code == 201:
                        st.success("✅ Comment added!")
                        st.rerun()
                    else:
                        st.error(res.get("message", "Failed"))

        with act3:
            st.markdown("**✅ Add Checklist**")
            check_text = st.text_input("Item text", key="check_text")
            if st.button("Add Item", key="check_btn"):
                if check_text:
                    res, code = api_call("POST", f"/api/v1/cards/{sel_card_id}/checklist",
                                         {"text": check_text}, token)
                    if code == 201:
                        st.success("✅ Item added!")
                        st.rerun()
                    else:
                        st.error(res.get("message", "Failed"))


# ===================== FOOTER =====================
st.markdown("---")
st.markdown(
    '<div style="text-align:center; color:#4a5568; font-size:0.8rem;">'
    'TaskBoard Dashboard — Spring Boot 3.4 + PostgreSQL + Streamlit'
    '</div>',
    unsafe_allow_html=True
)
