/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';
import { API } from './backend.js';

// if the page is served by the demo server, it calculates instead: the JAX-RS annotations of Calculator
BaseClass.service('org.meeuw.math.demo.Calculator', 'calculator', {
    fieldsJson: {path: 'fields', parameters: []},
    keysJson: {path: 'keys', parameters: ['field']},
    isValidMaximalDuration: {path: 'validMaximalDuration', parameters: ['duration']},
    calculateJson: {path: 'calculate', parameters: ['session', 'field', 'maximalPrecision', 'maximalDuration', 'rationalNotation', 'padicNotation', 'input']}
});

/**
 * In templates for unary operators, the place where the operand goes (Calculator.SLOT)
 */
const SLOT = '□';

/**
 * Things that can be used as an operand without brackets
 */
const SIMPLE_OPERAND = /^(-?\d+(\.\d+)?|[\p{L}][\p{L}\p{N}]*|"[^"]*")$/u;

/**
 * Key in local storage for the settings of the calculator
 */
const SETTINGS_KEY = 'mihxil.calculator.settings';

/**
 * The query parameter in the URL with the selected field, so that it can be bookmarked (the hash is used to navigate between the demos)
 */
const FIELD_PARAMETER = 'field';

/**
 * The combining character to mark repeating digits
 */
const OVERLINE = '\u0305';

/**
 * Runs of characters each followed by an OVERLINE
 */
const OVERLINED_RUN = /((?:[^\u0305]\u0305)+)/u;

/**
 * Shows the text in the element. Overlined characters (with a combining OVERLINE) are shown with a CSS overline (in a span.overline), since the combining
 * characters look bad in many fonts (the line is interrupted, or shifted).
 */
function showWithOverlines(element, text) {
    element.textContent = '';
    for (const part of text.split(OVERLINED_RUN)) {
        if (part === '') {
            continue;
        }
        if (part.includes(OVERLINE)) {
            const span = document.createElement('span');
            span.classList.add('overline');
            span.textContent = part.replaceAll(OVERLINE, '');
            element.appendChild(span);
        } else {
            element.appendChild(document.createTextNode(part));
        }
    }
}

/**
 * When copying text shown by showWithOverlines, the overlines are put back as combining characters (otherwise they would be lost)
 */
function copyWithOverlines(event) {
    const selection = document.getSelection();
    if (!selection || selection.rangeCount === 0 || selection.isCollapsed) {
        return;
    }
    const fragment = selection.getRangeAt(0).cloneContents();
    const spans = fragment.querySelectorAll('span.overline');
    if (spans.length === 0) {
        return;
    }
    spans.forEach(span => span.replaceWith(Array.from(span.textContent).map(c => c + OVERLINE).join('')));
    event.clipboardData.setData('text/plain', fragment.textContent);
    event.preventDefault();
}

/**
 * The value of a number input, or undefined if it is empty or invalid
 */
function numberValue(input, valid) {
    const value = input.value.trim() === '' ? NaN : Number(input.value);
    return valid(value) ? value : undefined;
}

/**
 * The value of a select, or undefined if it is the first option (the default)
 */
function selectValue(select) {
    return select.selectedIndex > 0 ? select.value : undefined;
}

/**
 * The settings of the calculator. Each has an input (or select) in the form (with that name), a function to get the value from it (undefined for the
 * default, may return a promise, and gets the Calculator class), and how to apply it to a Calculator
 */
const SETTINGS = {
    maximalPrecision: {
        value: input => numberValue(input, value => Number.isInteger(value) && value >= 0 && value <= Number(input.max)),
        apply: (calculator, value) => value === undefined ? calculator.withDefaultMaximalPrecision() : calculator.withMaximalPrecision(value)
    },
    maximalDuration: {
        // like '10s', '0.5s', '1m'. Parsed (and checked) in java
        value: async (input, Calculator) => {
            const value = input.value.trim();
            // a boolean, or from the server, its text
            return value !== '' && String(await Calculator.isValidMaximalDuration(value)) === 'true' ? value : undefined;
        },
        apply: (calculator, value) => value === undefined ? calculator.withDefaultMaximalDuration() : calculator.withMaximalDurationText(value)
    },
    rationalNotation: {
        value: selectValue,
        apply: (calculator, value) => value === undefined ? calculator.withDefaultRationalNotation() : calculator.withRationalNotation(value)
    },
    padicNotation: {
        value: selectValue,
        apply: (calculator, value) => value === undefined ? calculator.withDefaultPAdicNotation() : calculator.withPAdicNotation(value)
    }
};

export class CalculatorClass extends BaseClass {

// tag::calculator[]
    constructor() {
        super('#calculator', 'org.meeuw.math.demo.Calculator');
        // the keypad buttons are in the form too, so be explicit about which one submits
        this.button = this.form.querySelector('button[name=submit]');
        this.input = this.form.querySelector('#calculator_toparse');
        this.settingsElement = this.form.querySelector('details.settings');
        this.settings = CalculatorClass.loadSettings();
        BaseClass.rememberOpen(this.settingsElement, SETTINGS_KEY + '.open');
        this.field = this.form.querySelector('#calculator_field');
        this.inputDataList= this.form.querySelector('datalist');
        this.tape = this.form.querySelector('ol.tape');
        this.help = this.form.querySelector('span.help');
        this.keypad = document.querySelector('#calculator_keypad');
        this.information = null;
        this.calculators = {};
        this.listenersSetUp = false;
        // true when the input contains the result of the previous calculation (completely selected)
        this.fresh = false;
        this.previewTimer = null;
        this.previewSequence = 0;
        // for the server, which remembers the previous results of this page (to use them with full precision)
        this.session = Math.random().toString(36).substring(2) + Date.now().toString(36);
    }

    get fieldInformation() {
        return this.information[this.field.value];
    }

    /**
     * One Calculator instance per field (with the current settings applied)
     */
    async calculator() {
        const name = this.field.value;
        if (API) {
            return this.remoteCalculator(name);
        }
        if (!this.calculators[name]) {
            const Calculator = this.Class;
            let calculator = await new Calculator(this.fieldInformation.value);
            for (const [setting, {apply}] of Object.entries(SETTINGS)) {
                if (this.settings[setting] !== undefined) {
                    calculator = await apply(calculator, this.settings[setting]);
                }
            }
            this.calculators[name] = calculator;
        }
        return this.calculators[name];
    }

    /**
     * Like the Calculator of java, as far as it is used, but calculating on the server, with the current settings.
     */
    remoteCalculator(name) {
        return {
            calculate: async input => {
                const settings = this.settings;
                const result = JSON.parse(await this.Class.calculateJson(this.session, name,
                    settings.maximalPrecision, settings.maximalDuration, settings.rationalNotation, settings.padicNotation, input));
                return {
                    error: () => result.error,
                    result: () => result.result,
                    operand: () => result.operand
                };
            }
        };
    }

    /**
     * Settings are remembered in local storage. That may not be available (e.g. in private mode), in which case the defaults are used.
     */
    static loadSettings() {
        try {
            const settings = JSON.parse(localStorage.getItem(SETTINGS_KEY));
            if (settings && typeof settings === 'object') {
                if (typeof settings.maximalDuration === 'number') {
                    // used to be a number of seconds
                    settings.maximalDuration = settings.maximalDuration + 's';
                }
                return settings;
            }
        } catch (e) {
            console.log("Could not load calculator settings", e);
        }
        return {};
    }

    saveSettings() {
        try {
            localStorage.setItem(SETTINGS_KEY, JSON.stringify(this.settings));
        } catch (e) {
            console.log("Could not save calculator settings", e);
        }
    }

    /**
     * Called when the input of a setting changes. An empty (or invalid) value means the default.
     */
    async updateSetting(setting, input) {
        const value = await SETTINGS[setting].value(input, this.Class);
        if (value !== undefined) {
            this.settings[setting] = value;
        } else {
            delete this.settings[setting];
            if (input.tagName !== 'SELECT') {
                input.value = '';
            }
        }
        this.saveSettings();
        // apply to the existing calculators, which remember the previous results (so they can be used with full precision). The server
        // gets them with every calculation
        for (const [name, calculator] of Object.entries(this.calculators)) {
            this.calculators[name] = Promise.resolve(calculator).then(c => SETTINGS[setting].apply(c, this.settings[setting]));
        }
        if (this.input.value.trim() !== '') {
            this.fresh = false;
            this.schedulePreview();
        }
    }

    /**
     * Overlines the selected characters (marking repeating digits). If they are all overlined already, the overline is removed again.
     */
    toggleOverline() {
        const input = this.input;
        const value = input.value;
        const start = input.selectionStart;
        let end = input.selectionEnd;
        if (start === end) {
            // nothing selected (the button should not even be visible then)
            return;
        }
        if (value[end] === OVERLINE) {
            // don't split a character from its overline
            end++;
        }
        const characters = Array.from(value.slice(start, end).replaceAll(OVERLINE, '')).filter(c => c.trim() !== '');
        const selected = value.slice(start, end);
        const allOverlined = characters.length > 0 && selected.replaceAll(/\s/g, '') === characters.map(c => c + OVERLINE).join('');
        const replacement = allOverlined ?
            selected.replaceAll(OVERLINE, '') :
            Array.from(selected.replaceAll(OVERLINE, '')).map(c => c.trim() === '' ? c : c + OVERLINE).join('');
        input.value = value.slice(0, start) + replacement + value.slice(end);
        input.setSelectionRange(start, start + replacement.length);
        this.fresh = false;
        input.focus();
        this.schedulePreview();
    }

    /**
     * A digit typed next to repeating (overlined) digits, on the side where they can continue, is overlined too: after them for rational numbers
     * (0.16̅ → 0.16̅7̅), before them for p-adic numbers (1̅3̅2 → 4̅1̅3̅2). Anything else would be invalid anyway.
     * @return the character, possibly with an OVERLINE
     */
    withOverlineIfRepeating(character) {
        const where = this.fieldInformation?.repeatingDigits;
        if (!where || character.length !== 1) {
            return character;
        }
        // p-adic numbers can have digits above 9 (letters)
        const digit = where === 'leading' ? /^[0-9a-z]$/i : /^[0-9]$/;
        if (!digit.test(character)) {
            return character;
        }
        const value = this.input.value;
        const continues = where === 'trailing' ?
            value[this.input.selectionStart - 1] === OVERLINE :
            value[this.input.selectionEnd + 1] === OVERLINE;
        return continues ? character + OVERLINE : character;
    }

    /**
     * The overline key (if the current field has one) only makes sense if something is selected, so it is only shown then
     */
    updateOverlineKey() {
        const key = this.keypad?.querySelector('button.overline');
        if (key) {
            key.hidden = this.input.selectionStart === this.input.selectionEnd;
        }
    }

    /**
     * Inserts the string at the cursor, replacing the selection (if any)
     */
    insert(string, cursorOffset = string.length) {
        const input = this.input;
        const start = input.selectionStart;
        const end = input.selectionEnd;
        const value = input.value;
        input.value = value.slice(0, start) + string + value.slice(end);
        input.setSelectionRange(start + cursorOffset, start + cursorOffset);
        this.fresh = false;
        input.focus();
        this.schedulePreview();
    }

    /**
     * Inserts a binary operator. If the input contains a previous result, then the calculation continues with that.
     */
    insertBinaryOperator(operator) {
        const input = this.input;
        if (this.fresh) {
            input.setSelectionRange(input.value.length, input.value.length);
        }
        const before = input.value.slice(0, input.selectionStart);
        const padded = (before === '' || before.endsWith(' ') ? '' : ' ') + operator + ' ';
        this.insert(padded);
    }

    /**
     * Applies a unary operator, given as a template like 'sqr(□)', '□!' or '-(□)'. If something is selected (e.g. the previous
     * result), that becomes the operand. Otherwise the template is inserted with the cursor where the operand should go.
     */
    insertUnaryOperator(template) {
        const input = this.input;
        const [before, after] = template.split(SLOT);
        const selected = input.value.slice(input.selectionStart, input.selectionEnd).trim();
        if (selected !== '') {
            const bracketed = template.includes('(' + SLOT + ')');
            const operand = bracketed || SIMPLE_OPERAND.test(selected) ? selected : '(' + selected + ')';
            this.insert(before + operand + after);
        } else {
            // postfix operators (like □!) go after the cursor, others leave the cursor at the operand's place
            this.insert(before + after, before === '' ? after.length : before.length);
        }
    }

    backspace() {
        const input = this.input;
        let start = input.selectionStart;
        const end = input.selectionEnd;
        if (start === end && start > 0) {
            start--;
        }
        input.value = input.value.slice(0, start) + input.value.slice(end);
        input.setSelectionRange(start, start);
        this.fresh = false;
        input.focus();
        this.schedulePreview();
    }

    /**
     * Replaces the complete input (e.g. with an expression from the tape)
     */
    setInput(value) {
        this.input.value = value;
        this.input.setSelectionRange(value.length, value.length);
        this.fresh = false;
        this.input.focus();
        this.schedulePreview();
    }

    clear() {
        this.input.value = '';
        this.clearOutput();
        this.fresh = false;
        this.input.focus();
    }

    clearOutput() {
        this.output.value = '';
        this.output.classList.remove('error', 'preview');
    }

    /**
     * Whether typing '*' should produce '⋅'. Only if this field has no '*' operator of its own (in groups '*' is the group operation)
     */
    remapStar() {
        const operators = this.fieldInformation.binaryOperators;
        return operators.includes('⋅') && !operators.includes('*');
    }

    async setupForm() {
        await super.setupForm();
        if (this.listenersSetUp) {
            // setupForm is called every time the form comes into view
            return;
        }
        this.listenersSetUp = true;
        for (const setting of Object.keys(SETTINGS)) {
            const input = this.form.querySelector(`[name=${setting}]`);
            if (!input) {
                continue;
            }
            if (this.settings[setting] !== undefined) {
                input.value = this.settings[setting];
            }
            input.addEventListener('change', () => this.updateSetting(setting, input));
            input.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') {
                    // don't submit the form, just apply the setting
                    e.preventDefault();
                    this.updateSetting(setting, input);
                }
            });
        }
        this.input.addEventListener('beforeinput', async (e) => {
            this.help.textContent = '';
            if (!e.inputType.startsWith('insert') || !e.data || e.data.length !== 1) {
                // deletions, pastes, etc.
                this.fresh = false;
                return;
            }
            let data = e.data;
            if (data === '=') {
                e.preventDefault();
                await this.handleSubmit();
                return;
            }
            if (data === ';') {
                // shortcut for '*', which can be typed without shift
                data = this.fieldInformation.binaryOperators.includes('*') ? '*' : '⋅';
            } else if (data === '*' && this.remapStar()) {
                data = '⋅';
                this.help.textContent = "(* is ⋅ here)";
            }
            if (this.fresh && this.fieldInformation.binaryOperators.includes(data)) {
                // continue with the previous result
                e.preventDefault();
                this.insertBinaryOperator(data);
                return;
            }
            data = this.withOverlineIfRepeating(data);
            if (data !== e.data) {
                e.preventDefault();
                this.insert(data);
            } else {
                // just typing, which replaces the previous result if that was there
                this.fresh = false;
            }
        });
        this.input.addEventListener('input', () => {
            this.schedulePreview();
        });
        this.input.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                e.preventDefault();
                this.clear();
            }
        });
        this.form.addEventListener('copy', copyWithOverlines);
        // show the overline key only if something is selected
        for (const type of ['select', 'selectionchange', 'input', 'keyup', 'mouseup', 'focus']) {
            this.input.addEventListener(type, () => this.updateOverlineKey());
        }
        document.addEventListener('selectionchange', () => this.updateOverlineKey());
        this.field.addEventListener('change', async () => {
            this.fieldToUrl();
            await this.updateField();
        });
    }

    async onInView(Calculator){
        await super.onInView(Calculator);
        if (this.information === null) {
            // another demo may be loading at the same time
            await BaseClass.exclusively(async () => {
                await this.loadInformation();
                this.updateFieldList();
                await this.updateField();
            });
        }
    }

    /**
     * Called when the field changes. Everything that depends on the field is updated, and previous results are cleared, since
     * they mean nothing in another field
     */
    async updateField() {
        this.updateExamples();
        this.updateHelp();
        this.updateSettings();
        this.tape.innerHTML = '';
        this.input.value = '';
        this.clearOutput();
        this.fresh = false;
        await this.updateKeypad();
    }

    /**
     * Shows only the settings that are relevant for the current field, and no settings at all if there are none
     */
    updateSettings() {
        if (!this.settingsElement) {
            return;
        }
        const relevant = this.fieldInformation.settings || [];
        let anyShown = false;
        for (const setting of this.settingsElement.querySelectorAll('[data-setting]')) {
            const show = relevant.includes(setting.dataset.setting);
            setting.hidden = !show;
            anyShown ||= show;
        }
        this.settingsElement.hidden = !anyShown;
    }

    updateFieldList() {
        for (const [key, value] of Object.entries(this.information)) {
            const option = document.createElement('option');
            option.value = key;
            option.text = value.description;
            this.field.appendChild(option);
        }
        const fromUrl = new URLSearchParams(location.search).get(FIELD_PARAMETER);
        if (fromUrl !== null && Object.hasOwn(this.information, fromUrl)) {
            this.field.value = fromUrl;
        }
    }

    /**
     * Called when switching to this demo, see BaseClass#clearUrl
     */
    updateUrl() {
        // the fields may not be loaded yet
        if (this.field.value) {
            this.fieldToUrl();
        }
    }

    /**
     * Puts the selected field in the URL (replacing the current history entry), so it can be bookmarked
     */
    fieldToUrl() {
        const url = new URL(location.href);
        url.searchParams.set(FIELD_PARAMETER, this.field.value);
        history.replaceState(history.state, '', url);
    }

    /**
     * Load all information about the supported fields. The keys of the keypad are loaded when needed (see loadKeys)
     */
    async loadInformation() {
        this.information = {};
        if (API) {
            for (const field of JSON.parse(await this.Class.fieldsJson())) {
                this.information[field.name] = {
                    ...field,
                    elementsSpans: CalculatorClass.elementsSpans(field.elements),
                    keys: null,
                    // what the server knows it by
                    value: field.name
                };
            }
            return;
        }
        const fi = await (await BaseClass.cj)['org.meeuw.math.demo.Calculator$FieldInformation'];
        const values = await fi.values();

        for (let i = 0; i < values.length; i++) {
            const value = await values[i];
            const elements = await BaseClass.awaitedArray(value.elements());
            this.information[await values[i].name()] = {
                examples: await BaseClass.awaitedArray(value.examples()),
                elements: elements,
                elementsSpans: CalculatorClass.elementsSpans(elements),
                binaryOperators: await BaseClass.awaitedArray(value.binaryOperators()),
                finite: await value.finite(),
                description: await value.description(),
                help: await value.help(),
                links: JSON.parse(await value.linksJson()),
                settings: await BaseClass.awaitedArray(value.settings()),
                repeatingDigits: await value.repeatingDigits(),
                keys: null,
                value: value,
            };
        }
    }

    /**
     * The elements of a structure, each in a span, to show them
     */
    static elementsSpans(elements) {
        if (!elements) {
            return null;
        }
        return elements.map(element => {
            const span = document.createElement('span');
            span.classList.add('element');
            span.textContent = element;
            return span;
        });
    }

    async loadKeys(information) {
        if (information.keys === null && API) {
            information.keys = JSON.parse(await this.Class.keysJson(information.value));
        }
        if (information.keys === null) {
            const keys = await BaseClass.awaitedArray(information.value.keys());
            information.keys = [];
            for (const key of keys) {
                information.keys.push({
                    label: await key.label(),
                    insert: await key.insert(),
                    type: await key.type(),
                    title: await key.title(),
                });
            }
        }
        return information.keys;
    }

    updateExamples() {
        this.inputDataList.innerHTML = '';
        for (const example of this.fieldInformation.examples) {
            const option = document.createElement('option');
            option.value = example;
            this.inputDataList.appendChild(option);
        }
    }

    updateHelp() {
        const fieldInformation =  this.fieldInformation;
        const div = this.field.parentNode.querySelector("div.help");
        div.innerHTML = '';
        let help = fieldInformation.help;
        if (help) {
            div.appendChild(document.createTextNode(help));
        }
        for (const [i, l] of fieldInformation.links.entries()) {
            const link = document.createElement('a');
            link.href = l.url;
            link.target = '_blank';
            link.rel = 'noopener';
            link.textContent = fieldInformation.links.length === 1 ? 'more…' : l.title;
            link.title = l.title;
            div.appendChild(document.createTextNode(i === 0 ? (help ? ' ' : '') : ' · '));
            div.appendChild(link);
        }
        // for infinite structures just a sample, the keypad is for entering them
        const elements = fieldInformation.finite ? fieldInformation.elementsSpans : fieldInformation.elementsSpans?.slice(0, 20);
        if (elements && elements.length > 0) {
            div.appendChild(document.createElement("br"));
            div.appendChild(document.createTextNode("elements: "));
            elements.forEach(element => {
                div.appendChild(element);
            })
            if (!fieldInformation.finite) {
                div.appendChild(document.createTextNode("... infinitely many more"));
            }
        }
    }

    keyButton(label, title, onclick, ...classes) {
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = label;
        if (title) {
            button.title = title;
        }
        button.classList.add(...classes);
        // don't take the focus from the input, so its selection stays
        button.addEventListener('mousedown', e => e.preventDefault());
        button.addEventListener('click', onclick);
        return button;
    }

    /**
     * (Re)builds the on-screen keypad for the current field
     */
    async updateKeypad() {
        if (!this.keypad) {
            return;
        }
        const name = this.field.value;
        const keys = await this.loadKeys(this.fieldInformation);
        if (name !== this.field.value) {
            // field changed again in the meantime
            return;
        }
        const groups = {
            element: this.keypad.querySelector('.elements'),
            binary: this.keypad.querySelector('.binary'),
            unary: this.keypad.querySelector('.unary'),
        };
        Object.values(groups).forEach(g => g.innerHTML = '');
        for (const key of keys) {
            let onclick;
            switch (key.type) {
                case 'binary':
                    onclick = () => this.insertBinaryOperator(key.insert);
                    break;
                case 'unary':
                    onclick = () => this.insertUnaryOperator(key.insert);
                    break;
                case 'overline':
                    onclick = () => this.toggleOverline();
                    break;
                default:
                    onclick = () => this.insert(this.withOverlineIfRepeating(key.insert));
            }
            (groups[key.type] ?? groups.element).appendChild(this.keyButton(key.label, key.title, onclick, 'key', key.type));
        }
        const special = this.keypad.querySelector('.special');
        if (special.childElementCount === 0) {
            special.append(
                this.keyButton('(', 'opening bracket', () => this.insert('(')),
                this.keyButton(')', 'closing bracket', () => this.insert(')')),
                this.keyButton('" "', 'quotes, for an element in its own notation, like "1 + 2i"', () => this.insert('""', 1)),
                this.keyButton('⌫', 'backspace', () => this.backspace()),
                this.keyButton('C', 'clear (Esc)', () => this.clear()),
            );
            special.querySelectorAll('button').forEach(b => b.classList.add('key', 'special'));
        }
        this.updateOverlineKey();
    }

    /**
     * Evaluates while typing (a bit delayed), and shows the result as a preview
     */
    schedulePreview() {
        clearTimeout(this.previewTimer);
        this.previewTimer = setTimeout(() => this.preview(), 400);
    }

    async preview() {
        const expression = this.input.value.trim();
        const sequence = ++this.previewSequence;
        if (this.running || this.fresh || !this.Class || this.Class === "locked") {
            return;
        }
        if (expression === '') {
            this.clearOutput();
            return;
        }
        const result = await (await this.calculator()).calculate(expression);
        if (sequence !== this.previewSequence || this.running || this.input.value.trim() !== expression) {
            // outdated
            return;
        }
        const error = await result.error();
        this.output.classList.remove('error');
        if (error) {
            // probably just not finished typing
            this.output.classList.remove('preview');
            this.output.value = '';
        } else {
            this.output.classList.add('preview');
            showWithOverlines(this.output, '= ' + await result.result());
        }
    }

    addToTape(expression, result, operand) {
        const li = document.createElement('li');
        const expressionSpan = document.createElement('span');
        expressionSpan.classList.add('expression');
        showWithOverlines(expressionSpan, expression);
        expressionSpan.title = 'use this expression again';
        expressionSpan.onclick = () => this.setInput(expression);
        const resultSpan = document.createElement('span');
        resultSpan.classList.add('result');
        showWithOverlines(resultSpan, result);
        resultSpan.title = 'use this result';
        resultSpan.onclick = () => this.setInput(operand);
        li.append(expressionSpan, ' = ', resultSpan);
        this.tape.appendChild(li);
        this.tape.scrollTop = this.tape.scrollHeight;
    }

    async onSubmit() {
        clearTimeout(this.previewTimer);
        this.previewSequence++;
        const expression = this.input.value.trim();
        this.clearOutput();
        if (expression === '') {
            return;
        }
        const result = await (await this.calculator()).calculate(expression);
        const error = await result.error();
        if (error) {
            // leave the input, so it can be corrected
            this.output.classList.add('error');
            this.output.value = error;
            this.input.focus();
            return;
        }
        const value = await result.result();
        const operand = await result.operand();
        showWithOverlines(this.output, value);
        this.addToTape(expression, value, operand);
        // the result becomes the start of the next calculation. It is selected, so typing something new replaces it,
        // and typing an operator continues with it
        this.input.value = operand;
        this.input.focus();
        this.input.select();
        this.fresh = true;
    }
}

//end::calculator[]


document.addEventListener("DOMContentLoaded", function() {
    new CalculatorClass().setup();
});

