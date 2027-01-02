/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

// if the page is served by the demo server, it evaluates instead: the JAX-RS annotations of Notebook
BaseClass.service('org.meeuw.math.demo.Notebook', 'notebook', {
    evaluate: {path: 'evaluate', parameters: ['input', 'field']},
    tips: {path: 'tips', parameters: []},
    examples: {path: 'examples', parameters: []},
    load: {path: 'load', parameters: ['text'], post: true},
    save: {path: 'save', parameters: ['cells'], post: true}
});

/**
 * A notebook like that of Mathematica: every input is evaluated, and shown in a cell with what came out.
 */
export class Notebook extends BaseClass {

    constructor() {
        super("form#notebook", 'org.meeuw.math.demo.Notebook');
        this.input = this.form.querySelector("#notebook_input");
        this.field = this.form.querySelector("#notebook_field");
        this.cells = this.form.querySelector("ol.cells");
        this.count = this.form.querySelector("label[for=notebook_input] .count");
        // the inputs, the fields they were evaluated in, and the outputs as formulas and in unicode, of the cells, the
        // first being In[1] and Out[1]
        this.inputs = [];
        this.fields = [];
        this.outputs = [];
        this.texts = [];
        // how far back the arrow keys went in the inputs
        this.back = 0;
        this.input.addEventListener('keydown', event => this.recall(event));
        this.file = this.form.querySelector("#notebook_file");
        this.form.querySelector("#notebook_save").addEventListener('click', () => this.save());
        this.form.querySelector("#notebook_load").addEventListener('click', () => this.file.click());
        this.file.addEventListener('change', () => this.load());
    }

    /**
     * The tips and the examples are not in the page, but come from the same java that the command line uses: see
     * Notebook.TIPS and Notebook.EXAMPLES.
     */
    async setupForm() {
        await super.setupForm();
        if (!this.filled) {
            this.filled = true;
            try {
                this.tips(JSON.parse(await this.Class.tips()));
                this.datalist(JSON.parse(await this.Class.examples()));
            } catch (error) {
                console.log("Could not get the tips and examples", error);
            }
            this.examples();
            this.fieldExamples();
        }
    }

    /**
     * The tips have code between backticks, and examples to try between dollars, possibly with the name of a field
     * before a bar, see Notebook.Tip.
     */
    tips(texts) {
        const list = document.createElement('ul');
        for (const text of texts) {
            const p = document.createElement('p');
            let last = 0;
            for (const match of text.matchAll(/`([^`]+)`|\$(?:([a-z-]+)\|)?([^$]+)\$/g)) {
                p.append(text.substring(last, match.index));
                const code = document.createElement('code');
                if (match[1] === undefined) {
                    code.className = ['try', match[2]].filter(Boolean).join(' ');
                    code.textContent = match[3];
                } else {
                    code.textContent = match[1];
                }
                p.append(code);
                last = match.index + match[0].length;
            }
            p.append(text.substring(last));
            const li = document.createElement('li');
            li.append(p);
            list.append(li);
        }
        document.querySelector('#notebook_tips .content').replaceChildren(list);
    }

    datalist(examples) {
        this.form.querySelector('#notebook_input-examples').replaceChildren(...examples.map(example => {
            const option = document.createElement('option');
            option.value = example.input;
            option.textContent = example.description;
            if (example.field) {
                option.className = example.field;
            }
            return option;
        }));
    }

    /**
     * The field an example is about: the one of the fields other than the real numbers that it is marked with, like
     * 'complex' or 'algebraic'.
     */
    fieldOf(element) {
        return [...this.field.options].map(option => option.value)
            .find(field => field !== 'real' && element.classList.contains(field));
    }

    /**
     * The examples in the list that only make sense with functions like sin or exp (marked 'real') are hidden when
     * algebraic numbers are chosen, and choosing one about another field (marked with its name) chooses that field.
     * A datalist ignores hidden options, so they are taken out of it, and put back.
     */
    fieldExamples() {
        const list = this.form.querySelector('#notebook_input-examples');
        const options = [...list.querySelectorAll('option')];
        const show = () => {
            const algebraic = this.field.value.includes('algebraic');
            list.replaceChildren(...options.filter(option => !(algebraic && option.classList.contains('real'))));
        };
        this.field.addEventListener('change', show);
        this.input.addEventListener('input', () => {
            const chosen = options.find(option => option.value === this.input.value);
            const field = chosen && this.fieldOf(chosen);
            if (field && this.field.value !== field) {
                this.field.value = field;
                show();
            }
        });
        show();
    }

    /**
     * The examples in the tips (marked 'try') are entered when clicked, and, if they are about another field than the
     * real numbers (marked with its name too), that field is chosen.
     */
    examples() {
        for (const example of document.querySelectorAll('#notebook_tips code.try')) {
            example.title = 'click to enter it';
            example.addEventListener('click', () => {
                const field = this.fieldOf(example);
                if (field) {
                    this.field.value = field;
                    this.field.dispatchEvent(new Event('change'));
                }
                this.input.value = example.textContent;
                this.input.focus();
            });
        }
    }

// tag::notebook[]
    async onSubmit(Notebook) {
        const entered = this.input.value.trim();
        if (!entered) {
            return;
        }
        try {
            const result = JSON.parse(await Notebook.evaluate(this.substituted(entered), this.field.value));
            this.add(entered, this.field.value, result);
            this.input.value = '';
            this.input.classList.remove('invalid');
            this.output.value = '';
        } catch (error) {
            await this.error(error);
            this.input.classList.add('invalid');
        }
    }

    /**
     * As in Mathematica, % is the last output, %% the one before, and %n Out[n].
     */
    substituted(text) {
        return text.replace(/%(\d+|%*)/g, (match, after) => {
            const n = /^\d+$/.test(after) ? Number(after) : this.outputs.length - after.length;
            const formula = this.outputs[n - 1];
            if (formula === undefined) {
                throw new Error(`There is no Out[${n}]`);
            }
            if (formula === null) {
                throw new Error(`Out[${n}] is a plot, not an expression`);
            }
            return `(${formula})`;
        });
    }
// end::notebook[]

    add(entered, field, result) {
        this.inputs.push(entered);
        this.fields.push(field);
        // a plot has no formula: it can't be used in another input
        this.outputs.push(result.formula ?? null);
        this.texts.push(result.text);
        this.cell(this.outputs.length, entered, result);
    }

    /**
     * Downloads the notebook as text, as Notebook.save makes it: it can be loaded again, also by the command line.
     */
    async save() {
        if (this.inputs.length === 0) {
            this.output.value = 'There is nothing to save yet';
            return;
        }
        try {
            const Notebook = this.notebook();
            const cells = this.inputs.map((input, i) => [this.fields[i], input, this.texts[i]]
                .map(part => part.replace(/\s+/g, ' ')).join('\t')).join('\n');
            const text = String(await Notebook.save(cells));
            const link = document.createElement('a');
            link.href = URL.createObjectURL(new Blob([text], {type: 'text/plain'}));
            link.download = 'notebook.txt';
            link.click();
            setTimeout(() => URL.revokeObjectURL(link.href), 1000);
        } catch (error) {
            await this.error(error);
        }
    }

    /**
     * Replaces the cells by those of a file that {@link save} made, evaluated again by Notebook.load.
     */
    async load() {
        const file = this.file.files[0];
        if (!file) {
            return;
        }
        this.file.value = '';
        try {
            const Notebook = this.notebook();
            const cells = JSON.parse(await Notebook.load(await file.text()));
            this.inputs = [];
            this.fields = [];
            this.outputs = [];
            this.texts = [];
            this.cells.replaceChildren();
            this.count.textContent = 1;
            for (const cell of cells) {
                this.add(cell.input, cell.field, cell);
            }
            if (cells.length > 0) {
                this.field.value = cells[cells.length - 1].field;
                this.field.dispatchEvent(new Event('change'));
            }
            this.output.value = '';
        } catch (error) {
            await this.error(error);
        }
    }

    /**
     * The java class, or what calls the server instead, once it is loaded.
     */
    notebook() {
        if (!this.ready) {
            throw new Error('The notebook is still loading');
        }
        return this.Class;
    }

    async error(error) {
        console.log(error);
        // a java exception, or, from the server, an Error
        this.output.value = error.getMessage ? await (await error.getMessage()).toString() : error.message;
    }

    cell(n, entered, result) {
        const li = document.createElement('li');
        const input = document.createElement('div');
        input.className = 'in';
        input.innerHTML = `<span class="prompt">In[${n}]:=</span> `;
        const code = document.createElement('code');
        code.textContent = entered;
        input.appendChild(code);

        const output = document.createElement('div');
        output.className = 'out';
        if (result.svg) {
            // made by Plot, which escapes what was entered
            output.classList.add('plot');
            output.innerHTML = `<span class="prompt">Out[${n}]=</span> ${result.svg}`;
            output.title = result.text;
        } else {
            // made by ExpressionFormatter, which escapes what was entered
            output.innerHTML = `<span class="prompt">Out[${n}]=</span> ${result.mathml}`;
            output.title = `${result.text}\nclick to use it: %${n}`;
            output.addEventListener('click', () => {
                this.input.value += `%${n}`;
                this.input.focus();
            });
        }

        li.append(input, output);
        this.cells.appendChild(li);
        this.cells.scrollTop = this.cells.scrollHeight;
        this.count.textContent = n + 1;
        this.back = 0;
    }

    /**
     * The arrow keys go through the inputs before.
     */
    recall(event) {
        if (event.key !== 'ArrowUp' && event.key !== 'ArrowDown') {
            return;
        }
        this.back = Math.max(0, Math.min(this.inputs.length, this.back + (event.key === 'ArrowUp' ? 1 : -1)));
        this.input.value = this.back === 0 ? '' : this.inputs[this.inputs.length - this.back];
        event.preventDefault();
    }

    busyText() {
        return "evaluating";
    }
}

document.addEventListener("DOMContentLoaded", function() {
    new Notebook().setup();
});
