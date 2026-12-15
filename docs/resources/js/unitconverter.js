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
        this.descriptionElement = this.form.querySelector("#unitconverter_description");
        this.baseUnitsElement = this.form.querySelector("details.baseunits");
        this.descriptions = {};
        this.baseUnits = {};
        BaseClass.rememberOpen(this.form.querySelector("details.settings"), SETTINGS_KEY + '.open');
        BaseClass.rememberOpen(this.baseUnitsElement, 'mihxil.unitconverter.baseunits.open');
        this.filled = false;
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
                this.examples.appendChild(new Option(description, value));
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
            this.loadSettings();
            this.system.addEventListener('change', () => {
                this.showDescription();
                this.showBaseUnits();
                this.handleSubmit();
            });
            for (const select of [this.context, this.preferred]) {
                select.addEventListener('change', () => {
                    this.saveSettings();
                    this.handleSubmit();
                });
            }
            this.form.addEventListener('exampleFilled', () => this.handleSubmit());
            await this.loadFromUrl();
        }
    }

    /**
     * The chosen system and the value are in the query of the URL, so that a conversion can be bookmarked. If they are, it is
     * immediately performed.
     */
    async loadFromUrl() {
        const params = new URLSearchParams(location.search);
        const system = params.get('system');
        if (system && [...this.system.options].some(o => o.value === system)) {
            this.system.value = system;
            this.showDescription();
            this.showBaseUnits();
        }
        if (params.has('system') || params.has('value')) {
            await this.handleSubmit();
        }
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
        history.replaceState(history.state, '', url);
    }

    async handleSubmit() {
        this.updateUrl();
        await super.handleSubmit();
    }

    loadSettings() {
        try {
            const settings = JSON.parse(localStorage.getItem(SETTINGS_KEY));
            if (settings) {
                this.preferred.value = settings.preferred || "";
                this.context.value = settings.context || "";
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
            localStorage.setItem(SETTINGS_KEY, JSON.stringify({preferred: this.preferred.value, context: this.context.value}));
        } catch (e) {
            console.log("Could not save unit converter settings", e);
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
        const result = await UnitConverter.convert(this.input.value, this.system.value, this.context.value, this.preferred.value);
        this.output.value = await result.toString();
    }
//end::unitconverter[]
}

document.addEventListener("DOMContentLoaded", function() {
    new UnitConverter().setup();
});
