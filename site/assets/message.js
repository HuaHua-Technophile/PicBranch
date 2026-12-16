const dialog = document.querySelector('#message');
const form = dialog.querySelector('form');
const message = form.querySelector('textarea');
const status = form.querySelector('[role=status]');
const count = form.querySelector('.message-state small');
const send = form.querySelector('[type=submit]');
const close = form.querySelector('[data-close]');
const clear = form.querySelector('[data-clear]');
const result = document.querySelector('#message-result');
let dismissTimer;

function showResult() {
  clearTimeout(dismissTimer);
  result.textContent = dialog.open ? '' : status.textContent;
  if (!pending && result.textContent) {
    dismissTimer = setTimeout(() => { result.textContent = ''; }, 10000);
  }
}
let pending = false;

function refresh() {
  clear.disabled = pending || !message.value;
  send.disabled = pending || !message.value.trim() || message.value.length > message.maxLength;
  count.textContent = message.value.length + ' / 2000';
}

document.querySelectorAll('[data-message]').forEach(button => {
  button.addEventListener('click', () => {
    dialog.showModal();
    showResult();
    refresh();
  });
});
close.addEventListener('click', () => dialog.close());
dialog.addEventListener('close', () => { if (pending) showResult(); });
clear.addEventListener('click', () => {
  if (pending) return;
  message.value = '';
  status.textContent = '';
  refresh();
  message.focus();
});
message.addEventListener('input', () => {
  status.textContent = '';
  refresh();
});

form.addEventListener('submit', async event => {
  event.preventDefault();
  refresh();
  if (send.disabled) return;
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
    if ([200, 201].includes(response.status) && (await response.json()).ok === true) {
      message.value = '';
      status.textContent = form.dataset.sent;
      if (dialog.open) close.focus();
    } else {
      status.textContent = response.status === 409 ? form.dataset.duplicate :
        response.status === 429 ? form.dataset.limit : form.dataset.error;
    }
  } catch {
    status.textContent = form.dataset.error;
  } finally {
    clearTimeout(timeout);
    message.readOnly = pending = false;
    showResult();
    refresh();
  }
});
