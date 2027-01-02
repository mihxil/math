/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

// if the page is served by the demo server, it parses instead: the JAX-RS annotations of DateParser
BaseClass.service('org.meeuw.math.demo.DateParser', 'dateparser', {
    parse: {path: 'parse', parameters: ['input', 'zone']}
});

export class DynamicDate extends BaseClass {

    constructor() {
        super("form#dynamicdate", 'org.meeuw.math.demo.DateParser');
        this.input = this.form.querySelector("#dynamicdate_toparse");
        // it is parsed as soon as the demo is in view
        this.urlParameters({date: this.input});
        this.listening = false;
        this.typingTimer = null;
    }

    async onInView() {
        await super.onInView();
        if (!this.listening) {
            this.listening = true;
            // parsing is cheap, so there is no need for a button
            this.input.addEventListener('input', () => {
                clearTimeout(this.typingTimer);
                this.typingTimer = setTimeout(() => this.convert(), 250);
            });
            await this.convert();
        }
    }

    /**
     * The button only serves to show the progress of loading. Everything is parsed immediately.
     */
    readyToGo() {
        super.readyToGo();
        this.button.style.display = 'none';
    }

    async handleSubmit() {
        await this.convert();
    }

    /**
     * Parses what is currently entered. Calls are queued, and every one uses the value that is current when it runs, so the last change wins.
     */
    async convert() {
        clearTimeout(this.typingTimer);
        await BaseClass.exclusively(async () => {
            if (this.input.value.trim()) {
                await this.onSubmit(this.Class);
            } else {
                this.output.value = '';
                this.input.classList.remove('invalid');
            }
        });
    }

// tag::dynamicdate[]
    async onSubmit(DateParser){
        try {
            // in the time zone of the browser, also if a server parses
            const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
            this.output.value = await DateParser.parse(this.input.value, zone);
            this.input.classList.remove('invalid');
        } catch (error) {
            console.log(error);
            // a java exception, or, from the server, an Error
            this.output.value = error.getMessage ? await (await error.getMessage()).toString() : error.message;
            this.input.classList.add('invalid');
        }
    }
//end::dynamicdate[]
}


document.addEventListener("DOMContentLoaded",  function() {
    new DynamicDate().setup();
});

