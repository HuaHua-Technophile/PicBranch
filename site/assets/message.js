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
  // On short screens the action row stays visible while the receipt can be
  // below the scroll viewport. Reveal it without moving keyboard focus.
  if (dialog.open && status.textContent) status.scrollIntoView({block:'nearest'});
  if (!pending && result.textContent) {
    dismissTimer = setTimeout(() => { result.textContent = ''; }, 10000);
  }
}
let pending = false;
// HTML counts UTF-16 units, while the feedback service counts Unicode code points.
const limit = message.maxLength;
// Keep overlong pasted text editable rather than silently cutting a draft.
message.removeAttribute('maxlength');
const linkHint = {
  zh: '最多可填写 3 个链接。', en: 'Use at most 3 links.', fr: 'Limitez le message à 3 liens.',
  es: 'Usa como máximo 3 enlaces.', pt: 'Use no máximo 3 links.',
  ja: 'リンクは3件までです。', ru: 'Допускается не более 3 ссылок.'
};

function refresh() {
  clear.disabled = pending || !message.value;
  // Match the feedback API's blank-message check without editing the draft.
  const visible = message.value.replace(/[\u200b\u200d\ufeff\u0085]/gu, '').trim();
  const length = Array.from(message.value).length;
  const excessLinks = (message.value.match(/https?:\/\/(?:www\.)?|www\./gi) || []).length > 3;
  send.disabled = pending || !visible || length > limit || excessLinks || message.value.includes('\0');
  count.textContent = length + ' / ' + limit;
  if (message.value.includes('\0')) status.textContent = form.dataset.error;
  else if (excessLinks) status.textContent = linkHint[document.documentElement.lang.split('-')[0]] || linkHint.en;
}

document.querySelectorAll('[data-message]').forEach(button => {
  button.addEventListener('click', () => {
    dialog.showModal();
    message.scrollIntoView({block:'nearest'});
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
  showResult();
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
const sizeLabels = {
  zh: '调节输入框高度', en: 'Resize text area', ja: '入力欄の高さを調整',
  fr: 'Ajuster la hauteur du champ', es: 'Ajustar la altura del campo',
  pt: 'Ajustar a altura do campo', ru: 'Изменить высоту поля'
}
let fitHeight = 0, startY = 0, startHeight = 0
function startSize(event) {
  if (!event.isPrimary || event.button !== 0) return
  const grip = event.currentTarget
  grip.setPointerCapture(event.pointerId)
  startY = event.clientY
  startHeight = message.offsetHeight
  const dialog = message.closest('dialog, .feedback-dialog')
  if (dialog) {
    const style = getComputedStyle(dialog)
    const innerLimit = parseFloat(style.maxHeight) - parseFloat(style.borderTopWidth) - parseFloat(style.borderBottomWidth)
    const fields = form.querySelector('.message-fields')
    const actions = form.querySelector('.actions')
    fitHeight = startHeight + innerLimit - fields.offsetHeight - actions.offsetHeight
  }
}
function dragSize(event) {
  if (!event.isPrimary || !event.currentTarget.hasPointerCapture(event.pointerId)) return
  // The dialog stays centered until it reaches its height limit, then scrolls.
  const edge = startHeight - Math.min(startHeight, fitHeight) / 2 + event.clientY - startY
  const height = edge < fitHeight / 2 ? edge * 2 : edge + fitHeight / 2
  message.style.height = Math.max(96, height) + 'px'

}
function keySize(event) {
  if (!['ArrowUp','ArrowDown','Home','End','Enter'].includes(event.key)) return
  event.preventDefault()
  const step = event.key === 'ArrowUp' ? -32 : 32
  message.style.height = event.key === 'Enter' ? '' : event.key === 'Home' ? '96px' :
    event.key === 'End' ? '65dvh' : Math.max(96, message.offsetHeight + step) + 'px'
}
const grip = form.querySelector('.size-grip')
grip.setAttribute('aria-label', sizeLabels[document.documentElement.lang.split('-')[0]] || sizeLabels.en)
grip.addEventListener('pointerdown', startSize)
grip.addEventListener('pointermove', dragSize)
grip.addEventListener('keydown', keySize)
grip.addEventListener('dblclick', () => message.style.removeProperty('height'))
new ResizeObserver(() => {
  grip.setAttribute('aria-valuenow', String(Math.round(100 * message.offsetHeight / Math.max(180,innerHeight*.65))))
}).observe(message)
