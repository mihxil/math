/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { JARS, JAR_SIZES } from './jars.js';
import { API as SERVER } from './backend.js';

export const NATIVES = {};

/**
 * Where it is remembered that the java of the demos is to run in the browser, also if the page is served by a server that
 * can do it.
 */
const IN_BROWSER = 'demo.inBrowser';

function inBrowser() {
    try {
        return localStorage.getItem(IN_BROWSER) === 'true';
    } catch (e) {
        // like when storage is not allowed
        return false;
    }
}

/**
 * Where the services are that do the java work: those of the server that serves the page (see backend.js), unless it
 * was chosen to run it in the browser anyway. {@code null} if the java runs in the browser.
 */
export const API = SERVER && !inBrowser() ? SERVER : null;

/**
 * Shows, on the page of the demos, the other way to run them: in the browser, how to run them with a server, and with a
 * server, a choice to run them in the browser after all.
 */
function showBackend() {
    for (const element of document.querySelectorAll('.demo_backend')) {
        element.querySelector('.demo_backend_browser').hidden = !!SERVER;
        element.querySelector('.demo_backend_server').hidden = !SERVER;
        const onServer = element.querySelector('input.demo_backend_on_server');
        if (onServer) {
            onServer.checked = !!API;
            // the demos set up their java once, so start again
            onServer.addEventListener('change', () => {
                try {
                    if (onServer.checked) {
                        localStorage.removeItem(IN_BROWSER);
                    } else {
                        localStorage.setItem(IN_BROWSER, 'true');
                    }
                } catch (e) {
                    console.log("Cannot remember", e);
                }
                location.reload();
            });
        }
        element.hidden = false;
    }
}
if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', showBackend);
} else {
    showBackend();
}

export class BaseClass {
    static instances = [];
    static cj = null;
    static cjInit = null;
    static classCache = new Map();
    static classLoadPromises = new Map();
    static loggingInit = null;
    // the last of the calls done via exclusively
    static lastCall = Promise.resolve();
    // the services of a server for java classes, by the name of the class, see service
    static services = new Map();

    /**
     * Whether the demo in the element runs java with cheerpj: not if the server does it.
     */
    static usesCheerpj(element) {
        const demo = BaseClass.instances.find(instance => element.contains(instance.form));
        return demo !== undefined && !(API && BaseClass.services.has(demo.className));
    }

    constructor(formSelector, ...classes) {

        const [first, ...rest] = classes;
        this.className = first;
        this.classNames = rest;
        this.form = document.querySelector(formSelector);

        this.output = this.form.querySelector('output');
        // the one that converts. Others may be examples, like in the unit converter
        this.button = this.form.querySelector('button.cheerpjprogress, button[name=submit]') ?? this.form.querySelector('button');
        this.ready = false;
        this.running = false;
        this.cancelled = false;
        // the promise of the current activation, if that is busy
        this.activating = null;
        BaseClass.instances.push(this);
    }


    /**
     * Starts loading java in the browser already, so that it is ready sooner when a demo needs it. Not if the page is
     * served by a server with services: the demos it has services for need no java here, and the others start it when
     * they come into view.
     */
    static preload() {
        if (!API) {
            BaseClass.getCheerpj();
        }
    }

    static async getCheerpj() {
        if (BaseClass.cjInit === null) {
            const properties = [
                `user.timezone=${Intl.DateTimeFormat().resolvedOptions().timeZone}`];
            const buttons =  document.querySelectorAll('button.cheerpjprogress');
            function showPreloadProgress(preloadDone, preloadTotal) {
                const percentage = Math.round((preloadDone * 100) / preloadTotal);
                // Update all loading buttons
                //console.log(percentage + "%");
                buttons.forEach(btn => {
                    // when this is complete, java still has to start. See readyToGo
                    btn.style.setProperty('--progress', `${percentage}%`);
                });
            }
            const settings = {
                version: 17,
                enableDebug: false,
                javaProperties: properties,
                wasmGC: false, // true gives  Uncaught (in promise) RuntimeError: illegal cast
                // What the demos use of the java runtime: the result of 'await cjGetRuntimeResources()' in the browser console, after using
                // all of them. What is missing here still works, but is fetched piece by piece. The jars of the demos are added below.
                preloadResources: {
                    "/lt/17/lib/tzdb.dat": [0, 131072],
                    "/lt/17/lib/modules": [0, 131072, 1179648, 6291456, 6422528, 7471104, 7864320, 8126464, 8257536, 8519680, 9568256, 9699328, 9830400, 10223616, 10354688, 10485760, 19005440, 19136512, 19529728, 19660800, 27787264, 27918336, 28311552, 28442624, 37486592, 37617664, 38010880, 38141952, 46792704, 46923776, 47316992, 47448064],
                    "/lt/etc/users": [0, 131072],
                    "/lt/17/jre/lib/cheerpj-handlers.jar": [0, 131072],
                    "/lt/17/jre/lib/cheerpj-awt.jar": [0, 131072],
                    "/lt/17/jre/lib/cheerpj-jsobject.jar": [0, 131072],
                    "/lt/17/conf/security/java.security": [0, 131072],
                    "/lt/etc/localtime": [],
                    "/lt/17/conf/logging.properties": [0, 131072]
                },
                preloadProgress: showPreloadProgress,
                natives: NATIVES
            }
            const pref = document.location.pathname.startsWith("/math") ?
                "/app/math/resources/jars/" :
                "/app/resources/jars/";
            for (const [jar, size] of Object.entries(JAR_SIZES)) {
                settings.preloadResources[pref + jar] = [0, size];
            }
            console.log("init cheerpj", settings);
            BaseClass.cjInit = cheerpjInit(settings);
        }
        await BaseClass.cjInit;
        if (BaseClass.cj === null) {
            const pref = document.location.pathname.startsWith("/math") ?
                "/app/math/resources/jars/" :
                "/app/resources/jars/";
            // JARS is generated by 'make jars', from the actual contents of resources/jars
            const resources = JARS.map(jar => pref + jar).join(":");
            BaseClass.cj = cheerpjRunLibrary(resources);
        }

        return await BaseClass.cj;
    }

    /**
     * Runs a function that calls java after all previous ones are finished. If a class is loaded while other java code is running, cheerpj
     * may hang. Calls cannot be nested.
     *
     * @param call an async function
     * @return what the function returns
     */
    static exclusively(call) {
        const result = BaseClass.lastCall.then(call);
        BaseClass.lastCall = result.catch(() => {});
        return result;
    }

    /**
     * Says that a server may have a service for a java class: if the page is served by one ({@code API} of backend.js is
     * set), the demo calls that, instead of running java in the browser. It calls the same methods, with the same
     * arguments, so the service gives the names of the parameters.
     *
     * @param className the name of the java class
     * @param path      where the service is, relative to the services of the server
     * @param methods   by the name of each static method of the class: the path of it, relative to that of the
     *                  service, and the names of its parameters, in order, or {@code query: true} if its one
     *                  argument is the query itself, like {@code type=CUBE&info=true}, and {@code post: true} if
     *                  they are posted as a form
     */
    static service(className, path, methods) {
        BaseClass.services.set(className, {path, methods});
    }

    /**
     * Something like a java class, of which the methods call a service of the server: each a GET, with the arguments as
     * the parameters of the query, or, with {@code post: true}, a POST of them as a form. What comes back is text. If it fails, the error has the text of the response.
     */
    static remote({path, methods}) {
        const remote = {};
        for (const [name, method] of Object.entries(methods)) {
            remote[name] = async (...args) => {
                // either the one argument is the query itself, or each is a parameter of it
                const query = method.query ? String(args[0] ?? '') : new URLSearchParams();
                if (!method.query) {
                    method.parameters.forEach((parameter, i) => {
                        if (args[i] !== undefined && args[i] !== null) {
                            query.set(parameter, String(args[i]));
                        }
                    });
                }
                // a long argument, like a whole notebook, is posted as a form, instead of in the address
                const response = method.post
                    ? await fetch(`${API}/${path}/${method.path}`, {method: 'POST', body: query})
                    : await fetch(`${API}/${path}/${method.path}?${query}`);
                const text = await response.text();
                if (!response.ok) {
                    const error = new Error(text);
                    // shown instead of where it happened in javascript
                    error.stack = text;
                    throw error;
                }
                return text;
            };
        }
        return remote;
    }

    static async loadClassesForForm(className, classNames) {
        // served by a server that does the java work: no java needed here
        const service = API ? BaseClass.services.get(className) : undefined;
        if (service) {
            console.log("Using the service of the server for", className, service.path);
            return BaseClass.remote(service);
        }
        const cjj = await BaseClass.getCheerpj();
        const cacheKey = JSON.stringify([className, classNames]);
        const cached = BaseClass.classCache.get(cacheKey);
        if (cached) {
            return cached;
        }
        const pending = BaseClass.classLoadPromises.get(cacheKey);
        if (pending) {
            return pending;
        }

        const loadPromise = BaseClass.exclusively(async () => {
            if (BaseClass.loggingInit === null) {
                BaseClass.loggingInit = (async () => {
                    await (await cjj['org.meeuw.math.demo.DemoUtils']).setupLogging('INFO');
                })();
            }
            await BaseClass.loggingInit;
            console.log(cjj, "setting up", className, classNames);
            for (const c of classNames) {
                await cjj[c]
            }
            const clazz = await cjj[className];
            if (!clazz) {
                throw new Error(`Could not load ${className} (${classNames.join(', ')})`);
            }
            BaseClass.classCache.set(cacheKey, clazz);
            return clazz;
        });
        BaseClass.classLoadPromises.set(cacheKey, loadPromise);
        try {
            return await loadPromise;
        } finally {
            BaseClass.classLoadPromises.delete(cacheKey);
        }
    }

    /**
     * Remembers in local storage whether the given details element is open. That may not be available (e.g. in private mode), in
     * which case it just isn't remembered.
     *
     * @param details the details element
     * @param key     key in local storage
     */
    static rememberOpen(details, key) {
        if (!details) {
            return;
        }
        try {
            const stored = localStorage.getItem(key);
            if (stored !== null) {
                details.open = stored === 'true';
            }
        } catch (e) {
            console.log("Could not load", key, e);
        }
        details.addEventListener('toggle', () => {
            try {
                localStorage.setItem(key, String(details.open));
            } catch (e) {
                console.log("Could not save", key, e);
            }
        });
    }

    static async awaitedArray(array) {
        const awaited = [];
        const a = await array;
        for (let j = 0; j < a.length; j++) {
            awaited[j] = await a[j];
        }
        return awaited;
    }

    /**
     * Just puts the normal text back on the submit button and enables it.
     */
    readyToGo() {
        console.log("Ready", this.form);
        this.button.textContent = this.button.getAttribute("data-original-text");
        this.button.disabled = false;
        this.form.classList.remove('disabled');
        this.button.classList.remove('loading');
        this.ready = true;
    }

    async setupForm() {

        if (!this.Class) {
            this.button.disabled = true;
            this.form.classList.add('disabled'); // To gray out everything but the button
            this.button.classList.add('loading');
            this.button.textContent = "loading...";
            this.Class = "locked";
            this.Class = await BaseClass.loadClassesForForm(this.className, this.classNames);
        } else if (this.Class === "locked") {
            while (this.Class === "locked") {
                await new Promise(resolve => setTimeout(resolve, 50)); // check every 50ms
            }
        } else {
            //console.log(this.Class, "already set up");
        }
        await this.setupDataLists();
        await this.setupValidation();
    }

    async setupDataLists() {
        // if someone clicks on a datalist option, fill the value in the
        // corresponding input
        if (! this.form.getAttribute('data-data_lists-setup')) {
            this.form.setAttribute('data-data_lists-setup',  true);
            const data_lists = this.form.querySelectorAll("datalist");
            for (const dl of data_lists) {
                dl.addEventListener('click', async (e) => {
                    const datalist = e.target.closest('datalist').id;
                    const optionValue = e.target.value;
                    if (optionValue) {
                        const datalists = document.querySelectorAll(`*[list="${datalist}"]`);
                        for (const e of datalists) {
                            if (e.value !== optionValue) {
                                e.value = optionValue;

                                const event = new CustomEvent('exampleFilled', {
                                    detail: {
                                        optionValue: optionValue
                                    }
                                });
                                this.form.dispatchEvent(event);
                                this.output.value = '';
                                const inputEvent = new InputEvent('input', {bubbles: true});

                                e.dispatchEvent(inputEvent)
                            }
                        }
                    }
                });
            }
        }
    }

    /**
     * Links, separated by dots. They open in a new tab.
     */
    static anchors(links) {
        const result = [];
        for (const link of links || []) {
            const a = document.createElement("a");
            a.href = link.url;
            a.textContent = link.title;
            a.target = "_blank";
            a.rel = "noopener";
            if (result.length) {
                result.push(" · ");
            }
            result.push(a);
        }
        return result;
    }

    async onSubmit(Class) {
        console.log("No override, this is abstract");
    }

    /**
     * What the button says while onSubmit runs. A dot after it shows that it is busy.
     */
    busyText() {
        return "executing";
    }

    async onInView() {
        console.log("in view", await this.className);
        this.button.textContent = "loading...";
        await this.setupForm();
        await this.setupSubmit()
    }

    async handleSubmit() {
        if (this.running) {
            this.cancelled = true;
            console.log("Cancelling");
            return;
        }
        try {
            this.running = true;
            //console.log("submitting for",  this.Class.prototype);
            this.output.value = '';
            this.button.textContent = this.busyText();
            this.button.classList.add('busy');
            await this.onSubmit(this.Class);
        } catch (e) {
            if (! this.cancelled) {
                console.log("exception", e, e.stack);
                this.output.value += e.stack ? e.stack : await e.toString();
            }
        } finally {
            //console.log("submit ready");
            this.button.classList.remove('busy');
            await this.readyToGo();
            this.running = false;
            this.cancelled = false;

        }
    }

    async setupSubmit() {
        this.form.onsubmit = async (e) => {
            e.preventDefault();
            await this.handleSubmit();
        };
    }

    /**
     * Whether the URL points to the section with this demo.
     */
    isTarget() {
        const section = this.form.closest('.sect1, .sect2, .sect3');
        return section !== null && location.hash !== ''
            && document.getElementById(decodeURIComponent(location.hash.substring(1)))?.parentElement === section;
    }

    /**
     * Called when the user (probably) wants to use this demo. It is initialized if that didn't happen yet, others are cancelled.
     */
    async activate() {
        for (const i of BaseClass.instances) {
            if (i !== this && i.running) {
                console.log("Cancelling", i);
                i.cancelled = true;
            }
        }
        // there are several reasons to activate, which may occur at the same time
        this.activating ??= (async () => {
            try {
                await this.onInView();
                await this.readyToGo();
            } finally {
                this.activating = null;
            }
        })();
        await this.activating;
    }

    /**
     * Activates the demo when it comes into view, or if the URL points to it. In the latter case the form itself may be (nearly) out of
     * view, because of the text above it.
     */
    async setup() {
        this.button.disabled = true;
        //console.log("created", this.button);
        // enforce rendering
        await new Promise(resolve => setTimeout(resolve, 0));

        const observer = new IntersectionObserver(async (entries) => {
            if (entries.some(entry => entry.isIntersecting)) {
                await this.activate();
            }
        });
        observer.observe(this.form);

        const activateIfTarget = async (event) => {
            if (this.isTarget()) {
                if (event) {
                    // switched to this demo: the query of the URL is of the one before
                    this.clearUrl();
                }
                await this.activate();
            }
        };
        window.addEventListener('hashchange', activateIfTarget);
        await activateIfTarget();
    }

    /**
     * Keeps the values of the inputs in the query of the URL, so that what is entered can be bookmarked: they are
     * filled from it now, and it is updated when they change. Only values that differ from the default of the input
     * are in it.
     *
     * @param parameters the inputs, by the names of their parameters
     * @return whether a value was in the URL
     */
    urlParameters(parameters) {
        this.parameters = parameters;
        const params = new URLSearchParams(location.search);
        let found = false;
        for (const [name, input] of Object.entries(parameters)) {
            const value = params.get(name);
            if (value !== null) {
                input.value = value;
                found = true;
            }
            input.addEventListener('input', () => this.updateUrl());
        }
        return found;
    }

    /**
     * Puts the values of the {@link #urlParameters inputs} in the query of the URL. Other parameters and the hash
     * are left alone.
     */
    updateUrl() {
        if (!this.parameters) {
            return;
        }
        const url = new URL(location.href);
        for (const [name, input] of Object.entries(this.parameters)) {
            if (input.value !== input.defaultValue && input.value !== '') {
                url.searchParams.set(name, input.value);
            } else {
                url.searchParams.delete(name);
            }
        }
        if (url.href !== location.href) {
            try {
                history.replaceState(history.state, '', url);
            } catch (e) { // some browsers limit how often this can be done
                console.log("Could not update URL", e);
            }
        }
    }

    /**
     * Removes the query of the URL, and lets this demo put its own values in it, if it does that ({@code updateUrl}).
     */
    clearUrl() {
        const url = new URL(location.href);
        if (url.search !== '') {
            url.search = '';
            history.replaceState(history.state, '', url);
        }
        this.updateUrl?.();
    }


    async setupValidation() {
        if (!this.form.getAttribute('data-validation-setup')) {
            this.form.setAttribute('data-validation-setup', true);
            const inputs = this.form.querySelectorAll("input[pattern]");
            for (const input of inputs) {
                input.addEventListener("input", function (e) {
                    const input = e.target;
                    const pattern = new RegExp(input.getAttribute("pattern"));

                    if (input.value && !pattern.test(input.value)) {
                        const errorMessage = input.getAttribute("data-error-message") || "Invalid input";

                        input.setCustomValidity(errorMessage);
                        // Optional: add visual feedback
                        input.classList.add("invalid");
                    } else {
                        input.setCustomValidity("");
                        input.classList.remove("invalid");
                    }
                });
            }
            const inputs2 = this.form.querySelectorAll("input[data-parser]");
            for (const input of inputs2) {
                input.addEventListener("input", async function (e) {
                    const input = e.target;
                    const parser = input.getAttribute("data-parser");
                    const model = input['model'];
                    // the answers may come in another order than asked: only the one for the last value counts
                    const check = input.checks = (input.checks ?? 0) + 1;
                    const error = await model[parser](input.value);
                    if (check !== input.checks) {
                        return;
                    }
                    if (error !== null) {
                        const errorMessage = input.getAttribute("data-error-message") || "Invalid input";
                        input.setCustomValidity(errorMessage);
                        // Optional: add visual feedback
                        input.classList.add("invalid");
                        input.reportValidity(); // Show the message immediately
                    } else {
                        input.setCustomValidity("");
                        input.classList.remove("invalid");
                    }
                });
            }
        }
    }
}
