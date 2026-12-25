/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

/**
 * The namespace of the Dublin Core terms in the metadata of the drawings, of which the source is set to this page.
 */
const DC = 'http://purl.org/dc/elements/1.1/';

/**
 * The parameters in the query of the URL, so that a shape can be bookmarked, and the fields they are of. All demos share
 * the query, so they all start with 'shape'.
 */
const PARAMETERS = {
    shape: 'shapes_type',
    shape_height: 'shapes_height',
    shape_ratio: 'shapes_ratio',
    shape_sides: 'shapes_sides',
    shape_seed: 'shapes_seed',
    shape_angle: 'shapes_angle',
    shape_behind: 'shapes_hidden',
    shape_filled: 'shapes_filled',
    shape_fill: 'shapes_fill',
    shape_opaque: 'shapes_opaque',
    shape_turning: 'shapes_turning',
    shape_turn: 'shapes_period',
    shape_turn_around: 'shapes_turn_around',
    shape_paused: 'shapes_paused',
    shape_axis: 'shapes_axis',
    shape_eye: 'shapes_eye',
    shape_light: 'shapes_light',
    shape_light_color: 'shapes_light_color',
    shape_info: 'shapes_info',
    shape_grid: 'shapes_grid',
    shape_background_colored: 'shapes_background_colored',
    shape_background: 'shapes_background',
    shape_lines: 'shapes_lines',
    shape_circle: 'shapes_circumscribed_circle',
    shape_rectangle: 'shapes_circumscribed_rectangle',
    shape_inscribed: 'shapes_inscribed_circle',
    shape_first_vertex: 'shapes_first_vertex',
    shape_touching: 'shapes_touching'
};

// tag::service[]
// if the page is served by the demo server, it draws instead: the JAX-RS annotations of Shapes
BaseClass.service('org.meeuw.math.demo.Shapes', 'shapes', {
    types: {path: 'types', parameters: []},
    figure: {path: 'figure', parameters: ['type', 'height', 'ratio', 'sides', 'seed', 'angle', 'fill', 'opaque', 'period',
        'circumscribedCircle', 'circumscribedRectangle', 'inscribedCircle', 'firstVertex', 'touching', 'info', 'grid', 'turnAround']},
    svg: {path: 'solid', parameters: ['type', 'height', 'sides', 'angle', 'hiddenEdges', 'fill', 'period', 'axis', 'eye', 'light',
        'lightColor', 'info', 'grid', 'circumscribedSphere', 'circumscribedCuboid', 'touching', 'turnAround']}
});
// end::service[]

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
        // a turning shape has no angle of its own, the field shows how far it has turned
        this.form.querySelector('#shapes_period').addEventListener('input', () => this.showParameters());
        this.form.querySelector('#shapes_turning').addEventListener('change', () => this.showParameters());
        this.form.querySelector('#shapes_filled').addEventListener('change', () => this.showParameters());
        this.showAngle();
        // drawing again on every change, once java is ready
        for (const input of this.form.querySelectorAll('input:not(#shapes_fill):not(#shapes_background):not(#shapes_background_colored):not(#shapes_lines):not(#shapes_paused), select:not(#shapes_type)')) {
            input.addEventListener('change', () => this.draw());
        }
        // but another color needs no drawing: it is only set on the group of the solid, and its faces inherit it
        this.form.querySelector('#shapes_fill').addEventListener('input', () => this.color());
        // and neither does another background: it is only a style
        // choosing a color means wanting one
        this.form.querySelector('#shapes_background').addEventListener('input', () => {
            this.form.querySelector('#shapes_background_colored').checked = true;
            this.background(true);
        });
        this.form.querySelector('#shapes_background_colored').addEventListener('change', () => {
            this.background(true);
            this.showParameters();
        });
        this.form.querySelector('#shapes_lines').addEventListener('input', () => this.lines(true));
        this.downloadButton = this.form.querySelector('#shapes_download');
        this.downloadButton.addEventListener('click', () => this.download());
        this.snapshotButton = this.form.querySelector('#shapes_snapshot');
        this.snapshotButton.addEventListener('click', () => this.downloadSnapshot());
        // pausing needs no drawing either
        this.paused = this.form.querySelector('#shapes_paused');
        this.paused.addEventListener('change', () => this.pause());
        // and so does the space bar, like in a video player, unless it is typed in a field
        document.addEventListener('keydown', event => {
            if (event.key !== ' ' || event.repeat || !(this.isTarget() || document.fullscreenElement === this.drawing) || !this.turnable()
                // the full screen button is part of the drawing: after it is clicked it has the focus, and space would click it again
                || event.target.closest?.('input, select, textarea, button:not(#shapes_fullscreen), [contenteditable]')) {
                return;
            }
            event.preventDefault();
            this.paused.checked = !this.paused.checked;
            this.pause();
        });
        // the drawing can be shown on the whole screen, like a video, with the button or with f
        this.drawing = this.form.querySelector('.shapes_drawing');
        this.fullscreenButton = this.form.querySelector('#shapes_fullscreen');
        this.fullscreenButton.hidden = !document.fullscreenEnabled;
        this.fullscreenButton.addEventListener('click', () => this.toggleFullscreen());
        // a button is clicked when space is released, so that is prevented too: space pauses, see above
        this.fullscreenButton.addEventListener('keyup', event => {
            if (event.key === ' ') {
                event.preventDefault();
            }
        });
        document.addEventListener('keydown', event => {
            if (event.key !== 'f' || event.repeat || event.ctrlKey || event.metaKey || event.altKey
                || !document.fullscreenEnabled || !this.svg.querySelector('svg')
                || (!this.isTarget() && document.fullscreenElement !== this.drawing)
                || event.target.closest?.('input, select, textarea, [contenteditable]')) {
                return;
            }
            event.preventDefault();
            this.toggleFullscreen();
        });
        document.addEventListener('fullscreenchange', () => {
            const full = document.fullscreenElement === this.drawing;
            this.fullscreenButton.title = full ? 'exit full screen (f)' : 'full screen (f)';
            this.fullscreenButton.setAttribute('aria-label', full ? 'exit full screen' : 'full screen');
        });
        // a turning shape can be turned by dragging it: that moves the clock of its animation
        this.svg.addEventListener('pointerdown', event => this.startDragging(event));
        this.svg.addEventListener('pointermove', event => this.dragging(event));
        this.svg.addEventListener('pointerup', event => this.stopDragging(event));
        this.svg.addEventListener('pointercancel', event => this.stopDragging(event));
        this.directions();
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
        this.form.querySelector('.shapes_seed').hidden = !type.seed;
        this.form.querySelector('.shapes_ratio').hidden = !type.ratioLabel;
        if (type.ratioLabel) {
            this.form.querySelector('label[for=shapes_ratio]').textContent = type.ratioLabel;
            this.form.querySelector('#shapes_ratio').min = type.ratioMin;
        }
        // of random points, the number of points is chosen, not that of the sides
        this.form.querySelector('label[for=shapes_sides]').textContent = type.seed ? 'Points' : 'Sides';
        // where to read more about it
        const links = this.form.querySelector('#shapes_links');
        links.replaceChildren();
        if (type.links?.length) {
            links.append("More: ", ...BaseClass.anchors(type.links));
        }
        links.hidden = !this.button.hidden || !links.hasChildNodes();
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
        // the color of the fill and of the background only if there is one
        this.form.querySelector('.shapes_fill_color').hidden = !this.form.querySelector('#shapes_filled').checked;
        this.form.querySelector('.shapes_background_color').hidden = !this.form.querySelector('#shapes_background_colored').checked;
        // only what is filled is lit
        this.form.querySelector('.shapes_lit').hidden = flat || !this.form.querySelector('#shapes_filled').checked;
        // How far a turning shape is turned depends only on the moment, which is set by pausing and dragging. So the
        // angle only shows how far it is turned. Disabled, it stays out of the URL too.
        this.form.querySelector('#shapes_angle').disabled = this.turning();
        // and only a turning shape can be paused, and takes time to turn. Disabled, that stays out of the URL.
        const turning = this.form.querySelector('#shapes_turning').checked;
        this.form.querySelector('#shapes_paused').closest('div').hidden = !this.turning();
        this.form.querySelectorAll('.shapes_period').forEach(div => div.hidden = !turning);
        // turning around the origin or the center of gravity is only a choice if they are not the same point
        this.form.querySelector('.shapes_turn_around').hidden = !turning || this.centroidAtOrigin;
        this.form.querySelector('#shapes_period').disabled = !turning;
        this.form.querySelector('#shapes_turn_around').disabled = !turning;
        // a circle is its own circumscribed circle, and only a regular polygon has an inscribed one here
        // a round figure is its own circumscribed circle, and turning it shows nothing
        // so is a sphere its own circumscribed sphere, but turning it does show its meridians move
        this.form.querySelector('.shapes_circumscribed_circle').hidden = type.round || type.name === 'SPHERE';
        for (const fieldset of this.form.querySelectorAll('.shapes_turnable')) {
            fieldset.hidden = type.round;
        }
        this.form.querySelector('.shapes_inscribed').hidden = type.name !== 'REGULAR_POLYGON';
        // only a polygon has vertices
        this.form.querySelector('.shapes_first_vertex').hidden = !type.polygon;
    }

    /**
     * Keeps showing how far a turning shape has turned, on every frame of the browser. Set to stand still, it stays
     * at that angle.
     */
    showAngle() {
        const angle = this.form.querySelector('#shapes_angle');
        // the shape as it is drawn, the period in the field may have changed already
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
     * angle of a turning shape, which only shows how far it has turned.
     */
    parameters() {
        return JSON.stringify([...this.form.querySelectorAll('input, select')]
            .filter(field => !['shapes_fill', 'shapes_background', 'shapes_background_colored', 'shapes_lines', 'shapes_paused'].includes(field.id) && !field.disabled)
            .map(field => field.type === 'checkbox' ? field.checked : field.value));
    }

    /**
     * Hides the draw button if the shown picture is already what the fields say.
     */
    updateButton() {
        if (this.ready && !this.running) {
            const drawn = this.parameters() === this.drawnParameters;
            this.button.disabled = drawn;
            this.showButton(!drawn);
        }
    }

    /**
     * The button is only shown when there is something to draw, or while it is drawn. Otherwise the links to more about
     * the shape are in its place.
     */
    showButton(show) {
        this.button.hidden = !show;
        const links = this.form.querySelector('#shapes_links');
        links.hidden = show || !links.hasChildNodes();
    }

    /**
     * Whether the chosen shape is set to turn.
     */
    turning() {
        const type = this.types.get(this.type.value);
        return type !== undefined && !type.round && Number(this.chosenPeriod()) > 0;
    }

    /**
     * How many seconds it takes to turn around once, as chosen, or 0 if it does not turn.
     */
    /**
     * The point a turning shape turns around, which is put in the middle, or empty if it doesn't turn: then it is placed
     * so that it fills the drawing best.
     */
    turnAround() {
        return this.form.querySelector('#shapes_turning').checked ? this.form.querySelector('#shapes_turn_around').value : '';
    }

    chosenPeriod() {
        return this.form.querySelector('#shapes_turning').checked ? this.form.querySelector('#shapes_period').value : '0';
    }

    /**
     * Gives the drawn solid the chosen color, and its info a darker shade of it.
     */
    color() {
        const color = this.form.querySelector('#shapes_fill').value;
        // not what is not filled
        for (const solid of this.svg.querySelectorAll('g[fill]:not([fill=none]):not(#turning-info)')) {
            solid.setAttribute('fill', color);
        }
        this.contrast();
        this.updateUrl();
        this.prepareSnapshot();
    }

    /**
     * Puts the chosen background behind the drawing, if one is chosen: on the page, in full screen, and on the drawing
     * itself, so that it is also in what is downloaded. Without one, it is transparent: the page shows white then.
     *
     * @param changed whether it was changed, so that the URL and the sizes of the downloads change with it
     */
    background(changed) {
        const color = this.backgroundColor();
        if (color) {
            this.form.style.setProperty('--shapes-background', color);
        } else {
            this.form.style.removeProperty('--shapes-background');
        }
        const svg = this.svg.querySelector('svg');
        if (svg) {
            ShapesClass.setBackground(svg, color);
        }
        this.contrast();
        if (changed) {
            this.updateUrl();
            this.updateSizes();
        }
    }

    /**
     * Gives the lines of the shape the chosen color, like {@link color} the fill: on the drawing itself, so that it is
     * also in what is downloaded.
     *
     * @param changed whether it was changed, so that the URL and the sizes of the downloads change with it
     */
    lines(changed) {
        const svg = this.svg.querySelector('svg');
        if (svg) {
            ShapesClass.setLines(svg, this.form.querySelector('#shapes_lines').value);
        }
        if (changed) {
            this.updateUrl();
            this.updateSizes();
        }
    }

    /**
     * Sets the color of the lines that java draws in the color of the document (black): their stroke, and the stops of
     * the gradients they fade with (not those of the shading, which is black too). Those are marked, so that they are
     * found again for another color.
     */
    static setLines(svg, color) {
        if (!svg.querySelector('[data-line]') && (!color || color.toLowerCase() === '#000000')) {
            return;
        }
        // not what is drawn around or in the shape: that stands out against the background, see setAround
        for (const element of svg.querySelectorAll(':is([stroke="black"], [data-line]):not(stop, .mihxil-circumscribed, .mihxil-inscribed)')) {
            element.setAttribute('data-line', '');
            element.setAttribute('stroke', color);
        }
        for (const stop of svg.querySelectorAll('linearGradient[id^="fade-"] stop')) {
            stop.setAttribute('data-line', '');
            stop.setAttribute('stop-color', color);
        }
    }

    /**
     * Removes the marks of {@link setLines}, which are only needed in the page, not in what is downloaded.
     */
    static unmark(svg) {
        for (const element of svg.querySelectorAll('[data-line], [data-color]')) {
            element.removeAttribute('data-line');
            element.removeAttribute('data-color');
            element.removeAttribute('data-opacity');
        }
    }

    /**
     * The chosen background color, or null for none: transparent.
     */
    backgroundColor() {
        return this.form.querySelector('#shapes_background_colored').checked ? this.form.querySelector('#shapes_background').value : null;
    }

    /**
     * Sets the background of an SVG element, as a style, or none, transparent.
     */
    static setBackground(svg, color) {
        if (!color) {
            svg.style.removeProperty('background-color');
            if (!svg.getAttribute('style')) {
                svg.removeAttribute('style');
            }
        } else {
            svg.style.backgroundColor = color;
        }
    }

    /**
     * Makes the info, and what is drawn around and in the shape, stand out against the background.
     */
    contrast() {
        const svg = this.svg.querySelector('svg');
        if (svg) {
            ShapesClass.setContrast(svg, this.fillColor(), this.backgroundColor());
        }
    }

    /**
     * The fill color, or null if the shape is not filled.
     */
    fillColor() {
        return this.form.querySelector('#shapes_filled').checked ? this.form.querySelector('#shapes_fill').value : null;
    }

    /**
     * Gives the info a color that goes with the fill, and stands out against the background, and so for what is drawn
     * around and in the shape.
     */
    static setContrast(svg, fill, background) {
        const info = ShapesClass.infoColorFor(fill, background);
        for (const text of svg.querySelectorAll('#info, #turning-info')) {
            text.setAttribute('fill', info);
        }
        for (const div of svg.querySelectorAll('.mihxil-info')) {
            div.style.color = info;
        }
        ShapesClass.setAround(svg, background);
    }

    /**
     * Whether a color is dark, by how bright it looks (by the formula of the W3C): then something light stands out
     * against it. Dark is less than half as bright as white, which is our choice. No color, i.e. transparent, is shown
     * on white.
     *
     * @see <a href="https://www.w3.org/TR/AERT/#color-contrast">W3C: Techniques For Accessibility Evaluation And Repair Tools, color contrast</a>
     */
    static dark(color) {
        if (!color) {
            return false;
        }
        const [r, g, b] = [1, 3, 5].map(i => parseInt(color.substring(i, i + 2), 16));
        return 0.299 * r + 0.587 * g + 0.114 * b < 128;
    }

    /**
     * The color of the info: on a light background a darker shade of the fill (or dark gray, like SVGInfo in java), on
     * a dark one a lighter shade (or light gray).
     */
    static infoColorFor(fill, background) {
        if (ShapesClass.dark(background)) {
            return fill ? ShapesClass.lighter(fill) : '#cccccc';
        }
        return fill ? ShapesClass.infoColor(fill) : '#444444';
    }

    /**
     * A lighter shade of a color: 45% of it, the rest white. Our choice, like the darker one of {@link infoColor}.
     */
    static lighter(color) {
        return '#' + [1, 3, 5].map(i => Math.round(255 - (255 - parseInt(color.substring(i, i + 2), 16)) * 0.45).toString(16).padStart(2, '0')).join('');
    }

    /**
     * On a dark background, what is drawn around and in the shape (its circumscribed circle, ...) is lighter and less
     * transparent, so that it can still be seen; on a light one it is as java drew it. That is remembered, for when the
     * background changes again.
     */
    static setAround(svg, background) {
        const dark = ShapesClass.dark(background);
        for (const element of svg.querySelectorAll('.mihxil-circumscribed, .mihxil-inscribed')) {
            // lines are stroked, the dots where the shape touches them filled
            const paint = element.getAttribute('stroke') === 'none' ? 'fill' : 'stroke';
            if (!element.hasAttribute('data-color')) {
                element.setAttribute('data-color', element.getAttribute(paint) ?? '');
                element.setAttribute('data-opacity', element.getAttribute(paint + '-opacity') ?? '');
            }
            const color = element.getAttribute('data-color');
            const opacity = element.getAttribute('data-opacity');
            if (dark) {
                element.setAttribute(paint, color === 'blue' ? '#99bbff' : '#ffffff');
                element.setAttribute(paint + '-opacity', paint === 'fill' ? '0.8' : '0.6');
            } else {
                element.setAttribute(paint, color);
                if (opacity) {
                    element.setAttribute(paint + '-opacity', opacity);
                } else {
                    element.removeAttribute(paint + '-opacity');
                }
            }
        }
    }

    /**
     * The color of the info that goes with a fill color, like SVGInfo.colorFor in java: 45% of it, the rest black.
     */
    static infoColor(fill) {
        return '#' + [1, 3, 5].map(i => Math.round(parseInt(fill.substring(i, i + 2), 16) * 0.45).toString(16).padStart(2, '0')).join('');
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
        // links from before there was a checkbox for it: those that stand still have a period of 0
        if (params.get('shape_turn') === '0') {
            this.form.querySelector('#shapes_turning').checked = false;
            this.form.querySelector('#shapes_period').value = this.form.querySelector('#shapes_period').defaultValue;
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
     * The drawn svg, if it is of a turning shape, which can be dragged.
     */
    turnable() {
        const svg = this.svg.querySelector('svg.turnable');
        return svg && this.period > 0 ? svg : null;
    }

    /**
     * Pauses the turning shape, or lets it turn again, as the checkbox says.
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
        this.drag = {x: event.clientX, y: event.clientY, time: svg.getCurrentTime(), moved: false, direction: this.dragDirection(),
            flat: this.types.get(this.type.value)?.dimensions === 2, angle: this.pointerAngle(svg, event)};
        svg.pauseAnimations();
        this.svg.setPointerCapture(event.pointerId);
        event.preventDefault();
    }

    /**
     * Next to the fields of the axis and the light, how they point. They can be dragged, which fills in the field:
     * where it is dragged to is the direction as seen from the front, and a click without dragging mirrors it to the
     * other side, from the front to the back, or back: as seen from the front, it stays the same.
     */
    directions() {
        for (const indicator of this.form.querySelectorAll('.shapes_direction')) {
            const input = this.form.querySelector('#' + indicator.dataset.for);
            // the sun has the color of the light
            const color = indicator.dataset.kind === 'light' ? this.form.querySelector('#shapes_light_color') : null;
            const show = () => {
                const direction = ShapesClass.direction(input.value);
                if (direction) {
                    indicator.innerHTML = indicator.dataset.kind === 'axis'
                        ? ShapesClass.axisIndicator(input.value) : ShapesClass.lightIndicator(input.value, color.value);
                }
                indicator.classList.toggle('invalid', !direction);
            };
            input.addEventListener('input', show);
            color?.addEventListener('input', show);
            show();
            let drag = null;
            const point = event => {
                const box = indicator.getBoundingClientRect();
                // the svg is 2.6 wide, the direction seen from the front is at most 1 from its middle
                const scale = 2.6 / box.width / (indicator.dataset.kind === 'axis' ? 1 : 0.9);
                let x = (event.clientX - box.left - box.width / 2) * scale;
                let y = (event.clientY - box.top - box.height / 2) * scale;
                const seen = Math.hypot(x, y);
                if (seen > 1) {
                    [x, y] = [x / seen, y / seen];
                }
                const z = drag.back * Math.sqrt(Math.max(0, 1 - x * x - y * y));
                return [x, y, z].map(n => Math.round(n * 100) / 100 || 0).join(', ');
            };
            indicator.addEventListener('pointerdown', event => {
                const direction = ShapesClass.direction(input.value);
                drag = {x: event.clientX, y: event.clientY, moved: false, back: direction && direction[2] < 0 ? -1 : 1, from: input.value};
                indicator.setPointerCapture(event.pointerId);
                event.preventDefault();
            });
            indicator.addEventListener('pointermove', event => {
                if (!drag) {
                    return;
                }
                if (!drag.moved && Math.hypot(event.clientX - drag.x, event.clientY - drag.y) < 3) {
                    return;
                }
                drag.moved = true;
                input.value = point(event);
                input.dispatchEvent(new Event('input', {bubbles: true}));
            });
            const stop = event => {
                if (!drag) {
                    return;
                }
                if (!drag.moved && event.type === 'pointerup') {
                    // to the other side, front to back: only z changes
                    const direction = ShapesClass.direction(input.value);
                    if (direction) {
                        input.value = [direction[0], direction[1], -direction[2]].map(n => Math.round(n * 100) / 100 || 0).join(', ');
                        drag.moved = true;
                    }
                }
                // only if it changed: e.g. mirroring an axis without z leaves it as it is, and needs no drawing again
                if (drag.moved && ShapesClass.sameDirection(input.value, drag.from)) {
                    input.value = drag.from;
                    input.dispatchEvent(new Event('input', {bubbles: true}));
                } else if (drag.moved) {
                    input.dispatchEvent(new Event('input', {bubbles: true}));
                    input.dispatchEvent(new Event('change', {bubbles: true}));
                }
                drag = null;
            };
            indicator.addEventListener('pointerup', stop);
            indicator.addEventListener('pointercancel', stop);
        }
    }

    /**
     * Whether two texts are the same direction, like '1, 2, 0' and '0.45, 0.89, 0', up to how it is rounded in a field.
     */
    static sameDirection(a, b) {
        const [p, q] = [ShapesClass.direction(a), ShapesClass.direction(b)];
        return !!p && !!q && p.every((n, i) => Math.abs(n - q[i]) < 0.01);
    }

    /**
     * A direction, as 'x, y, z', with length 1, or null if it is not one.
     */
    static direction(text) {
        const numbers = text.trim().split(/[\s,;]+/).map(Number);
        const length = Math.hypot(...numbers);
        return numbers.length === 3 && length > 0 && isFinite(length) ? numbers.map(n => n / length) : null;
    }

    /**
     * How the axis points: an arrow as it is seen, shorter the more it points to or away from the viewer, and then
     * with a dot (towards the viewer) or a cross (away) at its end.
     * @param axis the axis, as 'x, y, z' (y points down, z to the viewer)
     */
    static axisIndicator(axis) {
        const [x, y, z] = ShapesClass.direction(axis);
        const seen = Math.hypot(x, y);
        const f = n => n.toFixed(3);
        let drawn = '<circle class="frame" r="1.2"/>';
        const along = Math.abs(z) > 0.7;
        if (seen > 0.05 && !along) {
            // the line, and a head at its end, pointing the same way
            const [ux, uy] = [x / seen, y / seen];
            const [bx, by] = [x - ux * 0.35, y - uy * 0.35];
            drawn += `<line x1="0" y1="0" x2="${f(bx)}" y2="${f(by)}"/>`
                + `<polygon class="head" points="${f(x)},${f(y)} ${f(bx - uy * 0.2)},${f(by + ux * 0.2)} ${f(bx + uy * 0.2)},${f(by - ux * 0.2)}"/>`;
        }
        if (along) {
            // mostly to or from the viewer: a line to where it comes out, or goes in, marked with a dot or a cross
            const [ux, uy] = seen > 0.05 ? [x / seen, y / seen] : [0, 0];
            if (seen > 0.3) {
                drawn += `<line x1="0" y1="0" x2="${f(x - ux * 0.25)}" y2="${f(y - uy * 0.25)}"/>`;
            }
            const [cx, cy] = seen > 0.3 ? [x, y] : [0, 0];
            drawn += `<circle cx="${f(cx)}" cy="${f(cy)}" r="0.25"/>` + (z > 0
                ? `<circle class="head" cx="${f(cx)}" cy="${f(cy)}" r="0.07"/>`
                : `<line x1="${f(cx - 0.16)}" y1="${f(cy - 0.16)}" x2="${f(cx + 0.16)}" y2="${f(cy + 0.16)}"/>`
                + `<line x1="${f(cx - 0.16)}" y1="${f(cy + 0.16)}" x2="${f(cx + 0.16)}" y2="${f(cy - 0.16)}"/>`);
        }
        return `<svg viewBox="-1.3 -1.3 2.6 2.6"><title>It turns around the axis ${axis}`
            + `${z > 0.7 ? ', which points towards you' : z < -0.7 ? ', which points away from you' : ''}. Drag it to turn it, click it to point it to the other side, front or back.</title>${drawn}</svg>`;
    }

    /**
     * Where the light comes from: a sun, where it is seen from the front, around the solid in the middle. Faint if it
     * is behind.
     * @param light the direction the light comes from, as 'x, y, z'
     * @param color the color of the light; a white light is a yellow sun
     */
    static lightIndicator(light, color = '#ffffff') {
        const [x, y, z] = ShapesClass.direction(light);
        const f = n => n.toFixed(3);
        const [cx, cy] = [x * 0.9, y * 0.9];
        let rays = '';
        for (let i = 0; i < 8; i++) {
            const angle = Math.PI * i / 4;
            const [c, s] = [Math.cos(angle), Math.sin(angle)];
            rays += `<line x1="${f(cx + c * 0.3)}" y1="${f(cy + s * 0.3)}" x2="${f(cx + c * 0.42)}" y2="${f(cy + s * 0.42)}"/>`;
        }
        const where = z > 0.3 ? ', in front' : z < -0.3 ? ', from behind' : '';
        return `<svg viewBox="-1.3 -1.3 2.6 2.6"><title>The light comes from ${light}${where}. Drag the sun to move it, click it to move it to the other side.</title>`
            + `<circle class="frame" r="1.2"/><circle class="head" r="0.08"/>`
            + `<g class="sun${z < -0.3 ? ' behind' : ''}"${/^#f{6}$/i.test(color) ? '' : ` style="fill:${color};stroke:rgba(0,0,0,0.4)"`}><circle cx="${f(cx)}" cy="${f(cy)}" r="0.2"/>${rays}</g>`
            + `</svg>`;
    }

    /**
     * Dragging a figure turns it as far as the pointer goes around the middle. Dragging a solid turns it as if it is
     * held at its front: only how far it is dragged in the direction its front moves counts, and dragging that far over
     * the whole width of the drawing turns it once around.
     */
    dragging(event) {
        const svg = this.turnable();
        if (!svg || !this.drag) {
            return;
        }
        const dx = event.clientX - this.drag.x;
        const dy = event.clientY - this.drag.y;
        if (Math.hypot(dx, dy) > 3) {
            this.drag.moved = true;
        }
        let time;
        if (this.drag.flat) {
            // a figure turns around the middle of the drawing, as far as the pointer goes round it
            let turned = this.pointerAngle(svg, event) - this.drag.angle;
            turned -= Math.round(turned / (2 * Math.PI)) * 2 * Math.PI;
            this.drag.angle += turned;
            this.drag.time += turned / (2 * Math.PI) * this.period;
            time = this.drag.time;
        } else {
            const [ux, uy] = this.drag.direction;
            time = this.drag.time + (dx * ux + dy * uy) / svg.getBoundingClientRect().width * this.period;
        }
        svg.setCurrentTime(((time % this.period) + this.period) % this.period);
    }

    /**
     * The angle of the pointer around the middle of the drawing, in radians, increasing clockwise, as the figures turn.
     */
    pointerAngle(svg, event) {
        const box = svg.getBoundingClientRect();
        return Math.atan2(event.clientY - box.top - box.height / 2, event.clientX - box.left - box.width / 2);
    }

    /**
     * The direction, on the screen, in which the front of the solid moves as it turns, of length 1. Turning around the
     * axis a, a point p moves along a × p, and the point in front, nearest to the eye, is (0, 0, 1) (y points down,
     * and z to the eye). If the axis points at the eye, the front doesn't move, but the top, (0, -1, 0), does.
     */
    dragDirection() {
        const [ax, ay, az] = (this.still?.axis || '1, 2, 0').trim().split(/[\s,;]+/).map(Number);
        const length = Math.hypot(ax, ay, az) || 1;
        let [vx, vy] = [ay / length, -ax / length];
        if (Math.hypot(vx, vy) < 0.2) {
            [vx, vy] = [az / length, 0];
        }
        const norm = Math.hypot(vx, vy) || 1;
        return [vx / norm, vy / norm];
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
     * Shows the drawing on the whole screen, or no longer. The SVG scales to it by itself.
     */
    async toggleFullscreen() {
        try {
            if (document.fullscreenElement === this.drawing) {
                await document.exitFullscreen();
            } else {
                await this.drawing.requestFullscreen();
            }
        } catch (e) {
            console.log("Could not change full screen", e);
        }
    }

    /**
     * Downloads the shown drawing as an SVG file, in its own size. A turning shape starts where it is now. Its source is
     * the address of this page, which leads back to the same drawing.
     */
    download() {
        this.updateUrl();
        const source = this.source();
        if (source !== null) {
            this.save(source, this.downloadName());
        }
    }

    /**
     * The name of the file of the shown drawing: after the type, and for a turning shape, that it is animated.
     */
    downloadName() {
        return this.fileName(this.turnable() ? '-animated' : '');
    }

    /**
     * The name of a file of the snapshot, with the angle it has turned to.
     */
    snapshotName(snapshot) {
        return this.fileName('-' + Math.round(Number(JSON.parse(snapshot.key).angle)) + 'deg');
    }

    /**
     * The name of an SVG file of the type, like {@code regular-polygon-animated.svg}.
     */
    fileName(suffix) {
        return this.type.value.toLowerCase().replaceAll('_', '-') + suffix + '.svg';
    }

    /**
     * What a snapshot of a paused turning shape is drawn from: the shape as it was drawn, the angle it has turned to, and
     * the color it has now, as a string. Null if no snapshot is offered.
     */
    snapshotKey() {
        const svg = this.turnable();
        if (!svg || !this.paused.checked || !this.still) {
            return null;
        }
        const angle = ((svg.getCurrentTime() / this.period * 360) % 360).toFixed(2);
        const fill = this.still.filled ? this.form.querySelector('#shapes_fill').value : '';
        return JSON.stringify({...this.still, angle, fill});
    }

    /**
     * Offers the snapshot if the shape is paused, and calculates it in the background, so that its size can be shown,
     * and it can be downloaded at once. That starts a moment after the last change, because while it is dragged, or a
     * color is picked, it changes all the time.
     */
    prepareSnapshot() {
        const key = this.snapshotKey();
        this.snapshotButton.hidden = key === null;
        clearTimeout(this.snapshotTimer);
        if (key === null) {
            this.snapshot = null;
        } else if (this.snapshot?.key !== key) {
            const snapshot = {key, text: null, promise: null};
            this.snapshot = snapshot;
            this.snapshotTimer = setTimeout(() => this.calculateSnapshot(snapshot).catch(() => {}), 300);
        }
        this.labelSnapshot();
    }

    /**
     * Has java draw the snapshot, once: a turning shape as it stands now, as a new, still drawing at the angle it has
     * turned to. That is not the same as the frame that is shown: the browser shows something in between the
     * calculated frames, and a still drawing is calculated more precisely.
     */
    calculateSnapshot(snapshot) {
        snapshot.promise ??= (async () => {
            const {flat, type, height, ratio, sides, seed, hidden, angle, fill, opaque, axis, eye, light, lightColor, info, grid, circle, rectangle, inscribed, firstVertex, touching, turnAround} = JSON.parse(snapshot.key);
            try {
                snapshot.text = await BaseClass.exclusively(async () => flat ?
                    await this.Class.figure(type, height, ratio, sides, seed, angle, fill, opaque, '0', circle, rectangle, inscribed, firstVertex, touching, info, grid, turnAround) :
                    await this.Class.svg(type, height, sides, angle, hidden, fill, '0', axis, eye, light, lightColor, info, grid, circle, rectangle, touching, turnAround));
                return snapshot.text;
            } catch (e) {
                console.log("Could not draw the snapshot", e);
                snapshot.failed = true;
                throw e;
            } finally {
                if (this.snapshot === snapshot) {
                    this.labelSnapshot();
                }
            }
        })();
        return snapshot.promise;
    }

    /**
     * The file of the snapshot, with this page as its source.
     */
    snapshotSource(text) {
        const parsed = new DOMParser().parseFromString(text, 'image/svg+xml');
        for (const source of parsed.getElementsByTagNameNS(DC, 'source')) {
            source.textContent = location.href;
        }
        ShapesClass.setBackground(parsed.documentElement, this.backgroundColor());
        ShapesClass.setLines(parsed.documentElement, this.form.querySelector('#shapes_lines').value);
        ShapesClass.setContrast(parsed.documentElement, this.fillColor(), this.backgroundColor());
        ShapesClass.unmark(parsed.documentElement);
        return new XMLSerializer().serializeToString(parsed);
    }

    /**
     * The snapshot button shows the size of the file once it is calculated, and that it is busy until then.
     */
    labelSnapshot() {
        const snapshot = this.snapshot;
        this.snapshotButton.classList.toggle('busy', !!snapshot && snapshot.text === null && !snapshot.failed);
        this.snapshotButton.textContent = !snapshot ? 'snapshot' : snapshot.text
            ? `${this.snapshotName(snapshot)} (${ShapesClass.kB(this.snapshotSource(snapshot.text))})`
            : this.snapshotName(snapshot);
    }

    /**
     * Downloads the snapshot, as soon as it is calculated.
     */
    async downloadSnapshot() {
        const snapshot = this.snapshot;
        if (!snapshot) {
            return;
        }
        clearTimeout(this.snapshotTimer);
        this.snapshotButton.disabled = true;
        try {
            const text = await this.calculateSnapshot(snapshot);
            this.updateUrl();
            this.save(this.snapshotSource(text), this.snapshotName(snapshot));
        } finally {
            this.snapshotButton.disabled = false;
        }
    }

    /**
     * The size of a text in UTF-8, in kB.
     */
    static kB(text) {
        return (new TextEncoder().encode(text).length / 1000).toFixed(1) + ' kB';
    }

    /**
     * Offers the text as an SVG file with the given name.
     */
    save(text, name) {
        const link = document.createElement('a');
        link.href = URL.createObjectURL(new Blob([text], {type: 'image/svg+xml'}));
        link.download = name;
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    }

    /**
     * The text of the file {@link download} would give, or null if nothing is drawn.
     */
    source() {
        const shown = this.svg.querySelector('svg');
        if (!shown) {
            return null;
        }
        const svg = shown.cloneNode(true);
        ShapesClass.unmark(svg);
        const [, , width, height] = svg.getAttribute('viewBox').split(' ');
        svg.setAttribute('width', width);
        svg.setAttribute('height', height);
        svg.removeAttribute('class');
        svg.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
        const now = this.turnable()?.getCurrentTime() ?? 0;
        if (now > 0) {
            for (const animate of svg.querySelectorAll('animate')) {
                animate.setAttribute('begin', `-${Math.max(now, 0.001).toFixed(3)}s`);
            }
        }
        for (const source of svg.getElementsByTagNameNS(DC, 'source')) {
            source.textContent = location.href;
        }
        const generator = this.generator ? `<!--${this.generator}-->\n` : '';
        return generator + new XMLSerializer().serializeToString(svg);
    }

    /**
     * Shows the size of the file in the download button, and offers the snapshot only for a paused turning shape.
     */
    updateSizes() {
        const source = this.source();
        this.downloadButton.textContent = source === null ? 'svg' : `${this.downloadName()} (${ShapesClass.kB(source)})`;
        this.prepareSnapshot();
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
        if (!this.running) {
            this.showButton(true);
        }
        await super.handleSubmit();
        // only now it is no longer running
        this.updateButton();
    }

    busyText() {
        return "generating SVG";
    }

    async onSubmit(Shapes) {
        const value = id => this.form.querySelector('#' + id).value;
        const checked = id => String(this.form.querySelector('#' + id).checked);
        const flat = this.types.get(value('shapes_type'))?.dimensions === 2;
        // a round figure is not turned, so it is not animated either
        const period = this.turning() ? Number(this.chosenPeriod()) : 0;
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
        // tag::draw[]
        const svg = await BaseClass.exclusively(async () => flat ?
            await Shapes.figure(
                value('shapes_type'), value('shapes_height'), value('shapes_ratio'), value('shapes_sides'), value('shapes_seed'),
                this.turning() ? '0' : value('shapes_angle'),
                this.form.querySelector('#shapes_filled').checked ? value('shapes_fill') : '', checked('shapes_opaque'),
                this.chosenPeriod(),
                checked('shapes_circumscribed_circle'), checked('shapes_circumscribed_rectangle'), checked('shapes_inscribed_circle'),
                checked('shapes_first_vertex'), checked('shapes_touching'), checked('shapes_info'), checked('shapes_grid'), this.turnAround()) :
            await Shapes.svg(
                value('shapes_type'), value('shapes_height'), value('shapes_sides'),
                this.turning() ? '0' : value('shapes_angle'), value('shapes_hidden'),
                this.form.querySelector('#shapes_filled').checked ? value('shapes_fill') : '',
                this.chosenPeriod(), value('shapes_axis'), value('shapes_eye'), value('shapes_light'), value('shapes_light_color'), checked('shapes_info'), checked('shapes_grid'),
                checked('shapes_circumscribed_circle'), checked('shapes_circumscribed_rectangle'), checked('shapes_touching'), this.turnAround()));
        // end::draw[]
        // what is needed to draw it again, standing still, for a snapshot
        this.still = flat ? {
            flat: true, type: value('shapes_type'), height: value('shapes_height'), ratio: value('shapes_ratio'), sides: value('shapes_sides'), seed: value('shapes_seed'),
            filled: this.form.querySelector('#shapes_filled').checked, opaque: checked('shapes_opaque'),
            circle: checked('shapes_circumscribed_circle'), rectangle: checked('shapes_circumscribed_rectangle'),
            inscribed: checked('shapes_inscribed_circle'), firstVertex: checked('shapes_first_vertex'), touching: checked('shapes_touching'), info: checked('shapes_info'), grid: checked('shapes_grid'),
            turnAround: this.turnAround()
        } : {
            type: value('shapes_type'), height: value('shapes_height'), sides: value('shapes_sides'),
            hidden: value('shapes_hidden'), filled: this.form.querySelector('#shapes_filled').checked,
            axis: value('shapes_axis'), eye: value('shapes_eye'), light: value('shapes_light'),
            lightColor: value('shapes_light_color'), info: checked('shapes_info'), grid: checked('shapes_grid'),
            circle: checked('shapes_circumscribed_circle'), rectangle: checked('shapes_circumscribed_rectangle'), touching: checked('shapes_touching'),
            turnAround: this.turnAround()
        };
        // a paused shape stays at the same moment when it is drawn again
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
        this.centroidAtOrigin = element.dataset.centroidAtOrigin === 'true';
        this.form.querySelector('.shapes_turn_around').hidden = !this.form.querySelector('#shapes_turning').checked || this.centroidAtOrigin;
        element.setAttribute('viewBox', `0 0 ${element.getAttribute('width')} ${element.getAttribute('height')}`);
        element.removeAttribute('width');
        element.removeAttribute('height');
        this.background(false);
        this.lines(false);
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

document.addEventListener("DOMContentLoaded", function() {
    new ShapesClass().setup();
});
