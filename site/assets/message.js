const dialog = document.querySelector('#message');
const form = dialog.querySelector('form');
const message = form.querySelector('textarea');
const status = form.querySelector('[role=status]');
const count = form.querySelector('.message-state small');
const send = form.querySelector('[type=submit]');
const close = form.querySelector('[type=button]');
let pending = false;

function refresh() {
  send.disabled = pending || !message.value.trim();
  count.textContent = message.value.length + ' / 2000';
}

document.querySelectorAll('[data-message]').forEach(button => {
  button.addEventListener('click', () => {
    dialog.showModal();
    refresh();
  });
});
close.addEventListener('click', () => dialog.close());
dialog.addEventListener('close', () => {
  if (!pending) status.textContent = '';
});
message.addEventListener('input', () => {
  status.textContent = '';
  refresh();
});

form.addEventListener('submit', async event => {
  event.preventDefault();
  if (pending || !message.value.trim()) return;
  message.readOnly = pending = true;
  refresh();
  status.textContent = form.dataset.pending;
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 15000);
  try {
    const response = await fetch('https://pc.hua31.com/api/feedback', {
      method: 'POST', credentials: 'omit', redirect: 'error', referrerPolicy: 'no-referrer',
      signal: controller.signal, headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({project: 'picbranch', version: form.dataset.version, content: message.value.trim()})
    });
    if (response.ok && (await response.json()).ok) {
      message.value = '';
      status.textContent = form.dataset.sent;
      close.focus();
    } else {
      status.textContent = response.status === 409 ? form.dataset.duplicate :
        response.status === 429 ? form.dataset.limit : form.dataset.error;
    }
  } catch {
    status.textContent = form.dataset.error;
  } finally {
    clearTimeout(timeout);
    message.readOnly = pending = false;
    refresh();
  }
});
