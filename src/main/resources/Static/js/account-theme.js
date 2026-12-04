// Apply the theme received from the Home Screen
function applyThemeFromJava(enabled) {
    document.body.classList.toggle("night-mode", enabled);

    const button = document.getElementById("themeToggleButton");

    if (button) {
        button.textContent = enabled ? "Day Mode" : "Night Mode";
    }
}

//Change the theme from the login or register page
function toggleTheme() {
    const nightMode = !document.body.classList.contains("night-mode");

    applyThemeFromJava(nightMode);

    if (window.javaThemeBridge) {
        window.javaThemeBridge.setNightMode(nightMode);
    }
}