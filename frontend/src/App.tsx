
import React, { useEffect, useState } from "react";
import {
    BrowserRouter,
    Routes,
    Route,
    Navigate,
    NavLink,
    useNavigate,
} from "react-router-dom";

import {
    LayoutDashboard,
    Car,
    CalendarDays,
    Wrench,
    Users,
    CreditCard,
    LogOut,
    Menu,
    X,
    Bell,
    ShieldCheck,
    Plus,
    Pencil,
    Trash2,
    RefreshCw,
} from "lucide-react";

import "./App.css";

const API_URL = "http://localhost:8080";

// ---------------- TYPES ----------------

type User = {
    username: string;
    role: string;
};

type AuthResponse = {
    token?: string;
    username?: string;
    role?: string;
};

type Vehicle = {
    id: number;
    vehicleNumber: string;
    brand: string;
    model: string;
    year: number;
    color: string;
    ownerUsername: string;
};

type VehicleForm = {
    vehicleNumber: string;
    brand: string;
    model: string;
    year: string;
    color: string;
};

type Booking = {
    id: number;
    username: string;
    customerName: string;
    vehicleNumber: string;
    serviceType: string;
    serviceDate: string;
    serviceTime: string;
    status: string;
    createdAt: string;
};

type BookingForm = {
    customerName: string;
    vehicleNumber: string;
    serviceType: string;
    serviceDate: string;
    serviceTime: string;
};

type MaintenanceRecord = {
    id: number;
    bookingId: number;
    vehicleNumber: string;
    serviceType: string;
    serviceDate: string;
    technicianName: string;
    technicianUsername?: string;
    labourCost: number;
    partsCost: number;
    maintenanceHealthScore: number;
    maintenanceHealthStatus: string;
    serviceStatus: string;
    remarks: string;
};

type BillingRecord = {
    id: number;
    bookingId: number;
    customerName: string;
    vehicleNumber: string;
    serviceType: string;
    invoiceDate: string;
    labourCost: number;
    partsCost: number;
    gstAmount: number;
    totalAmount: number;
    paymentStatus: string;
};

type DashboardRecord = Record<string, unknown>;

type TechnicianPerformance = {
    technicianUsername: string;
    technicianName: string;
    completedServices: number;
    distinctVehicles: number;
};

const emptyVehicleForm: VehicleForm = {
    vehicleNumber: "",
    brand: "",
    model: "",
    year: "",
    color: "",
};

const emptyBookingForm: BookingForm = {
    customerName: "",
    vehicleNumber: "",
    serviceType: "GENERAL_SERVICE",
    serviceDate: "",
    serviceTime: "",
};

// ---------------- AUTH HELPERS ----------------

const getToken = () => localStorage.getItem("fleetcare_token");

const getUser = (): User | null => {
    const username = localStorage.getItem("fleetcare_username");
    const role = localStorage.getItem("fleetcare_role");

    if (!username || !role) return null;

    return { username, role };
};

const normalizeRole = (value: string) =>
    value.replace(/^ROLE_/i, "").toUpperCase().trim();

const logout = () => {
    localStorage.removeItem("fleetcare_token");
    localStorage.removeItem("fleetcare_username");
    localStorage.removeItem("fleetcare_role");
    window.location.href = "/login";
};

// ---------------- API REQUEST ----------------

async function apiRequest(
    path: string,
    options: RequestInit = {}
): Promise<unknown> {
    const headers = new Headers(options.headers);

    if (!(options.body instanceof FormData)) {
        headers.set("Content-Type", "application/json");
    }

    const token = getToken();

    if (token) {
        headers.set("Authorization", `Bearer ${token}`);
    }

    const response = await fetch(`${API_URL}${path}`, {
        ...options,
        headers,
    });

    const responseText = await response.text();

    if (!response.ok) {
        throw new Error(
            responseText || `Request failed: ${response.status}`
        );
    }

    if (!responseText) return null;

    const contentType = response.headers.get("content-type") || "";

    if (contentType.includes("application/json")) {
        try {
            return JSON.parse(responseText);
        } catch {
            return responseText;
        }
    }

    return responseText;
}

// ---------------- COMMON HELPERS ----------------

function formatCurrency(value: number) {
    return Number(value || 0).toLocaleString("en-IN", {
        style: "currency",
        currency: "INR",
        maximumFractionDigits: 2,
    });
}

function formatServiceType(value: string) {
    return (value || "")
        .replaceAll("_", " ")
        .toLowerCase()
        .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function getStatusClass(status: string) {
    const value = (status || "").toUpperCase();

    if (
        value === "COMPLETED" ||
        value === "PAID" ||
        value === "HEALTHY"
    ) {
        return "status-success";
    }

    if (value === "PENDING" || value === "CONFIRMED") {
        return "status-pending";
    }

    if (value === "CANCELLED" || value === "UNHEALTHY") {
        return "status-danger";
    }

    return "status-neutral";
}

function getJwtRole(token: string): string {
    try {
        const payload = token.split(".")[1];
        if (!payload) return "";

        const base64 = payload
            .replace(/-/g, "+")
            .replace(/_/g, "/");

        const padded = base64.padEnd(
            base64.length + ((4 - (base64.length % 4)) % 4),
            "="
        );

        const decoded = JSON.parse(atob(padded));

        return (
            decoded.role ||
            decoded.authorities?.[0] ||
            decoded.roles?.[0] ||
            ""
        );
    } catch {
        return "";
    }
}

// ---------------- LOGIN PAGE ----------------

function Login() {
    const navigate = useNavigate();

    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    async function handleLogin(e: React.FormEvent) {
        e.preventDefault();

        setError("");
        setLoading(true);

        try {
            const response = await apiRequest("/api/auth/login", {
                method: "POST",
                body: JSON.stringify({ username, password }),
            });

            let token = "";
            let role = "";
            let returnedUsername = username;

            if (typeof response === "string") {
                token = response.trim();
            } else if (typeof response === "object" && response !== null) {
                const authResponse = response as AuthResponse;

                token = authResponse.token || "";
                role = authResponse.role || "";
                returnedUsername = authResponse.username || username;
            }

            if (!token) {
                throw new Error("Authentication token was not returned.");
            }

            if (!role) {
                role = getJwtRole(token);
            }

            role = normalizeRole(role);

            if (!["ADMIN", "TECHNICIAN", "CUSTOMER"].includes(role)) {
                throw new Error(
                    "Your account role could not be identified. Please contact the administrator."
                );
            }

            localStorage.setItem("fleetcare_token", token);
            localStorage.setItem("fleetcare_username", returnedUsername);
            localStorage.setItem("fleetcare_role", role);

            navigate("/dashboard");
        } catch (err) {
            setError(
                err instanceof Error ? err.message : "Login failed"
            );
        } finally {
            setLoading(false);
        }
    }

    return (
        <div className="auth-container">
            <div className="auth-card">
                <div className="brand-logo">FC</div>

                <h1>FleetCare</h1>
                <p>Automotive Fleet Maintenance Platform</p>

                <h2>Welcome Back</h2>
                <p className="auth-subtitle">Login to your account</p>

                <form onSubmit={handleLogin}>
                    <label>Username</label>
                    <input
                        type="text"
                        placeholder="Enter username"
                        value={username}
                        onChange={(e) => setUsername(e.target.value)}
                        required
                    />

                    <label>Password</label>
                    <input
                        type="password"
                        placeholder="Enter password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        required
                    />

                    {error && <div className="error-message">{error}</div>}

                    <button className="primary-btn" disabled={loading}>
                        {loading ? "Logging in..." : "Login"}
                    </button>
                </form>

                <p className="auth-footer">
                    Don't have an account?{" "}
                    <a href="/register">Register here</a>
                </p>
            </div>
        </div>
    );
}

// ---------------- REGISTER PAGE ----------------

function Register() {
    const navigate = useNavigate();

    const [form, setForm] = useState({
        username: "",
        email: "",
        password: "",
    });

    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    const passwordRules = {
        length: form.password.length >= 8,
        uppercase: /[A-Z]/.test(form.password),
        lowercase: /[a-z]/.test(form.password),
        number: /[0-9]/.test(form.password),
        special: /[^A-Za-z0-9]/.test(form.password),
    };

    const strongPassword = Object.values(passwordRules).every(Boolean);

    async function handleRegister(e: React.FormEvent) {
        e.preventDefault();

        setError("");

        if (!strongPassword) {
            setError(
                "Password must satisfy all the strength requirements."
            );
            return;
        }

        setLoading(true);

        try {
            await apiRequest("/api/auth/register", {
                method: "POST",
                body: JSON.stringify(form),
            });

            alert("Registration successful! Please login.");
            navigate("/login");
        } catch (err) {
            setError(
                err instanceof Error ? err.message : "Registration failed"
            );
        } finally {
            setLoading(false);
        }
    }

    return (
        <div className="auth-container">
            <div className="auth-card">
                <div className="brand-logo">FC</div>

                <h1>FleetCare</h1>
                <p>Create your customer account</p>

                <form onSubmit={handleRegister}>
                    <label>Username</label>
                    <input
                        value={form.username}
                        onChange={(e) =>
                            setForm({ ...form, username: e.target.value })
                        }
                        placeholder="Enter username"
                        required
                    />

                    <label>Email</label>
                    <input
                        type="email"
                        value={form.email}
                        onChange={(e) =>
                            setForm({ ...form, email: e.target.value })
                        }
                        placeholder="Enter email"
                        required
                    />

                    <label>Password</label>
                    <input
                        type="password"
                        value={form.password}
                        onChange={(e) =>
                            setForm({ ...form, password: e.target.value })
                        }
                        placeholder="Create a strong password"
                        minLength={8}
                        required
                    />

                    <div className="password-rules">
                        <small style={{ color: passwordRules.length ? "green" : "inherit" }}>
                            {passwordRules.length ? "✓" : "○"} At least 8 characters
                        </small>
                        <br />
                        <small style={{ color: passwordRules.uppercase ? "green" : "inherit" }}>
                            {passwordRules.uppercase ? "✓" : "○"} One uppercase letter
                        </small>
                        <br />
                        <small style={{ color: passwordRules.lowercase ? "green" : "inherit" }}>
                            {passwordRules.lowercase ? "✓" : "○"} One lowercase letter
                        </small>
                        <br />
                        <small style={{ color: passwordRules.number ? "green" : "inherit" }}>
                            {passwordRules.number ? "✓" : "○"} One number
                        </small>
                        <br />
                        <small style={{ color: passwordRules.special ? "green" : "inherit" }}>
                            {passwordRules.special ? "✓" : "○"} One special character
                        </small>
                    </div>

                    {error && <div className="error-message">{error}</div>}

                    <button
                        className="primary-btn"
                        disabled={loading || !strongPassword}
                    >
                        {loading ? "Creating account..." : "Register"}
                    </button>
                </form>

                <p className="auth-footer">
                    Already registered? <a href="/login">Login</a>
                </p>
            </div>
        </div>
    );
}

// ---------------- PROTECTED ROUTE ----------------

function ProtectedRoute({
                            children,
                        }: {
    children: React.ReactNode;
}) {
    if (!getToken() || !getUser()) {
        return <Navigate to="/login" replace />;
    }

    return <>{children}</>;
}

// ---------------- SIDEBAR ----------------

function Sidebar() {
    const user = getUser();
    const [open, setOpen] = useState(false);

    const role = normalizeRole(user?.role || "CUSTOMER");

    const menu = [
        {
            name: "Dashboard",
            path: "/dashboard",
            icon: LayoutDashboard,
            roles: ["ADMIN", "TECHNICIAN", "CUSTOMER"],
        },
        {
            name: "Vehicles",
            path: "/vehicles",
            icon: Car,
            roles: ["ADMIN", "CUSTOMER"],
        },
        {
            name: "Service Bookings",
            path: "/bookings",
            icon: CalendarDays,
            roles: ["ADMIN", "TECHNICIAN", "CUSTOMER"],
        },
        {
            name: "Maintenance",
            path: "/maintenance",
            icon: Wrench,
            roles: ["ADMIN", "TECHNICIAN", "CUSTOMER"],
        },
        {
            name: "Customers",
            path: "/customers",
            icon: Users,
            roles: ["ADMIN"],
        },
        {
            name: "Billing",
            path: "/billing",
            icon: CreditCard,
            roles: ["ADMIN", "CUSTOMER"],
        },
    ];

    return (
        <>
            <button
                className="mobile-menu"
                onClick={() => setOpen(!open)}
            >
                {open ? <X /> : <Menu />}
            </button>

            <aside className={`sidebar ${open ? "sidebar-open" : ""}`}>
                <div className="sidebar-brand">
                    <div className="brand-logo">FC</div>
                    <div>
                        <h2>FleetCare</h2>
                        <small>Management System</small>
                    </div>
                </div>

                <div className="sidebar-label">MAIN MENU</div>

                <nav>
                    {menu
                        .filter((item) => item.roles.includes(role))
                        .map((item) => {
                            const Icon = item.icon;

                            return (
                                <NavLink
                                    key={item.path}
                                    to={item.path}
                                    onClick={() => setOpen(false)}
                                    className={({ isActive }) =>
                                        isActive ? "nav-link active" : "nav-link"
                                    }
                                >
                                    <Icon size={19} />
                                    <span>{item.name}</span>
                                </NavLink>
                            );
                        })}
                </nav>

                <div className="sidebar-bottom">
                    <div className="user-profile">
                        <div className="avatar">
                            {user?.username?.charAt(0).toUpperCase() || "U"}
                        </div>

                        <div className="user-details">
                            <strong>{user?.username}</strong>
                            <small>{role}</small>
                        </div>
                    </div>

                    <button className="logout-btn" onClick={logout}>
                        <LogOut size={18} />
                        Logout
                    </button>
                </div>
            </aside>

            {open && (
                <div
                    className="sidebar-overlay"
                    onClick={() => setOpen(false)}
                />
            )}
        </>
    );
}

// ---------------- MAIN LAYOUT ----------------

function Layout({
                    children,
                }: {
    children: React.ReactNode;
}) {
    const user = getUser();
    const role = normalizeRole(user?.role || "CUSTOMER");

    return (
        <div className="app-layout">
            <Sidebar />

            <main className="main-content">
                <header className="topbar">
                    <div>
                        <h3>FleetCare Management</h3>
                        <small>Automotive Service Operations</small>
                    </div>

                    <div className="topbar-right">
                        <Bell size={20} />

                        <div className="topbar-user">
                            <ShieldCheck size={18} />
                            <span>{user?.username}</span>
                            <strong>{role}</strong>
                        </div>
                    </div>
                </header>

                <div className="page-content">{children}</div>
            </main>
        </div>
    );
}

// ---------------- DASHBOARD ----------------

function Dashboard() {
    const user = getUser();
    const role = normalizeRole(user?.role || "CUSTOMER");

    const [stats, setStats] = useState<
        { title: string; value: string; color: string }[]
    >([]);

    const [technicianServices, setTechnicianServices] = useState<MaintenanceRecord[]>([]);
    const [technicianPerformance, setTechnicianPerformance] = useState<TechnicianPerformance | null>(null);
    const [allTechnicians, setAllTechnicians] = useState<TechnicianPerformance[]>([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const headings: Record<string, string> = {
        ADMIN: "Administrator Dashboard",
        TECHNICIAN: "Technician Dashboard",
        CUSTOMER: "Customer Dashboard",
    };

    const descriptions: Record<string, string> = {
        ADMIN: "Monitor and manage your complete fleet operations.",
        TECHNICIAN: "Track your assigned services and performance.",
        CUSTOMER: "Manage your vehicles and track your service bookings.",
    };

    async function loadDashboardStats() {
        setLoading(true);
        setError("");

        try {
            if (role === "ADMIN") {
                const results = await Promise.allSettled([
                    apiRequest("/api/vehicles"),
                    apiRequest("/api/bookings"),
                    apiRequest("/api/service-records"),
                    apiRequest("/api/billings"),
                    apiRequest("/api/service-records/performance/technicians"),
                ]);

                const getArray = (index: number): DashboardRecord[] => {
                    const result = results[index];

                    if (
                        result.status === "fulfilled" &&
                        Array.isArray(result.value)
                    ) {
                        return result.value.filter(
                            (item): item is DashboardRecord =>
                                typeof item === "object" && item !== null
                        );
                    }

                    return [];
                };

                const vehicles = getArray(0);
                const bookings = getArray(1);
                const services = getArray(2);
                const billings = getArray(3);

                const activeBookings = bookings.filter((booking) => {
                    const status = String(
                        booking.status ?? booking.bookingStatus ?? ""
                    ).toUpperCase();

                    return status !== "COMPLETED" && status !== "CANCELLED";
                });

                const completedServices = services.filter(
                    (service) =>
                        String(service.serviceStatus).toUpperCase() === "COMPLETED"
                );

                const totalRevenue = billings
                    .filter(
                        (invoice) =>
                            String(invoice.paymentStatus).toUpperCase() === "PAID"
                    )
                    .reduce(
                        (total, invoice) =>
                            total + (Number(invoice.totalAmount) || 0),
                        0
                    );

                const performanceResult = results[4];

                if (
                    performanceResult.status === "fulfilled" &&
                    Array.isArray(performanceResult.value)
                ) {
                    setAllTechnicians(
                        performanceResult.value as TechnicianPerformance[]
                    );
                } else {
                    setAllTechnicians([]);
                }

                setStats([
                    {
                        title: "Total Vehicles",
                        value: String(vehicles.length),
                        color: "blue",
                    },
                    {
                        title: "Active Bookings",
                        value: String(activeBookings.length),
                        color: "orange",
                    },
                    {
                        title: "Completed Services",
                        value: String(completedServices.length),
                        color: "green",
                    },
                    {
                        title: "Total Revenue",
                        value: formatCurrency(totalRevenue),
                        color: "purple",
                    },
                ]);

                if (results.some((result) => result.status === "rejected")) {
                    setError("Some dashboard information could not be loaded.");
                }
            } else if (role === "TECHNICIAN") {
                const results = await Promise.allSettled([
                    apiRequest("/api/service-records/performance/me"),
                    apiRequest("/api/service-records"),
                ]);

                let performance: TechnicianPerformance | null = null;

                if (results[0].status === "fulfilled") {
                    performance = results[0].value as TechnicianPerformance;
                    setTechnicianPerformance(performance);
                } else {
                    setTechnicianPerformance(null);
                }

                if (
                    results[1].status === "fulfilled" &&
                    Array.isArray(results[1].value)
                ) {
                    setTechnicianServices(
                        results[1].value as MaintenanceRecord[]
                    );
                } else {
                    setTechnicianServices([]);
                }

                setStats([
                    {
                        title: "Technician Name",
                        value: performance?.technicianName || user?.username || "N/A",
                        color: "blue",
                    },
                    {
                        title: "Completed Services",
                        value: String(performance?.completedServices ?? 0),
                        color: "green",
                    },
                    {
                        title: "Distinct Vehicles",
                        value: String(performance?.distinctVehicles ?? 0),
                        color: "purple",
                    },
                    {
                        title: "Total Assigned Services",
                        value: String(
                            results[1].status === "fulfilled" &&
                            Array.isArray(results[1].value)
                                ? results[1].value.length
                                : 0
                        ),
                        color: "orange",
                    },
                ]);

                if (results.some((result) => result.status === "rejected")) {
                    setError("Some technician performance information could not be loaded.");
                }
            } else {
                const results = await Promise.allSettled([
                    apiRequest("/api/vehicles"),
                    apiRequest("/api/bookings"),
                ]);

                const vehicles =
                    results[0].status === "fulfilled" &&
                    Array.isArray(results[0].value)
                        ? results[0].value
                        : [];

                const bookings =
                    results[1].status === "fulfilled" &&
                    Array.isArray(results[1].value)
                        ? results[1].value as DashboardRecord[]
                        : [];

                const activeBookings = bookings.filter((booking) => {
                    const status = String(
                        booking.status ?? booking.bookingStatus ?? ""
                    ).toUpperCase();

                    return status !== "COMPLETED" && status !== "CANCELLED";
                });

                setStats([
                    {
                        title: "My Vehicles",
                        value: String(vehicles.length),
                        color: "blue",
                    },
                    {
                        title: "My Active Bookings",
                        value: String(activeBookings.length),
                        color: "orange",
                    },
                    {
                        title: "My Total Bookings",
                        value: String(bookings.length),
                        color: "green",
                    },
                    {
                        title: "Account Role",
                        value: "CUSTOMER",
                        color: "purple",
                    },
                ]);

                if (results.some((result) => result.status === "rejected")) {
                    setError("Some of your dashboard information could not be loaded.");
                }
            }
        } catch {
            setError("Unable to load dashboard information.");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        void loadDashboardStats();
    }, []);

    return (
        <>
            <div className="page-heading">
                <div>
                    <h1>{headings[role] || "Dashboard"}</h1>
                    <p>
                        Welcome back, {user?.username}!{" "}
                        {descriptions[role] || ""}
                    </p>
                </div>

                <button
                    className="primary-btn refresh-btn"
                    onClick={loadDashboardStats}
                    disabled={loading}
                >
                    <RefreshCw size={16} />
                    {loading ? "Loading..." : "Refresh"}
                </button>
            </div>

            {error && <div className="error-message">{error}</div>}

            <div className="stats-grid">
                {stats.map((stat) => (
                    <div className="stat-card" key={stat.title}>
                        <div className={`stat-indicator ${stat.color}`} />
                        <p>{stat.title}</p>
                        <h2>{stat.value}</h2>
                    </div>
                ))}
            </div>

            {/* TECHNICIAN PERFORMANCE AND ASSIGNED SERVICES */}

            {role === "TECHNICIAN" && (
                <>
                    <div className="content-card">
                        <h2>My Performance</h2>
                        <p>
                            Your service performance calculated from actual maintenance records.
                        </p>

                        <div className="vehicle-list-heading">
                            <div>
                                <strong>
                                    Technician: {technicianPerformance?.technicianName || user?.username}
                                </strong>
                                <p>
                                    Username: {technicianPerformance?.technicianUsername || user?.username}
                                </p>
                            </div>
                        </div>
                    </div>

                    <div className="content-card">
                        <h2>My Assigned Services</h2>
                        <p>Your maintenance records and current work status.</p>

                        {technicianServices.length === 0 ? (
                            <p>No assigned maintenance records found.</p>
                        ) : (
                            <div className="vehicle-table-wrapper">
                                <table className="vehicle-table">
                                    <thead>
                                    <tr>
                                        <th>Record ID</th>
                                        <th>Vehicle Number</th>
                                        <th>Service Type</th>
                                        <th>Service Date</th>
                                        <th>Status</th>
                                    </tr>
                                    </thead>

                                    <tbody>
                                    {technicianServices.map((service) => (
                                        <tr key={service.id}>
                                            <td>{service.id}</td>
                                            <td>{service.vehicleNumber}</td>
                                            <td>{formatServiceType(service.serviceType)}</td>
                                            <td>{service.serviceDate}</td>
                                            <td>
                          <span
                              className={`booking-status ${getStatusClass(
                                  service.serviceStatus
                              )}`}
                          >
                            {service.serviceStatus || "N/A"}
                          </span>
                                            </td>
                                        </tr>
                                    ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </div>
                </>
            )}

            {/* ADMIN TECHNICIAN PERFORMANCE */}

            {role === "ADMIN" && (
                <div className="content-card">
                    <h2>Technician Performance</h2>
                    <p>
                        Technician-wise performance statistics calculated from maintenance records.
                    </p>

                    {allTechnicians.length === 0 ? (
                        <p>No technician performance records found yet.</p>
                    ) : (
                        <div className="vehicle-table-wrapper">
                            <table className="vehicle-table">
                                <thead>
                                <tr>
                                    <th>Technician Name</th>
                                    <th>Username</th>
                                    <th>Completed Services</th>
                                    <th>Distinct Vehicles</th>
                                </tr>
                                </thead>

                                <tbody>
                                {allTechnicians.map((technician) => (
                                    <tr key={technician.technicianUsername}>
                                        <td>{technician.technicianName}</td>
                                        <td>{technician.technicianUsername}</td>
                                        <td>
                                            <strong>{technician.completedServices}</strong>
                                        </td>
                                        <td>{technician.distinctVehicles}</td>
                                    </tr>
                                ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            )}

            <div className="content-card">
                <h2>{headings[role] || "FleetCare Overview"}</h2>
                <p>{descriptions[role] || "Welcome to FleetCare."}</p>
            </div>

            <div className="content-card">
                <h2>Quick Actions</h2>

                <div className="quick-actions">
                    {role === "ADMIN" && (
                        <>
                            <NavLink to="/vehicles">Manage Vehicles</NavLink>
                            <NavLink to="/bookings">Manage Bookings</NavLink>
                            <NavLink to="/maintenance">Manage Maintenance</NavLink>
                            <NavLink to="/customers">Manage Customers</NavLink>
                            <NavLink to="/billing">Manage Billing</NavLink>
                        </>
                    )}

                    {role === "TECHNICIAN" && (
                        <>
                            <NavLink to="/bookings">View Bookings</NavLink>
                            <NavLink to="/maintenance">View Maintenance</NavLink>
                        </>
                    )}

                    {role === "CUSTOMER" && (
                        <>
                            <NavLink to="/vehicles">My Vehicles</NavLink>
                            <NavLink to="/bookings">My Bookings</NavLink>
                            <NavLink to="/maintenance">Service History</NavLink>
                            <NavLink to="/billing">My Invoices</NavLink>
                        </>
                    )}
                </div>
            </div>
        </>
    );
}

// ---------------- VEHICLES MANAGEMENT ----------------

function VehiclesPage() {
    const user = getUser();
    const isAdmin = normalizeRole(user?.role || "") === "ADMIN";

    const [vehicles, setVehicles] = useState<Vehicle[]>([]);
    const [form, setForm] = useState<VehicleForm>(emptyVehicleForm);
    const [editingId, setEditingId] = useState<number | null>(null);
    const [loading, setLoading] = useState(false);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    async function loadVehicles() {
        setLoading(true);
        setError("");

        try {
            const result = await apiRequest("/api/vehicles");
            setVehicles(Array.isArray(result) ? result as Vehicle[] : []);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to load vehicles");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        void loadVehicles();
    }, []);

    function handleInputChange(e: React.ChangeEvent<HTMLInputElement>) {
        const { name, value } = e.target;
        setForm((previous) => ({ ...previous, [name]: value }));
    }

    function resetForm() {
        setForm(emptyVehicleForm);
        setEditingId(null);
    }

    async function handleSubmit(e: React.FormEvent) {
        e.preventDefault();
        setError("");
        setSuccess("");

        const vehicleData = {
            vehicleNumber: form.vehicleNumber.trim(),
            brand: form.brand.trim(),
            model: form.model.trim(),
            year: Number(form.year),
            color: form.color.trim(),
        };

        if (
            !vehicleData.vehicleNumber ||
            !vehicleData.brand ||
            !vehicleData.model ||
            !vehicleData.color ||
            !form.year
        ) {
            setError("Please fill in all vehicle details.");
            return;
        }

        if (
            !Number.isInteger(vehicleData.year) ||
            vehicleData.year < 1900 ||
            vehicleData.year > new Date().getFullYear() + 1
        ) {
            setError("Please enter a valid vehicle manufacturing year.");
            return;
        }

        setSaving(true);

        try {
            if (editingId !== null) {
                await apiRequest(`/api/vehicles/${editingId}`, {
                    method: "PUT",
                    body: JSON.stringify(vehicleData),
                });
                setSuccess("Vehicle updated successfully!");
            } else {
                await apiRequest("/api/vehicles", {
                    method: "POST",
                    body: JSON.stringify(vehicleData),
                });
                setSuccess("Vehicle added successfully!");
            }

            resetForm();
            await loadVehicles();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to save vehicle");
        } finally {
            setSaving(false);
        }
    }

    function handleEdit(vehicle: Vehicle) {
        setEditingId(vehicle.id);
        setForm({
            vehicleNumber: vehicle.vehicleNumber,
            brand: vehicle.brand,
            model: vehicle.model,
            year: String(vehicle.year),
            color: vehicle.color,
        });
        setError("");
        setSuccess("");
        window.scrollTo({ top: 0, behavior: "smooth" });
    }

    async function handleDelete(id: number) {
        if (!window.confirm("Are you sure you want to delete this vehicle?")) {
            return;
        }

        setError("");
        setSuccess("");

        try {
            await apiRequest(`/api/vehicles/${id}`, { method: "DELETE" });
            setSuccess("Vehicle deleted successfully!");
            if (editingId === id) resetForm();
            await loadVehicles();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to delete vehicle");
        }
    }

    return (
        <>
            <div className="page-heading">
                <div>
                    <h1>Vehicles</h1>
                    <p>View and manage your registered vehicles.</p>
                </div>

                <button className="primary-btn refresh-btn" onClick={loadVehicles} disabled={loading}>
                    <RefreshCw size={16} />
                    {loading ? "Refreshing..." : "Refresh"}
                </button>
            </div>

            {(isAdmin || normalizeRole(user?.role || "") === "CUSTOMER") && (
                <div className="content-card">
                    <h2>{editingId !== null ? "Update Vehicle" : "Add New Vehicle"}</h2>

                    <form onSubmit={handleSubmit}>
                        <div className="vehicle-form-grid">
                            <div>
                                <label>Vehicle Number</label>
                                <input name="vehicleNumber" value={form.vehicleNumber} onChange={handleInputChange} placeholder="Example: AP39AB1234" required />
                            </div>
                            <div>
                                <label>Brand</label>
                                <input name="brand" value={form.brand} onChange={handleInputChange} placeholder="Example: Maruti Suzuki" required />
                            </div>
                            <div>
                                <label>Model</label>
                                <input name="model" value={form.model} onChange={handleInputChange} placeholder="Example: Swift" required />
                            </div>
                            <div>
                                <label>Manufacturing Year</label>
                                <input type="number" name="year" value={form.year} onChange={handleInputChange} min="1900" max={new Date().getFullYear() + 1} required />
                            </div>
                            <div>
                                <label>Color</label>
                                <input name="color" value={form.color} onChange={handleInputChange} placeholder="Example: White" required />
                            </div>
                        </div>

                        {error && <div className="error-message">{error}</div>}
                        {success && <div className="success-message">{success}</div>}

                        <div className="vehicle-form-actions">
                            <button type="submit" className="primary-btn" disabled={saving}>
                                <Plus size={16} />
                                {saving ? "Saving..." : editingId !== null ? "Update Vehicle" : "Add Vehicle"}
                            </button>

                            {editingId !== null && (
                                <button type="button" className="secondary-btn" onClick={resetForm}>
                                    Cancel
                                </button>
                            )}
                        </div>
                    </form>
                </div>
            )}

            {error && <div className="error-message">{error}</div>}

            <div className="content-card">
                <div className="vehicle-list-heading">
                    <div>
                        <h2>Registered Vehicles</h2>
                        <p>Total vehicles: {vehicles.length}</p>
                    </div>
                </div>

                {loading && <p>Loading vehicles...</p>}
                {!loading && vehicles.length === 0 && <p>No vehicles found.</p>}

                {!loading && vehicles.length > 0 && (
                    <div className="vehicle-table-wrapper">
                        <table className="vehicle-table">
                            <thead>
                            <tr>
                                <th>ID</th>
                                <th>Vehicle Number</th>
                                <th>Brand</th>
                                <th>Model</th>
                                <th>Year</th>
                                <th>Color</th>
                                {isAdmin && <th>Owner</th>}
                                {isAdmin && <th>Actions</th>}
                            </tr>
                            </thead>
                            <tbody>
                            {vehicles.map((vehicle) => (
                                <tr key={vehicle.id}>
                                    <td>{vehicle.id}</td>
                                    <td>{vehicle.vehicleNumber}</td>
                                    <td>{vehicle.brand}</td>
                                    <td>{vehicle.model}</td>
                                    <td>{vehicle.year}</td>
                                    <td>{vehicle.color}</td>
                                    {isAdmin && <td>{vehicle.ownerUsername}</td>}
                                    {isAdmin && (
                                        <td>
                                            <div className="vehicle-action-buttons">
                                                <button type="button" className="edit-btn" onClick={() => handleEdit(vehicle)} title="Edit vehicle">
                                                    <Pencil size={16} />
                                                </button>
                                                <button type="button" className="delete-btn" onClick={() => handleDelete(vehicle.id)} title="Delete vehicle">
                                                    <Trash2 size={16} />
                                                </button>
                                            </div>
                                        </td>
                                    )}
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </>
    );
}

// ---------------- BOOKINGS MANAGEMENT ----------------

function BookingsPage() {
    const user = getUser();
    const role = normalizeRole(user?.role || "CUSTOMER");
    const isAdmin = role === "ADMIN";

    const [bookings, setBookings] = useState<Booking[]>([]);
    const [form, setForm] = useState<BookingForm>(emptyBookingForm);
    const [editingBooking, setEditingBooking] = useState<Booking | null>(null);
    const [loading, setLoading] = useState(false);
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    async function loadBookings() {
        setLoading(true);
        setError("");

        try {
            const result = await apiRequest("/api/bookings");
            setBookings(Array.isArray(result) ? result as Booking[] : []);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to load bookings");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        void loadBookings();
    }, []);

    function handleInputChange(e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) {
        const { name, value } = e.target;
        setForm((previous) => ({ ...previous, [name]: value }));
    }

    function resetForm() {
        setForm(emptyBookingForm);
        setEditingBooking(null);
    }

    async function handleSubmit(e: React.FormEvent) {
        e.preventDefault();
        setError("");
        setSuccess("");

        if (
            !form.customerName.trim() ||
            !form.vehicleNumber.trim() ||
            !form.serviceType ||
            !form.serviceDate ||
            !form.serviceTime
        ) {
            setError("Please fill in all booking details.");
            return;
        }

        const bookingData = {
            customerName: form.customerName.trim(),
            vehicleNumber: form.vehicleNumber.trim(),
            serviceType: form.serviceType,
            serviceDate: form.serviceDate,
            serviceTime: form.serviceTime.length === 5 ? `${form.serviceTime}:00` : form.serviceTime,
            status: editingBooking?.status || "CONFIRMED",
        };

        setSaving(true);

        try {
            if (editingBooking) {
                await apiRequest(`/api/bookings/${editingBooking.id}`, {
                    method: "PUT",
                    body: JSON.stringify(bookingData),
                });
                setSuccess("Booking updated successfully!");
            } else {
                await apiRequest("/api/bookings", {
                    method: "POST",
                    body: JSON.stringify(bookingData),
                });
                setSuccess("Booking created successfully!");
            }

            resetForm();
            await loadBookings();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to save booking");
        } finally {
            setSaving(false);
        }
    }

    function handleEdit(booking: Booking) {
        setEditingBooking(booking);
        setForm({
            customerName: booking.customerName,
            vehicleNumber: booking.vehicleNumber,
            serviceType: booking.serviceType,
            serviceDate: booking.serviceDate,
            serviceTime: booking.serviceTime.substring(0, 5),
        });
        setError("");
        setSuccess("");
        window.scrollTo({ top: 0, behavior: "smooth" });
    }

    async function handleDelete(id: number) {
        if (!window.confirm("Are you sure you want to delete this booking?")) return;

        setError("");
        setSuccess("");

        try {
            await apiRequest(`/api/bookings/${id}`, { method: "DELETE" });
            setSuccess("Booking deleted successfully!");
            if (editingBooking?.id === id) resetForm();
            await loadBookings();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to delete booking");
        }
    }

    return (
        <>
            <div className="page-heading">
                <div>
                    <h1>Service Bookings</h1>
                    <p>Manage service appointments.</p>
                </div>

                <button className="primary-btn refresh-btn" onClick={loadBookings} disabled={loading}>
                    <RefreshCw size={16} />
                    {loading ? "Refreshing..." : "Refresh"}
                </button>
            </div>

            {(role === "CUSTOMER" || isAdmin) && (
                <div className="content-card">
                    <h2>{editingBooking ? "Update Booking" : "Create New Booking"}</h2>

                    <form onSubmit={handleSubmit}>
                        <div className="vehicle-form-grid">
                            <div>
                                <label>Customer Name</label>
                                <input name="customerName" value={form.customerName} onChange={handleInputChange} placeholder="Enter customer name" required />
                            </div>
                            <div>
                                <label>Vehicle Number</label>
                                <input name="vehicleNumber" value={form.vehicleNumber} onChange={handleInputChange} placeholder="Example: AP39AB1234" required />
                            </div>
                            <div>
                                <label>Service Type</label>
                                <select name="serviceType" value={form.serviceType} onChange={handleInputChange} required>
                                    <option value="GENERAL_SERVICE">General Service</option>
                                    <option value="OIL_CHANGE">Oil Change</option>
                                    <option value="BRAKE_SERVICE">Brake Service</option>
                                    <option value="ENGINE_REPAIR">Engine Repair</option>
                                    <option value="TIRE_REPLACEMENT">Tire Replacement</option>
                                    <option value="AC_SERVICE">AC Service</option>
                                </select>
                            </div>
                            <div>
                                <label>Service Date</label>
                                <input type="date" name="serviceDate" value={form.serviceDate} onChange={handleInputChange} required />
                            </div>
                            <div>
                                <label>Service Time</label>
                                <input type="time" name="serviceTime" value={form.serviceTime} onChange={handleInputChange} required />
                            </div>
                        </div>

                        {isAdmin && editingBooking && (
                            <div style={{ marginTop: "16px" }}>
                                <label>Booking Status</label>
                                <select
                                    value={editingBooking.status}
                                    onChange={(e) => setEditingBooking({ ...editingBooking, status: e.target.value })}
                                >
                                    <option value="CONFIRMED">Confirmed</option>
                                    <option value="PENDING">Pending</option>
                                    <option value="COMPLETED">Completed</option>
                                    <option value="CANCELLED">Cancelled</option>
                                </select>
                            </div>
                        )}

                        {error && <div className="error-message">{error}</div>}
                        {success && <div className="success-message">{success}</div>}

                        <div className="vehicle-form-actions">
                            <button type="submit" className="primary-btn" disabled={saving}>
                                <Plus size={16} />
                                {saving ? "Saving..." : editingBooking ? "Update Booking" : "Create Booking"}
                            </button>
                            {editingBooking && (
                                <button type="button" className="secondary-btn" onClick={resetForm}>
                                    Cancel
                                </button>
                            )}
                        </div>
                    </form>
                </div>
            )}

            {error && <div className="error-message">{error}</div>}

            <div className="content-card">
                <div className="vehicle-list-heading">
                    <div>
                        <h2>Booking Records</h2>
                        <p>Total bookings: {bookings.length}</p>
                    </div>
                </div>

                {loading && <p>Loading bookings...</p>}
                {!loading && bookings.length === 0 && <p>No bookings found.</p>}

                {!loading && bookings.length > 0 && (
                    <div className="vehicle-table-wrapper">
                        <table className="vehicle-table">
                            <thead>
                            <tr>
                                <th>ID</th>
                                <th>Customer</th>
                                <th>Vehicle</th>
                                <th>Service</th>
                                <th>Date</th>
                                <th>Time</th>
                                <th>Status</th>
                                {isAdmin && <th>Actions</th>}
                            </tr>
                            </thead>
                            <tbody>
                            {bookings.map((booking) => (
                                <tr key={booking.id}>
                                    <td>{booking.id}</td>
                                    <td>{booking.customerName}</td>
                                    <td>{booking.vehicleNumber}</td>
                                    <td>{formatServiceType(booking.serviceType)}</td>
                                    <td>{booking.serviceDate}</td>
                                    <td>{booking.serviceTime}</td>
                                    <td>
                      <span className={`booking-status ${getStatusClass(booking.status)}`}>
                        {booking.status}
                      </span>
                                    </td>
                                    {isAdmin && (
                                        <td>
                                            <div className="vehicle-action-buttons">
                                                <button type="button" className="edit-btn" onClick={() => handleEdit(booking)} title="Edit booking">
                                                    <Pencil size={16} />
                                                </button>
                                                <button type="button" className="delete-btn" onClick={() => handleDelete(booking.id)} title="Delete booking">
                                                    <Trash2 size={16} />
                                                </button>
                                            </div>
                                        </td>
                                    )}
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </>
    );
}

// ---------------- MAINTENANCE MANAGEMENT ----------------

function MaintenancePage() {
    const [records, setRecords] = useState<MaintenanceRecord[]>([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    async function loadMaintenance() {
        setLoading(true);
        setError("");

        try {
            const result = await apiRequest("/api/service-records");
            setRecords(Array.isArray(result) ? result as MaintenanceRecord[] : []);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to load maintenance records");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        void loadMaintenance();
    }, []);

    const completedCount = records.filter(
        (record) => record.serviceStatus?.toUpperCase() === "COMPLETED"
    ).length;

    const totalMaintenanceCost = records.reduce(
        (total, record) => total + Number(record.labourCost || 0) + Number(record.partsCost || 0),
        0
    );

    return (
        <>
            <div className="page-heading">
                <div>
                    <h1>Maintenance</h1>
                    <p>View vehicle service history and maintenance details.</p>
                </div>

                <button className="primary-btn refresh-btn" onClick={loadMaintenance} disabled={loading}>
                    <RefreshCw size={16} />
                    {loading ? "Refreshing..." : "Refresh"}
                </button>
            </div>

            <div className="stats-grid">
                <div className="stat-card">
                    <div className="stat-indicator blue" />
                    <p>Total Service Records</p>
                    <h2>{records.length}</h2>
                </div>
                <div className="stat-card">
                    <div className="stat-indicator green" />
                    <p>Completed Services</p>
                    <h2>{completedCount}</h2>
                </div>
                <div className="stat-card">
                    <div className="stat-indicator purple" />
                    <p>Total Maintenance Cost</p>
                    <h2>{formatCurrency(totalMaintenanceCost)}</h2>
                </div>
            </div>

            {error && <div className="error-message">{error}</div>}

            <div className="content-card">
                <div className="vehicle-list-heading">
                    <div>
                        <h2>Service History</h2>
                        <p>Maintenance records retrieved from the server.</p>
                    </div>
                </div>

                {loading && <p>Loading maintenance records...</p>}
                {!loading && records.length === 0 && <p>No maintenance records found.</p>}

                {!loading && records.length > 0 && (
                    <div className="vehicle-table-wrapper">
                        <table className="vehicle-table">
                            <thead>
                            <tr>
                                <th>ID</th>
                                <th>Booking ID</th>
                                <th>Vehicle Number</th>
                                <th>Service Type</th>
                                <th>Service Date</th>
                                <th>Technician</th>
                                <th>Labour Cost</th>
                                <th>Parts Cost</th>
                                <th>Health Score</th>
                                <th>Health Status</th>
                                <th>Service Status</th>
                                <th>Remarks</th>
                            </tr>
                            </thead>
                            <tbody>
                            {records.map((record) => (
                                <tr key={record.id}>
                                    <td>{record.id}</td>
                                    <td>{record.bookingId}</td>
                                    <td>{record.vehicleNumber}</td>
                                    <td>{formatServiceType(record.serviceType)}</td>
                                    <td>{record.serviceDate}</td>
                                    <td>{record.technicianName || "N/A"}</td>
                                    <td>{formatCurrency(record.labourCost)}</td>
                                    <td>{formatCurrency(record.partsCost)}</td>
                                    <td>{record.maintenanceHealthScore ?? "N/A"}</td>
                                    <td>
                      <span className={`booking-status ${getStatusClass(record.maintenanceHealthStatus)}`}>
                        {record.maintenanceHealthStatus || "N/A"}
                      </span>
                                    </td>
                                    <td>
                      <span className={`booking-status ${getStatusClass(record.serviceStatus)}`}>
                        {record.serviceStatus || "N/A"}
                      </span>
                                    </td>
                                    <td>{record.remarks || "—"}</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </>
    );
}

// ---------------- BILLING MANAGEMENT ----------------

function BillingPage() {
    const user = getUser();
    const isAdmin = normalizeRole(user?.role || "") === "ADMIN";

    const [invoices, setInvoices] = useState<BillingRecord[]>([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [updatingPayment, setUpdatingPayment] = useState<number | null>(null);

    async function loadBilling() {
        setLoading(true);
        setError("");

        try {
            const result = await apiRequest("/api/billings");
            setInvoices(Array.isArray(result) ? result as BillingRecord[] : []);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to load billing records");
        } finally {
            setLoading(false);
        }
    }

    async function markAsPaid(invoiceId: number) {
        if (!window.confirm("Mark this invoice as PAID?")) return;

        setUpdatingPayment(invoiceId);
        setError("");

        try {
            await apiRequest(`/api/billings/${invoiceId}/payment-status`, {
                method: "PATCH",
                body: JSON.stringify({ paymentStatus: "PAID" }),
            });

            await loadBilling();
            alert("Payment status updated successfully!");
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to update payment status");
        } finally {
            setUpdatingPayment(null);
        }
    }

    useEffect(() => {
        void loadBilling();
    }, []);

    const paidInvoices = invoices.filter(
        (invoice) => invoice.paymentStatus?.toUpperCase() === "PAID"
    );

    const pendingInvoices = invoices.filter(
        (invoice) => invoice.paymentStatus?.toUpperCase() === "PENDING"
    );

    const totalInvoiceValue = invoices.reduce(
        (total, invoice) => total + Number(invoice.totalAmount || 0),
        0
    );

    const totalPaid = paidInvoices.reduce(
        (total, invoice) => total + Number(invoice.totalAmount || 0),
        0
    );

    return (
        <>
            <div className="page-heading">
                <div>
                    <h1>Billing</h1>
                    <p>View service invoices and payment information.</p>
                </div>

                <button className="primary-btn refresh-btn" onClick={loadBilling} disabled={loading}>
                    <RefreshCw size={16} />
                    {loading ? "Refreshing..." : "Refresh"}
                </button>
            </div>

            <div className="stats-grid">
                <div className="stat-card">
                    <div className="stat-indicator blue" />
                    <p>Total Invoices</p>
                    <h2>{invoices.length}</h2>
                </div>
                <div className="stat-card">
                    <div className="stat-indicator green" />
                    <p>Paid Invoices</p>
                    <h2>{paidInvoices.length}</h2>
                </div>
                <div className="stat-card">
                    <div className="stat-indicator orange" />
                    <p>Pending Invoices</p>
                    <h2>{pendingInvoices.length}</h2>
                </div>
                <div className="stat-card">
                    <div className="stat-indicator purple" />
                    <p>Total Paid Amount</p>
                    <h2>{formatCurrency(totalPaid)}</h2>
                </div>
            </div>

            {error && <div className="error-message">{error}</div>}

            <div className="content-card">
                <div className="vehicle-list-heading">
                    <div>
                        <h2>Invoice Records</h2>
                        <p>Total invoice value: {formatCurrency(totalInvoiceValue)}</p>
                    </div>
                </div>

                {loading && <p>Loading invoices...</p>}
                {!loading && invoices.length === 0 && <p>No billing records found.</p>}

                {!loading && invoices.length > 0 && (
                    <div className="vehicle-table-wrapper">
                        <table className="vehicle-table">
                            <thead>
                            <tr>
                                <th>Invoice ID</th>
                                <th>Booking ID</th>
                                <th>Customer</th>
                                <th>Vehicle Number</th>
                                <th>Service Type</th>
                                <th>Invoice Date</th>
                                <th>Labour Cost</th>
                                <th>Parts Cost</th>
                                <th>GST</th>
                                <th>Total Amount</th>
                                <th>Payment Status</th>
                                {isAdmin && <th>Actions</th>}
                            </tr>
                            </thead>
                            <tbody>
                            {invoices.map((invoice) => (
                                <tr key={invoice.id}>
                                    <td>INV-{String(invoice.id).padStart(4, "0")}</td>
                                    <td>{invoice.bookingId}</td>
                                    <td>{invoice.customerName}</td>
                                    <td>{invoice.vehicleNumber}</td>
                                    <td>{formatServiceType(invoice.serviceType)}</td>
                                    <td>{invoice.invoiceDate}</td>
                                    <td>{formatCurrency(invoice.labourCost)}</td>
                                    <td>{formatCurrency(invoice.partsCost)}</td>
                                    <td>{formatCurrency(invoice.gstAmount)}</td>
                                    <td>
                                        <strong>{formatCurrency(invoice.totalAmount)}</strong>
                                    </td>
                                    <td>
                      <span className={`booking-status ${getStatusClass(invoice.paymentStatus)}`}>
                        {invoice.paymentStatus}
                      </span>
                                    </td>
                                    {isAdmin && (
                                        <td>
                                            {invoice.paymentStatus?.toUpperCase() !== "PAID" ? (
                                                <button
                                                    className="primary-btn"
                                                    onClick={() => markAsPaid(invoice.id)}
                                                    disabled={updatingPayment === invoice.id}
                                                >
                                                    {updatingPayment === invoice.id ? "Updating..." : "Mark as Paid"}
                                                </button>
                                            ) : (
                                                <span className="booking-status status-success">Paid</span>
                                            )}
                                        </td>
                                    )}
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>
        </>
    );
}

// ---------------- CUSTOMERS MANAGEMENT ----------------

function CustomersPage() {
    const [data, setData] = useState<unknown[]>([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    async function loadCustomers() {
        setLoading(true);
        setError("");

        try {
            const result = await apiRequest("/api/auth/users");

            if (Array.isArray(result)) {
                setData(result);
            } else if (result === null) {
                setData([]);
            } else {
                setData([result]);
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : "Unable to load customers");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        void loadCustomers();
    }, []);

    return (
        <>
            <div className="page-heading">
                <div>
                    <h1>Customers</h1>
                    <p>View registered customer information.</p>
                </div>

                <button className="primary-btn refresh-btn" onClick={loadCustomers} disabled={loading}>
                    <RefreshCw size={16} />
                    {loading ? "Refreshing..." : "Refresh"}
                </button>
            </div>

            <div className="content-card">
                <h2>Customer Records</h2>
                <p>Total records: {data.length}</p>

                {loading && <p>Loading customers...</p>}
                {error && <div className="error-message">{error}</div>}
                {!loading && !error && data.length === 0 && <p>No customer records found.</p>}

                {data.map((item, index) => (
                    <pre className="data-item" key={index}>
            {JSON.stringify(item, null, 2)}
          </pre>
                ))}
            </div>
        </>
    );
}

// ---------------- PAGE ROUTES ----------------

function AppPages() {
    const user = getUser();
    const role = normalizeRole(user?.role || "CUSTOMER");

    return (
        <Layout>
            <Routes>
                <Route path="/dashboard" element={<Dashboard />} />

                <Route
                    path="/vehicles"
                    element={
                        role === "ADMIN" || role === "CUSTOMER"
                            ? <VehiclesPage />
                            : <Navigate to="/dashboard" replace />
                    }
                />

                <Route path="/bookings" element={<BookingsPage />} />
                <Route path="/maintenance" element={<MaintenancePage />} />

                <Route
                    path="/customers"
                    element={
                        role === "ADMIN"
                            ? <CustomersPage />
                            : <Navigate to="/dashboard" replace />
                    }
                />

                <Route
                    path="/billing"
                    element={
                        role === "ADMIN" || role === "CUSTOMER"
                            ? <BillingPage />
                            : <Navigate to="/dashboard" replace />
                    }
                />

                <Route path="*" element={<Navigate to="/dashboard" replace />} />
            </Routes>
        </Layout>
    );
}

// ---------------- MAIN APP ----------------

function App() {
    return (
        <BrowserRouter>
            <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />

                <Route
                    path="/*"
                    element={
                        <ProtectedRoute>
                            <AppPages />
                        </ProtectedRoute>
                    }
                />
            </Routes>
        </BrowserRouter>
    );
}

export default App;
