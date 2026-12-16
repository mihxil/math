/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

const SETTINGS_KEY = 'mihxil.unitconverter.settings';

export class UnitConverter extends BaseClass {

    constructor() {
        super("#unitconverter", 'org.meeuw.math.demo.UnitConverter');
        this.input = this.form.querySelector("#unitconverter_value");
        this.examples = this.form.querySelector("#unitconverter_value-examples");
        this.system = this.form.querySelector("#unitconverter_system");
        this.context = this.form.querySelector("#unitconverter_context");
        this.preferred = this.form.querySelector("#unitconverter_preferred");
        this.numerals = this.form.querySelector("#unitconverter_numerals");
        this.descriptionElement = this.form.querySelector("#unitconverter_description");
        this.baseUnitsElement = this.form.querySelector("details.baseunits");
        this.descriptions = {};
        this.baseUnits = {};
        BaseClass.rememberOpen(this.form.querySelector("details.settings"), SETTINGS_KEY + '.open');
        BaseClass.rememberOpen(this.baseUnitsElement, 'mihxil.unitconverter.baseunits.open');
        this.filled = false;
        this.typingTimer = null;
        // whether there is something (new) to convert
        this.pending = false;
        // whether the user is still typing, so the value may be incomplete
        this.typing = false;
        const value = new URLSearchParams(location.search).get('value');
        if (value) {
            this.input.value = value;
        }
    }

    async onInView() {
        await super.onInView();
        if (! this.filled) {
            this.filled = true;
            const Class = await this.Class;
            for (const line of (await (await Class.examples()).toString()).split("\n")) {
                const [value, description] = line.split("\t");
                const option = new Option(description, value);
                option.title = value; // only the description is shown
                this.examples.appendChild(option);
            }
            for (const line of (await (await Class.systems()).toString()).split("\n")) {
                const [name, description] = line.split("\t");
                this.descriptions[name] = description;
                this.system.add(new Option(name, name));
                this.preferred.add(new Option(name, name));
            }
            for (const line of (await (await Class.baseUnits()).toString()).split("\n")) {
                const [system, ...unit] = line.split("\t");
                (this.baseUnits[system] ||= []).push(unit);
            }
            for (const tag of (await (await Class.contexts()).toString()).split("\n")) {
                this.context.add(new Option(tag, tag));
            }
            this.input.addEventListener('input', () => {
                this.highlightExample();
                this.typing = true;
                clearTimeout(this.typingTimer);
                this.typingTimer = setTimeout(() => this.convert(), 250);
            });
            this.input.addEventListener('change', () => this.handleSubmit());
            this.highlightExample();
            this.loadSettings();
            this.system.addEventListener('change', () => {
                this.showDescription();
                this.showBaseUnits();
                this.handleSubmit();
            });
            for (const setting of [this.context, this.preferred, this.numerals]) {
                setting.addEventListener('change', () => {
                    this.saveSettings();
                    this.handleSubmit();
                });
            }
            await this.loadFromUrl();
        }
    }

    /**
     * The chosen system and the value are in the query of the URL, so that a conversion can be bookmarked.
     */
    async loadFromUrl() {
        const params = new URLSearchParams(location.search);
        const system = params.get('system');
        if (system && [...this.system.options].some(o => o.value === system)) {
            this.system.value = system;
            this.showDescription();
            this.showBaseUnits();
        }
        await this.handleSubmit();
    }

    /**
     * Only what differs from the default is added. Other parameters and the hash are left alone.
     */
    updateUrl() {
        const url = new URL(location.href);
        const values = {
            system: this.system.value === this.system.options[0].value ? '' : this.system.value,
            value: this.input.value === this.input.defaultValue ? '' : this.input.value
        };
        for (const [name, value] of Object.entries(values)) {
            if (value) {
                url.searchParams.set(name, value);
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
     * The button only serves to show the progress of loading. Everything is converted immediately.
     */
    readyToGo() {
        super.readyToGo();
        this.button.style.display = 'none';
    }

    async handleSubmit() {
        this.typing = false;
        await this.convert();
    }

    /**
     * Converts the current value. If that is already happening, it is done again afterwards, so the last change always wins.
     */
    async convert() {
        clearTimeout(this.typingTimer);
        this.pending = true;
        if (this.running) {
            return;
        }
        this.running = true;
        try {
            while (this.pending) {
                this.pending = false;
                this.updateUrl();
                await this.convertOnce();
            }
        } finally {
            this.running = false;
        }
    }

    /**
     * While typing the value often is incomplete. Then the previous result is just dimmed, and no error is shown yet.
     */
    async convertOnce() {
        let error = null;
        try {
            if (this.input.value.trim()) {
                await this.onSubmit(this.Class);
            } else {
                this.output.value = '';
            }
        } catch (e) {
            error = e.getMessage ? await e.getMessage() : e.message;
            console.log("Could not convert", this.input.value, error);
        }
        this.input.classList.toggle('invalid', error !== null);
        this.output.classList.toggle('outdated', error !== null && this.typing);
        if (error !== null && !this.typing) {
            this.output.value = error;
        }
    }

    loadSettings() {
        try {
            const settings = JSON.parse(localStorage.getItem(SETTINGS_KEY));
            if (settings) {
                this.preferred.value = settings.preferred || "";
                this.context.value = settings.context || "";
                this.numerals.checked = settings.numerals !== false;
                for (const select of [this.preferred, this.context]) {
                    if (select.selectedIndex < 0) { // stored value doesn't exist any more
                        select.value = "";
                    }
                }
            }
        } catch (e) {
            console.log("Could not load unit converter settings", e);
        }
    }

    saveSettings() {
        try {
            localStorage.setItem(SETTINGS_KEY, JSON.stringify({preferred: this.preferred.value, context: this.context.value, numerals: this.numerals.checked}));
        } catch (e) {
            console.log("Could not save unit converter settings", e);
        }
    }

    /**
     * Highlights the example (a physical constant) that is the current value, if there is one, so its name can be seen.
     */
    highlightExample() {
        const value = this.input.value.trim();
        for (const option of this.examples.querySelectorAll("option")) {
            option.classList.toggle("current", option.value === value);
        }
    }

    showDescription() {
        this.descriptionElement.textContent = this.descriptions[this.system.value] || "";
    }

    /**
     * Shows symbol, name and dimension of the base units of the chosen system, or nothing if no single system is chosen.
     * Units that are not of the system itself, but are used for lack of one, are grayed.
     */
    showBaseUnits() {
        const units = this.baseUnits[this.system.value] || [];
        this.baseUnitsElement.querySelector("tbody").replaceChildren(...units.map(([symbol, name, dimension, kind]) => {
            const row = document.createElement("tr");
            row.classList.toggle("filler", kind === "filler");
            for (const value of [symbol, name, dimension]) {
                row.insertCell().textContent = value;
            }
            return row;
        }));
        this.baseUnitsElement.querySelector("p.filler").hidden = !units.some(([, , , kind]) => kind === "filler");
        this.baseUnitsElement.hidden = units.length === 0;
    }

// tag::unitconverter[]
    async onSubmit(UnitConverter) {
        const numerals = this.numerals.checked ? "own" : "";
        const result = await UnitConverter.convert(this.input.value, this.system.value, this.context.value, this.preferred.value, numerals);
        this.output.value = await result.toString();
    }
//end::unitconverter[]
}

document.addEventListener("DOMContentLoaded", function() {
    new UnitConverter().setup();
});
