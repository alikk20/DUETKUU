document.addEventListener('DOMContentLoaded', function () {
    const typeSelect = document.getElementById('txType');
    const sourceSelect = document.getElementById('txSourceFund');
    const splitOption = document.getElementById('splitOption');
    const splitGroup = document.getElementById('splitInputsGroup');
    const categoryGroup = document.getElementById('categoryGroup');
    const adjGroup = document.getElementById('adjustmentDirectionGroup');
    const goalGroup = document.getElementById('goalAllocationGroup');
    const sourceLabel = document.getElementById('sourceFundLabel');
    const incomeCatGroup = document.getElementById('incomeCatGroup');
    const expenseCatGroup = document.getElementById('expenseCatGroup');
    const categorySelect = document.getElementById('txCategory');

    const totalInput = document.getElementById('txAmount');
    const splitCash = document.getElementById('splitCashInput');
    const splitSaldo = document.getElementById('splitSaldoInput');
    const splitMsg = document.getElementById('splitValidationMsg');

    function updateFormState() {
        const type = typeSelect.value;

        if (type === 'INCOME') {
            splitOption.classList.remove('d-none');
            categoryGroup.classList.remove('d-none');
            adjGroup.classList.add('d-none');
            if (goalGroup) goalGroup.classList.remove('d-none');
            sourceLabel.textContent = 'Masuk ke Dana';
            incomeCatGroup.disabled = false;
            expenseCatGroup.disabled = true;
            if (!categorySelect.value || Array.from(expenseCatGroup.children).some(o => o.value === categorySelect.value)) {
                categorySelect.value = incomeCatGroup.children[0].value;
            }
        } else if (type === 'EXPENSE') {
            if (sourceSelect.value === 'SPLIT') sourceSelect.value = 'CASH';
            splitOption.classList.add('d-none');
            categoryGroup.classList.remove('d-none');
            adjGroup.classList.add('d-none');
            if (goalGroup) goalGroup.classList.add('d-none');
            sourceLabel.textContent = 'Sumber Dana';
            incomeCatGroup.disabled = true;
            expenseCatGroup.disabled = false;
            if (!categorySelect.value || Array.from(incomeCatGroup.children).some(o => o.value === categorySelect.value)) {
                categorySelect.value = expenseCatGroup.children[0].value;
            }
        } else if (type === 'TRANSFER') {
            if (sourceSelect.value === 'SPLIT') sourceSelect.value = 'CASH';
            splitOption.classList.add('d-none');
            categoryGroup.classList.add('d-none');
            adjGroup.classList.add('d-none');
            if (goalGroup) goalGroup.classList.add('d-none');
            sourceLabel.textContent = 'Dari (otomatis pindah ke lawannya)';
        } else if (type === 'ADJUSTMENT') {
            if (sourceSelect.value === 'SPLIT') sourceSelect.value = 'CASH';
            splitOption.classList.add('d-none');
            categoryGroup.classList.add('d-none');
            adjGroup.classList.remove('d-none');
            if (goalGroup) goalGroup.classList.add('d-none');
            sourceLabel.textContent = 'Rekening yang Disesuaikan';
        }

        if (type === 'INCOME' && sourceSelect.value === 'SPLIT') {
            splitGroup.classList.remove('d-none');
        } else {
            splitGroup.classList.add('d-none');
        }
        validateSplit();
    }

    function validateSplit() {
        if (typeSelect.value !== 'INCOME' || sourceSelect.value !== 'SPLIT') return;
        const total = parseFloat(totalInput.value) || 0;
        const c = parseFloat(splitCash.value) || 0;
        const s = parseFloat(splitSaldo.value) || 0;
        if (c + s === total && total > 0) {
            splitMsg.textContent = 'Pembagian sesuai dengan total pemasukan.';
            splitMsg.className = 'small mt-2 fw-bold text-success';
        } else {
            splitMsg.textContent = 'Total Cash + Saldo (' + (c + s) + ') harus sama dengan Nominal Total (' + total + ').';
            splitMsg.className = 'small mt-2 fw-bold text-danger';
        }
    }

    typeSelect.addEventListener('change', updateFormState);
    sourceSelect.addEventListener('change', updateFormState);
    [totalInput, splitCash, splitSaldo].forEach(el => {
        if (el) el.addEventListener('input', validateSplit);
    });

    // Auto-fill goal allocation from single transaction income amount
    const txGoalAmount = document.getElementById('txGoalAmount');
    const txMatchIncome = document.getElementById('txMatchIncome');
    function syncTxGoalAmount() {
        if (!txMatchIncome || !txGoalAmount) return;
        if (txMatchIncome.checked) {
            const val = typeSelect.value === 'INCOME' ? Math.max(0, Math.round(parseFloat(totalInput.value) || 0)) : 0;
            txGoalAmount.value = val;
            txGoalAmount.readOnly = true;
        } else {
            txGoalAmount.readOnly = false;
        }
    }
    if (txMatchIncome) {
        txMatchIncome.addEventListener('change', syncTxGoalAmount);
        totalInput.addEventListener('input', syncTxGoalAmount);
        typeSelect.addEventListener('change', syncTxGoalAmount);
    }

    updateFormState();

    // Reconcile (Hitung Ulang Keuangan) live calculation
    const reconcileForm = document.getElementById('reconcileForm');
    if (reconcileForm) {
        const prevCash = parseFloat(reconcileForm.dataset.prevCash) || 0;
        const prevSaldo = parseFloat(reconcileForm.dataset.prevSaldo) || 0;
        const prevTotal = prevCash + prevSaldo;

        const recQtyInputs = document.querySelectorAll('.rec-denom-qty');
        const recSaldoInput = document.getElementById('recSaldoInput');
        const recCashTotalEl = document.getElementById('recCashTotal');
        const recGrandTotalEl = document.getElementById('recGrandTotal');
        const recDeltaEl = document.getElementById('recDeltaDisplay');
        const recGoalAmount = document.getElementById('recGoalAmount');
        const recMatchIncome = document.getElementById('recMatchIncome');
        let lastDelta = 0;

        function formatRp(num) {
            return 'Rp' + Math.round(num).toLocaleString('id-ID');
        }

        function syncRecGoalAmount() {
            if (!recMatchIncome || !recGoalAmount) return;
            if (recMatchIncome.checked) {
                recGoalAmount.value = lastDelta > 0 ? Math.round(lastDelta) : 0;
                recGoalAmount.readOnly = true;
            } else {
                recGoalAmount.readOnly = false;
            }
        }

        function recalcReconcile() {
            let totalCash = 0;
            recQtyInputs.forEach(input => {
                const denom = parseInt(input.dataset.denom, 10) || 0;
                const qty = Math.max(0, parseInt(input.value, 10) || 0);
                const subtotal = denom * qty;
                totalCash += subtotal;

                const subEl = document.querySelector('.rec-denom-subtotal[data-denom="' + denom + '"]');
                if (subEl) subEl.textContent = formatRp(subtotal);
            });

            const saldo = Math.max(0, parseFloat(recSaldoInput ? recSaldoInput.value : 0) || 0);
            const grandTotal = totalCash + saldo;
            const delta = grandTotal - prevTotal;
            lastDelta = delta;

            if (recCashTotalEl) recCashTotalEl.textContent = formatRp(totalCash);
            if (recGrandTotalEl) recGrandTotalEl.textContent = formatRp(grandTotal);
            if (recDeltaEl) {
                if (delta > 0) {
                    recDeltaEl.textContent = '+ ' + formatRp(delta);
                    recDeltaEl.className = 'fw-bold fs-5 text-success';
                } else if (delta < 0) {
                    recDeltaEl.textContent = '- ' + formatRp(Math.abs(delta));
                    recDeltaEl.className = 'fw-bold fs-5 text-danger';
                } else {
                    recDeltaEl.textContent = 'Rp0';
                    recDeltaEl.className = 'fw-bold fs-5 text-muted';
                }
            }
            syncRecGoalAmount();
        }

        recQtyInputs.forEach(input => input.addEventListener('input', recalcReconcile));
        if (recSaldoInput) recSaldoInput.addEventListener('input', recalcReconcile);
        if (recMatchIncome) recMatchIncome.addEventListener('change', syncRecGoalAmount);
        recalcReconcile();
    }
});
