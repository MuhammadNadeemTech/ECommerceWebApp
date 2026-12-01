/* Admin: product CRUD */

let products = [];
let editingId = null;     // null = adding a new product
let searchTimer = null;

async function loadProducts() {
    const q = document.getElementById('search').value.trim();
    products = await api('/admin/products' + (q ? '?q=' + encodeURIComponent(q) : ''));
    const rows = document.getElementById('rows');

    if (products.length === 0) {
        rows.innerHTML = '<tr><td colspan="6" class="muted">No products found.</td></tr>';
        return;
    }
    rows.innerHTML = products.map(p => `
        <tr>
            <td><div class="item-cell"><img class="thumb" src="${imageUrl(p.imageUrl)}" alt="">
                ${escapeHtml(p.name)}</div></td>
            <td>${escapeHtml(p.categoryName)}</td>
            <td>${money(p.price)}</td>
            <td>${stockBadge(p.stock)} <span class="muted">(${p.stock})</span></td>
            <td>${p.active ? '<span class="badge badge-stock">Visible</span>' : '<span class="badge badge-out">Hidden</span>'}</td>
            <td class="text-right" style="white-space:nowrap">
                <button class="btn btn-outline btn-sm" data-edit="${p.id}">Edit</button>
                <button class="btn btn-danger btn-sm" data-delete="${p.id}">Delete</button>
            </td>
        </tr>`).join('');

    rows.querySelectorAll('[data-edit]').forEach(b =>
        b.addEventListener('click', () => openForm(products.find(p => p.id === Number(b.dataset.edit)))));
    rows.querySelectorAll('[data-delete]').forEach(b =>
        b.addEventListener('click', () => deleteProduct(Number(b.dataset.delete))));
}

async function loadCategoryOptions() {
    const categories = await api('/categories');
    document.getElementById('categoryId').innerHTML =
        categories.map(c => `<option value="${c.id}">${escapeHtml(c.name)}</option>`).join('');
}

function openForm(product) {
    editingId = product ? product.id : null;
    document.getElementById('modal-title').textContent = product ? 'Edit Product' : 'Add Product';
    document.getElementById('name').value = product?.name ?? '';
    document.getElementById('categoryId').value = product?.categoryId ?? document.getElementById('categoryId').value;
    document.getElementById('imageUrl').value = product?.imageUrl ?? '';
    document.getElementById('price').value = product?.price ?? '';
    document.getElementById('stock').value = product?.stock ?? 10;
    document.getElementById('description').value = product?.description ?? '';
    document.getElementById('active').checked = product ? product.active : true;
    showFormError(document.getElementById('error'), '');
    document.getElementById('modal').classList.remove('hidden');
    document.getElementById('name').focus();
}

function closeForm() {
    document.getElementById('modal').classList.add('hidden');
}

async function saveProduct(event) {
    event.preventDefault();
    const error = document.getElementById('error');
    const body = {
        name: document.getElementById('name').value.trim(),
        categoryId: Number(document.getElementById('categoryId').value),
        imageUrl: document.getElementById('imageUrl').value.trim(),
        price: document.getElementById('price').value,
        stock: Number(document.getElementById('stock').value),
        description: document.getElementById('description').value.trim(),
        active: document.getElementById('active').checked
    };
    if (!body.name || !body.price) {
        showFormError(error, 'Name and price are required.');
        return;
    }
    try {
        if (editingId) {
            await api(`/admin/products/${editingId}`, { method: 'PUT', body });
            toast('Product updated');
        } else {
            await api('/admin/products', { method: 'POST', body });
            toast('Product added');
        }
        closeForm();
        loadProducts();
    } catch (e) {
        showFormError(error, e.message);
    }
}

async function deleteProduct(id) {
    const p = products.find(x => x.id === id);
    if (!confirm(`Delete "${p.name}"?`)) return;
    try {
        const result = await api(`/admin/products/${id}`, { method: 'DELETE' });
        toast(result.message, 'info');
        loadProducts();
    } catch (e) {
        toast(e.message, 'error');
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout('admin');
    await requireAdmin();

    document.getElementById('add-btn').addEventListener('click', () => openForm(null));
    document.getElementById('cancel-btn').addEventListener('click', closeForm);
    document.getElementById('product-form').addEventListener('submit', saveProduct);
    document.getElementById('search').addEventListener('input', () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(loadProducts, 300);
    });

    await loadCategoryOptions();
    loadProducts();
});
