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
        this.descriptions = {};
        this.filled = false;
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
            for (const tag of (await (await Class.contexts()).toString()).split("\n")) {
                this.context.add(new Option(tag, tag));
            }
            this.loadSettings();
            this.system.addEventListener('change', () => {
                this.showDescription();
                this.handleSubmit();
            });
            for (const select of [this.context, this.preferred]) {
                select.addEventListener('change', () => {
                    this.saveSettings();
                    this.handleSubmit();
                });
            }
            this.form.addEventListener('exampleFilled', () => this.handleSubmit());
        }
    }

    loadSettings() {
        try {
            const settings = JSON.parse(localStorage.getItem(SETTINGS_KEY));
            if (settings) {
                this.preferred.value = settings.preferred || "";
                this.context.value = settings.context || "";
                this.form.querySelector("details.settings").open = Boolean(settings.preferred || settings.context);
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
