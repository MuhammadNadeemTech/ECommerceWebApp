/* login.html and register.html */

/** where to go after login: ?next=/shop/cart.html (only paths on our own site) */
function nextPage(user) {
    const next = getParam('next');
    if (next && next.startsWith('/') && !next.startsWith('//')) {
        return next;
    }
    return user.role === 'ADMIN' ? 'admin/index.html' : 'index.html';
}

document.addEventListener('DOMContentLoaded', async () => {
    const user = await renderLayout();
    if (user) {
        location.href = nextPage(user);     // already logged in
        return;
    }
    const error = document.getElementById('error');

    // ---------- login ----------
    const loginForm = document.getElementById('login-form');
    if (loginForm) {
        // keep ?next=... when the user clicks "Create an account"
        const next = getParam('next');
        if (next) document.getElementById('register-link').href += '?next=' + encodeURIComponent(next);

        loginForm.addEventListener('submit', async event => {
            event.preventDefault();
            showFormError(error, '');
            const email = document.getElementById('email').value.trim();
            const password = document.getElementById('password').value;
            if (!email || !password) {
                showFormError(error, 'Please enter your email and password.');
                return;
            }
            try {
                const loggedIn = await api('/auth/login', { method: 'POST', body: { email, password } });
                location.href = nextPage(loggedIn);
            } catch (e) {
                showFormError(error, e.message);
            }
        });
    }

    // ---------- register ----------
    const registerForm = document.getElementById('register-form');
    if (registerForm) {
        registerForm.addEventListener('submit', async event => {
            event.preventDefault();
            showFormError(error, '');
            const body = {
                fullName: document.getElementById('fullName').value.trim(),
                email: document.getElementById('email').value.trim(),
                phone: document.getElementById('phone').value.trim(),
                password: document.getElementById('password').value
            };
            // quick checks in the browser (the server checks again)
            if (!body.fullName || !body.email || !body.phone || !body.password) {
                showFormError(error, 'Please fill in all fields.');
                return;
            }
            if (body.password.length < 6) {
                showFormError(error, 'Password must be at least 6 characters.');
                return;
            }
            if (body.password !== document.getElementById('confirm').value) {
                showFormError(error, 'Passwords do not match.');
                return;
            }
            try {
                const created = await api('/auth/register', { method: 'POST', body });
                location.href = nextPage(created);
            } catch (e) {
                showFormError(error, e.message);
            }
        });
    }
});
