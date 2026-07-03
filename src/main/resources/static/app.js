const API = '/api/products';

const form = document.getElementById('productForm');
const formTitle = document.getElementById('formTitle');
const submitBtn = document.getElementById('submitBtn');
const cancelBtn = document.getElementById('cancelBtn');
const formMsg = document.getElementById('formMsg');
const tbody = document.getElementById('productsBody');

const fields = {
    id: document.getElementById('productId'),
    name: document.getElementById('name'),
    description: document.getElementById('description'),
    price: document.getElementById('price'),
    quantity: document.getElementById('quantity'),
};

// --- Load & render -------------------------------------------------

async function loadProducts(url = API) {
    try {
        const res = await fetch(url);
        if (!res.ok) throw new Error('HTTP ' + res.status);
        renderRows(await res.json());
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="6" class="empty">Failed to load: ${escapeHtml(e.message)}</td></tr>`;
    }
}

function renderRows(products) {
    if (!products.length) {
        tbody.innerHTML = '<tr><td colspan="6" class="empty">No products found.</td></tr>';
        return;
    }
    tbody.innerHTML = products.map(p => `
        <tr>
            <td>${p.id}</td>
            <td>${escapeHtml(p.name)}</td>
            <td>${escapeHtml(p.description || '')}</td>
            <td>$${Number(p.price).toFixed(2)}</td>
            <td>${p.quantity}</td>
            <td>
                <button class="link" data-edit='${JSON.stringify(p)}'>Edit</button>
                <button class="link danger" data-delete="${p.id}">Delete</button>
            </td>
        </tr>
    `).join('');
}

// --- Create / Update -----------------------------------------------

form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = fields.id.value;
    const payload = {
        name: fields.name.value,
        description: fields.description.value,
        // Use the ES2015 Number namespace functions which are the
        // recommended (non-deprecated) equivalents of the global
        // parseFloat/parseInt to satisfy linting and modern JS style.
        price: Number.parseFloat(fields.price.value),
        quantity: Number.parseInt(fields.quantity.value, 10),
    };
    const editing = Boolean(id);
    try {
        const res = await fetch(editing ? `${API}/${id}` : API, {
            method: editing ? 'PUT' : 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload),
        });
        if (res.status === 400) {
            const errs = await res.json();
            showMsg('Validation error: ' + Object.values(errs).join(', '), 'err');
            return;
        }
        if (!res.ok) throw new Error('HTTP ' + res.status);
        showMsg(editing ? 'Product updated.' : 'Product created.', 'ok');
        resetForm();
        loadProducts();
    } catch (e) {
        showMsg('Request failed: ' + e.message, 'err');
    }
});

// --- Edit / Delete (event delegation) ------------------------------

tbody.addEventListener('click', async (e) => {
    const editBtn = e.target.closest('[data-edit]');
    const delBtn = e.target.closest('[data-delete]');

    if (editBtn) {
        const p = JSON.parse(editBtn.getAttribute('data-edit'));
        fields.id.value = p.id;
        fields.name.value = p.name;
        fields.description.value = p.description || '';
        fields.price.value = p.price;
        fields.quantity.value = p.quantity;
        formTitle.textContent = `Edit product #${p.id}`;
        submitBtn.textContent = 'Save changes';
        cancelBtn.hidden = false;
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }

    if (delBtn) {
        const id = delBtn.getAttribute('data-delete');
        if (!confirm(`Delete product #${id}?`)) return;
        try {
            const res = await fetch(`${API}/${id}`, { method: 'DELETE' });
            if (!res.ok && res.status !== 204) throw new Error('HTTP ' + res.status);
            showMsg(`Product #${id} deleted.`, 'ok');
            loadProducts();
        } catch (e) {
            showMsg('Delete failed: ' + e.message, 'err');
        }
    }
});

// --- Search --------------------------------------------------------

document.getElementById('searchBtn').addEventListener('click', () => {
    const q = document.getElementById('searchInput').value.trim();
    loadProducts(q ? `${API}/search?name=${encodeURIComponent(q)}` : API);
});
document.getElementById('searchInput').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') document.getElementById('searchBtn').click();
});
document.getElementById('refreshBtn').addEventListener('click', () => {
    document.getElementById('searchInput').value = '';
    loadProducts();
});

// --- Helpers -------------------------------------------------------

cancelBtn.addEventListener('click', resetForm);

function resetForm() {
    form.reset();
    fields.id.value = '';
    formTitle.textContent = 'Add product';
    submitBtn.textContent = 'Add product';
    cancelBtn.hidden = true;
}

function showMsg(text, kind) {
    formMsg.textContent = text;
    formMsg.className = 'msg ' + kind;
    setTimeout(() => { formMsg.textContent = ''; formMsg.className = 'msg'; }, 4000);
}

function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, c => (
        { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
    ));
}

// Initial load
loadProducts();
