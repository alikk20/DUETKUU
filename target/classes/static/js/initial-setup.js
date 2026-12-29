document.addEventListener('DOMContentLoaded', function () {
    const modalEl = document.getElementById('initialSetupModal');
    if (modalEl && typeof bootstrap !== 'undefined') {
        const modal = new bootstrap.Modal(modalEl);
        modal.show();
    }

    const qtyInputs = document.querySelectorAll('.denom-qty');
    const saldoInput = document.getElementById('initialSaldoInput');
    const cashTotalEl = document.getElementById('initialCashTotal');
    const grandTotalEl = document.getElementById('initialGrandTotal');

    function formatRp(num) {
        return 'Rp' + Math.round(num).toLocaleString('id-ID');
    }

    function recalculate() {
        let totalCash = 0;
        qtyInputs.forEach(input => {
            const denom = parseInt(input.dataset.denom, 10) || 0;
            const qty = Math.max(0, parseInt(input.value, 10) || 0);
            const subtotal = denom * qty;
            totalCash += subtotal;

            const subEl = document.querySelector('.denom-subtotal[data-denom="' + denom + '"]');
            if (subEl) {
                subEl.textContent = formatRp(subtotal);
            }
        });

        const saldo = Math.max(0, parseFloat(saldoInput ? saldoInput.value : 0) || 0);
        if (cashTotalEl) cashTotalEl.textContent = formatRp(totalCash);
        if (grandTotalEl) grandTotalEl.textContent = formatRp(totalCash + saldo);
    }

    qtyInputs.forEach(input => input.addEventListener('input', recalculate));
    if (saldoInput) saldoInput.addEventListener('input', recalculate);
    recalculate();
});
