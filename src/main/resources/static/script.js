document.querySelectorAll(".mainMeun > li").forEach(function (menu) {
    menu.addEventListener("mouseenter", function () {
        menu.classList.add("active");
    });

    menu.addEventListener("mouseleave", function () {
        menu.classList.remove("active");
    });
});