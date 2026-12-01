# 🛒 ShopEase: E-Commerce Web Application

A full-featured online shop built with **Java Servlets + JDBC** on the backend, **MySQL** as the database,
and plain **HTML, CSS and JavaScript** on the frontend (no frameworks).

Customers can browse products, add them to a cart, check out with Cash on Delivery and **track their orders**.
Admins get a **dashboard** to manage products, categories and orders.

![Home page](docs/screenshots/home.png)

---

## ✨ Features

### 👤 Customers
- **Register / Login / Logout** (passwords hashed with PBKDF2, session-based login)
- **Browse products** with search, category filter and sort (price, newest, name)
- **Product page** with stock status and quantity picker
- **Shopping cart** saved in the database (still there after logout)
  - change quantity, remove items, live totals
  - **free shipping** on orders of Rs 5,000 or more (otherwise Rs 250)
- **Checkout** with shipping details and Cash on Delivery
- **My Orders** + **order tracking** timeline: Placed → Confirmed → Shipped → Delivered
- **Cancel** an order while it is still pending (stock goes back automatically)

### 🛠️ Admin
- **Dashboard**: total sales, orders, pending orders, products, low stock, customers,
  recent orders and best sellers
- **Products CRUD**: add, edit, delete, hide/show
  (a product that was ever ordered is hidden instead of deleted, so old orders stay correct)
- **Categories CRUD** (a category with products can not be deleted)
- **Orders**: filter by status and move orders forward, with a note for the customer

---

## 🛠️ Technologies

| Layer | Technology |
|---|---|
| Frontend | HTML5, CSS3 (Flexbox, Grid, responsive), JavaScript (ES6, `fetch` API) |
| Backend | Java 21, Jakarta Servlets 6 (`@WebServlet`, `@WebFilter`), JDBC |
| Database | MySQL 8 (also works on MariaDB) |
| JSON | Gson |
| Server | Apache Tomcat 10.1 (or Jetty via `mvn jetty:run`) |
| Build / Tests | Maven, JUnit 5 |

---

## 🧱 How It Works

```
Browser (HTML + CSS + JavaScript)
   │   fetch('/api/...')  →  JSON
   ▼
SecurityFilter   → login / admin checks, CSRF header check, security headers
   ▼
Servlets         → AuthServlet, ProductServlet, CartServlet, OrderServlet, Admin*Servlet
   ▼
DAO classes      → all SQL with PreparedStatement (JDBC)
   ▼
MySQL            → tables, constraints, triggers, view
```

The frontend is **static HTML pages**. JavaScript calls the Java backend (a small **REST-style JSON API**)
and builds the page content.

---

## 🗄️ Database Design

![Relational Schema](docs/Relational_Schema.png)

| Table | Purpose |
|---|---|
| `users` | customers and admins (role `CUSTOMER` / `ADMIN`) |
| `categories` | product categories |
| `products` | price, stock, image, active flag |
| `cart_items` | each user's cart (one row per user + product) |
| `orders` | order header: totals, shipping details, status |
| `order_items` | products in an order (name and price **copied** at checkout) |
| `order_status_history` | every status change, used for **order tracking** |

**Database features used:**
- **Constraints**: primary/foreign keys, `UNIQUE`, `CHECK` (price > 0, stock ≥ 0, quantity 1 to 10, total = subtotal + shipping)
- **Generated column**: `order_items.line_total = unit_price × quantity`
- **Triggers**: `trg_orders_after_insert` / `trg_orders_after_update` write the tracking history automatically
- **View**: `vw_product_sales` gives the best sellers for the dashboard
- **Transactions**: checkout and cancel run inside one transaction (see below)
- **Indexes** on product name and order status

### Checkout is one transaction
```
1. read the cart and LOCK the product rows   (SELECT ... FOR UPDATE)
2. check every product is active and in stock
3. INSERT the order
4. INSERT the order items
5. reduce the stock
6. empty the cart
→ COMMIT   (if anything fails → ROLLBACK: no half-saved order, no lost stock)
```
`FOR UPDATE` also stops two customers from buying the **last item** at the same time.

---

## 🔒 Security

- **SQL injection**: every query uses `PreparedStatement`; the sort option uses a fixed allow-list
- **Passwords**: PBKDF2-SHA256 with random salt (65,536 iterations), constant-time compare
- **Sessions**: new session id after login (stops session fixation), `HttpOnly` + `SameSite=Lax` cookie, 30 min timeout
- **CSRF**: every request that changes data must send the `X-Requested-With` header
- **XSS**: all user data is escaped before it goes into the page (`escapeHtml`); names are validated; image URLs must be `images/...` or `https://...`
- **Access control**: `SecurityFilter` protects `/api/cart`, `/api/orders` (login) and `/api/admin` (admin only);
  customers can only see their own orders
- **Security headers**: `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`
- App connects to MySQL with its own user (`shop_app`) that can only read and write data, **not root**

---

## 📁 Project Structure

```
ECommerceWebApp/
├── database/
│   ├── 01_schema.sql              # tables, constraints, triggers, view
│   ├── 02_sample_data.sql         # users, 16 products, sample orders
│   └── 03_create_app_user.sql     # MySQL user for the app
├── docs/
│   ├── Relational_Schema.png
│   └── screenshots/
├── src/main/java/com/shop/
│   ├── dao/        # UserDAO, ProductDAO, CategoryDAO, CartDAO, OrderDAO, DashboardDAO
│   ├── filter/     # SecurityFilter
│   ├── model/      # User, Product, Category, Cart, CartItem, Order, OrderItem, StatusHistory
│   ├── servlet/    # BaseServlet + Auth, Product, Category, Cart, Order and Admin servlets
│   └── util/       # DBConnection, PasswordUtil, Validator, Pricing, JsonUtil, AppException
├── src/main/resources/db.properties
├── src/main/webapp/
│   ├── index.html, product.html, cart.html, checkout.html, orders.html, order.html,
│   │   login.html, register.html, 404.html
│   ├── admin/      # index.html (dashboard), products.html, orders.html, categories.html
│   ├── css/style.css
│   ├── js/         # common.js + one script per page
│   ├── images/     # product images
│   └── WEB-INF/web.xml
├── src/test/java/com/shop/       # JUnit 5 tests
├── pom.xml
├── .gitignore
├── LICENSE
└── README.md
```

---

## ▶️ How to Run

### Requirements
- **JDK 21**
- **MySQL 8** (or MariaDB 10.5+)
- **Maven** (or IntelliJ IDEA / Eclipse, which include Maven)

### Step 1: Create the database
Run the scripts **in order** in MySQL Workbench, or from the terminal:
```bash
mysql -u root -p < database/01_schema.sql
mysql -u root -p < database/02_sample_data.sql
mysql -u root -p < database/03_create_app_user.sql
```

### Step 2: Check the connection settings
`src/main/resources/db.properties`:
```properties
db.url=jdbc:mysql://localhost:3306/ecommerce_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Karachi
db.user=shop_app
db.password=Shop@12345
```
You can also set `DB_URL`, `DB_USER` and `DB_PASSWORD` as environment variables instead.

### Step 3: Run
**Option A: quickest (no Tomcat install needed)**
```bash
mvn jetty:run
```
Open **http://localhost:8080**

**Option B: Tomcat 10.1**
```bash
mvn package
```
Copy `target/ecommerce.war` into Tomcat's `webapps/` folder, start Tomcat,
and open **http://localhost:8080/ecommerce**

**Option C: IntelliJ / Eclipse**: import as a Maven project and run it on a Tomcat 10.1 server.

### Demo Accounts
| Role | Email | Password |
|---|---|---|
| Admin | `admin@shop.com` | `admin123` |
| Customer | `ali@example.com` | `customer123` |
| Customer | `sara@example.com` | `customer123` |

### Run the unit tests
```bash
mvn test
```

---

## 🔌 API Endpoints

| Method | URL | Who | Description |
|---|---|---|---|
| POST | `/api/auth/register` | anyone | create account + log in |
| POST | `/api/auth/login` | anyone | log in |
| POST | `/api/auth/logout` | user | log out |
| GET | `/api/auth/me` | user | logged-in user |
| GET | `/api/products?q=&category=&sort=` | anyone | search products |
| GET | `/api/products/{id}` | anyone | one product |
| GET | `/api/categories` | anyone | categories with product counts |
| GET / POST | `/api/cart` | customer | view cart / add item |
| PUT / DELETE | `/api/cart/{productId}` | customer | change quantity / remove |
| POST | `/api/orders/checkout` | customer | place order |
| GET | `/api/orders` | customer | my orders |
| GET | `/api/orders/{id}` | owner / admin | order details + tracking |
| POST | `/api/orders/{id}/cancel` | owner | cancel a pending order |
| GET | `/api/admin/stats` | admin | dashboard numbers |
| GET / POST | `/api/admin/products` | admin | list / add products |
| PUT / DELETE | `/api/admin/products/{id}` | admin | edit / delete (or hide) |
| POST / PUT / DELETE | `/api/admin/categories[/{id}]` | admin | manage categories |
| GET | `/api/admin/orders?status=` | admin | all orders |
| PUT | `/api/admin/orders/{id}/status` | admin | change order status |

---

## 📸 Screenshots

| Order tracking | Shopping cart |
|---|---|
| ![Tracking](docs/screenshots/tracking.png) | ![Cart](docs/screenshots/cart.png) |

| Admin dashboard | Manage orders |
|---|---|
| ![Admin dashboard](docs/screenshots/admin-dashboard.png) | ![Admin orders](docs/screenshots/admin-orders.png) |

| Product page | Checkout |
|---|---|
| ![Product](docs/screenshots/product.png) | ![Checkout](docs/screenshots/checkout.png) |

| Manage products | Mobile view |
|---|---|
| ![Admin products](docs/screenshots/admin-products.png) | ![Mobile](docs/screenshots/mobile.png) |

---

## 🚀 Possible Improvements
- Connection pool (e.g. HikariCP) instead of a new connection per request
- Online payment gateway (e.g. Stripe or JazzCash sandbox)
- Product image upload instead of image URLs
- Email notification when the order status changes
- Product reviews and ratings

---

## 📄 License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
