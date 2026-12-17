/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
document.addEventListener("DOMContentLoaded", async function() {
    document.querySelectorAll(".demo button.cheerpjprogress, .demo button[name=submit]").forEach(button => {
        button.setAttribute('data-original-text', button.textContent);
        button.textContent = "waiting";
        button.disabled = true;
    });
});
