document.addEventListener('DOMContentLoaded', async () => {
  const form = document.getElementById('profileForm');
  const status = document.getElementById('status');
  const token = localStorage.getItem('token');
  const name = document.getElementById('name');
  const email = document.getElementById('email');

  function redirectToLogin() {
    localStorage.removeItem('token');
    localStorage.removeItem('dealwise_user');
    location.replace('login.html');
  }

  if (!token) {
    redirectToLogin();
    return;
  }

  const authorization = {Authorization: `Bearer ${token}`};
  status.textContent = 'Loading profile…';
  try {
    const response = await fetch('/api/profile', {headers: authorization});
    if (response.status === 401) return redirectToLogin();
    if (!response.ok) throw new Error();
    const account = await response.json();
    name.value = account.username;
    email.value = account.email;
    status.textContent = '';
    form.hidden = false;
  } catch {
    status.textContent = 'Could not load your profile. Refresh the page to try again.';
    return;
  }

  form.addEventListener('submit', async event => {
    event.preventDefault();
    const save = form.querySelector('button');
    save.disabled = true;
    status.textContent = 'Saving changes…';
    try {
      const response = await fetch('/api/profile', {
        method: 'PUT',
        headers: {...authorization, 'Content-Type': 'application/json'},
        body: JSON.stringify({username: name.value, email: email.value})
      });
      if (response.status === 401) return redirectToLogin();
      const account = await response.json();
      if (!response.ok) {
        status.textContent = account.message || 'Could not save your changes.';
        return;
      }
      localStorage.setItem('dealwise_user', JSON.stringify({name: account.username, email: account.email}));
      status.textContent = 'Profile saved.';
    } catch {
      status.textContent = 'Could not save your changes. Try again.';
    } finally {
      save.disabled = false;
    }
  });
});
