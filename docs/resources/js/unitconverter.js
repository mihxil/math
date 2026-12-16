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
        this.notation = this.form.querySelector("#unitconverter_notation");
        this.uncertainty = this.form.querySelector("#unitconverter_uncertainty");
        this.descriptionElement = this.form.querySelector("#unitconverter_description");
        this.baseUnitsElement = this.form.querySelector("details.baseunits");
        this.unitsElement = this.form.querySelector("details.units");
        // the preferred system for which the known units are currently shown
        this.unitsShownFor = null;
        this.descriptions = {};
        this.baseUnits = {};
        this.settingsElement = this.form.querySelector("details.settings");
        // whether the options of preferred are complete
        this.preferredFilled = false;
        BaseClass.rememberOpen(this.settingsElement, SETTINGS_KEY + '.open');
        BaseClass.rememberOpen(this.baseUnitsElement, 'mihxil.unitconverter.baseunits.open');
        BaseClass.rememberOpen(this.unitsElement, 'mihxil.unitconverter.units.open');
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
            await BaseClass.exclusively(() => this.fill(Class));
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
            for (const setting of [this.context, this.preferred, this.numerals, this.notation, this.uncertainty]) {
                setting.addEventListener('change', () => {
                    this.saveSettings();
                    this.handleSubmit();
                });
            }
            this.settingsElement.addEventListener('toggle', () => this.fillPreferred());
            await this.fillPreferred();
            this.unitsElement.addEventListener('toggle', () => {
                if (this.unitsElement.open) {
                    this.convert();
                }
            });
            this.unitsElement.addEventListener('click', (e) => {
                const button = e.target.closest("button[data-unit]");
                if (button) {
                    this.chooseUnit(button.dataset.unit, button.dataset.system);
                }
            });
            this.baseUnitsElement.addEventListener('click', (e) => {
                const button = e.target.closest("button[data-unit]");
                if (button) {
                    this.chooseBaseUnit(button.dataset.unit);
                }
            });
            await this.loadFromUrl();
        }
    }

    /**
     * Fills the examples, and the options of the selects.
     */
    async fill(Class) {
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
        }
        for (const line of (await (await Class.baseUnits()).toString()).split("\n")) {
            const [system, ...unit] = line.split("\t");
            (this.baseUnits[system] ||= []).push(unit);
        }
        for (const line of (await (await Class.contexts()).toString()).split("\n")) {
            const [name, description] = line.split("\t");
            this.context.add(new Option(`${name}: ${description}`, name));
        }
        for (const line of (await (await Class.numerals()).toString()).split("\n")) {
            const [name, description, example] = line.split("\t");
            this.numerals.add(new Option(example ? `${name}: ${example}` : `${name} (${description})`, name));
        }
    }

    /**
     * Only the systems for which it makes a difference can be preferred. Determining them takes some time, so that is only done if the
     * settings are visible.
     */
    async fillPreferred() {
        if (!this.settingsElement.open || this.preferredFilled) {
            return;
        }
        this.preferredFilled = true;
        const Class = await this.Class;
        const lines = await BaseClass.exclusively(async () => (await Class.preferableSystems()).toString());
        const current = this.preferred.value;
        this.preferred.length = 1; // none
        for (const line of lines.split("\n")) {
            const [name, symbols] = line.split("\t");
            const examples = symbols.split(" ");
            const option = new Option(`${name}: ${examples.slice(0, 3).join(", ")}${examples.length > 3 ? ", …" : ""}`, name);
            option.title = examples.join(", ");
            this.preferred.add(option);
        }
        this.preferred.value = current;
        if (this.preferred.selectedIndex < 0) { // it didn't make a difference
            this.preferred.value = "";
            this.saveSettings();
        }
    }

    /**
     * Chooses the preferred system, also if the options are not filled yet.
     */
    setPreferred(system) {
        if (![...this.preferred.options].some(o => o.value === system)) {
            this.preferred.add(new Option(system, system));
        }
        this.preferred.value = system;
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
                await BaseClass.exclusively(() => this.convertOnce());
                await BaseClass.exclusively(() => this.showUnits());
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
                this.setPreferred(settings.preferred || "");
                this.context.value = settings.context || "";
                // used to be a boolean
                this.numerals.value = settings.numerals === false ? "" : settings.numerals === true ? "own" : settings.numerals ?? "own";
                if (this.numerals.selectedIndex < 0) { // stored value doesn't exist any more
                    this.numerals.value = "own";
                }
                // used to be a checkbox 'division'
                this.notation.value = settings.notation ?? (settings.division === false ? "" : "DIVISION");
                if (this.notation.selectedIndex < 0) { // stored value doesn't exist any more
                    this.notation.value = "DIVISION";
                }
                this.uncertainty.value = settings.uncertainty || "ROUND_VALUE";
                if (this.uncertainty.selectedIndex < 0) { // stored value doesn't exist any more
                    this.uncertainty.value = "ROUND_VALUE";
                }
                if (this.context.selectedIndex < 0) { // stored value doesn't exist any more
                    this.context.value = "";
                }
            }
        } catch (e) {
            console.log("Could not load unit converter settings", e);
        }
    }

    saveSettings() {
        try {
            localStorage.setItem(SETTINGS_KEY, JSON.stringify({preferred: this.preferred.value, context: this.context.value, numerals: this.numerals.value, notation: this.notation.value, uncertainty: this.uncertainty.value}));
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

    /**
     * Enters 1 of the given unit.
     *
     * @param unit   the symbol
     * @param system the system that must be preferred for the symbol to be read as this unit, if any
     */
    chooseUnit(unit, system) {
        if (system) {
            this.setPreferred(system);
            this.saveSettings();
        }
        this.input.value = "1 " + unit;
        this.highlightExample();
        this.handleSubmit();
    }

    /**
     * Enters 1 of the given base unit of the chosen system. The preferred system is changed if that is needed to read its symbol.
     */
    async chooseBaseUnit(unit) {
        const system = this.system.value;
        const Class = await this.Class;
        const preferred = await BaseClass.exclusively(async () =>
            (await Class.preferredSystemFor(system, unit, this.preferred.value)).toString());
        if (preferred !== this.preferred.value) {
            this.setPreferred(preferred);
            this.saveSettings();
        }
        this.chooseUnit(unit);
    }

    /**
     * Shows all units that are recognized, per system. Only determined if they are visible, and again if another system is preferred,
     * because that decides which symbols are ambiguous.
     */
    async showUnits() {
        const preferred = this.preferred.value;
        if (!this.unitsElement.open || this.unitsShownFor === preferred) {
            return;
        }
        const Class = await this.Class;
        const bodies = new Map();
        for (const line of (await (await Class.units(preferred)).toString()).split("\n")) {
            const [system, symbols, name, dimension, kind] = line.split("\t");
            if (!bodies.has(system)) {
                const body = document.createElement("tbody");
                const header = document.createElement("th");
                header.colSpan = 3;
                header.textContent = system;
                body.insertRow().appendChild(header);
                bodies.set(system, body);
            }
            const row = bodies.get(system).insertRow();
            row.classList.toggle("ambiguous", kind === "ambiguous");
            const cell = row.insertCell();
            for (const symbol of symbols.split(" ")) {
                const button = document.createElement("button");
                button.type = "button";
                button.textContent = symbol;
                button.dataset.unit = symbol;
                button.dataset.system = kind === "ambiguous" ? system : "";
                if (kind === "ambiguous") {
                    button.title = `Normally, '${symbol}' is read as a unit of another system. Click to read it as this one: that sets '${system}' as preferred system.`;
                }
                cell.append(button, " ");
            }
            row.insertCell().textContent = name;
            row.insertCell().textContent = dimension;
        }
        const table = this.unitsElement.querySelector("table");
        table.querySelectorAll("tbody").forEach(body => body.remove());
        table.append(...bodies.values());
        this.unitsShownFor = preferred;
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
            const button = document.createElement("button");
            button.type = "button";
            button.textContent = symbol;
            button.dataset.unit = symbol;
            row.insertCell().append(button);
            row.insertCell().textContent = name;
            row.insertCell().textContent = dimension;
            return row;
        }));
        this.baseUnitsElement.querySelector("p.filler").hidden = !units.some(([, , , kind]) => kind === "filler");
        this.baseUnitsElement.hidden = units.length === 0;
    }

// tag::unitconverter[]
    async onSubmit(UnitConverter) {
        const result = await UnitConverter.convert(this.input.value, this.system.value, this.context.value, this.preferred.value, this.numerals.value, this.notation.value, this.uncertainty.value);
        this.output.value = await result.toString();
    }
//end::unitconverter[]
}

document.addEventListener("DOMContentLoaded", function() {
    new UnitConverter().setup();
});
