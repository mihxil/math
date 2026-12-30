/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { API, BaseClass, NATIVES } from './base.js';

let instant;

NATIVES['Java_org_meeuw_math_demo_Solver_callBack'] = async function(lib, self, considered, tried, total, expression) {
    if (considered % 10000n === 0n || (considered < 10000n && considered % 1000n === 0n) || (considered < 1000n && considered % 100n === 0n)) {
        instant.button.textContent = `executing.. ${considered}/${total} (${tried})`;
    //console.log(considered, tried, total, expression);
    }
    return considered;
};

NATIVES['Java_org_meeuw_math_demo_Solver_cancelled'] = async function(lib, self) {
    return instant.cancelled;
};


// if the page is served by the demo server, it checks the input instead, and SolverClass#solveOnServer solves
BaseClass.service('org.meeuw.math.demo.Solver', 'solver', {
    outcomeError: {path: 'outcomeError', parameters: ['outcome', 'input']},
    inputError: {path: 'inputError', parameters: ['outcome', 'input']}
});

export class SolverClass extends BaseClass {

    constructor() {
        super("#solver", 'org.meeuw.math.demo.Solver');
        this.outcome = this.form.querySelector("#solver_outcome");
        this.input = this.form.querySelector("#solver_input");
        this.formulas = this.form.querySelector("#solver_formulas tbody");
        instant = this;

        // model is used by BaseClass#setupValidation. The methods of Solver it calls are the same in java and on the server.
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

        // a bookmarked case is solved at once, if the link points to the solver
        this.solveFromUrl = this.urlParameters({solver_outcome: this.outcome, solver_input: this.input})
            && this.input.value.trim() !== '';


    }


    async activate() {
        await super.activate();
        if (this.solveFromUrl && this.isTarget()) {
            this.solveFromUrl = false;
            await this.handleSubmit();
        }
    }

    async onSubmit(Solver) {
        this.formulas.replaceChildren();
        if (API) {
            await this.solveOnServer();
        } else {
            await this.solveInBrowser(Solver);
        }
    }

// tag::solver[]
    async solveInBrowser(Solver) {
        const field = await Solver.algebraicStructureFor(this.outcome.value, this.input.value);
        this.output.value += "using: " + await field.toString();
        const solver = await new Solver(field);
        console.log(solver, this.outcome.value, this.input.value);
        const solverResult = await solver.solve(
            this.outcome.value, this.input.value
        );
        //console.log("solverResult", await (await solverResult.list()).toString());
        // using iterator, because I can't figure out java lambda's here.
        try {
            const stream = await solverResult.iterator();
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
        const matches = await (await solverResult.matches()).get();
        this.output.value += `\nFound: ${matches}`;
        const tries = await (await solverResult.tries()).get();
        this.output.value += `\nTried: ${tries}`;
        if (this.cancelled) {
            this.output.value += `\nAnd cancelled`;
        }
    }
//end::solver[]

// tag::events[]
    /**
     * The server sends what it finds, and how far it is, as server-sent events. Closing them stops it.
     */
    async solveOnServer() {
        const query = new URLSearchParams({outcome: this.outcome.value, input: this.input.value});
        const events = new EventSource(`${API}/solver/solve?${query}`);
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
                events.addEventListener('failure', e => reject(SolverClass.error(e.data)));
                // also when the server closes the connection, but then it was done already
                events.onerror = () => reject(SolverClass.error('The connection with the server failed'));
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
     * solver made of it.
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
    new SolverClass().setup();
});
