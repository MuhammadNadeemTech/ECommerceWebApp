/* Shop home page: search, category filter, sort, product grid */

let selectedCategory = null;
let searchTimer = null;

async function loadCategories() {
    const categories = await api('/categories');
    const box = document.getElementById('categories');
    const chip = (id, name) =>
        `<button class="chip ${selectedCategory === id ? 'active' : ''}" data-id="${id ?? ''}">${escapeHtml(name)}</button>`;

    box.innerHTML = chip(null, 'All') +
        categories.filter(c => c.productCount > 0).map(c => chip(c.id, `${c.name} (${c.productCount})`)).join('');

    box.querySelectorAll('.chip').forEach(button => {
        button.addEventListener('click', () => {
            selectedCategory = button.dataset.id ? Number(button.dataset.id) : null;
            box.querySelectorAll('.chip').forEach(b => b.classList.toggle('active', b === button));
            loadProducts();
        });
    });
}

async function loadProducts() {
    const grid = document.getElementById('products');
    const params = new URLSearchParams();
    const q = document.getElementById('search').value.trim();
    if (q) params.set('q', q);
    if (selectedCategory) params.set('category', selectedCategory);
    params.set('sort', document.getElementById('sort').value);

    try {
        const products = await api('/products?' + params.toString());
        document.getElementById('result-count').textContent = `${products.length} product(s) found`;

        if (products.length === 0) {
            grid.innerHTML = '<div class="empty" style="grid-column: 1 / -1">No products match your search.</div>';
            return;
        }
        grid.innerHTML = products.map(productCard).join('');
        grid.querySelectorAll('[data-add]').forEach(button =>
            button.addEventListener('click', () => addToCart(Number(button.dataset.add))));
    } catch (e) {
        grid.innerHTML = `<div class="empty">${escapeHtml(e.message)}</div>`;
    }
}

function productCard(p) {
    const link = `product.html?id=${p.id}`;
    return `
        <div class="product-card">
            <a href="${link}"><img src="${imageUrl(p.imageUrl)}" alt="${escapeHtml(p.name)}" loading="lazy"></a>
            <div class="product-body">
                <span class="product-cat">${escapeHtml(p.categoryName)}</span>
                <a class="product-name" href="${link}">${escapeHtml(p.name)}</a>
                <div class="price">${money(p.price)}</div>
                <div>${stockBadge(p.stock)}</div>
                <div class="product-actions">
                    <button class="btn btn-sm" data-add="${p.id}" ${p.stock <= 0 ? 'disabled' : ''}>Add to Cart</button>
                </div>
            </div>
        </div>`;
}

document.addEventListener('DOMContentLoaded', async () => {
    renderLayout('shop');

    // search while typing (wait 300 ms after the last key)
    document.getElementById('search').addEventListener('input', () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(loadProducts, 300);
    });
    document.getElementById('sort').addEventListener('change', loadProducts);

    await loadCategories();
    loadProducts();
});
