document.addEventListener('DOMContentLoaded', function () {
    const canvas = document.getElementById('weeklyReportChart');
    if (!canvas || typeof Chart === 'undefined') return;

    fetch('/api/report/weekly-chart')
        .then(res => res.json())
        .then(data => {
            new Chart(canvas, {
                type: 'bar',
                data: {
                    labels: data.labels,
                    datasets: [
                        {
                            label: 'Pemasukan',
                            data: data.incomes,
                            backgroundColor: '#17a589',
                            borderRadius: 3
                        },
                        {
                            label: 'Pengeluaran',
                            data: data.expenses,
                            backgroundColor: '#e74c3c',
                            borderRadius: 3
                        }
                    ]
                },
                options: {
                    responsive: true,
                    plugins: {
                        legend: {
                            position: 'top',
                            labels: {
                                font: { family: 'Nunito', weight: 'bold' }
                            }
                        },
                        tooltip: {
                            callbacks: {
                                label: function (ctx) {
                                    const val = ctx.parsed.y || 0;
                                    return ctx.dataset.label + ': Rp' + val.toLocaleString('id-ID');
                                }
                            }
                        }
                    },
                    scales: {
                        x: {
                            ticks: {
                                maxRotation: 25,
                                minRotation: 25,
                                font: { size: 10, weight: 'bold' }
                            }
                        },
                        y: {
                            beginAtZero: true,
                            ticks: {
                                callback: function (value) {
                                    return 'Rp' + value.toLocaleString('id-ID');
                                }
                            }
                        }
                    }
                }
            });
        })
        .catch(err => console.error('Gagal memuat data grafik:', err));
});
