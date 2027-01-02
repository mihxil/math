/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { API, BaseClass, NATIVES } from './base.js';

let instant;

NATIVES['Java_org_meeuw_math_demo_ExpressionFinder_callBack'] = async function(lib, self, considered, tried, total, expression) {
    if (considered % 10000n === 0n || (considered < 10000n && considered % 1000n === 0n) || (considered < 1000n && considered % 100n === 0n)) {
        instant.button.textContent = `executing.. ${considered}/${total} (${tried})`;
    //console.log(considered, tried, total, expression);
    }
    return considered;
};

NATIVES['Java_org_meeuw_math_demo_ExpressionFinder_cancelled'] = async function(lib, self) {
    return instant.cancelled;
};


// if the page is served by the demo server, it checks the input instead, and ExpressionFinderClass#findOnServer finds
BaseClass.service('org.meeuw.math.demo.ExpressionFinder', 'expressionfinder', {
    outcomeError: {path: 'outcomeError', parameters: ['outcome', 'input']},
    inputError: {path: 'inputError', parameters: ['outcome', 'input']}
});

export class ExpressionFinderClass extends BaseClass {

    constructor() {
        super("form#expressionfinder", 'org.meeuw.math.demo.ExpressionFinder');
        this.outcome = this.form.querySelector("#expressionfinder_outcome");
        this.input = this.form.querySelector("#expressionfinder_input");
        this.formulas = this.form.querySelector("#expressionfinder_formulas tbody");
        instant = this;

        // model is used by BaseClass#setupValidation. The methods of ExpressionFinder it calls are the same in java and on the server.
        this.model = {
            self: this,
            // this is the 'data-parser' attribute of the 'outcome' input
            parseOutcome: async function (string) {
                await this.self.setupForm();
                const error = await this.self.Class.outcomeError(string, this.self.input.value);
                this.self.readyToGo();
                return error ? error : null;
            },
            // this is the 'data-parser' attribute of the 'input' input
            parseInput: async function (string) {
                await this.self.setupForm();
                const error = await this.self.Class.inputError(this.self.outcome.value, string);
                this.self.readyToGo();
                return error ? error : null;
            }
        };
        this.outcome['model'] = this.model;
        this.input['model'] = this.model;

        // the results are of what was entered before
        for (const input of [this.outcome, this.input]) {
            input.addEventListener('input', () => {
                if (!this.running) {
                    this.output.value = '';
                    this.formulas.replaceChildren();
                }
            });
        }

        // a bookmarked case is found at once, if the link points to the expression finder
        this.findFromUrl = this.urlParameters({expressionfinder_outcome: this.outcome, expressionfinder_input: this.input})
            && this.input.value.trim() !== '';


    }


    async activate() {
        await super.activate();
        if (this.findFromUrl && this.isTarget()) {
            this.findFromUrl = false;
            await this.handleSubmit();
        }
    }

    async onSubmit(ExpressionFinder) {
        this.formulas.replaceChildren();
        if (API) {
            await this.findOnServer();
        } else {
            await this.findInBrowser(ExpressionFinder);
        }
    }

// tag::expressionfinder[]
    async findInBrowser(ExpressionFinder) {
        const field = await ExpressionFinder.algebraicStructureFor(this.outcome.value, this.input.value);
        this.output.value += "using: " + await field.toString();
        const finder = await new ExpressionFinder(field);
        console.log(finder, this.outcome.value, this.input.value);
        const result = await finder.find(
            this.outcome.value, this.input.value
        );
        //console.log("result", await (await result.list()).toString());
        // using iterator, because I can't figure out java lambda's here.
        try {
            const stream = await result.iterator();
            while(await stream.hasNext() && ! this.cancelled) {
                const match = await stream.next();
                this.output.value += "\n" + await match.text();
                this.output.scrollTop = this.output.scrollHeight;
                this.addFormula(await match.mathml());
            }
        } catch (e) {
            if (! this.cancelled) {
                throw e;
            }
        }
        const matches = await (await result.matches()).get();
        this.output.value += `\nFound: ${matches}`;
        const tries = await (await result.tries()).get();
        this.output.value += `\nTried: ${tries}`;
        if (this.cancelled) {
            this.output.value += `\nAnd cancelled`;
        }
    }
//end::expressionfinder[]

// tag::events[]
    /**
     * The server sends what it finds, and how far it is, as server-sent events. Closing them stops it.
     */
    async findOnServer() {
        const query = new URLSearchParams({outcome: this.outcome.value, input: this.input.value});
        const events = new EventSource(`${API}/expressionfinder/find?${query}`);
        let cancelling;
        try {
            await new Promise((resolve, reject) => {
                events.addEventListener('field', e => this.output.value += `using: ${e.data}`);
                events.addEventListener('progress', e => this.button.textContent = `executing.. ${e.data}`);
                events.addEventListener('match', e => {
                    this.output.value += `\n${e.data}`;
                    this.output.scrollTop = this.output.scrollHeight;
                });
                events.addEventListener('mathml', e => this.addFormula(e.data));
                events.addEventListener('done', e => {
                    const {matches, tries} = JSON.parse(e.data);
                    this.output.value += `\nFound: ${matches}\nTried: ${tries}`;
                    resolve();
                });
                events.addEventListener('failure', e => reject(ExpressionFinderClass.error(e.data)));
                // also when the server closes the connection, but then it was done already
                events.onerror = () => reject(ExpressionFinderClass.error('The connection with the server failed'));
                cancelling = setInterval(() => {
                    if (this.cancelled) {
                        this.output.value += `\nAnd cancelled`;
                        resolve();
                    }
                }, 100);
            });
        } finally {
            clearInterval(cancelling);
            events.close();
        }
    }
// end::events[]

    /**
     * Shows a found expression as a formula, in a row of the table, from the MathML {@code <math>} element that the
     * expression finder made of it.
     */
    addFormula(mathml) {
        const math = new DOMParser().parseFromString(mathml, 'application/xml').documentElement;
        const row = document.createElement('tr');
        const cell = document.createElement('td');
        cell.append(document.importNode(math, true));
        row.append(cell);
        this.formulas.append(row);
    }

    static error(message) {
        const error = new Error(message);
        // shown instead of where it happened in javascript
        error.stack = message;
        return error;
    }
}
document.addEventListener("DOMContentLoaded", function() {
    new ExpressionFinderClass().setup();
});
