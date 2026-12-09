const customerSelect = document.querySelector('#customer');
const recipientSelect = document.querySelector('#recipient');
const amountInput = document.querySelector('#amount');
const form = document.querySelector('#transfer-form');
const createButton = document.querySelector('#create-button');
const rows = document.querySelector('#transfer-rows');
const statusFilter = document.querySelector('#status-filter');
const feedback = document.querySelector('#feedback');
let recipientById = new Map();
let submitting = false;
const money = value => new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(Number(value));

async function request(path, options = {}) {
  let response;
  let data;
  try {
    response = await fetch(path, {
      ...options,
      headers: options.body ? { 'Content-Type': 'application/json' } : {}
    });
    data = await response.json().catch(() => null);
  } catch {
    throw new Error('Could not reach Wiremit. Check that the service is running.');
  }

  if (!response.ok) {
    const detail = response.status < 500 ? data?.message : null;
    const error = new Error(detail || (response.status >= 500
      ? 'Wiremit is temporarily unable to complete the request.'
      : 'The request was rejected (HTTP ' + response.status + ').'));
    error.status = response.status;
    throw error;
  }
  if (data === null) throw new Error('Wiremit returned an unreadable response.');
  return data;
}

function showRequestError(action, error, nextStep) {
  message(action + '. ' + error.message + ' ' + nextStep, 'error');
}

function message(text, type = 'success') {
  feedback.textContent = text; feedback.className = `feedback ${type}`; feedback.hidden = false;
}

function clearMessage() {
  feedback.hidden = true;
}
function option(select, value, label) {
  const item = document.createElement('option'); item.value = value; item.textContent = label; select.append(item);
}

async function loadCustomers() {

  customerSelect.innerHTML = '<option value="">Loading customers…</option>';

  try {
    const customers = await request('/customers');

    customerSelect.innerHTML = '<option value="">Select a customer</option>';

    customers.forEach(customer => option(customerSelect, customer.id, `${customer.fullName} · ${customer.email}`));

    if (!customers.length) customerSelect.innerHTML = '<option value="">No customers available</option>';

    createButton.disabled = true;

  } catch (error) { customerSelect.innerHTML = '<option value="">Unable to load customers</option>'; showRequestError('Could not load customers', error, 'Refresh the page to try again.'); }
}

async function loadRecipients(customerId) {

  recipientSelect.disabled = true;
  updateButton();

  recipientSelect.innerHTML = '<option value="">Loading recipients…</option>';

  if (!customerId) {
    recipientSelect.innerHTML = '<option value="">Choose a customer first</option>'; return;
  }

  try {

    const recipients = await request(`/customers/${customerId}/recipients`);

    recipientById = new Map(recipients.map(recipient => [recipient.id, recipient]));

    recipientSelect.innerHTML = '<option value="">Select a saved recipient</option>';

    recipients.forEach(recipient => option(recipientSelect, recipient.id, `${recipient.fullName} · ${recipient.email}`));

    if (!recipients.length) recipientSelect.innerHTML = '<option value="">No saved recipients</option>';

    recipientSelect.disabled = recipients.length === 0;

  } catch (error) { recipientSelect.innerHTML = '<option value="">Unable to load recipients</option>'; showRequestError('Could not load saved recipients', error, 'Select the customer again or refresh the page.'); }
  updateButton();
}

function renderTransfers(transfers) {
  rows.replaceChildren();
  document.querySelector('#transfer-count').textContent = `${transfers.length} transfer${transfers.length === 1 ? '' : 's'}`;
  if (!transfers.length) { rows.innerHTML = '<tr><td colspan="6" class="empty">No transfers match this selection.</td></tr>'; return; }
  transfers.forEach(transfer => {
    const tr = document.createElement('tr');
    const recipient = document.createElement('td');
    const savedRecipient = recipientById.get(transfer.recipientId);
    const recipientName = document.createElement('span'); recipientName.className = 'recipient-name'; recipientName.textContent = savedRecipient?.fullName || `Recipient #${transfer.recipientId}`;
    const recipientDetail = document.createElement('span'); recipientDetail.className = 'recipient-email'; recipientDetail.textContent = savedRecipient?.email || `Transfer #${transfer.id}`;
    recipient.append(recipientName, recipientDetail);
    const amount = document.createElement('td'); amount.innerHTML = `<span class="money">${money(transfer.amount)}</span>`;
    const fee = document.createElement('td'); fee.textContent = money(transfer.fee);
    const status = document.createElement('td'); status.innerHTML = `<span class="pill pill-${transfer.status.toLowerCase()}">${transfer.status}</span>`;
    const date = document.createElement('td'); date.textContent = transfer.createdAt ? new Date(transfer.createdAt).toLocaleDateString() : '—';
    const action = document.createElement('td');
    if (transfer.status === 'PENDING') { const button = document.createElement('button'); button.className = 'cancel'; button.type = 'button'; button.textContent = 'Cancel'; button.addEventListener('click', () => cancelTransfer(transfer.id)); action.append(button); }
    [recipient, amount, fee, status, date, action].forEach(cell => tr.append(cell)); rows.append(tr);
  });
}
async function loadTransfers() {

  const customerId = customerSelect.value;

  if (!customerId) {

    renderTransfers([]); rows.innerHTML = '<tr><td colspan="6" class="empty">Choose a customer to see transfers.</td></tr>'; document.querySelector('#transfer-count').textContent = '—'; return;
  }

  const loading = document.querySelector('#history-loading'); loading.hidden = false;

  try {

    const query = statusFilter.value ? `?status=${encodeURIComponent(statusFilter.value)}` : '';

    renderTransfers(await request(`/customers/${customerId}/transfers${query}`));

  } catch (error) {
    renderTransfers([]); const tr = document.createElement('tr'); const td = document.createElement('td'); td.colSpan = 6; td.className = 'empty'; td.textContent = 'Could not load transfer history. ' + error.message + ' Change the status filter or refresh the page.'; tr.append(td); rows.replaceChildren(tr); }
  finally { loading.hidden = true;
  }
}

function validateAmount() {
  const amount = amountInput.valueAsNumber;
  if (amountInput.validity.badInput || !Number.isFinite(amount)) {
    return 'Enter a USD transfer amount, for example $19.99.';
  }
  if (amount < 10 || amount > 1000) {
    return 'Enter an amount between $10.00 and $1,000.00.';
  }
  if (!/^\d+(?:\.\d{1,2})?$/.test(amountInput.value)) {
    return 'Use dollars and up to two decimal places, for example $19.99.';
  }
  return '';
}

function updatePreview() {
  const feePreview = document.querySelector('#fee-preview');
  const totalPreview = document.querySelector('#total-preview');
  if (validateAmount()) {
    feePreview.textContent = '\u2014';
    totalPreview.textContent = '\u2014';
  } else {
    const cents = Math.round(amountInput.valueAsNumber * 100);
    const feeCents = Math.max(200, Math.round(cents * 3 / 100));
    feePreview.textContent = money(feeCents / 100);
    totalPreview.textContent = money((cents + feeCents) / 100);
  }
}

function updateButton() {
  createButton.disabled = submitting || recipientSelect.disabled;
}

async function cancelTransfer(id) {
  clearMessage();
  try {
    await request(`/transfers/${id}/cancel`, { method: 'PATCH' }); message('Transfer cancelled successfully.'); await loadTransfers();
  }

  catch (error) {
    showRequestError('Could not cancel the transfer', error, 'Check its latest status in transfer history.');
    if (error.status === 409 || error.status === 404) await loadTransfers();
  }
}

form.addEventListener('submit', async event => {

  event.preventDefault();
  if (submitting) return;
  clearMessage();

  if (!customerSelect.value) {
    message('Choose a customer before creating a transfer.', 'error');
    customerSelect.focus();
    return;
  }
  if (!recipientSelect.value) {
    message('Choose a saved recipient for this customer.', 'error');
    recipientSelect.focus();
    return;
  }

  const amount = amountInput.valueAsNumber;
  const amountError = validateAmount();
  if (amountError) {
    message(amountError, 'error');
    amountInput.focus();
    return;
  }

  submitting = true;
  updateButton();
  createButton.querySelector('span').textContent = 'Submitting…';

  try {

    const created = await request('/transfers', { method: 'POST', body: JSON.stringify({ customerId: Number(customerSelect.value), recipientId: Number(recipientSelect.value), amount })

    });

    message(`Transfer #${created.id} created. Backend confirmed ${money(created.amount)} + ${money(created.fee)} fee = ${money(created.total)}.`);

    amountInput.value = ''; updatePreview(); await loadTransfers();

  } catch (error) {
    showRequestError('Could not confirm the transfer', error, error.status === 400
      ? 'Correct the details and submit again.'
      : 'Check transfer history before submitting again.');
  }

  finally {
    submitting = false;
    createButton.querySelector('span').textContent = 'Create transfer';
    updateButton();
  }
});

customerSelect.addEventListener('change', async () => {
  clearMessage(); await loadRecipients(customerSelect.value); await loadTransfers(); });
statusFilter.addEventListener('change', loadTransfers);
amountInput.addEventListener('input', () => {
  if (feedback.classList.contains('error')) clearMessage();
  updatePreview();
});
recipientSelect.addEventListener('change', updateButton);
loadCustomers();
