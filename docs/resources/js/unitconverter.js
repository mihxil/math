/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

const SETTINGS_KEY = 'mihxil.unitconverter.settings';
const ALL = 'all';

/**
 * The examples about 'someone' show a random person: world average plus a normally distributed deviation. Mass is the
 * average adult of 2005 (<a href="https://doi.org/10.1186/1471-2458-12-439">Walpole et al., 2012</a>), age the median of 2024
 * (<a href="https://www.populationpyramid.net/world/2024/">PopulationPyramid.net</a>, from the UN World Population Prospects).
 * <strong>Estimated by us</strong>: the height, and all standard deviations.
 */
const SOMEONE = {
    height: () => `${Math.max(0.5, normal(1.65, 0.10)).toFixed(2)} m`,
    mass: () => `${Math.max(3, normal(62, 13)).toFixed(0)} kg`,
    age: () => `${Math.max(0, normal(31.6, 21)).toFixed(0)} a`
};

/** Box-Muller */
function normal(mean, sd) {
    return mean + sd * Math.sqrt(-2 * Math.log(1 - Math.random())) * Math.cos(2 * Math.PI * Math.random());
}

// if the page is served by the demo server, it converts instead: the JAX-RS annotations of UnitConverter
BaseClass.service('org.meeuw.math.demo.UnitConverter', 'unitconverter', {
    examplesJson: {path: 'examples', parameters: []},
    systemsJson: {path: 'systems', parameters: []},
    unitsJson: {path: 'units', parameters: ['preferredSystem']},
    preferableSystemsJson: {path: 'preferableSystems', parameters: []},
    preferredSystemFor: {path: 'preferredSystemFor', parameters: ['system', 'symbol', 'preferredSystem']},
    contextsJson: {path: 'contexts', parameters: []},
    numeralsJson: {path: 'numerals', parameters: []},
    tableJson: {path: 'table', parameters: ['input', 'system', 'context', 'preferredSystem', 'numerals', 'notation', 'uncertainty', 'digits']}
});

export class UnitConverter extends BaseClass {

    constructor() {
        super("form#unitconverter", 'org.meeuw.math.demo.UnitConverter');
        this.input = this.form.querySelector("#unitconverter_value");
        this.examples = this.form.querySelector("#unitconverter_value-examples");
        this.system = this.form.querySelector("#unitconverter_system");
        this.context = this.form.querySelector("#unitconverter_context");
        this.preferred = this.form.querySelector("#unitconverter_preferred");
        this.numerals = this.form.querySelector("#unitconverter_numerals");
        this.notation = this.form.querySelector("#unitconverter_notation");
        this.uncertainty = this.form.querySelector("#unitconverter_uncertainty");
        this.digits = this.form.querySelector("#unitconverter_digits");
        this.descriptionElement = this.form.querySelector("#unitconverter_description");
        this.linksElement = this.form.querySelector("#unitconverter_links");
        this.baseUnitsElement = this.form.querySelector("details.baseunits");
        this.unitsElement = this.form.querySelector("details.units");
        this.constantsElement = this.form.querySelector("details.constants");
        // the preferred system for which the known units are currently shown
        this.unitsShownFor = null;
        this.descriptions = {};
        this.links = {};
        this.ownNumerals = {};
        this.numeralsLinks = {};
        this.baseUnits = {};
        this.settingsElement = this.form.querySelector("details.settings");
        // whether the options of preferred are complete
        this.preferredFilled = false;
        BaseClass.rememberOpen(this.settingsElement, SETTINGS_KEY + '.open');
        BaseClass.rememberOpen(this.baseUnitsElement, 'mihxil.unitconverter.baseunits.open');
        BaseClass.rememberOpen(this.unitsElement, 'mihxil.unitconverter.units.open');
        BaseClass.rememberOpen(this.constantsElement, 'mihxil.unitconverter.constants.open');
        this.triesElement = this.form.querySelector("details.tries");
        BaseClass.rememberOpen(this.triesElement, 'mihxil.unitconverter.tries.open');
        this.drawSomeone();
        this.setupTabs();
        this.filled = false;
        // whether the system is chosen, from the URL or at random, see loadFromUrl
        this.loaded = false;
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
            this.showLinks();
            this.system.addEventListener('change', () => {
                this.showDescription();
                this.showBaseUnits();
                this.handleSubmit();
            });
            for (const setting of [this.context, this.preferred, this.numerals, this.notation, this.uncertainty, this.digits]) {
                setting.addEventListener('change', () => {
                    this.saveSettings();
                    this.showLinks();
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
            // with all systems, a click on a system shows only that one
            this.output.addEventListener('click', (e) => {
                const system = e.target.closest("[data-system]")?.dataset.system;
                if (system && this.system.value !== system) {
                    this.system.value = system;
                    this.system.dispatchEvent(new Event('change'));
                }
            });
            // an example that is converted to the system that makes it interesting
            this.triesElement.addEventListener('click', (e) => {
                const button = e.target.closest("button[data-value]");
                if (button) {
                    if (button.dataset.someone) {
                        // every click is someone else
                        this.drawSomeone();
                    }
                    this.input.value = button.dataset.value;
                    this.highlightExample();
                    this.system.value = button.dataset.system;
                    this.system.dispatchEvent(new Event('change'));
                }
            });
            this.constantsElement.addEventListener('click', (e) => {
                const button = e.target.closest("button[data-value]");
                if (button) {
                    this.input.value = button.dataset.value;
                    this.highlightExample();
                    this.handleSubmit();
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
     * Calls a java method that returns JSON. That is one call, in stead of one for every element of an array, or every field of an object.
     */
    static async json(call) {
        return JSON.parse(await (await call).toString());
    }

    /**
     * Fills the examples, and the options of the selects.
     */
    async fill(Class) {
        for (const example of await UnitConverter.json(Class.examplesJson())) {
            const option = new Option(`${example.symbol}: ${example.name}`, example.value);
            option.title = example.value; // only the description is shown
            this.examples.appendChild(option);
            const row = this.constantsElement.querySelector("tbody").insertRow();
            row.dataset.value = example.value;
            const button = document.createElement("button");
            button.type = "button";
            button.textContent = example.symbol;
            button.dataset.value = example.value;
            row.insertCell().append(button);
            row.insertCell().textContent = example.name;
            row.insertCell().textContent = example.value;
            row.insertCell().append(...BaseClass.anchors(example.links));
        }
        for (const system of await UnitConverter.json(Class.systemsJson())) {
            this.descriptions[system.name] = system.description;
            this.links[system.name] = system.links;
            this.ownNumerals[system.name] = system.numerals;
            this.baseUnits[system.name] = system.baseUnits;
            this.system.add(new Option(system.name, system.name));
        }
        for (const context of await UnitConverter.json(Class.contextsJson())) {
            this.context.add(new Option(`${context.name}: ${context.description}`, context.name));
        }
        for (const numerals of await UnitConverter.json(Class.numeralsJson())) {
            this.numeralsLinks[numerals.name] = numerals.links;
            this.numerals.add(new Option(numerals.example ? `${numerals.name}: ${numerals.example}` : `${numerals.name} (${numerals.description})`, numerals.name));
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
        const preferable = await BaseClass.exclusively(() => UnitConverter.json(Class.preferableSystemsJson()));
        const current = this.preferred.value;
        this.preferred.length = 1; // none
        for (const {system, symbols} of preferable) {
            const option = new Option(`${system}: ${symbols.slice(0, 3).join(", ")}${symbols.length > 3 ? ", …" : ""}`, system);
            option.title = symbols.join(", ");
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
        } else {
            // 'all systems' is noisy, so a specific one to begin with
            const systems = [...this.system.options].map(o => o.value).filter(name => name !== ALL);
            this.system.value = systems[Math.floor(Math.random() * systems.length)];
        }
        this.loaded = true;
        this.showDescription();
        this.showBaseUnits();
        await this.handleSubmit();
    }

    /**
     * Only what differs from the default is added. Other parameters and the hash are left alone.
     */
    updateUrl() {
        // before that, the system is only the first option, not chosen yet
        if (!this.loaded) {
            return;
        }
        const url = new URL(location.href);
        const values = {
            system: this.system.value,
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
                this.output.replaceChildren();
            }
        } catch (e) {
            error = e.getMessage ? await e.getMessage() : e.message;
            console.log("Could not convert", this.input.value, error);
        }
        this.input.classList.toggle('invalid', error !== null);
        this.output.classList.toggle('outdated', error !== null && this.typing);
        if (error !== null && !this.typing) {
            const message = document.createElement("p");
            message.className = "error";
            message.textContent = error;
            this.output.replaceChildren(message);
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
                this.digits.value = settings.digits ?? "6";
                if (this.digits.selectedIndex < 0) { // stored value doesn't exist any more
                    this.digits.value = "6";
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
            localStorage.setItem(SETTINGS_KEY, JSON.stringify({preferred: this.preferred.value, context: this.context.value, numerals: this.numerals.value, notation: this.notation.value, uncertainty: this.uncertainty.value, digits: this.digits.value}));
        } catch (e) {
            console.log("Could not save unit converter settings", e);
        }
    }

    /**
     * Highlights the example (a physical constant) that is the current value, if there is one, so its name can be seen.
     */
    /**
     * Draws a new random person for the examples about 'someone', see {@link SOMEONE}.
     */
    drawSomeone() {
        for (const button of this.triesElement.querySelectorAll("button[data-someone]")) {
            button.dataset.value = SOMEONE[button.dataset.someone]();
            button.nextElementSibling.textContent = `${button.dataset.value} → ${button.dataset.system}`;
        }
    }

    highlightExample() {
        const value = this.input.value.trim();
        for (const option of this.examples.querySelectorAll("option")) {
            option.classList.toggle("current", option.value === value);
        }
        for (const row of this.constantsElement.querySelectorAll("tbody tr")) {
            row.classList.toggle("current", row.dataset.value === value);
        }
        // a unit is chosen as '1 <symbol>', see chooseUnit
        for (const row of this.form.querySelectorAll("details:is(.units, .baseunits) tbody tr")) {
            row.classList.toggle("current", [...row.querySelectorAll("button[data-unit]")].some(button => `1 ${button.dataset.unit}` === value));
        }
        for (const item of this.triesElement.querySelectorAll("li")) {
            item.classList.toggle("current", item.querySelector("button[data-value]")?.dataset.value === value);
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
        for (const {system, symbols, name, dimensions: dimension, ambiguous, links} of await UnitConverter.json(Class.unitsJson(preferred))) {
            if (!bodies.has(system)) {
                const body = document.createElement("tbody");
                const header = document.createElement("th");
                header.colSpan = 4;
                header.textContent = system;
                body.insertRow().appendChild(header);
                bodies.set(system, body);
            }
            const row = bodies.get(system).insertRow();
            row.classList.toggle("ambiguous", ambiguous);
            const cell = row.insertCell();
            for (const symbol of symbols) {
                const button = document.createElement("button");
                button.type = "button";
                button.textContent = symbol;
                button.dataset.unit = symbol;
                button.dataset.system = ambiguous ? system : "";
                if (ambiguous) {
                    button.title = `Normally, '${symbol}' is read as a unit of another system. Click to read it as this one: that sets '${system}' as preferred system.`;
                }
                cell.append(button, " ");
            }
            row.insertCell().textContent = name;
            row.insertCell().textContent = dimension;
            row.insertCell().append(...BaseClass.anchors(links));
        }
        const table = this.unitsElement.querySelector("table");
        table.querySelectorAll("tbody").forEach(body => body.remove());
        table.append(...bodies.values());
        this.highlightExample();
        this.unitsShownFor = preferred;
    }

    showDescription() {
        this.descriptionElement.textContent = this.descriptions[this.system.value] || "";
        this.showLinks();
    }

    /**
     * Shows where to read more about the chosen system, and about the numerals that are used.
     */
    showLinks() {
        let numerals = this.numerals.value;
        if (numerals === "own") {
            numerals = this.ownNumerals[this.system.value];
        }
        const links = new Map();
        for (const link of [...(this.links[this.system.value] || []), ...(this.numeralsLinks[numerals] || [])]) {
            links.set(link.url, link);
        }
        this.linksElement.replaceChildren();
        this.linksElement.hidden = links.size === 0;
        if (links.size > 0) {
            this.linksElement.append("More: ", ...BaseClass.anchors([...links.values()]));
        }
    }

    /**
     * Shows symbol, name and dimension of the base units of the chosen system, or nothing if no single system is chosen.
     * Units that are not of the system itself, but are used for lack of one, are grayed.
     */
    /**
     * The details below the result are shown as tabs: one row of them, with the open one below it.
     * They stay details, so that what happens when they are opened stays the same.
     */
    setupTabs() {
        this.tabs = this.form.querySelector(".more .tabs");
        this.tabDetails = [...this.form.querySelectorAll(".more > details")];
        for (const details of this.tabDetails) {
            const tab = document.createElement("button");
            tab.type = "button";
            tab.setAttribute("role", "tab");
            tab.addEventListener('click', () => {
                details.open = !details.open;
            });
            details.addEventListener('toggle', () => {
                if (details.open) { // also where 'name' on details is not supported
                    this.tabDetails.filter(other => other !== details).forEach(other => other.open = false);
                }
                this.updateTabs();
            });
            this.tabs.appendChild(tab);
        }
        this.updateTabs();
    }

    updateTabs() {
        this.tabDetails.forEach((details, i) => {
            const tab = this.tabs.children[i];
            tab.textContent = details.querySelector("summary").textContent;
            tab.title = tab.textContent; // the label may be cut off on small screens
            tab.hidden = details.hidden;
            tab.setAttribute("aria-selected", String(details.open && !details.hidden));
        });
    }

    showBaseUnits() {
        const units = this.baseUnits[this.system.value] || [];
        this.baseUnitsElement.querySelector("tbody").replaceChildren(...units.map(({symbol, name, dimension, own, links}) => {
            const row = document.createElement("tr");
            row.classList.toggle("filler", !own);
            const button = document.createElement("button");
            button.type = "button";
            button.textContent = symbol;
            button.dataset.unit = symbol;
            row.insertCell().append(button);
            row.insertCell().textContent = name;
            row.insertCell().textContent = dimension;
            row.insertCell().append(...BaseClass.anchors(links));
            return row;
        }));
        this.highlightExample();
        this.baseUnitsElement.querySelector("p.filler").hidden = units.every(unit => unit.own);
        this.baseUnitsElement.hidden = units.length === 0;
        // makes clear that they belong to the chosen system
        this.baseUnitsElement.querySelector("summary").textContent = `base units of ${this.system.value}`;
        this.updateTabs();
    }

// tag::unitconverter[]
    async onSubmit(UnitConverter) {
        const rows = JSON.parse(await (await UnitConverter.tableJson(this.input.value, this.system.value, this.context.value, this.preferred.value,
            this.numerals.value, this.notation.value, this.uncertainty.value, parseInt(this.digits.value))).toString());
        this.output.replaceChildren(this.table(rows));
    }

    /**
     * One row per system. The numbers are aligned on their decimal point, so they can be compared.
     */
    table(rows) {
        const table = document.createElement("table");
        table.className = "result";
        const clickable = rows.length > 1;
        const anyNumerals = rows.some(row => row.inNumerals);
        for (const {system, value, units, inNumerals, error} of rows) {
            const row = table.insertRow();
            if (system) {
                const name = document.createElement("th");
                name.textContent = system;
                if (clickable) {
                    name.dataset.system = system;
                    name.title = `Show only ${system}`;
                }
                row.appendChild(name);
            }
            if (error) {
                const cell = row.insertCell();
                cell.colSpan = anyNumerals ? 4 : 3;
                cell.className = "error";
                cell.textContent = error;
                continue;
            }
            const point = value.indexOf(".");
            row.insertCell().textContent = point < 0 ? value : value.substring(0, point);
            row.insertCell().textContent = point < 0 ? "" : value.substring(point);
            row.insertCell().textContent = units;
            if (anyNumerals) {
                row.insertCell().textContent = inNumerals ? `≈ ${inNumerals}` : "";
            }
            const [integer, fraction, unit, numerals] = row.querySelectorAll("td");
            integer.className = "integer";
            fraction.className = "fraction";
            unit.className = "units";
            if (numerals) {
                numerals.className = "numerals";
            }
        }
        return table;
    }
//end::unitconverter[]
}

document.addEventListener("DOMContentLoaded", function() {
    new UnitConverter().setup();
});
