// Dashboard JavaScript
// Chart initialization is handled inline in dashboard.html
// This file contains common dashboard utilities

document.addEventListener('DOMContentLoaded', function() {
    // Auto-refresh dashboard every 60 seconds
    const dashboardCharts = document.querySelectorAll('canvas');
    if (dashboardCharts.length > 0) {
        setInterval(function() {
            location.reload();
        }, 300000); // Refresh every 5 minutes
    }
});
