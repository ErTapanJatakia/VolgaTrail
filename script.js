const pageLinks = document.querySelectorAll('a[href^="#"]');
pageLinks.forEach((link) => link.addEventListener("click", () => {
  link.blur();
}));
