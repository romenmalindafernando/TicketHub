"use strict";

/* ==============================
   APPLICATION STATE
============================== */

const $ = id => document.getElementById(id);

const state = {
    token: sessionStorage.getItem("ticketHubToken"),
    user: null,
    events: [],
    reservations: [],
    users: [],
    page: "events"
};

/* ==============================
   UTILITY FUNCTIONS
============================== */

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

function money(value) {
    return "Rs. " + Number(value || 0).toLocaleString(
        "en-LK",
        {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        }
    );
}

function formatDate(value) {
    if (!value) return "-";

    const date = new Date(value);

    return Number.isNaN(date.getTime())
        ? escapeHtml(value)
        : date.toLocaleString();
}

function formValues(form) {
    return Object.fromEntries(new FormData(form));
}

function notify(message, type = "success") {
    const element = $("notification");

    element.textContent = message;
    element.className = "notification " + type;
    element.hidden = false;

    window.scrollTo({
        top: 0,
        behavior: "smooth"
    });
}

function clearNotification() {
    $("notification").hidden = true;
}

function showError(error) {
    notify(
        error.status
            ? "HTTP " + error.status + ": " + error.message
            : error.message || "Something went wrong",
        "error"
    );
}

function emptyState(message) {
    return `<div class="empty-state">
        ${escapeHtml(message)}
    </div>`;
}

async function runAction(action) {
    try {
        await action();
    } catch (error) {
        showError(error);
    }
}

function bindAction(id, action) {
    $(id).addEventListener("click", () => runAction(action));
}

/* ==============================
   API CLIENT
============================== */

async function api(path, options = {}) {

    const {
        method = "GET",
        body,
        token = state.token
    } = options;

    const headers = {
        "Content-Type": "application/json",
        "ngrok-skip-browser-warning": "true"
    };

    if (token) {
        headers.Authorization = "Bearer " + token;
    }

    const response = await fetch(path, {
        method,
        headers,
        body: body === undefined
            ? undefined
            : JSON.stringify(body)
    });

    const text = await response.text();

    let data = null;

    try {
        data = text ? JSON.parse(text) : null;
    } catch {
        data = null;
    }

    if (!response.ok) {

        if (
            response.status === 401 &&
            token &&
            token === state.token &&
            path !== "/api/auth/login" &&
            path !== "/api/auth/register"
        ) {
            logout("Session expired or token rejected.");
        }

        const error = new Error(
            data?.message || "Request failed"
        );

        error.status = response.status;

        throw error;
    }

    return data;
}

/* ==============================
   AUTHENTICATION
============================== */

function showAuthTab(tab) {

    $("loginForm").hidden = tab !== "login";
    $("registerForm").hidden = tab !== "register";

    $("loginTab").classList.toggle(
        "active", tab === "login"
    );

    $("registerTab").classList.toggle(
        "active", tab === "register"
    );
}

function logout(message = "Logged out successfully.") {

    state.token = null;
    state.user = null;
    state.events = [];
    state.reservations = [];
    state.users = [];
    state.page = "events";

    sessionStorage.removeItem("ticketHubToken");

    $("appSection").hidden = true;
    $("authSection").hidden = false;
    $("userBadge").hidden = true;
    $("logoutButton").hidden = true;

    $("eventsList").replaceChildren();
    $("reservationsList").replaceChildren();
    $("usersList").replaceChildren();
    $("statsList").replaceChildren();

    $("jwtHeader").textContent = "";
    $("jwtPayload").textContent = "";
    $("tamperResult").textContent = "";

    if ($("modal").open) {
        $("modal").close();
    }

    $("loginForm").reset();
    $("registerForm").reset();

    showAuthTab("login");

    notify(message, "info");
}

async function enterApplication() {

    state.user = await api("/api/auth/me");

    $("authSection").hidden = true;
    $("appSection").hidden = false;

    $("userBadge").hidden = false;
    $("logoutButton").hidden = false;

    $("userBadge").textContent =
        state.user.username + " | " + state.user.role;

    document.querySelectorAll("[data-role]")
        .forEach(element => {
            element.hidden =
                element.dataset.role !== state.user.role;
        });

    $("createEventButton").hidden =
        !["ADMIN", "ORGANIZER"].includes(state.user.role);

    await showPage("events");
}

$("loginForm").addEventListener("submit", async event => {

    event.preventDefault();

    const form = event.currentTarget;
    const button = form.querySelector('[type="submit"]');

    button.disabled = true;

    try {

        const credentials = formValues(form);

        const result = await api("/api/auth/login", {
            method: "POST",
            body: credentials,
            token: null
        });

        state.token = result.token;

        sessionStorage.setItem(
            "ticketHubToken",
            state.token
        );

        form.reset();

        await enterApplication();

        notify("Login successful. Welcome, " +
            state.user.fullName + "!");

    } catch (error) {

        showError(error);

    } finally {

        button.disabled = false;
    }
});

$("registerForm").addEventListener(
    "submit",
    async event => {

        event.preventDefault();

        const form = event.currentTarget;
        const button = form.querySelector('[type="submit"]');

        button.disabled = true;

        try {

            const data = formValues(form);

            await api("/api/auth/register", {
                method: "POST",
                token: null,
                body: {
                    ...data,
                    role: "CUSTOMER"
                }
            });

            form.reset();

            showAuthTab("login");

            $("loginUsername").value = data.username;

            notify("Account created. You can now log in.");

        } catch (error) {

            showError(error);

        } finally {

            button.disabled = false;
        }
    }
);

/* ==============================
   PAGE NAVIGATION
============================== */

async function showPage(page) {

    if (!state.user) return;

    if (
        ["users", "stats"].includes(page) &&
        state.user.role !== "ADMIN"
    ) {
        return;
    }

    state.page = page;

    clearNotification();

    document.querySelectorAll(".page")
        .forEach(element => {
            element.hidden =
                element.id !== page + "Page";
        });

    document.querySelectorAll("[data-page]")
        .forEach(button => {
            button.classList.toggle(
                "active",
                button.dataset.page === page
            );
        });

    switch (page) {

        case "events":
            await loadEvents();
            break;

        case "reservations":
            await loadReservations();
            break;

        case "users":
            await loadUsers();
            break;

        case "stats":
            await loadStats();
            break;

        case "jwt":
            renderJwt();
            break;
    }
}

/* ==============================
   REUSABLE MODAL
============================== */

function openModal(title, fields, onSubmit, buttonText = "Save") {

    $("modalTitle").textContent = title;

    $("modalBody").innerHTML = `
        <form id="modalForm">

            ${fields}

            <div id="modalError"
                 class="notification error"
                 role="alert"
                 hidden></div>

            <div class="form-actions">

                <button type="button"
                        id="modalCancel"
                        class="btn btn-secondary">
                    Cancel
                </button>

                <button type="submit"
                        class="btn btn-primary">
                    ${escapeHtml(buttonText)}
                </button>

            </div>

        </form>
    `;

    $("modalCancel").onclick = () => $("modal").close();

    $("modalForm").addEventListener(
        "submit",
        async event => {

            event.preventDefault();

            const form = event.currentTarget;
            const button = form.querySelector('[type="submit"]');

            button.disabled = true;
            $("modalError").hidden = true;

            try {

                await onSubmit(formValues(form));

                if ($("modal").open) {
                    $("modal").close();
                }

            } catch (error) {

                const target = $("modalError");

                if (target) {
                    target.textContent =
                        (error.status
                            ? "HTTP " + error.status + ": "
                            : "") + error.message;

                    target.hidden = false;
                }

            } finally {

                button.disabled = false;
            }
        }
    );

    $("modal").showModal();
}

/* ==============================
   EVENTS
============================== */

async function loadEvents() {

    const keyword = $("searchInput").value.trim();

    $("eventsList").innerHTML =
        '<div class="loading">Loading events...</div>';

    state.events = await api(
        "/api/events?keyword=" +
        encodeURIComponent(keyword)
    );

    renderEvents();
}

function renderEvents() {

    if (!state.events.length) {

        $("eventsList").innerHTML =
            emptyState("No events found.");

        return;
    }

    const role = state.user.role;

    $("eventsList").innerHTML =
        state.events.map(event => {

            const total = Number(event.totalSeats);
            const available = Number(event.availableSeats);

            const percent = total > 0
                ? Math.min(100, Math.max(0,
                    available / total * 100))
                : 0;

            const canEdit =
                role === "ADMIN" ||
                (
                    role === "ORGANIZER" &&
                    event.organizerUsername ===
                        state.user.username
                );

            const id = escapeHtml(event.id);

            return `
                <article class="event-card">

                    <div class="event-banner">
                        ${escapeHtml(event.name)}
                    </div>

                    <div class="event-body">

                        <h3>${escapeHtml(event.name)}</h3>

                        <div class="event-description">
                            ${escapeHtml(event.description || "")}
                        </div>

                        <div class="event-details">

                            <div>
                                Venue:
                                ${escapeHtml(event.venue)}
                            </div>

                            <div>
                                Date:
                                ${escapeHtml(formatDate(event.eventDate))}
                            </div>

                            <div>
                                Organizer:
                                ${escapeHtml(event.organizerUsername)}
                            </div>

                        </div>

                        <div class="seat-info">

                            <strong>
                                ${available} / ${total} seats available
                            </strong>

                            <span>${Math.round(percent)}%</span>

                        </div>

                        <div class="seat-meter">

                            <div class="seat-meter-fill
                                ${available === 0
                                    ? "sold-out"
                                    : percent <= 25 ? "low" : ""}"
                                style="width:${percent}%">
                            </div>

                        </div>

                        <div class="event-price">
                            ${money(event.price)}
                        </div>

                        <div class="event-actions">

                            ${role === "CUSTOMER" ? `
                                <button
                                    class="btn btn-primary"
                                    data-action="book"
                                    data-id="${id}"
                                    ${available === 0 ? "disabled" : ""}>
                                    ${available === 0
                                        ? "Sold out"
                                        : "Book tickets"}
                                </button>
                            ` : ""}

                            ${canEdit ? `
                                <button
                                    class="btn btn-secondary"
                                    data-action="edit-event"
                                    data-id="${id}">
                                    Edit
                                </button>
                            ` : ""}

                            ${role === "ADMIN" ? `
                                <button
                                    class="btn btn-danger"
                                    data-action="delete-event"
                                    data-id="${id}">
                                    Delete
                                </button>
                            ` : ""}

                        </div>

                    </div>

                </article>
            `;
        }).join("");
}

/* ==============================
   CREATE AND UPDATE EVENT
============================== */

function eventForm(event = null) {

    const editing = Boolean(event);

    openModal(
        editing ? "Edit Event" : "Create Event",
        `
            <label>Event name</label>

            <input name="name"
                   maxlength="150"
                   value="${escapeHtml(event?.name)}"
                   required>

            <label>Description</label>

            <textarea name="description"
                      maxlength="2000">${escapeHtml(
                        event?.description
                      )}</textarea>

            <label>Venue</label>

            <input name="venue"
                   maxlength="200"
                   value="${escapeHtml(event?.venue)}"
                   required>

            <label>Event date and time</label>

            <input name="eventDate"
                   type="datetime-local"
                   value="${escapeHtml(
                        event?.eventDate?.slice(0, 16)
                   )}"
                   required>

            <label>Ticket price (LKR)</label>

            <input name="price"
                   type="number"
                   min="0"
                   max="9999999999.99"
                   step="0.01"
                   value="${event ? Number(event.price) : ""}"
                   required>

            <label>Total seats</label>

            <input name="totalSeats"
                   type="number"
                   min="1"
                   max="100000"
                   value="${event ? Number(event.totalSeats) : 20}"
                   required>
        `,
        async data => {

            const payload = {
                ...data,
                price: Number(data.price),
                totalSeats: Number(data.totalSeats)
            };

            await api(
                editing
                    ? "/api/events/" +
                        encodeURIComponent(event.id)
                    : "/api/events",
                {
                    method: editing ? "PUT" : "POST",
                    body: payload
                }
            );

            $("modal").close();

            await loadEvents();

            notify(
                editing
                    ? "Event updated successfully."
                    : "Event created successfully."
            );
        },
        editing ? "Save Changes" : "Create Event"
    );
}

async function deleteEvent(event) {

    if (!confirm("Delete event: " + event.name + "?")) {
        return;
    }

    await api(
        "/api/events/" + encodeURIComponent(event.id),
        {
            method: "DELETE"
        }
    );

    await loadEvents();

    notify("Event deleted successfully.");
}

/* ==============================
   BOOK TICKETS
============================== */

function bookEvent(event) {

    openModal(
        "Book Tickets",
        `
            <h3>${escapeHtml(event.name)}</h3>

            <p class="muted">
                ${event.availableSeats} seats available
            </p>

            <p>
                Price per seat:
                <strong>${money(event.price)}</strong>
            </p>

            <label>Number of seats (1-10)</label>

            <input id="bookingSeats"
                   name="seats"
                   type="number"
                   min="1"
                   max="10"
                   value="2"
                   required>

            <p>
                Total:
                <strong id="bookingTotal">
                    ${money(event.price * 2)}
                </strong>
            </p>
        `,
        async data => {

            await api("/api/reservations", {
                method: "POST",
                body: {
                    eventId: event.id,
                    seats: Number(data.seats)
                }
            });

            $("modal").close();

            await loadEvents();

            notify("Tickets booked successfully.");
        },
        "Confirm Booking"
    );

    $("bookingSeats").addEventListener("input", () => {

        $("bookingTotal").textContent = money(
            Number($("bookingSeats").value) *
            Number(event.price)
        );
    });
}

/* ==============================
   RESERVATIONS
============================== */

async function loadReservations() {

    $("reservationsList").innerHTML =
        '<div class="loading">Loading reservations...</div>';

    const endpoint =
        state.user.role === "CUSTOMER"
            ? "/api/reservations/my"
            : "/api/reservations";

    const [reservations, events] = await Promise.all([
        api(endpoint),
        api("/api/events")
    ]);

    state.reservations = reservations;

    const eventMap = new Map(
        events.map(event => [event.id, event])
    );

    if (!reservations.length) {

        $("reservationsList").innerHTML =
            emptyState("No reservations found.");

        return;
    }

    $("reservationsList").innerHTML =
        reservations.map(reservation => {

            const event = eventMap.get(
                reservation.eventId
            );

            const confirmed =
                reservation.status === "CONFIRMED";

            const canManage =
                confirmed &&
                (
                    state.user.role === "ADMIN" ||
                    (
                        state.user.role === "CUSTOMER" &&
                        reservation.username ===
                            state.user.username
                    )
                );

            const id = escapeHtml(reservation.id);

            return `
                <article class="reservation-card">

                    <div class="reservation-header">

                        <div>

                            <h3>
                                ${escapeHtml(
                                    event?.name || "Event"
                                )}
                            </h3>

                            <p class="muted">
                                Customer:
                                ${escapeHtml(reservation.username)}
                            </p>

                        </div>

                        <span class="badge
                            ${confirmed
                                ? "badge-confirmed"
                                : "badge-cancelled"}">
                            ${escapeHtml(reservation.status)}
                        </span>

                    </div>

                    <div class="reservation-details">

                        <div>
                            <span class="muted">Seats</span>
                            <strong>${reservation.seats}</strong>
                        </div>

                        <div>
                            <span class="muted">Unit price</span>
                            <strong>
                                ${money(reservation.unitPrice)}
                            </strong>
                        </div>

                        <div>
                            <span class="muted">Total</span>
                            <strong>
                                ${money(reservation.totalPrice)}
                            </strong>
                        </div>

                    </div>

                    <p class="muted">
                        Created:
                        ${escapeHtml(formatDate(reservation.createdAt))}
                    </p>

                    <div class="reservation-actions">

                        ${canManage ? `
                            <button
                                class="btn btn-secondary"
                                data-action="edit-reservation"
                                data-id="${id}">
                                Change Seats
                            </button>

                            <button
                                class="btn btn-danger"
                                data-action="cancel-reservation"
                                data-id="${id}">
                                Cancel Reservation
                            </button>
                        ` : ""}

                    </div>

                </article>
            `;
        }).join("");
}

function editReservation(reservation) {

    openModal(
        "Update Reservation",
        `
            <label>New number of seats (1-10)</label>

            <input name="seats"
                   type="number"
                   min="1"
                   max="10"
                   value="${reservation.seats}"
                   required>

            <p class="muted">
                The event's available seats will be
                adjusted automatically.
            </p>
        `,
        async data => {

            await api(
                "/api/reservations/" +
                    encodeURIComponent(reservation.id),
                {
                    method: "PUT",
                    body: {
                        seats: Number(data.seats)
                    }
                }
            );

            $("modal").close();

            await loadReservations();

            notify("Reservation updated successfully.");
        },
        "Update Reservation"
    );
}

async function cancelReservation(reservation) {

    if (!confirm("Cancel this reservation?")) {
        return;
    }

    await api(
        "/api/reservations/" +
            encodeURIComponent(reservation.id),
        {
            method: "DELETE"
        }
    );

    await loadReservations();

    notify("Reservation cancelled. Seats released.");
}

/* ==============================
   ADMIN USER MANAGEMENT
============================== */

async function loadUsers() {

    state.users = await api("/api/admin/users");

    if (!state.users.length) {

        $("usersList").innerHTML =
            emptyState("No users found.");

        return;
    }

    $("usersList").innerHTML = `
        <table>

            <thead>

                <tr>
                    <th>Username</th>
                    <th>Full name</th>
                    <th>Role</th>
                    <th>Actions</th>
                </tr>

            </thead>

            <tbody>

                ${state.users.map(user => `
                    <tr>

                        <td>${escapeHtml(user.username)}</td>

                        <td>${escapeHtml(user.fullName)}</td>

                        <td>
                            <span class="badge badge-${escapeHtml(
                                user.role.toLowerCase()
                            )}">
                                ${escapeHtml(user.role)}
                            </span>
                        </td>

                        <td>

                            <button
                                class="btn btn-secondary btn-small"
                                data-action="edit-user"
                                data-id="${escapeHtml(user.id)}">
                                Edit
                            </button>

                            <button
                                class="btn btn-danger btn-small"
                                data-action="delete-user"
                                data-id="${escapeHtml(user.id)}">
                                Delete
                            </button>

                        </td>

                    </tr>
                `).join("")}

            </tbody>

        </table>
    `;
}

function userForm(user = null) {

    const editing = Boolean(user);

    const role = user?.role || "CUSTOMER";

    openModal(
        editing ? "Edit User" : "Add User",
        `
            ${!editing ? `
                <label>Username</label>

                <input name="username"
                       minlength="3"
                       maxlength="50"
                       required>
            ` : `
                <p class="muted">
                    Username: ${escapeHtml(user.username)}
                </p>
            `}

            <label>Full name</label>

            <input name="fullName"
                   maxlength="100"
                   value="${escapeHtml(user?.fullName)}"
                   required>

            <label>Role</label>

            <select name="role">

                ${["CUSTOMER", "ORGANIZER", "ADMIN"]
                    .map(item => `
                        <option value="${item}"
                            ${item === role ? "selected" : ""}>
                            ${item}
                        </option>
                    `).join("")}

            </select>

            <label>
                ${editing ? "New password (optional)" : "Password"}
            </label>

            <input name="password"
                   type="password"
                   minlength="8"
                   maxlength="64"
                   autocomplete="new-password"
                   ${editing ? "" : "required"}>
        `,
        async data => {

            if (editing && !data.password) {
                delete data.password;
            }

            await api(
                editing
                    ? "/api/admin/users/" +
                        encodeURIComponent(user.id)
                    : "/api/auth/register",
                {
                    method: editing ? "PUT" : "POST",
                    body: data
                }
            );

            $("modal").close();

            await loadUsers();

            notify(
                editing
                    ? "User updated successfully."
                    : "User created successfully."
            );
        },
        editing ? "Save Changes" : "Create User"
    );
}

async function deleteUser(user) {

    if (!confirm("Delete user: " + user.username + "?")) {
        return;
    }

    await api(
        "/api/admin/users/" +
            encodeURIComponent(user.id),
        {
            method: "DELETE"
        }
    );

    await loadUsers();

    notify("User deleted successfully.");
}

/* ==============================
   ADMIN STATISTICS
============================== */

async function loadStats() {

    const stats = await api("/api/admin/stats");

    const cards = [
        ["Total Users", stats.totalUsers],
        ["Customers", stats.totalCustomers],
        ["Organizers", stats.totalOrganizers],
        ["Administrators", stats.totalAdmins],
        ["Total Events", stats.totalEvents],
        ["Total Reservations", stats.totalReservations],
        ["Confirmed Reservations", stats.confirmedReservations],
        ["Cancelled Reservations", stats.cancelledReservations],
        ["Tickets Sold", stats.ticketsSold],
        ["Total Revenue", money(stats.totalRevenue)]
    ];

    $("statsList").innerHTML =
        cards.map(([label, value]) => `
            <div class="stat-card">

                <div class="stat-label">
                    ${escapeHtml(label)}
                </div>

                <div class="stat-value">
                    ${escapeHtml(value)}
                </div>

            </div>
        `).join("");
}

/* ==============================
   JWT INSPECTOR
============================== */

function decodeJwtPart(part) {

    const base64 = part
        .replaceAll("-", "+")
        .replaceAll("_", "/");

    const padded = base64.padEnd(
        Math.ceil(base64.length / 4) * 4,
        "="
    );

    const bytes = Uint8Array.from(
        atob(padded),
        character => character.charCodeAt(0)
    );

    return JSON.parse(
        new TextDecoder().decode(bytes)
    );
}

function renderJwt() {

    try {

        const parts = state.token.split(".");

        $("jwtHeader").textContent =
            JSON.stringify(
                decodeJwtPart(parts[0]),
                null,
                2
            );

        const payload = decodeJwtPart(parts[1]);

        $("jwtPayload").textContent =
            JSON.stringify(payload, null, 2);

        $("tamperResult").textContent = "";

    } catch {

        $("jwtHeader").textContent =
            "Unable to decode token";

        $("jwtPayload").textContent = "";
    }
}

async function testTamperedToken() {

    if (!state.token) return;

    const parts = state.token.split(".");

    const payload = decodeJwtPart(parts[1]);

    payload.role =
        payload.role === "ADMIN"
            ? "CUSTOMER"
            : "ADMIN";

    const bytes = new TextEncoder().encode(
        JSON.stringify(payload)
    );

    const encoded = btoa(
        String.fromCharCode(...bytes)
    )
        .replaceAll("+", "-")
        .replaceAll("/", "_")
        .replaceAll("=", "");

    const tamperedToken =
        parts[0] + "." + encoded + "." + parts[2];

    try {

        await api("/api/events", {
            token: tamperedToken
        });

        $("tamperResult").textContent =
            "FAIL: Modified token was unexpectedly accepted.";

    } catch (error) {

        $("tamperResult").textContent =
            (error.status === 401 ? "PASS" : "Unexpected result") +
            "\nHTTP " + (error.status || "Network error") +
            "\n" + error.message +
            "\n\nThe original session token remains unchanged.";
    }
}

/* ==============================
   DARK MODE
============================== */

function applyTheme(theme) {

    document.documentElement.classList.toggle(
        "dark",
        theme === "dark"
    );

    $("themeButton").textContent =
        theme === "dark"
            ? "Light mode"
            : "Dark mode";

    localStorage.setItem("ticketHubTheme", theme);
}

/* ==============================
   EVENT LISTENERS
============================== */

$("loginTab").onclick = () => showAuthTab("login");

$("registerTab").onclick = () => showAuthTab("register");

$("logoutButton").onclick = () => logout();

$("closeModal").onclick = () => $("modal").close();

$("themeButton").onclick = () => {

    applyTheme(
        document.documentElement.classList.contains("dark")
            ? "light"
            : "dark"
    );
};

document.querySelectorAll("[data-demo]")
    .forEach(button => {

        button.onclick = () => {

            $("loginUsername").value =
                button.dataset.demo;

            $("loginPassword").value = "";

            $("loginPassword").focus();
        };
    });

document.querySelectorAll("[data-page]")
    .forEach(button => {

        button.onclick = () => runAction(
            () => showPage(button.dataset.page)
        );
    });

$("searchForm").addEventListener("submit", event => {

    event.preventDefault();

    runAction(loadEvents);
});

bindAction("clearSearch", async () => {

    $("searchInput").value = "";

    await loadEvents();
});

bindAction("createEventButton", () => eventForm());

bindAction("createUserButton", () => userForm());

bindAction("refreshReservations", loadReservations);

bindAction("refreshStats", loadStats);

bindAction("tamperButton", testTamperedToken);

document.addEventListener("click", event => {

    const button = event.target.closest("[data-action]");

    if (!button || button.disabled || !state.user) return;

    runAction(async () => {

        button.disabled = true;

        const id = button.dataset.id;

        const action = button.dataset.action;

        const selectedEvent =
            state.events.find(item => item.id === id);

        const reservation =
            state.reservations.find(item => item.id === id);

        const user =
            state.users.find(item => item.id === id);

        try {

            switch (action) {

                case "book":
                    if (selectedEvent) bookEvent(selectedEvent);
                    break;

                case "edit-event":
                    if (selectedEvent) eventForm(selectedEvent);
                    break;

                case "delete-event":
                    if (selectedEvent) await deleteEvent(selectedEvent);
                    break;

                case "edit-reservation":
                    if (reservation) editReservation(reservation);
                    break;

                case "cancel-reservation":
                    if (reservation) await cancelReservation(reservation);
                    break;

                case "edit-user":
                    if (user) userForm(user);
                    break;

                case "delete-user":
                    if (user) await deleteUser(user);
                    break;
            }

        } finally {

            button.disabled = false;
        }
    });
});

/* ==============================
   APPLICATION INITIALIZATION
============================== */

async function initialize() {

    applyTheme(
        localStorage.getItem("ticketHubTheme") || "light"
    );

    showAuthTab("login");

    if (state.token) {

        try {

            await enterApplication();

        } catch {

            logout("Please log in again.");
        }
    }
}

initialize();