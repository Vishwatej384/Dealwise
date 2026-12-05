document.addEventListener("DOMContentLoaded", () => {
  // Use global cart system
  const cart = window.dealwiseCart.getCart();
  const cartDiv = document.getElementById("cartItems");
  const totalDiv = document.getElementById("cartTotal");

  function escapeCartText(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[char]));
  }

  function cartImage(value) {
    try {
      const url = new URL(value || 'assets/placeholder.svg', location.href);
      if (['https:', 'http:'].includes(url.protocol)) return escapeCartText(url.href);
    } catch {}
    return 'assets/placeholder.svg';
  }

  function renderCart() {
    cartDiv.innerHTML = "";
    let total = 0;
    
    if (cart.length === 0) {
      cartDiv.innerHTML = `
        <div style="text-align: center; padding: 40px; color: var(--muted);">
          <div style="font-size: 48px; margin-bottom: 16px;">🛒</div>
          <h3>Your cart is empty</h3>
          <p>Add some items to get started!</p>
          <button onclick="window.location.href='index.html'" style="margin-top: 16px; background: var(--accent); color: #001; border: none; padding: 10px 20px; border-radius: 8px; cursor: pointer; font-weight: 600;">
            Continue Shopping
          </button>
        </div>
      `;
      totalDiv.textContent = "";
      return;
    }

    cart.forEach((item, i) => {
      // Extract numeric price for calculation
      const priceMatch = item.price.match(/₹([\d,]+)/);
      const numericPrice = priceMatch ? parseFloat(priceMatch[1].replace(/,/g, '')) : 0;
      const quantity = item.quantity || 1;
      const itemTotal = numericPrice * quantity;
      total += itemTotal;
      
      cartDiv.innerHTML += `
        <div class="cart-item">
          <img src="${cartImage(item.img)}" alt="${escapeCartText(item.title)}" onerror="this.style.display='none'; this.nextElementSibling.style.display='block';">
          <div style="display:none; width:80px; height:80px; background:linear-gradient(135deg,#0040d4,#0066ff); display:flex; align-items:center; justify-content:center; font-size:40px; border-radius:12px;">🛍️</div>
          <div style="flex: 1; margin-left: 12px;">
            <p style="font-weight: 600; margin: 0 0 4px;">${escapeCartText(item.title)}</p>
            <p style="color: var(--accent); font-weight: 600; margin: 0 0 4px;">${escapeCartText(item.price)}</p>
            <p style="color: var(--muted); font-size: 13px; margin: 0;">Quantity: ${escapeCartText(quantity)}</p>
          </div>
          <div style="display: flex; align-items: center; gap: 8px;">
            <button onclick="updateQuantity(${i}, -1)" style="background: var(--muted); color: white; border: none; width: 24px; height: 24px; border-radius: 50%; cursor: pointer; font-weight: 600;">-</button>
            <span style="min-width: 20px; text-align: center;">${escapeCartText(quantity)}</span>
            <button onclick="updateQuantity(${i}, 1)" style="background: var(--accent); color: #001; border: none; width: 24px; height: 24px; border-radius: 50%; cursor: pointer; font-weight: 600;">+</button>
            <button onclick="removeItem(${i})" style="background: #ff4757; color: white; border: none; padding: 6px 10px; border-radius: 6px; cursor: pointer; margin-left: 8px;">Remove</button>
          </div>
        </div>`;
    });
    
    totalDiv.innerHTML = `
      <div style="border-top: 1px solid rgba(255,255,255,0.1); padding-top: 16px;">
        <div style="display: flex; justify-content: space-between; font-size: 18px; font-weight: 600;">
          <span>Total:</span>
          <span style="color: var(--accent);">₹${total.toLocaleString()}</span>
        </div>
      </div>
    `;
  }

  window.removeItem = (i) => {
    cart.splice(i, 1);
    window.dealwiseCart.setCart(cart);
    renderCart();
  };

  window.updateQuantity = (i, change) => {
    if (cart[i]) {
      cart[i].quantity = Math.max(1, (cart[i].quantity || 1) + change);
      window.dealwiseCart.setCart(cart);
      renderCart();
    }
  };

  document.getElementById('checkoutBtn').addEventListener('click', () => {
    if (cart.length === 0) return;
    const token = localStorage.getItem('token');
    if (!token) {
      location.href = 'login.html';
      return;
    }
    if (cart.some(item => !/^d[1-9]\d*$/.test(String(item.id)))) {
      totalDiv.insertAdjacentText('beforeend', ' Only items from the server catalog can be checked out.');
      return;
    }

    const dialog = document.createElement('dialog');
    const heading = document.createElement('h2');
    heading.textContent = 'Preview demo order';
    const summary = document.createElement('p');
    summary.textContent = 'Place a test order using the current catalog prices. No payment or delivery is processed.';
    const actions = document.createElement('form');
    actions.method = 'dialog';
    const cancel = document.createElement('button');
    cancel.textContent = 'Cancel';
    const confirm = document.createElement('button');
    confirm.textContent = 'Save demo order';
    confirm.type = 'button';
    actions.append(cancel, confirm);
    dialog.setAttribute('aria-label', heading.textContent);
    dialog.append(heading, summary, actions);
    document.body.appendChild(dialog);
    dialog.addEventListener('close', () => dialog.remove());
    confirm.addEventListener('click', async () => {
      confirm.disabled = true;
      cancel.disabled = true;
      const items = cart.map(item => ({dealId: Number(item.id.slice(1)), quantity: item.quantity || 1}));
      const body = JSON.stringify(items);
      try {
        const previous = JSON.parse(sessionStorage.getItem('dealwise_checkout') || 'null');
        const requestId = previous?.body === body ? previous.id : crypto.randomUUID();
        sessionStorage.setItem('dealwise_checkout', JSON.stringify({body, id: requestId}));
        const response = await fetch('/api/orders', {
          method: 'POST',
          headers: {'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'Idempotency-Key': requestId},
          body
        });
        if (response.status === 401) {
          location.href = 'login.html';
          return;
        }
        if (!response.ok) {
          summary.textContent = 'Checkout failed. Check the catalog and keep each quantity between 1 and 10.';
          return;
        }
        sessionStorage.removeItem('dealwise_checkout');
        window.dealwiseCart.setCart([]);
        location.href = 'purchase-history.html';
      } catch {
        summary.textContent = 'Could not confirm the order. Check your order history before trying again.';
      } finally {
        confirm.disabled = false;
        cancel.disabled = false;
      }
    });
    dialog.showModal();
  });

  renderCart();
});

// Safety: any visible "Continue Shopping" button will route home
document.addEventListener('click', (e) => {
  const btn = e.target.closest('button');
  if(btn && /continue shopping/i.test(btn.textContent||'')){
    try { window.dealwiseCart.setCart([]); } catch {}
    window.location.href = 'index.html';
  }
});
