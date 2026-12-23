/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

// tag::shapes[]
/**
 * The parameters in the query of the URL, so that a shape can be bookmarked, and the fields they are of. All demos share
 * the query, so they all start with 'shape'.
 */
const PARAMETERS = {
    shape: 'shapes_type',
    shape_height: 'shapes_height',
    shape_sides: 'shapes_sides',
    shape_angle: 'shapes_angle',
    shape_behind: 'shapes_hidden',
    shape_filled: 'shapes_filled',
    shape_fill: 'shapes_fill',
    shape_turn: 'shapes_period',
    shape_paused: 'shapes_paused',
    shape_circle: 'shapes_circumscribed_circle',
    shape_rectangle: 'shapes_circumscribed_rectangle',
    shape_inscribed: 'shapes_inscribed_circle'
};

/**
 * The shapes demo: draws a figure in the plane or a solid in space as SVG, with org.meeuw.math.demo.Shapes.
 */
export class ShapesClass extends BaseClass {

    constructor() {
        super("#shapes", 'org.meeuw.math.demo.Shapes');
        this.type = this.form.querySelector("#shapes_type");
        this.svg = this.form.querySelector("#shapes_svg");
        this.types = new Map();
        // the type of the first option, before the others are added
        this.defaultType = this.type.value;
        this.loadFromUrl();
        this.type.addEventListener('change', () => {
            this.showParameters();
            this.draw();
        });
        // drawing again only makes sense if something changed
        this.form.addEventListener('input', () => this.updateButton());
        this.form.addEventListener('change', () => this.updateButton());
        // a turning solid has no angle of its own, the field shows how far it has turned
        this.form.querySelector('#shapes_period').addEventListener('input', () => this.showParameters());
        this.showAngle();
        // drawing again on every change, once java is ready
        for (const input of this.form.querySelectorAll('input:not(#shapes_fill):not(#shapes_paused), select:not(#shapes_type)')) {
            input.addEventListener('change', () => this.draw());
        }
        // but another color needs no drawing: it is only set on the group of the solid, and its faces inherit it
        this.form.querySelector('#shapes_fill').addEventListener('input', () => this.color());
        this.downloadButton = this.form.querySelector('#shapes_download');
        this.downloadButton.addEventListener('click', () => this.download(false));
        this.snapshotButton = this.form.querySelector('#shapes_snapshot');
        this.snapshotButton.addEventListener('click', () => this.download(true));
        // pausing needs no drawing either
        this.paused = this.form.querySelector('#shapes_paused');
        this.paused.addEventListener('change', () => this.pause());
        // and so does the space bar, like in a video player, unless it is typed in a field
        document.addEventListener('keydown', event => {
            if (event.key !== ' ' || event.repeat || !this.isTarget() || !this.turnable()
                || event.target.closest?.('input, select, textarea, button, [contenteditable]')) {
                return;
            }
            event.preventDefault();
            this.paused.checked = !this.paused.checked;
            this.pause();
        });
        // a turning solid can be turned by dragging it: that moves the clock of its animation
        this.svg.addEventListener('pointerdown', event => this.startDragging(event));
        this.svg.addEventListener('pointermove', event => this.dragging(event));
        this.svg.addEventListener('pointerup', event => this.stopDragging(event));
        this.svg.addEventListener('pointercancel', event => this.stopDragging(event));
    }

    async onInView() {
        await super.onInView();
        if (this.types.size === 0) {
            const types = JSON.parse(await this.Class.types());
            const selected = this.typeFromUrl && types.some(t => t.name === this.typeFromUrl) ? this.typeFromUrl : this.type.value;
            this.type.innerHTML = '';
            let optgroup = null;
            for (const type of types) {
                this.types.set(type.name, type);
                if (optgroup === null || optgroup.label !== type.group) {
                    optgroup = document.createElement('optgroup');
                    optgroup.label = type.group;
                    this.type.appendChild(optgroup);
                }
                const option = document.createElement('option');
                option.value = type.name;
                option.textContent = type.label;
                optgroup.appendChild(option);
            }
            this.type.value = selected;
            this.showParameters();
            // the type of the URL can be drawn now
            await this.draw();
        }
    }

    /**
     * Draws the first solid as soon as java is ready.
     */
    readyToGo() {
        super.readyToGo();
        if (!this.drawn) {
            this.drawn = true;
            // after the activation that calls this is done
            setTimeout(() => this.draw(), 0);
        }
    }

    /**
     * Shows only the parameters that the chosen type uses.
     */
    showParameters() {
        const type = this.types.get(this.type.value);
        if (!type) {
            return;
        }
        this.form.querySelector('.shapes_height').hidden = !type.height;
        this.form.querySelector('.shapes_sides').hidden = !type.sides;
        // where to read more about it
        const links = this.form.querySelector('#shapes_links');
        links.replaceChildren();
        links.hidden = !type.links?.length;
        if (!links.hidden) {
            links.append("More: ", ...BaseClass.anchors(type.links));
        }
        if (type.heightLabel) {
            this.form.querySelector('label[for=shapes_height]').textContent = type.heightLabel;
        }
        const flat = type.dimensions === 2;
        for (const element of this.form.querySelectorAll('.shapes_3d')) {
            element.hidden = flat;
        }
        for (const element of this.form.querySelectorAll('.shapes_2d')) {
            element.hidden = !flat;
        }
        // How far a turning solid is turned depends only on the moment, which is set by pausing and dragging. So the
        // angle only shows how far it is turned. Disabled, it stays out of the URL too.
        this.form.querySelector('#shapes_angle').disabled = this.turning();
        // and only a turning solid can be paused
        this.form.querySelector('#shapes_paused').closest('div').hidden = !this.turning();
        // a circle is its own circumscribed circle, and only a regular polygon has an inscribed one here
        this.form.querySelector('.shapes_circumscribed_circle').hidden = type.name === 'CIRCLE';
        this.form.querySelector('.shapes_inscribed').hidden = type.name !== 'REGULAR_POLYGON';
    }

    /**
     * Keeps showing how far a turning solid has turned, on every frame of the browser. Set to stand still, it stays
     * at that angle.
     */
    showAngle() {
        const angle = this.form.querySelector('#shapes_angle');
        // the solid as it is drawn, the period in the field may have changed already
        const svg = this.turnable();
        if (angle.disabled && svg) {
            const degrees = String(Math.round(svg.getCurrentTime() / this.period * 360) % 360);
            if (angle.value !== degrees) {
                angle.value = degrees;
            }
        }
        requestAnimationFrame(() => this.showAngle());
    }

    /**
     * The values of the fields that the drawing depends on. Not the color, which is set without drawing, and not the
     * angle of a turning solid, which only shows how far it has turned.
     */
    parameters() {
        return JSON.stringify([...this.form.querySelectorAll('input, select')]
            .filter(field => !['shapes_fill', 'shapes_paused'].includes(field.id) && !field.disabled)
            .map(field => field.type === 'checkbox' ? field.checked : field.value));
    }

    /**
     * Greys the draw button if the shown picture is already what the fields say.
     */
    updateButton() {
        if (this.ready && !this.running) {
            this.button.disabled = this.parameters() === this.drawnParameters;
        }
    }

    /**
     * Whether the chosen type is a solid, and it is set to turn.
     */
    turning() {
        return this.types.get(this.type.value)?.dimensions === 3
            && Number(this.form.querySelector('#shapes_period').value) > 0;
    }

    /**
     * Gives the drawn solid the chosen color.
     */
    color() {
        const color = this.form.querySelector('#shapes_fill').value;
        for (const solid of this.svg.querySelectorAll('g[fill]')) {
            solid.setAttribute('fill', color);
        }
        this.updateUrl();
    }

    /**
     * Sets the fields from the query of the URL. The types are not there yet, so the type is chosen when they are.
     */
    loadFromUrl() {
        const params = new URLSearchParams(location.search);
        // the moment in the turn, in seconds, at which it is paused
        this.moment = Number(params.get('shape_moment')) || 0;
        for (const [name, id] of Object.entries(PARAMETERS)) {
            const value = params.get(name);
            if (value === null) {
                continue;
            }
            const field = this.form.querySelector('#' + id);
            if (field === this.type) {
                this.typeFromUrl = value;
            } else if (field.type === 'checkbox') {
                field.checked = value === 'true';
            } else {
                field.value = value;
            }
        }
    }

    /**
     * Puts the fields in the query of the URL, only those that differ from their default. Other parameters and the
     * hash are left alone.
     */
    updateUrl() {
        const url = new URL(location.href);
        for (const [name, id] of Object.entries(PARAMETERS)) {
            const field = this.form.querySelector('#' + id);
            const [value, defaultValue] =
                field === this.type ? [field.value, this.defaultType] :
                field.type === 'checkbox' ? [String(field.checked), String(field.defaultChecked)] :
                field.tagName === 'SELECT' ? [field.value, ([...field.options].find(o => o.defaultSelected) ?? field.options[0]).value] :
                [field.value, field.defaultValue];
            if (value !== defaultValue && !field.disabled) {
                url.searchParams.set(name, value);
            } else {
                url.searchParams.delete(name);
            }
        }
        const svg = this.turnable();
        if (svg && this.paused.checked) {
            url.searchParams.set('shape_moment', svg.getCurrentTime().toFixed(2));
        } else {
            url.searchParams.delete('shape_moment');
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
     * The drawn svg, if it is of a turning solid, which can be dragged.
     */
    turnable() {
        const svg = this.svg.querySelector('svg.turnable');
        return svg && this.period > 0 ? svg : null;
    }

    /**
     * Pauses the turning solid, or lets it turn again, as the checkbox says.
     */
    pause() {
        const svg = this.turnable();
        if (svg) {
            if (this.paused.checked) {
                svg.pauseAnimations();
            } else {
                svg.unpauseAnimations();
            }
        }
        this.updateUrl();
        this.updateSizes();
    }

    startDragging(event) {
        const svg = this.turnable();
        if (!svg) {
            return;
        }
        this.drag = {x: event.clientX, time: svg.getCurrentTime(), moved: false};
        svg.pauseAnimations();
        this.svg.setPointerCapture(event.pointerId);
        event.preventDefault();
    }

    /**
     * Dragging over the whole width of the drawing turns the solid once around.
     */
    dragging(event) {
        const svg = this.turnable();
        if (!svg || !this.drag) {
            return;
        }
        const dx = event.clientX - this.drag.x;
        if (Math.abs(dx) > 3) {
            this.drag.moved = true;
        }
        const time = this.drag.time + dx / svg.getBoundingClientRect().width * this.period;
        svg.setCurrentTime(((time % this.period) + this.period) % this.period);
    }

    /**
     * After dragging it turns on, unless it is paused. A click without dragging pauses it, or lets it turn again.
     */
    stopDragging(event) {
        const svg = this.turnable();
        if (!svg || !this.drag) {
            return;
        }
        if (!this.drag.moved) {
            this.paused.checked = !this.paused.checked;
        }
        this.drag = null;
        this.pause();
    }

    /**
     * Downloads the shown drawing as an SVG file, in its own size. A turning solid starts where it is now. Its source is
     * the address of this page, which leads back to the same drawing.
     * @param snapshot whether to freeze the turning solid at the moment it is paused, so that the file does not move
     */
    download(snapshot) {
        const source = this.source(snapshot);
        if (source === null) {
            return;
        }
        this.updateUrl();
        const link = document.createElement('a');
        link.href = URL.createObjectURL(new Blob([source], {type: 'image/svg+xml'}));
        link.download = this.type.value.toLowerCase().replaceAll('_', '-') + (snapshot ? '-snapshot' : '') + '.svg';
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    }

    /**
     * The text of the file {@link download} would give, or null if nothing is drawn.
     */
    source(snapshot) {
        const shown = this.svg.querySelector('svg');
        if (!shown) {
            return null;
        }
        const svg = shown.cloneNode(true);
        const [, , width, height] = svg.getAttribute('viewBox').split(' ');
        svg.setAttribute('width', width);
        svg.setAttribute('height', height);
        svg.removeAttribute('class');
        svg.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
        const now = this.turnable()?.getCurrentTime() ?? 0;
        if (snapshot) {
            for (const animate of [...svg.querySelectorAll('animate')]) {
                animate.parentNode.setAttribute(animate.getAttribute('attributeName'), this.valueAt(animate, now));
                animate.remove();
            }
        } else if (now > 0) {
            for (const animate of svg.querySelectorAll('animate')) {
                animate.setAttribute('begin', `-${Math.max(now, 0.001).toFixed(3)}s`);
            }
        }
        for (const source of svg.getElementsByTagNameNS('http://purl.org/dc/elements/1.1/', 'source')) {
            source.textContent = location.href;
        }
        const generator = this.generator ? `<!--${this.generator}-->\n` : '';
        return generator + new XMLSerializer().serializeToString(svg);
    }

    /**
     * The value an {@code <animate>} has at the given time: the numbers in its values are interpolated, unless it is discrete.
     */
    valueAt(animate, time) {
        const values = animate.getAttribute('values').split(';');
        const dur = parseFloat(animate.getAttribute('dur'));
        const fraction = (time % dur) / dur;
        const keyTimes = animate.getAttribute('keyTimes')?.split(';').map(Number)
            ?? values.map((v, i) => i / Math.max(values.length - 1, 1));
        let i = 0;
        while (i + 1 < values.length && keyTimes[i + 1] <= fraction) {
            i++;
        }
        if (animate.getAttribute('calcMode') === 'discrete' || i + 1 >= values.length) {
            return values[i];
        }
        const part = (fraction - keyTimes[i]) / (keyTimes[i + 1] - keyTimes[i]);
        const number = /-?\d*\.?\d+(?:[eE][-+]?\d+)?/g;
        const from = values[i].match(number);
        const to = values[i + 1].match(number);
        if (!from || !to || from.length !== to.length || values[i].replace(number, '#') !== values[i + 1].replace(number, '#')) {
            return values[i];
        }
        let n = 0;
        return values[i].replace(number, () => {
            const value = Number(from[n]) + (Number(to[n]) - Number(from[n])) * part;
            n++;
            return String(Math.round(value * 1000) / 1000);
        });
    }

    /**
     * Shows the size of the files in the buttons, and offers the snapshot only for a paused turning solid.
     */
    updateSizes() {
        const label = (button, text, snapshot) => {
            const source = this.source(snapshot);
            button.textContent = source === null ? text
                : `${text} (${(new TextEncoder().encode(source).length / 1000).toFixed(1)} kB)`;
        };
        label(this.downloadButton, 'download svg', false);
        const snapshot = this.turnable() !== null && this.paused.checked;
        this.snapshotButton.hidden = !snapshot;
        if (snapshot) {
            label(this.snapshotButton, 'download snapshot svg', true);
        }
    }

    /**
     * Draws again, once java is ready, and the types are known (they may be in the URL).
     */
    async draw() {
        if (this.ready && !this.running && this.types.size > 0) {
            await this.handleSubmit();
        }
    }

    async handleSubmit() {
        await super.handleSubmit();
        // only now it is no longer running
        this.updateButton();
    }

    busyText() {
        return "generating new SVG..";
    }

    async onSubmit(Shapes) {
        const value = id => this.form.querySelector('#' + id).value;
        const checked = id => String(this.form.querySelector('#' + id).checked);
        const flat = this.types.get(value('shapes_type'))?.dimensions === 2;
        const period = flat ? 0 : Number(value('shapes_period'));
        // the picture there is no longer what the fields say: it stands still, and grey, until the next one is there
        const shown = this.svg.querySelector('svg');
        shown?.pauseAnimations();
        this.svg.classList.add('busy');
        const parameters = this.parameters();
        try {
            await this.show(Shapes, value, checked, flat, period);
            this.drawnParameters = parameters;
        } finally {
            this.svg.classList.remove('busy');
            // still there if that failed
            if (this.svg.querySelector('svg') === shown && !this.paused.checked) {
                shown?.unpauseAnimations();
            }
        }
    }

    /**
     * Draws the shape the fields describe, and shows it.
     */
    async show(Shapes, value, checked, flat, period) {
        const svg = await BaseClass.exclusively(async () => flat ?
            await Shapes.figure(
                value('shapes_type'), value('shapes_height'), value('shapes_sides'),
                value('shapes_angle'),
                checked('shapes_circumscribed_circle'), checked('shapes_circumscribed_rectangle'), checked('shapes_inscribed_circle')) :
            await Shapes.svg(
                value('shapes_type'), value('shapes_height'), value('shapes_sides'),
                this.turning() ? '0' : value('shapes_angle'), value('shapes_hidden'),
                this.form.querySelector('#shapes_filled').checked ? value('shapes_fill') : '',
                value('shapes_period')));
        // a paused solid stays at the same moment when it is drawn again
        const previous = this.turnable();
        if (previous) {
            this.moment = previous.getCurrentTime();
        }
        // as XML, so that the namespaces of the metadata stay
        const parsed = new DOMParser().parseFromString(svg, 'image/svg+xml');
        this.generator = [...parsed.childNodes].find(node => node.nodeType === Node.COMMENT_NODE)?.data;
        this.svg.replaceChildren(document.importNode(parsed.documentElement, true));
        // scale it to the width of the page
        const element = this.svg.querySelector('svg');
        element.setAttribute('viewBox', `0 0 ${element.getAttribute('width')} ${element.getAttribute('height')}`);
        element.removeAttribute('width');
        element.removeAttribute('height');
        this.period = period;
        this.drag = null;
        element.classList.toggle('turnable', period > 0);
        this.downloadButton.disabled = false;
        if (period > 0 && this.paused.checked) {
            element.pauseAnimations();
            element.setCurrentTime(this.moment % period);
        }
        this.updateUrl();
        this.updateSizes();
    }
}
// end::shapes[]

document.addEventListener("DOMContentLoaded", function() {
    new ShapesClass().setup();
});
