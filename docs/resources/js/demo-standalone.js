/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from "./base.js";

document.addEventListener('DOMContentLoaded',  () => {
    const tocLinks = Array.from(document.querySelectorAll('#toc a'));

    function updateActive() {
        const hash = location.hash || '';
        let matched = false;
        tocLinks.forEach(a => {
            if (hash && a.getAttribute('href') === hash) {
                a.classList.add('active');
                matched = true;
            } else {
                a.classList.remove('active');
            }
        });
        if (!matched) {
            tocLinks[0].classList.add('active');
            location.hash = tocLinks[0].getAttribute('href');
        }
        // after the demos are set up, also on DOMContentLoaded
        setTimeout(showCheerpj);
    }

    // the mention of cheerpj only if the demo shown uses it, see demo.scss
    function showCheerpj() {
        const section = document.getElementById(decodeURIComponent(location.hash.substring(1)))?.parentElement;
        document.documentElement.classList.toggle('without_cheerpj', section != null && !BaseClass.usesCheerpj(section));
    }

    window.addEventListener('hashchange', updateActive);

    updateActive();
    BaseClass.preload();
});
