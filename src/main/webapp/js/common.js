/* =====================================================================
   common.js - used by EVERY page
   - api()            call the Java servlets and get JSON back
   - header / footer  built here so every page looks the same
   - small helpers    money(), escapeHtml(), toast() ...
   ===================================================================== */

// "." for pages in the root folder, ".." for pages in /admin (set in <meta name="base">)
const BASE = document.querySelector('meta[name="base"]')?.content || '.';

class ApiError extends Error {
    constructor(message, status) {
        super(message);
        this.status = status;
    }
}

/**
 * Call the backend. Example: await api('/products?q=watch')
 * POST/PUT/DELETE send JSON and the header X-Requested-With (needed by SecurityFilter).
 */
async function api(path, { method = 'GET', body } = {}) {
    const options = {
        method,
        credentials: 'same-origin',
        headers: { 'X-Requested-With': 'XMLHttpRequest' }
    };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }

    const response = await fetch(`${BASE}/api${path}`, options);
    let data = null;
    try {
        data = await response.json();
    } catch (e) {
        // no JSON in the answer
    }
    if (!response.ok) {
        throw new ApiError((data && data.error) || 'Something went wrong. Please try again.', response.status);
    }
    return data;
}

// ---------------------------------------------------------------------
//  Logged-in user
// ---------------------------------------------------------------------
const Auth = {
    user: null,
    loaded: false,

    async load() {
        if (!this.loaded) {
            try {
                this.user = await api('/auth/me');
            } catch (e) {
                this.user = null;
            }
            this.loaded = true;
        }
        return this.user;
    }
};

/** Send the user to the login page, and come back here after login. */
function goToLogin() {
    const next = location.pathname + location.search;
    location.href = `${BASE}/login.html?next=${encodeURIComponent(next)}`;
}

async function requireLogin() {
    const user = await Auth.load();
    if (!user) {
        goToLogin();
        return new Promise(() => {});   // page is changing: stop here quietly (never finishes)
    }
    return user;
}

async function requireAdmin() {
    const user = await requireLogin();
    if (user.role !== 'ADMIN') {
        location.href = `${BASE}/index.html`;
        return new Promise(() => {});   // page is changing: stop here quietly
    }
    return user;
}

async function logout() {
    try {
        await api('/auth/logout', { method: 'POST' });
    } finally {
        location.href = `${BASE}/index.html`;
    }
}

// ---------------------------------------------------------------------
//  Helpers
// ---------------------------------------------------------------------

/** ALWAYS use this before putting user data into innerHTML (stops XSS attacks). */
function escapeHtml(value) {
    return String(value ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function money(amount) {
    return 'Rs ' + Number(amount).toLocaleString('en-US', { maximumFractionDigits: 0 });
}

function formatDate(isoText, withTime = false) {
    if (!isoText) return '-';
    const date = new Date(isoText);
    const options = { day: '2-digit', month: 'short', year: 'numeric' };
    if (withTime) {
        options.hour = '2-digit';
        options.minute = '2-digit';
    }
    return date.toLocaleString('en-GB', options);
}

/** image paths in the database are like "images/products/p1.svg" */
function imageUrl(path) {
    if (!path) return `${BASE}/images/placeholder.svg`;
    return path.startsWith('https://') ? path : `${BASE}/${path}`;
}

function getParam(name) {
    return new URLSearchParams(location.search).get(name);
}

function statusBadge(status) {
    const text = status.charAt(0) + status.slice(1).toLowerCase();
    return `<span class="badge status-${escapeHtml(status)}">${escapeHtml(text)}</span>`;
}

function stockBadge(stock) {
    if (stock <= 0) return '<span class="badge badge-out">Out of stock</span>';
    if (stock <= 5) return `<span class="badge badge-low">Only ${stock} left</span>`;
    return '<span class="badge badge-stock">In stock</span>';
}

/** small message in the corner. type = success / error / info */
function toast(message, type = 'success') {
    let box = document.getElementById('toast-box');
    if (!box) {
        box = document.createElement('div');
        box.id = 'toast-box';
        document.body.appendChild(box);
    }
    const div = document.createElement('div');
    div.className = `toast ${type}`;
    div.textContent = message;          // textContent = safe, no HTML
    box.appendChild(div);
    setTimeout(() => div.remove(), 3500);
}

function showFormError(element, message) {
    element.textContent = message;
    element.classList.toggle('hidden', !message);
}

// ---------------------------------------------------------------------
//  Cart badge in the header
// ---------------------------------------------------------------------
async function updateCartCount(count) {
    const badge = document.getElementById('cart-count');
    if (!badge) return;
    if (count === undefined) {
        if (!Auth.user) {
            badge.classList.add('hidden');
            return;
        }
        try {
            count = (await api('/cart')).itemCount;
        } catch (e) {
            count = 0;
        }
    }
    badge.textContent = count;
    badge.classList.toggle('hidden', count === 0);
}

/** Add a product to the cart (asks to log in first if needed). */
async function addToCart(productId, quantity = 1) {
    const user = await Auth.load();
    if (!user) {
        goToLogin();
        return;
    }
    try {
        const cart = await api('/cart', { method: 'POST', body: { productId, quantity } });
        updateCartCount(cart.itemCount);
        toast('Added to cart');
    } catch (e) {
        toast(e.message, 'error');
    }
}

// ---------------------------------------------------------------------
//  Header and footer (same on every page)
//  active = 'shop' | 'orders' | 'admin' | ''
// ---------------------------------------------------------------------
async function renderLayout(active = '') {
    const user = await Auth.load();
    const header = document.getElementById('site-header');
    const footer = document.getElementById('site-footer');

    if (header) {
        const link = (href, text, key) =>
            `<a href="${BASE}/${href}" class="${active === key ? 'active' : ''}">${text}</a>`;

        let links = link('index.html', 'Shop', 'shop');
        if (user) links += link('orders.html', 'My Orders', 'orders');
        if (user && user.role === 'ADMIN') links += link('admin/index.html', 'Admin', 'admin');

        const right = user
            ? `<span class="user-name">Hi, ${escapeHtml(user.fullName.split(' ')[0])}</span>
               <button class="btn btn-gray btn-sm" id="logout-btn">Logout</button>`
            : `<a href="${BASE}/login.html" class="btn btn-gray btn-sm">Login</a>
               <a href="${BASE}/register.html" class="btn btn-sm">Sign up</a>`;

        header.className = 'site-header';
        header.innerHTML = `
            <div class="container nav">
                <a href="${BASE}/index.html" class="logo">Shop<span>Ease</span></a>
                <nav class="nav-links">${links}</nav>
                <div class="nav-right">
                    <a href="${BASE}/cart.html" class="cart-link" title="Cart">&#128722;
                        <span id="cart-count" class="cart-count hidden">0</span></a>
                    ${right}
                </div>
            </div>`;

        document.getElementById('logout-btn')?.addEventListener('click', logout);
        updateCartCount();
    }

    if (footer) {
        footer.className = 'site-footer';
        footer.innerHTML = `
            <div class="container">
                <span>&copy; 2025 ShopEase &middot; E-Commerce Web Application</span>
                <span>Free delivery on orders over Rs 5,000 &middot; Cash on Delivery</span>
            </div>`;
    }
    return user;
}
