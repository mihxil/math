/* DO NOT EDIT. Copied from ../mihxil-demo/js/resources/ */
import { BaseClass } from './base.js';

// tag::shapes[]
/**
 * The shapes demo: draws a figure in the plane or a solid in space as SVG, with org.meeuw.math.demo.Shapes.
 */
export class ShapesClass extends BaseClass {

    constructor() {
        super("#shapes", 'org.meeuw.math.demo.Shapes');
        this.type = this.form.querySelector("#shapes_type");
        this.svg = this.form.querySelector("#shapes_svg");
        this.types = new Map();
        this.type.addEventListener('change', () => {
            this.showParameters();
            this.draw();
        });
        // drawing again on every change, once java is ready
        for (const input of this.form.querySelectorAll('input:not(#shapes_fill), select:not(#shapes_type)')) {
            input.addEventListener('change', () => this.draw());
        }
        // but another color needs no drawing: it is only set on the group of the solid, and its faces inherit it
        this.form.querySelector('#shapes_fill').addEventListener('input', () => this.color());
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
            const selected = this.type.value;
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
        // a circle is its own circumscribed circle, and only a regular polygon has an inscribed one here
        this.form.querySelector('.shapes_circumscribed_circle').hidden = type.name === 'CIRCLE';
        this.form.querySelector('.shapes_inscribed').hidden = type.name !== 'REGULAR_POLYGON';
    }

    /**
     * Gives the drawn solid the chosen color.
     */
    color() {
        const color = this.form.querySelector('#shapes_fill').value;
        for (const solid of this.svg.querySelectorAll('g[fill]')) {
            solid.setAttribute('fill', color);
        }
    }

    /**
     * The drawn svg, if it is of a turning solid, which can be dragged.
     */
    turnable() {
        const svg = this.svg.querySelector('svg.turnable');
        return svg && this.period > 0 ? svg : null;
    }

    startDragging(event) {
        const svg = this.turnable();
        if (!svg) {
            return;
        }
        this.drag = {x: event.clientX, time: svg.getCurrentTime(), paused: svg.animationsPaused(), moved: false};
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
     * After dragging it turns on as before, if it did. A click without dragging stops it, or lets it turn again.
     */
    stopDragging(event) {
        const svg = this.turnable();
        if (!svg || !this.drag) {
            return;
        }
        if (this.drag.moved ? !this.drag.paused : this.drag.paused) {
            svg.unpauseAnimations();
        }
        this.drag = null;
    }

    async draw() {
        if (this.ready && !this.running) {
            await this.handleSubmit();
        }
    }

    async onSubmit(Shapes) {
        const value = id => this.form.querySelector('#' + id).value;
        const checked = id => String(this.form.querySelector('#' + id).checked);
        const flat = this.types.get(value('shapes_type'))?.dimensions === 2;
        const period = flat ? 0 : Number(value('shapes_period'));
        const svg = await BaseClass.exclusively(async () => flat ?
            await Shapes.figure(
                value('shapes_type'), value('shapes_height'), value('shapes_sides'),
                value('shapes_angle'),
                checked('shapes_circumscribed_circle'), checked('shapes_circumscribed_rectangle'), checked('shapes_inscribed_circle')) :
            await Shapes.svg(
                value('shapes_type'), value('shapes_height'), value('shapes_sides'),
                value('shapes_angle'), value('shapes_hidden'),
                this.form.querySelector('#shapes_filled').checked ? value('shapes_fill') : '',
                value('shapes_period')));
        this.svg.innerHTML = svg;
        // scale it to the width of the page
        const element = this.svg.querySelector('svg');
        element.setAttribute('viewBox', `0 0 ${element.getAttribute('width')} ${element.getAttribute('height')}`);
        element.removeAttribute('width');
        element.removeAttribute('height');
        this.period = period;
        this.drag = null;
        element.classList.toggle('turnable', period > 0);
    }
}
// end::shapes[]

document.addEventListener("DOMContentLoaded", function() {
    new ShapesClass().setup();
});
