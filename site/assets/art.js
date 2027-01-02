// node_modules/.pnpm/@vue+shared@3.5.47/node_modules/@vue/shared/dist/shared.esm-bundler.js
// @__NO_SIDE_EFFECTS__
function e(e) {
	let t = /* @__PURE__ */ Object.create(null);
	for (let n of e.split(",")) t[n] = 1;
	return (e) => e in t;
}
var t = {}, n = [], r = () => {}, i = () => !1, a = (e) => e.charCodeAt(0) === 111 && e.charCodeAt(1) === 110 && (e.charCodeAt(2) > 122 || e.charCodeAt(2) < 97), o = (e) => e.startsWith("onUpdate:"), s = Object.assign, c = (e, t) => {
	let n = e.indexOf(t);
	n > -1 && e.splice(n, 1);
}, l = Object.prototype.hasOwnProperty, u = (e, t) => l.call(e, t), d = Array.isArray, f = (e) => x(e) === "[object Map]", p = (e) => x(e) === "[object Set]", m = (e) => x(e) === "[object Date]", h = (e) => typeof e == "function", g = (e) => typeof e == "string", _ = (e) => typeof e == "symbol", v = (e) => typeof e == "object" && !!e, y = (e) => (v(e) || h(e)) && h(e.then) && h(e.catch), b = Object.prototype.toString, x = (e) => b.call(e), S = (e) => x(e).slice(8, -1), C = (e) => x(e) === "[object Object]", w = (e) => g(e) && e !== "NaN" && e[0] !== "-" && "" + parseInt(e, 10) === e, T = /* @__PURE__ */ e(",key,ref,ref_for,ref_key,onVnodeBeforeMount,onVnodeMounted,onVnodeBeforeUpdate,onVnodeUpdated,onVnodeBeforeUnmount,onVnodeUnmounted"), E = 1e4, D = (e) => {
	let t = /* @__PURE__ */ Object.create(null), n = 0;
	return ((r) => {
		let i = t[r];
		return i === void 0 ? (++n > E && (t = /* @__PURE__ */ Object.create(null), n = 1), t[r] = e(r)) : i;
	});
}, O = /-\w/g, k = /* @__PURE__ */ D((e) => e.replace(O, (e) => e.slice(1).toUpperCase())), A = /\B([A-Z])/g, j = /* @__PURE__ */ D((e) => e.replace(A, "-$1").toLowerCase()), ee = /* @__PURE__ */ D((e) => e.charAt(0).toUpperCase() + e.slice(1)), te = /* @__PURE__ */ D((e) => e ? `on${ee(e)}` : ""), M = (e, t) => !Object.is(e, t), N = (e, ...t) => {
	for (let n = 0; n < e.length; n++) e[n](...t);
}, ne = (e, t, n, r = !1) => {
	Object.defineProperty(e, t, {
		configurable: !0,
		enumerable: !1,
		writable: r,
		value: n
	});
}, re = (e) => {
	let t = parseFloat(e);
	return isNaN(t) ? e : t;
}, ie = (e) => {
	let t = g(e) ? Number(e) : NaN;
	return isNaN(t) ? e : t;
}, ae, oe = () => ae ||= typeof globalThis < "u" ? globalThis : typeof self < "u" ? self : typeof window < "u" ? window : typeof global < "u" ? global : {};
function se(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) {
			let r = e[n], i = g(r) ? de(r) : se(r);
			if (i) for (let e in i) t[e] = i[e];
		}
		return t;
	}
	if (g(e) || v(e)) return e;
}
var ce = /;(?![^(]*\))/g, le = /:([^]+)/, ue = /"(?:[^"\\]|\\[^])*"|'(?:[^'\\]|\\[^])*'|\\[^]|\/\*[^]*?\*\//g;
function de(e) {
	let t = {};
	return e.replace(ue, (e) => e.startsWith("/*") ? "" : e).split(ce).forEach((e) => {
		if (e) {
			let n = e.split(le);
			n.length > 1 && (t[n[0].trim()] = n[1].trim());
		}
	}), t;
}
function P(e) {
	let t = "";
	if (g(e)) t = e;
	else if (d(e)) for (let n = 0; n < e.length; n++) {
		let r = P(e[n]);
		r && (t += r + " ");
	}
	else if (v(e)) for (let n in e) e[n] && (t += n + " ");
	return t.trim();
}
var fe = "itemscope,allowfullscreen,disablepictureinpicture,disableremoteplayback,formnovalidate,ismap,nomodule,novalidate,playsinline,readonly", pe = /* @__PURE__ */ e(fe);
fe + "";
function me(e) {
	return !!e || e === "";
}
function he(e, t, n) {
	if (e.length !== t.length) return !1;
	let r = !0;
	for (let i = 0; r && i < e.length; i++) r = ye(e[i], t[i], n);
	return r;
}
function ge(e, t, n) {
	if (e.size !== t.size) return !1;
	let r = Array.from(t), i = new Uint8Array(r.length);
	for (let t of e) {
		let e = -1;
		for (let a = 0; a < r.length; a++) if (!i[a] && ye(t, r[a], n)) {
			e = a;
			break;
		}
		if (e < 0) return !1;
		i[e] = 1;
	}
	return !0;
}
function _e(e, t, n) {
	let r = f(e), i = f(t);
	if (r || i || (r = p(e), i = p(t), r || i)) return r && i ? ge(e, t, n) : !1;
	if (Object.keys(e).length !== Object.keys(t).length) return !1;
	for (let r in e) {
		let i = u(e, r), a = u(t, r);
		if (i && !a || !i && a || !ye(e[r], t[r], n)) return !1;
	}
	return xe(e) === xe(t);
}
function ve(e, t, n, r) {
	n ||= [/* @__PURE__ */ new Map(), /* @__PURE__ */ new Map()];
	let [i, a] = n;
	if (i.has(e) || a.has(t)) return i.get(e) === t && a.get(t) === e;
	i.set(e, t), a.set(t, e);
	let o = r(e, t, n);
	return i.delete(e), a.delete(t), o;
}
function ye(e, t, n) {
	if (e === t) return !0;
	let r = m(e), i = m(t);
	return r || i ? r && i ? e.getTime() === t.getTime() : !1 : (r = _(e), i = _(t), r || i ? e === t : (r = d(e), i = d(t), r || i ? r && i ? ve(e, t, n, he) : !1 : (r = v(e), i = v(t), r || i ? !r || !i ? !1 : ve(e, t, n, _e) : String(e) === String(t))));
}
function be(e, t) {
	return e.findIndex((e) => ye(e, t));
}
function xe(e) {
	return Object.getPrototypeOf(e) === null && e[Symbol.toPrimitive] == null && typeof e.toString != "function" && typeof e.valueOf != "function" ? x(e) : String(e);
}
var Se = (e) => !!(e && e.__v_isRef === !0), Ce = (e) => g(e) ? e : e == null ? "" : d(e) || v(e) && (e.toString === b || !h(e.toString)) ? Se(e) ? Ce(e.value) : JSON.stringify(e, we, 2) : String(e), we = (e, t) => Se(t) ? we(e, t.value) : f(t) ? { [`Map(${t.size})`]: [...t.entries()].reduce((e, [t, n], r) => (e[Te(t, r) + " =>"] = n, e), {}) } : p(t) ? { [`Set(${t.size})`]: [...t.values()].map((e) => Te(e)) } : _(t) ? Te(t) : v(t) && !d(t) && !C(t) ? String(t) : t, Te = (e, t = "") => _(e) ? `Symbol(${e.description ?? t})` : e, F, Ee = class {
	constructor(e = !1) {
		this.detached = e, this._active = !0, this._on = 0, this.effects = [], this.cleanups = [], this._isPaused = !1, this._warnOnRun = !0, this.__v_skip = !0, !e && F && (F.active ? (this.parent = F, this.index = (F.scopes || (F.scopes = [])).push(this) - 1) : (this._active = !1, this._warnOnRun = !1));
	}
	get active() {
		return this._active;
	}
	pause() {
		if (this._active) {
			this._isPaused = !0;
			let e, t;
			if (this.scopes) {
				let n = this.scopes.slice();
				for (e = 0, t = n.length; e < t; e++) n[e].pause();
			}
			for (e = 0, t = this.effects.length; e < t; e++) this.effects[e].pause();
		}
	}
	resume() {
		if (this._active && this._isPaused) {
			this._isPaused = !1;
			let e, t;
			if (this.scopes) {
				let n = this.scopes.slice();
				for (e = 0, t = n.length; e < t; e++) n[e].resume();
			}
			let n = this.effects.slice();
			for (e = 0, t = n.length; e < t; e++) n[e].resume();
		}
	}
	run(e) {
		if (this._active) {
			let t = F;
			try {
				return F = this, e();
			} finally {
				F = t;
			}
		}
	}
	on() {
		++this._on === 1 && (this.prevScope = F, F = this);
	}
	off() {
		if (this._on > 0 && --this._on === 0) {
			if (F === this) F = this.prevScope;
			else {
				let e = F;
				for (; e;) {
					if (e.prevScope === this) {
						e.prevScope = this.prevScope;
						break;
					}
					e = e.prevScope;
				}
			}
			this.prevScope = void 0;
		}
	}
	stop(e) {
		if (this._active) {
			this._active = !1;
			let t, n;
			for (t = 0, n = this.effects.length; t < n; t++) this.effects[t].stop();
			for (this.effects.length = 0, t = 0, n = this.cleanups.length; t < n; t++) this.cleanups[t]();
			if (this.cleanups.length = 0, this.scopes) {
				let e = this.scopes.slice();
				for (t = 0, n = e.length; t < n; t++) e[t].stop(!0);
				this.scopes.length = 0;
			}
			if (!this.detached && this.parent && !e) {
				let e = this.parent.scopes.pop();
				e && e !== this && (this.parent.scopes[this.index] = e, e.index = this.index);
			}
			this.parent = void 0;
		}
	}
};
function De() {
	return F;
}
function Oe(e, t = !1) {
	F && (F.active ? F.cleanups.push(e) : e());
}
var I, ke = /* @__PURE__ */ new WeakSet(), Ae = class {
	constructor(e) {
		this.fn = e, this.deps = void 0, this.depsTail = void 0, this.flags = 5, this.next = void 0, this.cleanup = void 0, this.scheduler = void 0, F && (F.active ? F.effects.push(this) : this.flags &= -2);
	}
	pause() {
		this.flags |= 64;
	}
	resume() {
		this.flags & 64 && (this.flags &= -65, ke.has(this) && (ke.delete(this), this.trigger()));
	}
	notify() {
		this.flags & 2 && !(this.flags & 32) || this.flags & 8 || Pe(this);
	}
	run() {
		if (!(this.flags & 1)) return this.fn();
		this.flags |= 2, qe(this), Le(this);
		let e = I, t = Ue;
		I = this, Ue = !0;
		try {
			return this.fn();
		} finally {
			Re(this), I = e, Ue = t, this.flags &= -3;
		}
	}
	stop() {
		if (this.flags & 1) {
			for (let e = this.deps; e; e = e.nextDep) Ve(e);
			this.deps = this.depsTail = void 0, qe(this), this.onStop && this.onStop(), this.flags &= -2;
		}
	}
	trigger() {
		this.flags & 64 ? ke.add(this) : this.scheduler ? this.scheduler() : this.runIfDirty();
	}
	runIfDirty() {
		ze(this) && this.run();
	}
	get dirty() {
		return ze(this);
	}
}, je = 0, Me, Ne;
function Pe(e, t = !1) {
	e.flags |= 8, t ? (e.next = Ne, Ne = e) : (e.next = Me, Me = e);
}
function Fe() {
	je++;
}
function Ie() {
	if (--je > 0) return;
	if (Ne) {
		let e = Ne;
		for (Ne = void 0; e;) {
			let t = e.next;
			e.next = void 0, e.flags &= -9, e = t;
		}
	}
	let e;
	for (; Me;) {
		let t = Me;
		for (Me = void 0; t;) {
			let n = t.next;
			if (t.next = void 0, t.flags &= -9, t.flags & 1) try {
				t.trigger();
			} catch (t) {
				e ||= t;
			}
			t = n;
		}
	}
	if (e) throw e;
}
function Le(e) {
	for (let t = e.deps; t; t = t.nextDep) t.version = -1, t.prevActiveLink = t.dep.activeLink, t.dep.activeLink = t;
}
function Re(e) {
	let t, n = e.depsTail, r = n;
	for (; r;) {
		let e = r.prevDep;
		r.version === -1 ? (r === n && (n = e), Ve(r), He(r)) : t = r, r.dep.activeLink = r.prevActiveLink, r.prevActiveLink = void 0, r = e;
	}
	e.deps = t, e.depsTail = n;
}
function ze(e) {
	for (let t = e.deps; t; t = t.nextDep) if (t.dep.version !== t.version || t.dep.computed && (Be(t.dep.computed) || t.dep.version !== t.version)) return !0;
	return !!e._dirty;
}
function Be(e) {
	if (e.flags & 4 && !(e.flags & 16) || (e.flags &= -17, e.globalVersion === Je) || (e.globalVersion = Je, !e.isSSR && e.flags & 128 && (!e.deps && !e._dirty || !ze(e)))) return;
	e.flags |= 2;
	let t = e.dep, n = I, r = Ue;
	I = e, Ue = !0;
	try {
		Le(e);
		let n = e.fn(e._value);
		(t.version === 0 || M(n, e._value)) && (e.flags |= 128, e._value = n, t.version++);
	} catch (e) {
		throw t.version++, e;
	} finally {
		I = n, Ue = r, Re(e), e.flags &= -3;
	}
}
function Ve(e, t = !1) {
	let { dep: n, prevSub: r, nextSub: i } = e;
	if (r && (r.nextSub = i, e.prevSub = void 0), i && (i.prevSub = r, e.nextSub = void 0), n.subs === e && (n.subs = r, !r && n.computed)) {
		n.computed.flags &= -5;
		for (let e = n.computed.deps; e; e = e.nextDep) Ve(e, !0);
	}
	!t && !--n.sc && n.map && n.map.delete(n.key);
}
function He(e) {
	let { prevDep: t, nextDep: n } = e;
	t && (t.nextDep = n, e.prevDep = void 0), n && (n.prevDep = t, e.nextDep = void 0);
}
var Ue = !0, We = [];
function Ge() {
	We.push(Ue), Ue = !1;
}
function Ke() {
	let e = We.pop();
	Ue = e === void 0 || e;
}
function qe(e) {
	let { cleanup: t } = e;
	if (e.cleanup = void 0, t) {
		let e = I;
		I = void 0;
		try {
			t();
		} finally {
			I = e;
		}
	}
}
var Je = 0, Ye = class {
	constructor(e, t) {
		this.sub = e, this.dep = t, this.version = t.version, this.nextDep = this.prevDep = this.nextSub = this.prevSub = this.prevActiveLink = void 0;
	}
}, Xe = class {
	constructor(e) {
		this.computed = e, this.version = 0, this.activeLink = void 0, this.subs = void 0, this.map = void 0, this.key = void 0, this.sc = 0, this.__v_skip = !0;
	}
	track(e) {
		if (!I || !Ue || I === this.computed) return;
		let t = this.activeLink;
		if (t === void 0 || t.sub !== I) t = this.activeLink = new Ye(I, this), I.deps ? (t.prevDep = I.depsTail, I.depsTail.nextDep = t, I.depsTail = t) : I.deps = I.depsTail = t, Ze(t);
		else if (t.version === -1 && (t.version = this.version, t.nextDep)) {
			let e = t.nextDep;
			e.prevDep = t.prevDep, t.prevDep && (t.prevDep.nextDep = e), t.prevDep = I.depsTail, t.nextDep = void 0, I.depsTail.nextDep = t, I.depsTail = t, I.deps === t && (I.deps = e);
		}
		return t;
	}
	trigger(e) {
		this.version++, Je++, this.notify(e);
	}
	notify(e) {
		Fe();
		try {
			for (let e = this.subs; e; e = e.prevSub) e.sub.notify() && e.sub.dep.notify();
		} finally {
			Ie();
		}
	}
};
function Ze(e) {
	if (e.dep.sc++, e.sub.flags & 4) {
		let t = e.dep.computed;
		if (t && !e.dep.subs) {
			t.flags |= 20;
			for (let e = t.deps; e; e = e.nextDep) Ze(e);
		}
		let n = e.dep.subs;
		n !== e && (e.prevSub = n, n && (n.nextSub = e)), e.dep.subs = e;
	}
}
var Qe = /* @__PURE__ */ new WeakMap(), $e = /* @__PURE__ */ Symbol(""), et = /* @__PURE__ */ Symbol(""), tt = /* @__PURE__ */ Symbol("");
function L(e, t, n) {
	if (Ue && I) {
		let t = Qe.get(e);
		t || Qe.set(e, t = /* @__PURE__ */ new Map());
		let r = t.get(n);
		r || (t.set(n, r = new Xe()), r.map = t, r.key = n), r.track();
	}
}
function nt(e, t, n, r, i, a) {
	let o = Qe.get(e);
	if (!o) {
		Je++;
		return;
	}
	let s = (e) => {
		e && e.trigger();
	};
	if (Fe(), t === "clear") o.forEach(s);
	else {
		let i = d(e), a = i && w(n);
		if (i && n === "length") {
			let e = Number(r);
			o.forEach((t, n) => {
				(n === "length" || n === tt || !_(n) && n >= e) && s(t);
			});
		} else switch ((n !== void 0 || o.has(void 0)) && s(o.get(n)), a && s(o.get(tt)), t) {
			case "add":
				i ? a && s(o.get("length")) : (s(o.get($e)), f(e) && s(o.get(et)));
				break;
			case "delete":
				i || (s(o.get($e)), f(e) && s(o.get(et)));
				break;
			case "set": f(e) && s(o.get($e));
		}
	}
	Ie();
}
function rt(e, t) {
	let n = Qe.get(e);
	return n && n.get(t);
}
function it(e) {
	let t = /* @__PURE__ */ R(e);
	return t === e || (L(t, "iterate", tt), /* @__PURE__ */ Gt(e)) ? t : /* @__PURE__ */ Wt(e) ? /* @__PURE__ */ Ut(e) ? t.map((e) => Yt(Jt(e))) : t.map(Yt) : t.map(Jt);
}
function at(e) {
	return L(e = /* @__PURE__ */ R(e), "iterate", tt), e;
}
var ot = (e) => Yt(Jt(e));
function st(e) {
	return /* @__PURE__ */ Wt(e) ? /* @__PURE__ */ Ut(e) ? ot : Yt : Jt;
}
var ct = {
	__proto__: null,
	[Symbol.iterator]() {
		return lt(this, Symbol.iterator, st(this));
	},
	concat(...e) {
		return it(this).concat(...e.map((e) => d(e) ? it(e) : e));
	},
	entries() {
		let e = st(this);
		return lt(this, "entries", (t) => (t[1] = e(t[1]), t));
	},
	every(e, t) {
		return ft(this, "every", e, t, void 0, arguments);
	},
	filter(e, t) {
		return ft(this, "filter", e, t, (e) => e.map(st(this)), arguments);
	},
	find(e, t) {
		return ft(this, "find", e, t, (e) => st(this)(e), arguments);
	},
	findIndex(e, t) {
		return ft(this, "findIndex", e, t, void 0, arguments);
	},
	findLast(e, t) {
		return ft(this, "findLast", e, t, (e) => st(this)(e), arguments);
	},
	findLastIndex(e, t) {
		return ft(this, "findLastIndex", e, t, void 0, arguments);
	},
	forEach(e, t) {
		return ft(this, "forEach", e, t, void 0, arguments);
	},
	includes(...e) {
		return mt(this, "includes", e);
	},
	indexOf(...e) {
		return mt(this, "indexOf", e);
	},
	join(e) {
		return it(this).join(e);
	},
	lastIndexOf(...e) {
		return mt(this, "lastIndexOf", e);
	},
	map(e, t) {
		return ft(this, "map", e, t, void 0, arguments);
	},
	pop() {
		return ht(this, "pop");
	},
	push(...e) {
		return ht(this, "push", e);
	},
	reduce(e, ...t) {
		return pt(this, "reduce", e, t);
	},
	reduceRight(e, ...t) {
		return pt(this, "reduceRight", e, t);
	},
	shift() {
		return ht(this, "shift");
	},
	some(e, t) {
		return ft(this, "some", e, t, void 0, arguments);
	},
	splice(...e) {
		return ht(this, "splice", e);
	},
	toReversed() {
		return it(this).toReversed();
	},
	toSorted(e) {
		return it(this).toSorted(e);
	},
	toSpliced(...e) {
		return it(this).toSpliced(...e);
	},
	unshift(...e) {
		return ht(this, "unshift", e);
	},
	values() {
		return lt(this, "values", st(this));
	}
};
function lt(e, t, n) {
	let r = at(e), i = r[t], a = i.call(r);
	if (r !== e && !/* @__PURE__ */ Gt(e)) {
		if (a[Symbol.toStringTag] === "Array Iterator") {
			let e = Object.create(Object.getPrototypeOf(a));
			return e.next = () => ut(a.next(), n), i !== dt[t] && Object.defineProperties(e, {
				return: { get() {
					let e = a.return;
					return typeof e == "function" ? e.bind(a) : e;
				} },
				throw: { get() {
					let e = a.throw;
					return typeof e == "function" ? e.bind(a) : e;
				} }
			}), e;
		}
		a._next = a.next, a.next = () => ut(a._next(), n);
	}
	return a;
}
function ut(e, t) {
	return e.done || (e.value = t(e.value)), e;
}
var dt = Array.prototype;
function ft(e, t, n, r, i, a) {
	let o = at(e), s = o !== e && !/* @__PURE__ */ Gt(e), c = o[t];
	if (c !== dt[t]) {
		let t = c.apply(e, a);
		return s ? Jt(t) : t;
	}
	let l = n;
	if (o !== e) {
		if (s) {
			let t = st(e);
			l = function(r, i) {
				return n.call(this, t(r), i, e);
			};
		} else n.length > 2 && (l = function(t, r) {
			return n.call(this, t, r, e);
		});
	}
	let u = c.call(o, l, r);
	return s && i ? i(u) : u;
}
function pt(e, t, n, r) {
	let i = at(e), a = i !== e && !/* @__PURE__ */ Gt(e), o = n, s = !1;
	if (i !== e) {
		if (a) {
			let t = st(e);
			s = r.length === 0, o = function(r, i, a) {
				return s && (s = !1, r = t(r)), n.call(this, r, t(i), a, e);
			};
		} else n.length > 3 && (o = function(t, r, i) {
			return n.call(this, t, r, i, e);
		});
	}
	let c = i[t](o, ...r);
	return s ? st(e)(c) : c;
}
function mt(e, t, n) {
	let r = /* @__PURE__ */ R(e);
	L(r, "iterate", tt);
	let i = r[t](...n);
	return (i === -1 || i === !1) && /* @__PURE__ */ Kt(n[0]) ? (n[0] = /* @__PURE__ */ R(n[0]), r[t](...n)) : i;
}
function ht(e, t, n = []) {
	Ge(), Fe();
	let r = (/* @__PURE__ */ R(e))[t].apply(e, n);
	return Ie(), Ke(), r;
}
var gt = /* @__PURE__ */ e("__proto__,__v_isRef,__isVue"), _t = /* @__PURE__ */ new Set(/* @__PURE__ */ Object.getOwnPropertyNames(Symbol).filter((e) => e !== "arguments" && e !== "caller").map((e) => Symbol[e]).filter(_));
function vt(e) {
	_(e) || (e = String(e));
	let t = /* @__PURE__ */ R(this);
	return L(t, "has", e), t.hasOwnProperty(e);
}
var yt = class {
	constructor(e = !1, t = !1) {
		this._isReadonly = e, this._isShallow = t;
	}
	get(e, t, n) {
		if (t === "__v_skip") return e.__v_skip;
		let r = this._isReadonly, i = this._isShallow;
		if (t === "__v_isReactive") return !r;
		if (t === "__v_isReadonly") return r;
		if (t === "__v_isShallow") return i;
		if (t === "__v_raw") return n === (r ? i ? Lt : It : i ? Ft : Pt).get(e) || Object.getPrototypeOf(e) === Object.getPrototypeOf(n) ? e : void 0;
		let a = d(e);
		if (!r) {
			let e;
			if (a && (e = ct[t])) return e;
			if (t === "hasOwnProperty") return vt;
		}
		let o = Reflect.get(e, t, /* @__PURE__ */ z(e) ? e : n);
		if ((_(t) ? _t.has(t) : gt(t)) || (r || L(e, "get", t), i)) return o;
		if (/* @__PURE__ */ z(o)) {
			let e = a && w(t) ? o : o.value;
			return r && v(e) ? /* @__PURE__ */ Vt(e) : e;
		}
		return v(o) ? r ? /* @__PURE__ */ Vt(o) : /* @__PURE__ */ zt(o) : o;
	}
}, bt = class extends yt {
	constructor(e = !1) {
		super(!1, e);
	}
	set(e, t, n, r) {
		let i = e[t], a = d(e) && w(t);
		if (!this._isShallow) {
			let e = /* @__PURE__ */ Wt(i);
			if (!/* @__PURE__ */ Gt(n) && !/* @__PURE__ */ Wt(n) && (i = /* @__PURE__ */ R(i), n = /* @__PURE__ */ R(n)), !a && /* @__PURE__ */ z(i) && !/* @__PURE__ */ z(n)) return e || (i.value = n), !0;
		}
		let o = a ? Number(t) < e.length : u(e, t), s = Reflect.set(e, t, n, /* @__PURE__ */ z(e) ? e : r);
		return e === /* @__PURE__ */ R(r) && s && (o ? M(n, i) && nt(e, "set", t, n, i) : nt(e, "add", t, n)), s;
	}
	deleteProperty(e, t) {
		let n = u(e, t), r = e[t], i = Reflect.deleteProperty(e, t);
		return i && n && nt(e, "delete", t, void 0, r), i;
	}
	has(e, t) {
		let n = Reflect.has(e, t);
		return _(t) && _t.has(t) || L(e, "has", t), n;
	}
	ownKeys(e) {
		return L(e, "iterate", d(e) ? "length" : $e), Reflect.ownKeys(e);
	}
}, xt = class extends yt {
	constructor(e = !1) {
		super(!0, e);
	}
	set(e, t) {
		return !0;
	}
	deleteProperty(e, t) {
		return !0;
	}
}, St = /* @__PURE__ */ new bt(), Ct = /* @__PURE__ */ new xt(), wt = /* @__PURE__ */ new bt(!0), Tt = (e) => e, Et = (e) => Reflect.getPrototypeOf(e);
function Dt(e, t, n) {
	return function(...r) {
		let i = this.__v_raw, a = /* @__PURE__ */ R(i), o = f(a), c = e === "entries" || e === Symbol.iterator && o, l = e === "keys" && o, u = i[e](...r), d = n ? Tt : t ? Yt : Jt;
		return !t && L(a, "iterate", l ? et : $e), s(Object.create(u), { next() {
			let { value: e, done: t } = u.next();
			return t ? {
				value: e,
				done: t
			} : {
				value: c ? [d(e[0]), d(e[1])] : d(e),
				done: t
			};
		} });
	};
}
function Ot(e) {
	return function(...t) {
		return e === "delete" ? !1 : e === "clear" ? void 0 : this;
	};
}
function kt(e, t) {
	let n = {
		get(n) {
			let r = this.__v_raw, i = /* @__PURE__ */ R(r), a = /* @__PURE__ */ R(n);
			e || (M(n, a) && L(i, "get", n), L(i, "get", a));
			let { has: o } = Et(i), s = t ? Tt : e ? Yt : Jt;
			if (o.call(i, n)) return s(r.get(n));
			if (o.call(i, a)) return s(r.get(a));
			r !== i && r.get(n);
		},
		get size() {
			let t = this.__v_raw;
			return !e && L(/* @__PURE__ */ R(t), "iterate", $e), t.size;
		},
		has(t) {
			let n = this.__v_raw, r = /* @__PURE__ */ R(n), i = /* @__PURE__ */ R(t);
			return e || (M(t, i) && L(r, "has", t), L(r, "has", i)), t === i ? n.has(t) : n.has(t) || n.has(i);
		},
		forEach(n, r) {
			let i = this, a = i.__v_raw, o = /* @__PURE__ */ R(a), s = t ? Tt : e ? Yt : Jt;
			return !e && L(o, "iterate", $e), a.forEach((e, t) => n.call(r, s(e), s(t), i));
		}
	};
	return s(n, e ? {
		add: Ot("add"),
		set: Ot("set"),
		delete: Ot("delete"),
		clear: Ot("clear")
	} : {
		add(e) {
			let n = /* @__PURE__ */ R(this), r = Et(n), i = /* @__PURE__ */ R(e), a = !t && !/* @__PURE__ */ Gt(e) && !/* @__PURE__ */ Wt(e) ? i : e;
			return r.has.call(n, a) || M(e, a) && r.has.call(n, e) || M(i, a) && r.has.call(n, i) || (n.add(a), nt(n, "add", a, a)), this;
		},
		set(e, n) {
			t || /* @__PURE__ */ Gt(n) || /* @__PURE__ */ Wt(n) || (n = /* @__PURE__ */ R(n));
			let r = /* @__PURE__ */ R(this), { has: i, get: a } = Et(r), o = i.call(r, e);
			o ||= (e = /* @__PURE__ */ R(e), i.call(r, e));
			let s = a.call(r, e);
			return r.set(e, n), o ? M(n, s) && nt(r, "set", e, n, s) : nt(r, "add", e, n), this;
		},
		delete(e) {
			let t = /* @__PURE__ */ R(this), { has: n, get: r } = Et(t), i = n.call(t, e);
			i ||= (e = /* @__PURE__ */ R(e), n.call(t, e));
			let a = r ? r.call(t, e) : void 0, o = t.delete(e);
			return i && nt(t, "delete", e, void 0, a), o;
		},
		clear() {
			let e = /* @__PURE__ */ R(this), t = e.size !== 0, n = e.clear();
			return t && nt(e, "clear", void 0, void 0, void 0), n;
		}
	}), [
		"keys",
		"values",
		"entries",
		Symbol.iterator
	].forEach((r) => {
		n[r] = Dt(r, e, t);
	}), n;
}
function At(e, t) {
	let n = kt(e, t);
	return (r, i, a) => i === "__v_isReactive" ? !e : i === "__v_isReadonly" ? e : i === "__v_isShallow" ? t : i === "__v_raw" ? r : Reflect.get(u(n, i) && i in r ? n : r, i, a);
}
var jt = { get: /* @__PURE__ */ At(!1, !1) }, Mt = { get: /* @__PURE__ */ At(!1, !0) }, Nt = { get: /* @__PURE__ */ At(!0, !1) }, Pt = /* @__PURE__ */ new WeakMap(), Ft = /* @__PURE__ */ new WeakMap(), It = /* @__PURE__ */ new WeakMap(), Lt = /* @__PURE__ */ new WeakMap();
function Rt(e) {
	switch (e) {
		case "Object":
		case "Array": return 1;
		case "Map":
		case "Set":
		case "WeakMap":
		case "WeakSet": return 2;
		default: return 0;
	}
}
// @__NO_SIDE_EFFECTS__
function zt(e) {
	return /* @__PURE__ */ Wt(e) ? e : Ht(e, !1, St, jt, Pt);
}
// @__NO_SIDE_EFFECTS__
function Bt(e) {
	return Ht(e, !1, wt, Mt, Ft);
}
// @__NO_SIDE_EFFECTS__
function Vt(e) {
	return Ht(e, !0, Ct, Nt, It);
}
function Ht(e, t, n, r, i) {
	if (!v(e) || e.__v_raw && !(t && e.__v_isReactive) || e.__v_skip || !Object.isExtensible(e)) return e;
	let a = i.get(e);
	if (a) return a;
	let o = Rt(S(e));
	if (o === 0) return e;
	let s = new Proxy(e, o === 2 ? r : n);
	return i.set(e, s), s;
}
// @__NO_SIDE_EFFECTS__
function Ut(e) {
	return /* @__PURE__ */ Wt(e) ? /* @__PURE__ */ Ut(e.__v_raw) : !!(e && e.__v_isReactive);
}
// @__NO_SIDE_EFFECTS__
function Wt(e) {
	return !!(e && e.__v_isReadonly);
}
// @__NO_SIDE_EFFECTS__
function Gt(e) {
	return !!(e && e.__v_isShallow);
}
// @__NO_SIDE_EFFECTS__
function Kt(e) {
	return e ? !!e.__v_raw : !1;
}
// @__NO_SIDE_EFFECTS__
function R(e) {
	let t = e && e.__v_raw;
	return t ? /* @__PURE__ */ R(t) : e;
}
function qt(e) {
	return !u(e, "__v_skip") && Object.isExtensible(e) && ne(e, "__v_skip", !0), e;
}
var Jt = (e) => v(e) ? /* @__PURE__ */ zt(e) : e, Yt = (e) => v(e) ? /* @__PURE__ */ Vt(e) : e;
// @__NO_SIDE_EFFECTS__
function z(e) {
	return e ? e.__v_isRef === !0 : !1;
}
// @__NO_SIDE_EFFECTS__
function B(e) {
	return Zt(e, !1);
}
// @__NO_SIDE_EFFECTS__
function Xt(e) {
	return Zt(e, !0);
}
function Zt(e, t) {
	return /* @__PURE__ */ z(e) ? e : new Qt(e, t);
}
var Qt = class {
	constructor(e, t) {
		this.dep = new Xe(), this.__v_isRef = !0, this.__v_isShallow = !1, this._rawValue = t ? e : /* @__PURE__ */ R(e), this._value = t ? e : Jt(e), this.__v_isShallow = t;
	}
	get value() {
		return this.dep.track(), this._value;
	}
	set value(e) {
		let t = this._rawValue, n = this.__v_isShallow || /* @__PURE__ */ Gt(e) || /* @__PURE__ */ Wt(e);
		e = n ? e : /* @__PURE__ */ R(e), M(e, t) && (this._rawValue = e, this._value = n ? e : Jt(e), this.dep.trigger());
	}
};
function V(e) {
	return /* @__PURE__ */ z(e) ? e.value : e;
}
function $t(e) {
	return h(e) ? e() : V(e);
}
var en = {
	get: (e, t, n) => t === "__v_raw" ? e : V(Reflect.get(e, t, n)),
	set: (e, t, n, r) => {
		let i = e[t];
		return /* @__PURE__ */ z(i) && !/* @__PURE__ */ z(n) ? (i.value = n, !0) : Reflect.set(e, t, n, r);
	}
};
function tn(e) {
	return /* @__PURE__ */ Ut(e) ? e : new Proxy(e, en);
}
// @__NO_SIDE_EFFECTS__
function nn(e) {
	let t = d(e) ? Array(e.length) : {};
	for (let n in e) t[n] = sn(e, n);
	return t;
}
var rn = class {
	constructor(e, t, n) {
		this._object = e, this._defaultValue = n, this.__v_isRef = !0, this._value = void 0, this._key = _(t) ? t : String(t), this._raw = /* @__PURE__ */ R(e);
		let r = !0, i = e;
		if (!d(e) || _(this._key) || !w(this._key)) do
			r = !/* @__PURE__ */ Kt(i) || /* @__PURE__ */ Gt(i);
		while (r && (i = i.__v_raw));
		this._shallow = r;
	}
	get value() {
		let e = this._object[this._key];
		return this._shallow && (e = V(e)), this._value = e === void 0 ? this._defaultValue : e;
	}
	set value(e) {
		if (this._shallow && /* @__PURE__ */ z(this._raw[this._key])) {
			let t = this._object[this._key];
			if (/* @__PURE__ */ z(t)) {
				t.value = e;
				return;
			}
		}
		this._object[this._key] = e;
	}
	get dep() {
		return rt(this._raw, this._key);
	}
}, an = class {
	constructor(e) {
		this._getter = e, this.__v_isRef = !0, this.__v_isReadonly = !0, this._value = void 0;
	}
	get value() {
		return this._value = this._getter();
	}
};
// @__NO_SIDE_EFFECTS__
function on(e, t, n) {
	return /* @__PURE__ */ z(e) ? e : h(e) ? new an(e) : v(e) && arguments.length > 1 ? sn(e, t, n) : /* @__PURE__ */ B(e);
}
function sn(e, t, n) {
	return new rn(e, t, n);
}
var cn = class {
	constructor(e, t, n) {
		this.fn = e, this.setter = t, this._value = void 0, this.dep = new Xe(this), this.__v_isRef = !0, this.deps = void 0, this.depsTail = void 0, this.flags = 16, this.globalVersion = Je - 1, this.next = void 0, this.effect = this, this.__v_isReadonly = !t, this.isSSR = n;
	}
	notify() {
		if (this.flags |= 16, !(this.flags & 8) && I !== this) return Pe(this, !0), !0;
	}
	get value() {
		let e = this.dep.track();
		return Be(this), e && (e.version = this.dep.version), this._value;
	}
	set value(e) {
		this.setter && this.setter(e);
	}
};
// @__NO_SIDE_EFFECTS__
function ln(e, t, n = !1) {
	let r, i;
	return h(e) ? r = e : (r = e.get, i = e.set), new cn(r, i, n);
}
var un = {}, dn = /* @__PURE__ */ new WeakMap(), fn = void 0;
function pn(e, t = !1, n = fn) {
	if (n) {
		let t = dn.get(n);
		t || dn.set(n, t = []), t.push(e);
	}
}
function mn(e, n, i = t) {
	let { immediate: a, deep: o, once: s, scheduler: l, augmentJob: u, call: f, onStop: p } = i, m = (e) => o ? e : /* @__PURE__ */ Gt(e) || o === !1 || o === 0 ? hn(e, 1) : hn(e), g, _, v, y, b = !1, x = !1;
	if (/* @__PURE__ */ z(e) ? (_ = () => e.value, b = /* @__PURE__ */ Gt(e)) : /* @__PURE__ */ Ut(e) ? (_ = () => m(e), b = !0) : d(e) ? (x = !0, b = e.some((e) => /* @__PURE__ */ Ut(e) || /* @__PURE__ */ Gt(e)), _ = () => e.map((e) => {
		if (/* @__PURE__ */ z(e)) return e.value;
		if (/* @__PURE__ */ Ut(e)) return m(e);
		if (h(e)) return f ? f(e, 2) : e();
	})) : _ = h(e) ? n ? f ? () => f(e, 2) : e : () => {
		if (v) {
			Ge();
			try {
				v();
			} finally {
				Ke();
			}
		}
		let t = fn;
		fn = g;
		try {
			return f ? f(e, 3, [y]) : e(y);
		} finally {
			fn = t;
		}
	} : r, n && o) {
		let e = _, t = o === !0 ? 1e400 : o;
		_ = () => hn(e(), x ? t + 1 : t);
	}
	let S = De(), C = () => {
		g.stop(), S && S.active && c(S.effects, g);
	}, w = !1;
	if (s && n) {
		let e = n;
		n = (...t) => {
			w = !0;
			try {
				return e(...t);
			} finally {
				C();
			}
		};
	}
	let T = x ? Array(e.length).fill(un) : un, E = (e) => {
		if (!w && g.flags & 1 && (g.dirty || e)) {
			if (n) {
				let t = g.run();
				if (e || o || b || (x ? t.some((e, t) => M(e, T[t])) : M(t, T))) {
					let e = fn;
					Ge();
					try {
						v && v(), fn = g;
						let e = [
							t,
							T === un ? void 0 : x && T[0] === un ? [] : T,
							y
						];
						T = t, f ? f(n, 3, e) : n(...e);
					} finally {
						fn = e, Ke();
					}
				}
			} else g.run();
		}
	};
	return u && u(E), g = new Ae(_), g.scheduler = l ? () => l(E, !1) : E, y = (e) => pn(e, !1, g), v = g.onStop = () => {
		let e = dn.get(g);
		if (e) {
			if (f) f(e, 4);
			else for (let t of e) t();
			dn.delete(g);
		}
	}, p && (g.onStop = () => {
		v(), p();
	}), n ? a ? E(!0) : T = g.run() : l ? l(E.bind(null, !0), !0) : g.run(), C.pause = g.pause.bind(g), C.resume = g.resume.bind(g), C.stop = C, C;
}
function hn(e, t = 1e400, n) {
	if (t <= 0 || !v(e) || e.__v_skip || (n ||= /* @__PURE__ */ new Map(), (n.get(e) || 0) >= t)) return e;
	if (n.set(e, t), t--, /* @__PURE__ */ z(e)) hn(e.value, t, n);
	else if (d(e)) {
		if (/* @__PURE__ */ Ut(e) && !/* @__PURE__ */ Wt(e) && !/* @__PURE__ */ Gt(e)) {
			let r = /* @__PURE__ */ R(e);
			L(r, "iterate", tt);
			for (let e = 0; e < r.length; e++) {
				let i = r[e];
				hn(/* @__PURE__ */ z(i) ? i : Jt(i), t, n);
			}
		} else for (let r = 0; r < e.length; r++) hn(e[r], t, n);
	} else if (p(e) || f(e)) e.forEach((e) => {
		hn(e, t, n);
	});
	else if (C(e)) {
		for (let r in e) hn(e[r], t, n);
		let r = /* @__PURE__ */ R(e);
		for (let i of Object.getOwnPropertySymbols(r)) Object.prototype.propertyIsEnumerable.call(r, i) && hn(e[i], t, n);
	}
	return e;
}
// node_modules/.pnpm/@vue+runtime-core@3.5.47/node_modules/@vue/runtime-core/dist/runtime-core.esm-bundler.js
function gn(e, t, n, r) {
	try {
		return r ? e(...r) : e();
	} catch (e) {
		vn(e, t, n);
	}
}
function _n(e, t, n, r) {
	if (h(e)) {
		let i = gn(e, t, n, r);
		return i && y(i) && i.catch((e) => {
			vn(e, t, n, void 0, !0);
		}), i;
	}
	if (d(e)) {
		let i = [];
		for (let a = 0; a < e.length; a++) i.push(_n(e[a], t, n, r));
		return i;
	}
}
function vn(e, n, r, i = !0, a = !1) {
	let o = n ? n.vnode : null, { errorHandler: s, throwUnhandledErrorInProduction: c } = n && n.appContext.config || t;
	if (n) {
		let t = n.parent, i = n.proxy, o = `https://vuejs.org/error-reference/#runtime-${r}`;
		for (; t;) {
			let n = t.ec;
			if (n && !t.isUnmounted && (!a || t.scope.active)) {
				for (let t = 0; t < n.length; t++) if (n[t](e, i, o) === !1) return;
			}
			t = t.parent;
		}
		if (s) {
			Ge(), gn(s, null, 10, [
				e,
				i,
				o
			]), Ke();
			return;
		}
	}
	yn(e, r, o, i, c);
}
function yn(e, t, n, r = !0, i = !1) {
	if (i) throw e;
	console.error(e);
}
var bn = [], xn = -1, Sn = [], Cn = null, wn = 0, Tn = /* @__PURE__ */ Promise.resolve(), En = null;
function Dn(e) {
	let t = En || Tn;
	return e ? t.then(this ? e.bind(this) : e) : t;
}
function On(e) {
	let t = xn + 1, n = bn.length;
	for (; t < n;) {
		let r = t + n >>> 1, i = bn[r], a = In(i);
		a < e || a === e && i.flags & 2 ? t = r + 1 : n = r;
	}
	return t;
}
function kn(e) {
	if (!(e.flags & 1)) {
		let t = In(e), n = bn[bn.length - 1];
		!n || !(e.flags & 2) && t >= In(n) ? bn.push(e) : bn.splice(On(t), 0, e), e.flags |= 1, An();
	}
}
function An() {
	En ||= Tn.then(Ln);
}
function jn(e) {
	if (!d(e)) Cn && e.id === -1 ? Cn.splice(wn + 1, 0, e) : e.flags & 1 || (Sn.push(e), e.flags |= 1);
	else for (let t = 0; t < e.length; t++) Sn.push(e[t]);
	An();
}
function Mn(e, t, n, r = xn + 1) {
	for (; r < bn.length; r++) {
		let n = bn[r];
		if (n && n.flags & 2) {
			if (e && n.id !== e.uid || t !== void 0 && !(n.id >= t)) continue;
			bn.splice(r, 1), r = e ? r - 1 : xn, n.flags & 4 && (n.flags &= -2), n(), n.flags & 4 || (n.flags &= -2);
		}
	}
}
function Nn(e, t, n = 0) {
	if (Sn.length) {
		let e = Sn, r = 0;
		if (t) {
			e = [];
			for (let i = 0; i < Sn.length; i++) {
				let a = Sn[i];
				(a.i === void 0 ? t.has(a) : !a.i || a.i.uid < n) ? Sn[r++] = a : e.push(a);
			}
		}
		let i = [...new Set(e)].sort((e, t) => In(e) - In(t));
		if (Sn.length = r, Cn) {
			for (let e = 0; e < i.length; e++) Cn.push(i[e]);
			return;
		}
		for (Cn = i, wn = 0; wn < Cn.length; wn++) {
			let e = Cn[wn];
			e.flags & 4 && (e.flags &= -2), e.flags & 8 || e(), e.flags &= -2;
		}
		Cn = null, wn = 0;
	}
}
var Pn = !1;
function Fn(e, t) {
	if (Pn) {
		e();
		return;
	}
	let n = t === void 0 ? void 0 : new Set(Sn);
	e(), Pn = !0;
	try {
		Mn(void 0, t), Nn(void 0, n, t);
	} finally {
		Pn = !1;
	}
}
var In = (e) => e.id == null ? e.flags & 2 ? -1 : 1e400 : e.id;
function Ln(e) {
	try {
		for (xn = 0; xn < bn.length; xn++) {
			let e = bn[xn];
			e && !(e.flags & 8) && (e.flags & 4 && (e.flags &= -2), gn(e, e.i, e.i ? 15 : 14), e.flags & 4 || (e.flags &= -2));
		}
	} finally {
		for (; xn < bn.length; xn++) {
			let e = bn[xn];
			e && (e.flags &= -2);
		}
		xn = -1, bn.length = 0, Nn(e), En = null, (bn.length || Sn.length) && Ln(e);
	}
}
var H = null, Rn = null;
function zn(e) {
	let t = H;
	return H = e, Rn = e && e.type.__scopeId || null, t;
}
function Bn(e, t = H, n) {
	if (!t || e._n) return e;
	let r = (...n) => {
		r._d && Ea(-1);
		let i = zn(t), a = Sa.length, o;
		try {
			o = e(...n);
		} finally {
			for (let e = Sa.length; e > a; e--) wa();
			zn(i), r._d && Ea(1);
		}
		return o;
	};
	return r._n = !0, r._c = !0, r._d = !0, r;
}
function Vn(e, n) {
	if (H === null) return e;
	let r = lo(H), i = e.dirs ||= [];
	for (let e = 0; e < n.length; e++) {
		let [a, o, s, c = t] = n[e];
		a && (h(a) && (a = {
			mounted: a,
			updated: a
		}), a.deep && hn(o), i.push({
			dir: a,
			instance: r,
			value: o,
			oldValue: void 0,
			arg: s,
			modifiers: c
		}));
	}
	return e;
}
function Hn(e, t, n, r) {
	let i = e;
	if (r === "beforeMount") e._mount = e;
	else if (r === "beforeUpdate") {
		let n = t && t._mount;
		n && (n._latest = e, e._mount = n);
	} else if (r === "mounted") {
		let t = e._latest;
		e._mount = e._latest = void 0, t && (i = t, t._mount = void 0);
	}
	let a = i.dirs, o = t && t.dirs;
	for (let c = 0; c < a.length; c++) {
		let l = a[c];
		o ? l.oldValue = o[c].value : r === "mounted" && l.oldValue !== void 0 && (l = s({}, l, { oldValue: void 0 }));
		let u = l.dir[r];
		u && (Ge(), _n(u, n, 8, [
			e.el,
			l,
			i,
			t
		]), Ke());
	}
}
function Un(e, t) {
	if (Ja) {
		let n = Ja.provides, r = Ja.parent && Ja.parent.provides;
		r === n && (n = Ja.provides = Object.create(r)), n[e] = t;
	}
}
function U(e, t, n = !1) {
	let r = Ya();
	if (r || Oi) {
		let i = Oi ? Oi._context.provides : r ? r.parent == null || r.ce ? r.vnode.appContext && r.vnode.appContext.provides : r.parent.provides : void 0;
		if (i && e in i) return i[e];
		if (arguments.length > 1) return n && h(t) ? t.call(r && r.proxy) : t;
	}
}
var Wn = /* @__PURE__ */ Symbol.for("v-scx"), Gn = () => U(Wn);
function Kn(e, t) {
	return qn(e, null, t);
}
function W(e, t, n) {
	return qn(e, t, n);
}
function qn(e, n, i = t) {
	let { immediate: a, deep: o, flush: c, once: l } = i, u = s({}, i), d = n && a || !n && c !== "post", f;
	if (to) {
		if (c === "sync") {
			let e = Gn();
			f = e.__watcherHandles ||= [];
		} else if (!d) {
			let e = () => {};
			return e.stop = r, e.resume = r, e.pause = r, e;
		}
	}
	let p = Ja, m;
	if (p && De() !== p.scope) {
		if (p.scope.active) {
			let e = p.scope.run(() => new Ee());
			e.run(() => Oe(() => Promise.resolve().then(() => {
				p = null, m && (m.i = null);
			}))), u.onStop = () => e.stop();
		} else p = null;
	}
	u.call = (e, t, n) => _n(e, p, t, n);
	let h = !1;
	c === "post" ? u.scheduler = (e) => {
		e.i = p, oa(e, p && p.suspense);
	} : c !== "sync" && (h = !0, u.scheduler = (e, t) => {
		t ? e() : kn(e);
	}), u.augmentJob = (e) => {
		m = e, n && (e.flags |= 4), h && (e.flags |= 2, p && (e.id = p.uid, e.i = p));
	};
	let g = mn(e, n, u);
	return to && (f ? f.push(g) : d && g()), g;
}
function Jn(e, t, n) {
	let r = this.proxy, i = g(e) ? e.includes(".") ? Yn(r, e) : () => r[e] : e.bind(r, r), a;
	h(t) ? a = t : (a = t.handler, n = t);
	let o = Qa(this), s = qn(i, a.bind(r), n);
	return o(), s;
}
function Yn(e, t) {
	let n = t.split(".");
	return () => {
		let t = e;
		for (let e = 0; e < n.length && t; e++) t = t[n[e]];
		return t;
	};
}
var Xn = /* @__PURE__ */ new WeakMap(), Zn = /* @__PURE__ */ Symbol("_vte"), Qn = (e) => e.__isTeleport, $n = (e) => e && (e.disabled || e.disabled === ""), er = (e) => e && (e.defer || e.defer === ""), tr = (e) => typeof SVGElement < "u" && e instanceof SVGElement, nr = (e) => typeof MathMLElement == "function" && e instanceof MathMLElement, rr = (e, t) => {
	let n = e && e.to;
	return g(n) ? t ? t(n) : null : n;
}, ir = {
	name: "Teleport",
	__isTeleport: !0,
	process(e, t, n, r, i, a, o, s, c, l) {
		let { mc: u, pc: d, pbc: f, o: { insert: p, querySelector: m, createText: h, createComment: g, parentNode: _ } } = l, v = $n(t.props), { dynamicChildren: y } = t, b = (e, t, n) => {
			e.shapeFlag & 16 && u(e.children, t, n, i, a, o, s, c);
		}, x = (e = t) => {
			let n = $n(e.props), r = e.target = rr(e.props, m), a = lr(r, e, h, p);
			r && (o !== "svg" && tr(r) ? o = "svg" : o !== "mathml" && nr(r) && (o = "mathml"), i && i.isCE && (i.ce._teleportTargets || (i.ce._teleportTargets = /* @__PURE__ */ new Set())).add(r), n || (b(e, r, a), cr(e, !1)));
		}, S = (e) => {
			let t = () => {
				if (Xn.get(e) === t) {
					if (Xn.delete(e), $n(e.props)) {
						let t = _(e.el) || n;
						b(e, t, e.anchor), cr(e, !0);
					}
					x(e);
				}
			};
			Xn.set(e, t), oa(t, a);
		};
		if (e == null) {
			let e = t.el = h(""), i = t.anchor = h("");
			if (p(e, n, r), p(i, n, r), er(t.props) || a && a.pendingBranch) {
				S(t);
				return;
			}
			v && (b(t, n, i), cr(t, !0)), x();
		} else {
			t.el = e.el;
			let r = t.anchor = e.anchor, u = Xn.get(e);
			if (u) {
				u.flags |= 8, Xn.delete(e), S(t);
				return;
			}
			t.targetStart = e.targetStart;
			let p = t.target = e.target, h = t.targetAnchor = e.targetAnchor, g = $n(e.props), _ = g ? n : p, b = g ? r : h;
			if (o === "svg" || tr(p) ? o = "svg" : (o === "mathml" || nr(p)) && (o = "mathml"), y ? (f(e.dynamicChildren, y, _, i, a, o, s), fa(e, t, !0)) : c || d(e, t, _, b, i, a, o, s, !1), v) g ? t.props && e.props && t.props.to !== e.props.to && (t.props.to = e.props.to) : ar(t, n, r, l, 1);
			else if ((t.props && t.props.to) !== (e.props && e.props.to)) {
				let e = rr(t.props, m);
				e && (t.target = e, ar(t, e, null, l, 0));
			} else g && ar(t, p, h, l, 1);
			cr(t, v);
		}
	},
	remove(e, t, n, { um: r, o: { remove: i } }, a) {
		let { shapeFlag: o, children: s, anchor: c, targetStart: l, targetAnchor: u, target: d, props: f } = e, p = $n(f), m = a || !p, h = Xn.get(e);
		if (h && (h.flags |= 8, Xn.delete(e)), d && (i(l), i(u)), a && i(c), !h && (p || d) && o & 16) for (let e = 0; e < s.length; e++) {
			let i = s[e];
			r(i, t, n, m, !!i.dynamicChildren);
		}
	},
	move: ar,
	hydrate: or
};
function ar(e, t, n, { o: { insert: r }, m: i }, a = 2) {
	a === 0 && (e.targetStart && r(e.targetStart, t, n), r(e.targetAnchor, t, n), n = e.targetAnchor);
	let { el: o, anchor: s, shapeFlag: c, children: l, props: u } = e, d = a === 2;
	if (d && r(o, t, n), !Xn.has(e) && (!d || $n(u)) && c & 16) for (let e = 0; e < l.length; e++) i(l[e], t, n, 2);
	d && r(s, t, n);
}
function or(e, t, n, r, i, a, { o: { nextSibling: o, parentNode: s, querySelector: c, insert: l, createText: u } }, d) {
	function f(e, n) {
		let r = n;
		for (; r;) {
			if (r && r.nodeType === 8) {
				if (r.data === "teleport start anchor") t.targetStart = r;
				else if (r.data === "teleport anchor") {
					t.targetAnchor = r, e._lpa = t.targetAnchor && o(t.targetAnchor);
					break;
				}
			}
			r = o(r);
		}
	}
	function p(e, t) {
		t.anchor = d(o(e), t, s(e), n, r, i, a);
	}
	let m = t.target = rr(t.props, c), h = $n(t.props);
	if (m) {
		let c = m._lpa || m.firstChild;
		if (t.shapeFlag & 16) {
			if (h) f(m, c), p(e, t), t.targetAnchor || lr(m, t, u, l, s(e) === m ? e : null);
			else {
				t.anchor = o(e), f(m, c);
				let s = !!t.targetAnchor;
				s || lr(m, t, u, l), d(s ? c && o(c) : null, t, m, n, r, i, a, t.targetAnchor);
			}
		}
		cr(t, h);
	} else h && t.shapeFlag & 16 && (p(e, t), t.targetStart = e, t.targetAnchor = o(e));
	return t.anchor && o(t.anchor);
}
var sr = ir;
function cr(e, t) {
	let n = e.ctx;
	n && n.ut && (t ? n.ut(e.el, e.anchor) : n.ut(e.targetStart, e.targetAnchor));
}
function lr(e, t, n, r, i = null) {
	let a = t.targetStart = n(""), o = t.targetAnchor = n("");
	return a[Zn] = o, e && (r(a, e, i), r(o, e, i)), o;
}
var ur = /* @__PURE__ */ Symbol("_leaveCb"), dr = /* @__PURE__ */ Symbol("_enterCb");
function fr() {
	let e = {
		isMounted: !1,
		isLeaving: !1,
		isUnmounting: !1,
		leavingVNodes: /* @__PURE__ */ new Map()
	};
	return Br(() => {
		e.isMounted = !0;
	}), Ur(() => {
		e.isUnmounting = !0;
	}), e;
}
var pr = [Function, Array], mr = {
	mode: String,
	appear: Boolean,
	persisted: Boolean,
	onBeforeEnter: pr,
	onEnter: pr,
	onAfterEnter: pr,
	onEnterCancelled: pr,
	onBeforeLeave: pr,
	onLeave: pr,
	onAfterLeave: pr,
	onLeaveCancelled: pr,
	onBeforeAppear: pr,
	onAppear: pr,
	onAfterAppear: pr,
	onAppearCancelled: pr
}, hr = {
	name: "BaseTransition",
	props: mr,
	setup(e, { slots: t }) {
		let n = Ya(), r = fr();
		return () => {
			let i = t.default && Cr(t.default(), !0), a = i && i.length ? gr(i) : n.subTree ? Ra() : void 0;
			if (!a) return;
			let o = /* @__PURE__ */ R(e), { mode: s } = o;
			if (r.isLeaving) return br(a);
			let c = xr(a);
			if (!c) return br(a);
			let l = yr(c, o, r, n);
			c.type !== K && Sr(c, l);
			let u = n.subTree && xr(n.subTree);
			if (u && u.type !== K && !Aa(u, c) && wr(n.subTree)) {
				let e = yr(u, o, r, n);
				if (Sr(u, e), s === "out-in" && c.type !== K) return r.isLeaving = !0, e.afterLeave = () => {
					if (r.isLeaving = !1, !(n.job.flags & 8)) {
						if (n.effect.flags & 2) {
							let e = () => {
								n.job.flags & 8 || n.update();
							};
							e.i = n, kn(e);
						} else n.update();
					}
					delete e.afterLeave, u = void 0;
				}, br(a);
				s === "in-out" && c.type !== K ? e.delayLeave = (t, n, i) => {
					let a = vr(r, u);
					a[String(u.key)] = u, t[ur] = () => {
						n(), t[ur] = void 0, delete l.delayedLeave, delete e.delayLeave, u = void 0;
					}, l.delayedLeave = () => {
						i(), delete l.delayedLeave, delete e.delayLeave, u = void 0;
					};
				} : u = void 0;
			} else u &&= void 0;
			return a;
		};
	}
};
function gr(e) {
	let t = e[0];
	if (e.length > 1) {
		for (let n of e) if (n.type !== K) {
			t = n;
			break;
		}
	}
	return t;
}
var _r = hr;
function vr(e, t) {
	let { leavingVNodes: n } = e, r = n.get(t.type);
	return r || (r = /* @__PURE__ */ Object.create(null), n.set(t.type, r)), r;
}
function yr(e, t, n, r) {
	let { appear: i, mode: a, persisted: o = !1, onBeforeEnter: s, onEnter: c, onAfterEnter: l, onEnterCancelled: u, onBeforeLeave: f, onLeave: p, onAfterLeave: m, onLeaveCancelled: h, onBeforeAppear: g, onAppear: _, onAfterAppear: v, onAppearCancelled: y } = t, b = String(e.key), x = vr(n, e), S = (e, t) => {
		e && _n(e, r, 9, t);
	}, C = (e, t) => {
		let n = t[1];
		S(e, t), d(e) ? e.every((e) => e.length <= 1) && n() : e.length <= 1 && n();
	}, w = {
		mode: a,
		persisted: o,
		beforeEnter(t) {
			let r = s;
			if (!n.isMounted) {
				if (i) r = g || s;
				else return;
			}
			t[ur] && t[ur](!0);
			let a = x[b];
			if (a && Aa(e, a)) {
				let e = a.el[ur];
				if (!e) {
					let t = wr(a);
					e = t && t.el[ur];
				}
				e && e();
			}
			S(r, [t]);
		},
		enter(e) {
			if (e[ur]) {
				w.delayedLeave && w.delayedLeave();
				return;
			}
			let t = c, r = l, a = u;
			if (!n.isMounted) {
				if (i) t = _ || c, r = v || l, a = y || u;
				else return;
			}
			let o = !1;
			e[dr] = (t) => {
				o || (o = !0, S(t ? a : r, [e]), w.delayedLeave && w.delayedLeave(), e[dr] = void 0);
			};
			let s = e[dr].bind(null, !1);
			t ? C(t, [e, s]) : s();
		},
		leave(t, r) {
			let i = String(e.key);
			if (t[dr] && t[dr](!0), n.isUnmounting) return r();
			S(f, [t]);
			let a = !1;
			t[ur] = (n) => {
				a || (a = !0, r(), S(n ? h : m, [t]), t[ur] = void 0, x[i] === e && delete x[i]);
			};
			let o = t[ur].bind(null, !1);
			x[i] = e, p ? C(p, [t, o]) : o();
		},
		clone(e) {
			let i = yr(e, t, n, r);
			return i.afterLeave = () => {
				w.afterLeave && w.afterLeave();
			}, i.delayLeave = (e, t, n) => {
				w.delayLeave ? w.delayLeave(e, t, n) : n();
			}, i.delayedLeave = () => {
				w.delayedLeave && w.delayedLeave();
			}, i;
		}
	};
	return w;
}
function br(e) {
	if (Mr(e)) return e = Fa(e), e.children = null, e;
}
function xr(e) {
	if (!Mr(e)) return Qn(e.type) && e.children ? gr(e.children) : e;
	if (e.component) return e.component.subTree;
	let { shapeFlag: t, children: n } = e;
	if (n) {
		if (t & 16) return n[0];
		if (t & 32 && h(n.default)) return n.default();
	}
}
function Sr(e, t) {
	if (e.shapeFlag & 6 && e.component) {
		e.transition = t;
		let n = e.component.subTree;
		Sr(Qn(n.type) && xr(n) || n, t);
	} else if (e.shapeFlag & 128) {
		let n = e.suspense;
		if (n) {
			let e = n.isHydrating ? n.pendingBranch : n.activeBranch;
			e && Sr(e, t.clone(e));
		} else e.ssContent.transition = t.clone(e.ssContent), e.ssFallback.transition = t.clone(e.ssFallback);
	} else if (e.transition = t, e.type === G && d(e.children)) {
		let n = Fi(e.children, !1);
		n && Sr(n, t);
	}
}
function Cr(e, t = !1, n) {
	let r = [], i = 0;
	for (let a = 0; a < e.length; a++) {
		let o = e[a], s = n == null ? o.key : String(n) + String(o.key == null ? a : o.key);
		o.type === G ? (o.patchFlag & 128 && i++, r = r.concat(Cr(o.children, t, s))) : (t || o.type !== K) && r.push(s == null ? o : Fa(o, { key: s }));
	}
	if (i > 1) for (let e = 0; e < r.length; e++) r[e].patchFlag = -2;
	return r;
}
function wr(e) {
	if (e.component) return wr(e.component.subTree);
	if (e.type === G) {
		let t = d(e.children) && Fi(e.children, !1);
		return t ? wr(t) : void 0;
	}
	if (e.type !== K) return e;
}
// @__NO_SIDE_EFFECTS__
function Tr(e, t) {
	return h(e) ? /* @__PURE__ */ s({ name: e.name }, t, { setup: e }) : e;
}
function Er(e) {
	e.ids = [
		e.ids[0] + e.ids[2]++ + "-",
		0,
		0
	];
}
function Dr(e, t) {
	let n;
	return !!((n = Object.getOwnPropertyDescriptor(e, t)) && !n.configurable);
}
var Or = /* @__PURE__ */ new WeakMap();
function kr(e, n, r, a, o = !1) {
	if (d(e)) {
		e.forEach((e, t) => kr(e, n && (d(n) ? n[t] : n), r, a, o));
		return;
	}
	if (jr(a) && !o) {
		a.shapeFlag & 512 && a.type.__asyncResolved && a.component.subTree.component && kr(e, n, r, a.component.subTree);
		return;
	}
	let s = a.shapeFlag & 4 ? lo(a.component) : a.el, l = o ? null : s, { i: f, r: p } = e, m = n && n.r, _ = f.refs === t ? f.refs = {} : f.refs, v = f.setupState, y = /* @__PURE__ */ R(v), b = v === t ? i : (e) => !Dr(_, e) && u(y, e), x = (e, t) => !(t && Dr(_, t));
	if (m != null && m !== p) {
		if (Ar(n), g(m)) _[m] = null, b(m) && (v[m] = null);
		else if (/* @__PURE__ */ z(m)) {
			let e = n;
			x(m, e.k) && (m.value = null), e.k && (_[e.k] = null);
		}
	}
	if (h(p)) gn(p, f, 12, [l, _]);
	else {
		let t = g(p), n = /* @__PURE__ */ z(p);
		if (t || n) {
			let i = () => {
				if (e.f) {
					let n = t ? b(p) ? v[p] : _[p] : x(p) || !e.k ? p.value : _[e.k];
					if (o) d(n) && c(n, s);
					else if (d(n)) n.includes(s) || n.push(s);
					else if (t) _[p] = [s], b(p) && (v[p] = _[p]);
					else {
						let t = [s];
						x(p, e.k) && (p.value = t), e.k && (_[e.k] = t);
					}
				} else t ? (_[p] = l, b(p) && (v[p] = l)) : n && (x(p, e.k) && (p.value = l), e.k && (_[e.k] = l));
			};
			if (l) {
				let t = () => {
					i(), Or.delete(e);
				};
				t.id = -1, Or.set(e, t), oa(t, r);
			} else Ar(e), i();
		}
	}
}
function Ar(e) {
	let t = Or.get(e);
	t && (t.flags |= 8, Or.delete(e));
}
oe().requestIdleCallback, oe().cancelIdleCallback;
var jr = (e) => !!e.type.__asyncLoader, Mr = (e) => e.type.__isKeepAlive;
function Nr(e, t) {
	Fr(e, "a", t);
}
function Pr(e, t) {
	Fr(e, "da", t);
}
function Fr(e, t, n = Ja) {
	let r = e.__wdc ||= () => {
		let t = n;
		for (; t;) {
			if (t.isDeactivated) return;
			t = t.parent;
		}
		return e();
	};
	if (Lr(t, r, n), n) {
		let e = n.parent;
		for (; e && e.parent;) Mr(e.parent.vnode) && Ir(r, t, n, e), e = e.parent;
	}
}
function Ir(e, t, n, r) {
	let i = Lr(t, e, r, !0), a = Lr("um", () => c(r[t], i), n);
	a.flags = 16;
}
function Lr(e, t, n = Ja, r = !1) {
	if (n) {
		let i = n[e] || (n[e] = []), a = t.__weh ||= (...r) => {
			Ge();
			let i = Qa(n), a = _n(t, n, e, r);
			return i(), Ke(), a;
		};
		return r ? i.unshift(a) : i.push(a), a;
	}
}
var Rr = (e) => (t, n = Ja) => {
	to && e !== "sp" || Lr(e, (...e) => t(...e), n);
}, zr = Rr("bm"), Br = Rr("m"), Vr = Rr("bu"), Hr = Rr("u"), Ur = Rr("bum"), Wr = Rr("um"), Gr = Rr("sp"), Kr = Rr("rtg"), qr = Rr("rtc");
function Jr(e, t = Ja) {
	Lr("ec", e, t);
}
var Yr = "components", Xr = /* @__PURE__ */ Symbol.for("v-ndc");
function Zr(e) {
	return g(e) ? Qr(Yr, e, !1) || e : e || Xr;
}
function Qr(e, t, n = !0, r = !1) {
	let i = H || Ja;
	if (i) {
		let n = i.type;
		if (e === Yr) {
			let e = uo(n, !1);
			if (e && (e === t || e === k(t) || e === ee(k(t)))) return n;
		}
		let a = $r(i[e] || n[e], t) || $r(i.appContext[e], t);
		return !a && r ? n : a;
	}
}
function $r(e, t) {
	return e && (e[t] || e[k(t)] || e[ee(k(t))]);
}
function ei(e, t, n, r) {
	let i, a = n && n[r], o = d(e);
	if (o || g(e)) {
		let n = o && /* @__PURE__ */ Ut(e), r = !1, s = !1;
		n && (r = !/* @__PURE__ */ Gt(e), s = /* @__PURE__ */ Wt(e), e = at(e)), i = Array(e.length);
		for (let n = 0, o = e.length; n < o; n++) i[n] = t(r ? s ? Yt(Jt(e[n])) : Jt(e[n]) : e[n], n, void 0, a && a[n]);
	} else if (typeof e == "number") {
		if (!Number.isInteger(e) || e < 0) i = [];
		else {
			i = Array(e);
			for (let n = 0; n < e; n++) i[n] = t(n + 1, n, void 0, a && a[n]);
		}
	} else if (v(e)) {
		if (e[Symbol.iterator]) i = Array.from(e, (e, n) => t(e, n, void 0, a && a[n]));
		else {
			let n = Object.keys(e);
			i = Array(n.length);
			for (let r = 0, o = n.length; r < o; r++) {
				let o = n[r];
				i[r] = t(e[o], o, r, a && a[r]);
			}
		}
	} else i = [];
	return n && (n[r] = i), i;
}
function ti(e, t, n, r, i, a) {
	if (n ??= {}, H.ce || H.parent && jr(H.parent) && H.parent.ce) {
		let e = a != null && n.key == null ? s({}, n, { key: a }) : n, i = Object.keys(e).length > 0;
		return t !== "default" && (e.name = t), q(), Oa(G, null, [X("slot", e, r && r())], i ? -2 : 64);
	}
	let o = e[t];
	o && o._c && (o._d = !1);
	let c = Sa.length;
	q();
	let l;
	try {
		let i = o && ni(o(n)), s = n.key || a || i && i.key;
		l = Oa(G, { key: (s && !_(s) ? s : `_${t}`) + (!i && r ? "_fb" : "") }, i || (r ? r() : []), i && e._ === 1 ? 64 : -2);
	} catch (e) {
		for (let e = Sa.length; e > c; e--) wa();
		throw e;
	} finally {
		o && o._c && (o._d = !0);
	}
	return !i && l.scopeId && (l.slotScopeIds = [l.scopeId + "-s"]), l;
}
function ni(e) {
	return e.some((e) => !ka(e) || !(e.type === K || e.type === G && !ni(e.children))) ? e : null;
}
var ri = (e) => e ? eo(e) ? lo(e) : ri(e.parent) : null, ii = /* @__PURE__ */ s(/* @__PURE__ */ Object.create(null), {
	$: (e) => e,
	$el: (e) => e.vnode.el,
	$data: (e) => e.data,
	$props: (e) => e.props,
	$attrs: (e) => e.attrs,
	$slots: (e) => e.slots,
	$refs: (e) => e.refs,
	$parent: (e) => ri(e.parent),
	$root: (e) => ri(e.root),
	$host: (e) => e.ce,
	$emit: (e) => e.emit,
	$options: (e) => hi(e),
	$forceUpdate: (e) => e.f ||= () => {
		kn(e.update);
	},
	$nextTick: (e) => e.n ||= Dn.bind(e.proxy),
	$watch: (e) => Jn.bind(e)
}), ai = (e, n) => e !== t && !e.__isScriptSetup && u(e, n), oi = {
	get({ _: e }, n) {
		if (n === "__v_skip") return !0;
		let { ctx: r, setupState: i, data: a, props: o, accessCache: s, type: c, appContext: l } = e;
		if (n[0] !== "$") {
			let e = s[n];
			if (e !== void 0) switch (e) {
				case 1: return i[n];
				case 2: return a[n];
				case 4: return r[n];
				case 3: return o[n];
			}
			else if (ai(i, n)) return s[n] = 1, i[n];
			else if (a !== t && u(a, n)) return s[n] = 2, a[n];
			else if (u(o, n)) return s[n] = 3, o[n];
			else if (r !== t && u(r, n)) return s[n] = 4, r[n];
			else ui && (s[n] = 0);
		}
		let d = ii[n], f, p;
		if (d) return n === "$attrs" && L(e.attrs, "get", ""), d(e);
		if ((f = c.__cssModules) && (f = f[n])) return f;
		if (r !== t && u(r, n)) return s[n] = 4, r[n];
		if (p = l.config.globalProperties, u(p, n)) return p[n];
	},
	set({ _: e }, n, r) {
		let { data: i, setupState: a, ctx: o } = e;
		return ai(a, n) ? (a[n] = r, !0) : i !== t && u(i, n) ? (i[n] = r, !0) : u(e.props, n) || n[0] === "$" && n.slice(1) in e ? !1 : (o[n] = r, !0);
	},
	has({ _: { data: e, setupState: n, accessCache: r, ctx: i, appContext: a, props: o, type: s } }, c) {
		let l;
		return !!(r[c] || e !== t && c[0] !== "$" && u(e, c) || ai(n, c) || u(o, c) || u(i, c) || u(ii, c) || u(a.config.globalProperties, c) || (l = s.__cssModules) && l[c]);
	},
	defineProperty(e, t, n) {
		return n.get == null ? u(n, "value") && this.set(e, t, n.value, null) : e._.accessCache[t] = 0, Reflect.defineProperty(e, t, n);
	}
};
function si() {
	return ci("useSlots").slots;
}
function ci(e) {
	let t = Ya();
	return t.setupContext ||= co(t);
}
function li(e) {
	return d(e) ? e.reduce((e, t) => (e[t] = null, e), {}) : e;
}
var ui = !0;
function di(e) {
	let t = hi(e), n = e.proxy, i = e.ctx;
	ui = !1, t.beforeCreate && pi(t.beforeCreate, e, "bc");
	let { data: a, computed: o, methods: s, watch: c, provide: l, inject: u, created: f, beforeMount: p, mounted: m, beforeUpdate: g, updated: _, activated: y, deactivated: b, beforeDestroy: x, beforeUnmount: S, destroyed: C, unmounted: w, render: T, renderTracked: E, renderTriggered: D, errorCaptured: O, serverPrefetch: k, expose: A, inheritAttrs: j, components: ee, directives: te, filters: M } = t;
	if (u && fi(u, i, null), s) for (let e in s) {
		let t = s[e];
		h(t) && (i[e] = t.bind(n));
	}
	if (a) {
		let t = a.call(n, n);
		v(t) && (e.data = /* @__PURE__ */ zt(t));
	}
	if (ui = !0, o) for (let e in o) {
		let t = o[e], a = Z({
			get: h(t) ? t.bind(n, n) : h(t.get) ? t.get.bind(n, n) : r,
			set: !h(t) && h(t.set) ? t.set.bind(n) : r
		});
		Object.defineProperty(i, e, {
			enumerable: !0,
			configurable: !0,
			get: () => a.value,
			set: (e) => a.value = e
		});
	}
	if (c) for (let e in c) mi(c[e], i, n, e);
	if (l) {
		let e = h(l) ? l.call(n) : l;
		Reflect.ownKeys(e).forEach((t) => {
			Un(t, e[t]);
		});
	}
	f && pi(f, e, "c");
	function N(e, t) {
		d(t) ? t.forEach((t) => e(t.bind(n))) : t && e(t.bind(n));
	}
	if (N(zr, p), N(Br, m), N(Vr, g), N(Hr, _), N(Nr, y), N(Pr, b), N(Jr, O), N(qr, E), N(Kr, D), N(Ur, S), N(Wr, w), N(Gr, k), d(A)) {
		if (A.length) {
			let t = e.exposed ||= {};
			A.forEach((e) => {
				Object.defineProperty(t, e, {
					get: () => n[e],
					set: (t) => n[e] = t,
					enumerable: !0
				});
			});
		} else e.exposed ||= {};
	}
	T && e.render === r && (e.render = T), j != null && (e.inheritAttrs = j), ee && (e.components = ee), te && (e.directives = te), k && Er(e);
}
function fi(e, t, n = r) {
	d(e) && (e = bi(e));
	for (let n in e) {
		let r = e[n], i;
		i = v(r) ? "default" in r ? U(r.from || n, r.default, !0) : U(r.from || n) : U(r), /* @__PURE__ */ z(i) ? Object.defineProperty(t, n, {
			enumerable: !0,
			configurable: !0,
			get: () => i.value,
			set: (e) => i.value = e
		}) : t[n] = i;
	}
}
function pi(e, t, n) {
	_n(d(e) ? e.map((e) => e.bind(t.proxy)) : e.bind(t.proxy), t, n);
}
function mi(e, t, n, r) {
	let i = r.includes(".") ? Yn(n, r) : () => n[r];
	if (g(e)) {
		let n = t[e];
		h(n) && W(i, n);
	} else if (h(e)) W(i, e.bind(n));
	else if (v(e)) {
		if (d(e)) e.forEach((e) => mi(e, t, n, r));
		else {
			let r = h(e.handler) ? e.handler.bind(n) : t[e.handler];
			h(r) && W(i, r, e);
		}
	}
}
function hi(e) {
	let t = e.type, { mixins: n, extends: r } = t, { mixins: i, optionsCache: a, config: { optionMergeStrategies: o } } = e.appContext, s = a.get(t), c;
	return s ? c = s : !i.length && !n && !r ? c = t : (c = {}, i.length && i.forEach((e) => gi(c, e, o, !0)), gi(c, t, o)), v(t) && a.set(t, c), c;
}
function gi(e, t, n, r = !1) {
	let { mixins: i, extends: a } = t;
	a && gi(e, a, n, !0), i && i.forEach((t) => gi(e, t, n, !0));
	for (let i in t) if (!(r && i === "expose")) {
		let r = _i[i] || n && n[i];
		e[i] = r ? r(e[i], t[i]) : t[i];
	}
	return e;
}
var _i = {
	data: vi,
	props: Ci,
	emits: Ci,
	methods: Si,
	computed: Si,
	beforeCreate: xi,
	created: xi,
	beforeMount: xi,
	mounted: xi,
	beforeUpdate: xi,
	updated: xi,
	beforeDestroy: xi,
	beforeUnmount: xi,
	destroyed: xi,
	unmounted: xi,
	activated: xi,
	deactivated: xi,
	errorCaptured: xi,
	serverPrefetch: xi,
	components: Si,
	directives: Si,
	watch: wi,
	provide: vi,
	inject: yi
};
function vi(e, t) {
	return t ? e ? function() {
		return s(h(e) ? e.call(this, this) : e, h(t) ? t.call(this, this) : t);
	} : t : e;
}
function yi(e, t) {
	return Si(bi(e), bi(t));
}
function bi(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) t[e[n]] = e[n];
		return t;
	}
	return e;
}
function xi(e, t) {
	return e ? [...new Set([].concat(e, t))] : t;
}
function Si(e, t) {
	return e ? s(/* @__PURE__ */ Object.create(null), e, t) : t;
}
function Ci(e, t) {
	return e ? d(e) && d(t) ? [.../* @__PURE__ */ new Set([...e, ...t])] : s(/* @__PURE__ */ Object.create(null), li(e), li(t ?? {})) : t;
}
function wi(e, t) {
	if (!e) return t;
	if (!t) return e;
	let n = s(/* @__PURE__ */ Object.create(null), e);
	for (let r in t) n[r] = xi(e[r], t[r]);
	return n;
}
function Ti() {
	return {
		app: null,
		config: {
			isNativeTag: i,
			performance: !1,
			globalProperties: {},
			optionMergeStrategies: {},
			errorHandler: void 0,
			warnHandler: void 0,
			compilerOptions: {}
		},
		mixins: [],
		components: {},
		directives: {},
		provides: /* @__PURE__ */ Object.create(null),
		optionsCache: /* @__PURE__ */ new WeakMap(),
		propsCache: /* @__PURE__ */ new WeakMap(),
		emitsCache: /* @__PURE__ */ new WeakMap()
	};
}
var Ei = 0;
function Di(e, t) {
	return function(n, r = null) {
		h(n) || (n = s({}, n)), r != null && !v(r) && (r = null);
		let i = Ti(), a = /* @__PURE__ */ new WeakSet(), o = [], c = !1, l = i.app = {
			_uid: Ei++,
			_component: n,
			_props: r,
			_container: null,
			_context: i,
			_instance: null,
			version: mo,
			get config() {
				return i.config;
			},
			set config(e) {},
			use(e, ...t) {
				return a.has(e) || (e && h(e.install) ? (a.add(e), e.install(l, ...t)) : h(e) && (a.add(e), e(l, ...t))), l;
			},
			mixin(e) {
				return i.mixins.includes(e) || i.mixins.push(e), l;
			},
			component(e, t) {
				return t ? (i.components[e] = t, l) : i.components[e];
			},
			directive(e, t) {
				return t ? (i.directives[e] = t, l) : i.directives[e];
			},
			mount(a, o, s) {
				if (!c) {
					let u = l._ceVNode || X(n, r);
					return u.appContext = i, s === !0 ? s = "svg" : s === !1 && (s = void 0), o && t ? t(u, a) : e(u, a, s), c = !0, l._container = a, a.__vue_app__ = l, lo(u.component);
				}
			},
			onUnmount(e) {
				o.push(e);
			},
			unmount() {
				c && (_n(o, l._instance, 16), e(null, l._container), delete l._container.__vue_app__);
			},
			provide(e, t) {
				return i.provides[e] = t, l;
			},
			runWithContext(e) {
				let t = Oi;
				Oi = l;
				try {
					return e();
				} finally {
					Oi = t;
				}
			}
		};
		return l;
	};
}
var Oi = null, ki = (e, t) => t === "modelValue" || t === "model-value" ? e.modelModifiers : e[`${t}Modifiers`] || e[`${k(t)}Modifiers`] || e[`${j(t)}Modifiers`];
function Ai(e, n, ...r) {
	if (e.isUnmounted) return;
	let i = e.vnode.props || t, a = r, o = n.startsWith("update:"), s = o && ki(i, n.slice(7));
	s && (s.trim && (a = r.map((e) => g(e) ? e.trim() : e)), s.number && (a = a.map(re)));
	let c, l = i[c = te(n)] || i[c = te(k(n))];
	!l && o && (l = i[c = te(j(n))]), l && _n(l, e, 6, a);
	let u = i[c + "Once"];
	if (u) {
		if (!e.emitted) e.emitted = {};
		else if (e.emitted[c]) return;
		e.emitted[c] = !0, _n(u, e, 6, a);
	}
}
var ji = /* @__PURE__ */ new WeakMap();
function Mi(e, t, n = !1) {
	let r = n ? ji : t.emitsCache, i = r.get(e);
	if (i !== void 0) return i;
	let a = e.emits, o = {}, c = !1;
	if (!h(e)) {
		let r = (e) => {
			let n = Mi(e, t, !0);
			n && (c = !0, s(o, n));
		};
		!n && t.mixins.length && t.mixins.forEach(r), e.extends && r(e.extends), e.mixins && e.mixins.forEach(r);
	}
	return !a && !c ? (v(e) && r.set(e, null), null) : (d(a) ? a.forEach((e) => o[e] = null) : s(o, a), v(e) && r.set(e, o), o);
}
function Ni(e, t) {
	return !e || !a(t) ? !1 : (t = t.slice(2), t = t === "Once" ? t : t.replace(/Once$/, ""), u(e, t[0].toLowerCase() + t.slice(1)) || u(e, j(t)) || u(e, t));
}
function Pi(e) {
	let { type: t, vnode: n, proxy: r, withProxy: i, propsOptions: [a], slots: s, attrs: c, emit: l, render: u, renderCache: d, props: f, data: p, setupState: m, ctx: h, inheritAttrs: g } = e, _ = zn(e), v, y;
	try {
		if (n.shapeFlag & 4) {
			let e = i || r, t = e;
			v = za(u.call(t, e, d, f, m, p, h)), y = c;
		} else {
			let e = t;
			v = za(e.length > 1 ? e(f, {
				attrs: c,
				slots: s,
				emit: l
			}) : e(f, null)), y = t.props ? c : Ii(c);
		}
	} catch (t) {
		Sa.length = 0, vn(t, e, 1), v = X(K);
	}
	let b = v;
	if (y && g !== !1) {
		let e = Object.keys(y), { shapeFlag: t } = b;
		e.length && t & 7 && (a && e.some(o) && (y = Li(y, a)), b = Fa(b, y, !1, !0));
	}
	return n.dirs && (b = Fa(b, null, !1, !0), b.dirs = b.dirs ? b.dirs.concat(n.dirs) : n.dirs), n.transition && Sr(Qn(b.type) && xr(b) || b, n.transition), v = b, zn(_), v;
}
function Fi(e, t = !0) {
	let n;
	for (let t = 0; t < e.length; t++) {
		let r = e[t];
		if (ka(r)) {
			if (r.type !== K || r.children === "v-if") {
				if (n) return;
				n = r;
			}
		} else return;
	}
	return n;
}
var Ii = (e) => {
	let t;
	for (let n in e) (n === "class" || n === "style" || a(n)) && ((t ||= {})[n] = e[n]);
	return t;
}, Li = (e, t) => {
	let n = {};
	for (let r in e) o(r) && r.slice(9) in t || (n[r] = e[r]);
	return n;
};
function Ri(e, t, n) {
	let { props: r, children: i, component: a } = e, { props: o, children: s, patchFlag: c } = t, l = a.emitsOptions;
	if (t.dirs || t.transition) return !0;
	if (n && c >= 0) {
		if (c & 1024) return !0;
		if (c & 16) return r ? zi(r, o, l) : !!o;
		if (c & 8) {
			let e = t.dynamicProps;
			for (let t = 0; t < e.length; t++) {
				let n = e[t];
				if (Bi(o, r, n) && !Ni(l, n)) return !0;
			}
		}
	} else return (i || s) && (!s || !s.$stable) ? !0 : r === o ? !1 : r ? !o || zi(r, o, l) : !!o;
	return !1;
}
function zi(e, t, n) {
	let r = Object.keys(t);
	if (r.length !== Object.keys(e).length) return !0;
	for (let i = 0; i < r.length; i++) {
		let a = r[i];
		if (!u(e, a) || Bi(t, e, a) && !Ni(n, a)) return !0;
	}
	return !1;
}
function Bi(e, t, n) {
	let r = e[n], i = t[n];
	return n === "style" && v(r) && v(i) ? !ye(r, i) : r !== i;
}
function Vi({ vnode: e, parent: t, suspense: n }, r) {
	for (; t;) {
		let n = t.subTree;
		if (n.suspense && n.suspense.activeBranch === e && (n.suspense.vnode.el = n.el = r, e = n), n === e) (e = t.vnode).el = r, t = t.parent;
		else break;
	}
	n && n.activeBranch === e && (n.vnode.el = r);
}
var Hi = {}, Ui = () => Object.create(Hi), Wi = (e) => Object.getPrototypeOf(e) === Hi;
function Gi(e, t, n, r = !1) {
	let i = {}, a = Ui();
	e.propsDefaults = /* @__PURE__ */ Object.create(null), qi(e, t, i, a);
	for (let t in e.propsOptions[0]) t in i || (i[t] = void 0);
	e.props = n ? r ? i : /* @__PURE__ */ Bt(i) : e.type.props ? i : a, e.attrs = a;
}
function Ki(e, t, n, r) {
	let { props: i, attrs: a, vnode: { patchFlag: o } } = e, s = /* @__PURE__ */ R(i), [c] = e.propsOptions, l = !1;
	if ((r || o > 0) && !(o & 16)) {
		if (o & 8) {
			let n = e.vnode.dynamicProps;
			for (let r = 0; r < n.length; r++) {
				let o = n[r];
				if (Ni(e.emitsOptions, o)) continue;
				let d = t[o];
				if (c) {
					if (u(a, o)) d !== a[o] && (a[o] = d, l = !0);
					else {
						let t = k(o);
						i[t] = Ji(c, s, t, d, e, !1);
					}
				} else d !== a[o] && (a[o] = d, l = !0);
			}
		}
	} else {
		qi(e, t, i, a) && (l = !0);
		let r;
		for (let a in s) t && (u(t, a) || (r = j(a)) !== a && u(t, r)) || (c ? n && (n[a] !== void 0 || n[r] !== void 0) && (i[a] = Ji(c, s, a, void 0, e, !0)) : delete i[a]);
		if (a !== s) for (let e in a) t && u(t, e) || (delete a[e], l = !0);
	}
	l && nt(e.attrs, "set", "");
}
function qi(e, n, r, i) {
	let [a, o] = e.propsOptions, s = !1, c;
	if (n) for (let t in n) {
		if (T(t)) continue;
		let l = n[t], d;
		a && u(a, d = k(t)) ? !o || !o.includes(d) ? r[d] = l : (c ||= {})[d] = l : Ni(e.emitsOptions, t) || t in i && l === i[t] || (i[t] = l, s = !0);
	}
	if (o) {
		let n = /* @__PURE__ */ R(r), i = c || t;
		for (let t = 0; t < o.length; t++) {
			let s = o[t];
			r[s] = Ji(a, n, s, i[s], e, !u(i, s));
		}
	}
	return s;
}
function Ji(e, t, n, r, i, a) {
	let o = e[n];
	if (o != null) {
		let e = u(o, "default");
		if (e && r === void 0) {
			let e = o.default;
			if (o.type !== Function && !o.skipFactory && h(e)) {
				let { propsDefaults: a } = i;
				if (n in a) r = a[n];
				else {
					let o = Qa(i);
					r = a[n] = e.call(null, t), o();
				}
			} else r = e;
			i.ce && i.ce._setProp(n, r);
		}
		o[0] && (a && !e ? r = !1 : o[1] && (r === "" || r === j(n)) && (r = !0));
	}
	return r;
}
var Yi = /* @__PURE__ */ new WeakMap();
function Xi(e, r, i = !1) {
	let a = i ? Yi : r.propsCache, o = a.get(e);
	if (o) return o;
	let c = e.props, l = {}, f = [], p = !1;
	if (!h(e)) {
		let t = (e) => {
			p = !0;
			let [t, n] = Xi(e, r, !0);
			s(l, t), n && f.push(...n);
		};
		!i && r.mixins.length && r.mixins.forEach(t), e.extends && t(e.extends), e.mixins && e.mixins.forEach(t);
	}
	if (!c && !p) return v(e) && a.set(e, n), n;
	if (d(c)) for (let e = 0; e < c.length; e++) {
		let n = k(c[e]);
		Zi(n) && (l[n] = t);
	}
	else if (c) for (let e in c) {
		let t = k(e);
		if (Zi(t)) {
			let n = c[e], r = l[t] = d(n) || h(n) ? { type: n } : s({}, n), i = r.type, a = !1, o = !0;
			if (d(i)) for (let e = 0; e < i.length; ++e) {
				let t = i[e], n = h(t) && t.name;
				if (n === "Boolean") {
					a = !0;
					break;
				}
				n === "String" && (o = !1);
			}
			else a = h(i) && i.name === "Boolean";
			r[0] = a, r[1] = o, (a || u(r, "default")) && f.push(t);
		}
	}
	let m = [l, f];
	return v(e) && a.set(e, m), m;
}
function Zi(e) {
	return e[0] !== "$" && !T(e);
}
var Qi = (e) => e === "_" || e === "_ctx" || e === "$stable", $i = (e) => d(e) ? e.map(za) : [za(e)], ea = (e, t, n) => {
	if (t._n) return t;
	let r = Bn((...e) => $i(t(...e)), n);
	return r._c = !1, r;
}, ta = (e, t, n) => {
	let r = e._ctx;
	for (let n in e) {
		if (Qi(n)) continue;
		let i = e[n];
		if (h(i)) t[n] = ea(n, i, r);
		else if (i != null) {
			let e = $i(i);
			t[n] = () => e;
		}
	}
}, na = (e, t) => {
	let n = $i(t);
	e.slots.default = () => n;
}, ra = (e, t, n) => {
	for (let r in t) (n || !Qi(r)) && (e[r] = t[r]);
}, ia = (e, t, n) => {
	let r = e.slots = Ui();
	if (e.vnode.shapeFlag & 32) {
		let e = t._;
		e ? (ra(r, t, n), n && ne(r, "_", e, !0)) : ta(t, r);
	} else t && na(e, t);
}, aa = (e, n, r) => {
	let { vnode: i, slots: a } = e, o = !0, s = t;
	if (i.shapeFlag & 32) {
		let e = n._;
		e ? r && e === 1 ? o = !1 : ra(a, n, r) : (o = !n.$stable, ta(n, a)), s = n;
	} else n && (na(e, n), s = { default: 1 });
	if (o) for (let e in a) !Qi(e) && s[e] == null && delete a[e];
}, oa = ya;
function sa(e) {
	return ca(e);
}
function ca(e, i) {
	let a = oe();
	a.__VUE__ = !0;
	let { insert: o, remove: s, patchProp: c, createElement: l, createText: u, createComment: d, setText: f, setElementText: p, parentNode: m, nextSibling: h, setScopeId: g = r, insertStaticContent: _ } = e, v = (e, t, r, i = null, a = null, o = null, s = void 0, c = null, l = !!t.dynamicChildren) => {
		if (e === t) return;
		e && !Aa(e, t) && (i = me(e), ue(e, a, o, !0), e = null), t.patchFlag === -2 && (l = !1, t.dynamicChildren = null), t.dynamicChildren && e && e.dynamicChildren && e.dynamicChildren.hasOnce && (t.dynamicChildren === n && (t.dynamicChildren = []), t.dynamicChildren.hasOnce = !0);
		let { type: u, ref: d, shapeFlag: f } = t;
		switch (u) {
			case ba:
				y(e, t, r, i);
				break;
			case K:
				b(e, t, r, i);
				break;
			case xa:
				e ?? x(t, r, i, s);
				break;
			case G:
				ee(e, t, r, i, a, o, s, c, l);
				break;
			default: f & 1 ? w(e, t, r, i, a, o, s, c, l) : f & 6 ? te(e, t, r, i, a, o, s, c, l) : (f & 64 || f & 128) && u.process(e, t, r, i, a, o, s, c, l, ge);
		}
		d != null && a ? kr(d, e && e.ref, o, t || e, !t) : d == null && e && e.ref != null && kr(e.ref, null, o, e, !0);
	}, y = (e, t, n, r) => {
		if (e == null) o(t.el = u(t.children), n, r);
		else {
			let n = t.el = e.el;
			t.children !== e.children && f(n, t.children);
		}
	}, b = (e, t, n, r) => {
		e == null ? o(t.el = d(t.children || ""), n, r) : t.el = e.el;
	}, x = (e, t, n, r) => {
		[e.el, e.anchor] = _(e.children, t, n, r, e.el, e.anchor);
	}, S = ({ el: e, anchor: t }, n, r) => {
		let i;
		for (; e && e !== t;) i = h(e), o(e, n, r), e = i;
		o(t, n, r);
	}, C = ({ el: e, anchor: t }) => {
		let n;
		for (; e && e !== t;) n = h(e), s(e), e = n;
		s(t);
	}, w = (e, t, n, r, i, a, o, s, c) => {
		if (t.type === "svg" ? o = "svg" : t.type === "math" && (o = "mathml"), e == null) E(t, n, r, i, a, o, s, c);
		else {
			let n = e.el && e.el._isVueCE ? e.el : null;
			try {
				n && n._beginPatch(), k(e, t, i, a, o, s, c);
			} finally {
				n && n._endPatch();
			}
		}
	}, E = (e, t, n, r, i, a, s, u) => {
		let d, f, { props: m, shapeFlag: h, transition: g, dirs: _ } = e;
		if (d = e.el = l(e.type, a, m && m.is, m), h & 8 ? p(d, e.children) : h & 16 && O(e.children, d, null, r, i, la(e, a), s, u), _ && Hn(e, null, r, "created"), D(d, e, e.scopeId, s, r), m) {
			for (let e in m) e !== "value" && !T(e) && c(d, e, null, m[e], a, r);
			"value" in m && c(d, "value", null, m.value, a), (f = m.onVnodeBeforeMount) && Ua(f, r, e);
		}
		_ && Hn(e, null, r, "beforeMount");
		let v = da(i, g);
		v ? g.beforeEnter(d) : g && !g.persisted && (d[va] = !0), o(d, t, n), ((f = m && m.onVnodeMounted) || v || _) && oa(() => {
			try {
				f && Ua(f, r, e), v && g.enter(d), _ && Hn(e, null, r, "mounted");
			} finally {}
		}, i);
	}, D = (e, t, n, r, i) => {
		if (n && g(e, n), r) for (let t = 0; t < r.length; t++) g(e, r[t]);
		if (i) {
			let n = i.subTree;
			if (t === n || _a(n.type) && (n.ssContent === t || n.ssFallback === t)) {
				let t = i.vnode;
				D(e, t, t.scopeId, t.slotScopeIds, i.parent);
			}
		}
	}, O = (e, t, n, r, i, a, o, s, c = 0) => {
		for (let l = c; l < e.length; l++) {
			let c = e[l] = s ? Ba(e[l]) : za(e[l]);
			v(null, c, t, n, r, i, a, o, s);
		}
	}, k = (e, n, r, i, a, o, s) => {
		let l = n.el = e.el, { patchFlag: u, dynamicChildren: d, dirs: f } = n;
		u |= e.patchFlag & 16;
		let m = e.props || t, h = n.props || t, g;
		if (r && ua(r, !1), (g = h.onVnodeBeforeUpdate) && Ua(g, r, n, e), f && Hn(n, e, r, "beforeUpdate"), r && ua(r, !0), d && (!e.dynamicChildren || e.dynamicChildren.length !== d.length) && (u = 0, s = !1, d = null), (m.innerHTML && h.innerHTML == null || m.textContent && h.textContent == null) && p(l, ""), d ? A(e.dynamicChildren, d, l, r, i, la(n, a), o) : s || ae(e, n, l, null, r, i, la(n, a), o, !1), u > 0) {
			if (u & 16) j(l, m, h, r, a);
			else if (u & 2 && m.class !== h.class && c(l, "class", null, h.class, a), u & 4 && c(l, "style", m.style, h.style, a), u & 8) {
				let e = n.dynamicProps;
				for (let t = 0; t < e.length; t++) {
					let n = e[t], i = m[n], o = h[n];
					(o !== i || n === "value") && c(l, n, i, o, a, r);
				}
			}
			u & 1 && e.children !== n.children && p(l, n.children);
		} else !s && d == null && j(l, m, h, r, a);
		((g = h.onVnodeUpdated) || f) && oa(() => {
			g && Ua(g, r, n, e), f && Hn(n, e, r, "updated");
		}, i);
	}, A = (e, t, n, r, i, a, o) => {
		for (let s = 0; s < t.length; s++) {
			let c = e[s], l = t[s], u = c.el || ga(c), d = u && (c.type === G || !Aa(c, l) || c.shapeFlag & 198) ? m(u) : n;
			v(c, l, d, null, r, i, a, o, !0);
		}
	}, j = (e, n, r, i, a) => {
		if (n !== r) {
			if (n !== t) for (let t in n) !T(t) && !(t in r) && c(e, t, n[t], null, a, i);
			for (let t in r) {
				if (T(t)) continue;
				let o = r[t], s = n[t];
				o !== s && t !== "value" && c(e, t, s, o, a, i);
			}
			"value" in r && c(e, "value", n.value, r.value, a);
		}
	}, ee = (e, t, n, r, i, a, s, c, l) => {
		let d = t.el = e ? e.el : u(""), f = t.anchor = e ? e.anchor : u(""), { patchFlag: p, dynamicChildren: m, slotScopeIds: h } = t;
		h && (c = c ? c.concat(h) : h), e == null ? (o(d, n, r), o(f, n, r), O(t.children || [], n, f, i, a, s, c, l)) : p > 0 && p & 64 && m && e.dynamicChildren && e.dynamicChildren.length === m.length ? (A(e.dynamicChildren, m, n, i, a, s, c), (t.key != null || i && t === i.subTree) && fa(e, t, !0)) : ae(e, t, n, f, i, a, s, c, l);
	}, te = (e, t, n, r, i, a, o, s, c) => {
		t.slotScopeIds = s, e == null ? t.shapeFlag & 512 ? i.ctx.activate(t, n, r, o, c) : M(t, n, r, i, a, o, c) : ne(e, t, c);
	}, M = (e, t, n, r, i, a, o) => {
		let s = e.component = qa(e, r, i);
		if (Mr(e) && (s.ctx.renderer = ge), no(s, !1, o), s.asyncDep) {
			if (i && i.registerDep(s, re, o, a), !e.el) {
				let r = s.subTree = X(K);
				b(null, r, t, n), e.placeholder = r.el;
			}
		} else re(s, e, t, n, i, a, o);
	}, ne = (e, t, n) => {
		let r = t.component = e.component;
		if (Ri(e, t, n)) {
			if (r.asyncDep && !r.asyncResolved) {
				t.el = e.el, t.placeholder = e.placeholder, ie(r, t, n);
				return;
			}
			r.next = t, r.update();
		} else t.el = e.el, t.placeholder = e.placeholder, r.vnode = t;
	}, re = (e, t, n, r, i, a, o) => {
		let s = () => {
			if (e.isMounted) {
				let { next: t, bu: n, u: r, parent: s, vnode: c } = e;
				{
					let n = ma(e);
					if (n) {
						t && (t.el = c.el, ie(e, t, o)), n.asyncDep.then(() => {
							let t = () => {
								e.job.flags & 8 || (i && i.pendingBranch ? oa(t, i) : l());
							};
							t.flags = 48, oa(t, i);
						});
						return;
					}
				}
				let u = t, d;
				ua(e, !1), t ? (t.el = c.el, ie(e, t, o)) : t = c, n && N(n), (d = t.props && t.props.onVnodeBeforeUpdate) && Ua(d, s, t, c), ua(e, !0);
				let f = Pi(e), p = e.subTree;
				e.subTree = f, v(p, f, m(p.el || ga(p)), me(p), e, i, a), t.el = f.el, u === null && Vi(e, f.el), r && oa(r, i), (d = t.props && t.props.onVnodeUpdated) && oa(() => Ua(d, s, t, c), i);
			} else {
				let o, { el: s, props: c } = t, { bm: l, m: u, parent: d, root: f, type: p } = e, m = jr(t);
				if (ua(e, !1), l && N(l), !m && (o = c && c.onVnodeBeforeMount) && Ua(o, d, t), ua(e, !0), s && ve) {
					let t = () => {
						e.subTree = Pi(e), ve(s, e.subTree, e, i, null);
					};
					m && p.__asyncHydrate ? p.__asyncHydrate(s, e, t) : t();
				} else {
					f.ce && f.ce._hasShadowRoot() && f.ce._injectChildStyle(p, e.parent ? e.parent.type : void 0);
					let o = e.subTree = Pi(e);
					v(null, o, n, r, e, i, a), t.el = o.el;
				}
				if (u && oa(u, i), !m && (o = c && c.onVnodeMounted)) {
					let e = t;
					oa(() => Ua(o, d, e), i);
				}
				(t.shapeFlag & 256 || d && jr(d.vnode) && d.vnode.shapeFlag & 256) && e.a && oa(e.a, i), e.isMounted = !0, t = n = r = null;
			}
		};
		e.scope.on();
		let c = e.effect = new Ae(s);
		e.scope.off();
		let l = e.update = c.run.bind(c), u = e.job = c.runIfDirty.bind(c);
		u.i = e, u.id = e.uid, c.scheduler = () => kn(u), ua(e, !0), l();
	}, ie = (e, t, n) => {
		t.component = e;
		let r = e.vnode.props;
		e.vnode = t, e.next = null, Ki(e, t.props, r, n), aa(e, t.children, n), Ge(), Mn(e), Ke();
	}, ae = (e, t, n, r, i, a, o, s, c = !1) => {
		let l = e && e.children, u = e ? e.shapeFlag : 0, d = t.children, { patchFlag: f, shapeFlag: m } = t;
		if (f > 0) {
			if (f & 128) {
				ce(l, d, n, r, i, a, o, s, c);
				return;
			}
			if (f & 256) {
				se(l, d, n, r, i, a, o, s, c);
				return;
			}
		}
		m & 8 ? (u & 16 && pe(l, i, a), d !== l && p(n, d)) : u & 16 ? m & 16 ? ce(l, d, n, r, i, a, o, s, c) : pe(l, i, a, !0) : (u & 8 && p(n, ""), m & 16 && O(d, n, r, i, a, o, s, c));
	}, se = (e, t, r, i, a, o, s, c, l) => {
		e ||= n, t ||= n;
		let u = e.length, d = t.length, f = Math.min(u, d), p = 0;
		for (; p < f; p++) {
			let n = t[p] = l ? Ba(t[p]) : za(t[p]);
			v(e[p], n, r, null, a, o, s, c, l);
		}
		u > d ? pe(e, a, o, !0, !1, f) : O(t, r, i, a, o, s, c, l, f);
	}, ce = (e, t, r, i, a, o, s, c, l) => {
		let u = 0, d = t.length, f = e.length - 1, p = d - 1;
		for (; u <= f && u <= p;) {
			let n = e[u], i = t[u] = l ? Ba(t[u]) : za(t[u]);
			if (Aa(n, i)) v(n, i, r, null, a, o, s, c, l);
			else break;
			u++;
		}
		for (; u <= f && u <= p;) {
			let n = e[f], i = t[p] = l ? Ba(t[p]) : za(t[p]);
			if (Aa(n, i)) v(n, i, r, null, a, o, s, c, l);
			else break;
			f--, p--;
		}
		if (u > f) {
			if (u <= p) {
				let e = p + 1, n = e < d ? t[e].el : i;
				for (; u <= p;) v(null, t[u] = l ? Ba(t[u]) : za(t[u]), r, n, a, o, s, c, l), u++;
			}
		} else if (u > p) for (; u <= f;) ue(e[u], a, o, !0), u++;
		else {
			let m = u, h = u, g = /* @__PURE__ */ new Map();
			for (u = h; u <= p; u++) {
				let e = t[u] = l ? Ba(t[u]) : za(t[u]);
				e.key != null && g.set(e.key, u);
			}
			let _, y = 0, b = p - h + 1, x = !1, S = 0, C = Array(b);
			for (u = 0; u < b; u++) C[u] = 0;
			for (u = m; u <= f; u++) {
				let n = e[u];
				if (y >= b) {
					ue(n, a, o, !0);
					continue;
				}
				let i;
				if (n.key != null) i = g.get(n.key);
				else for (_ = h; _ <= p; _++) if (C[_ - h] === 0 && Aa(n, t[_])) {
					i = _;
					break;
				}
				i === void 0 ? ue(n, a, o, !0) : (C[i - h] = u + 1, i >= S ? S = i : x = !0, v(n, t[i], r, null, a, o, s, c, l), y++);
			}
			let w = x ? pa(C) : n;
			for (_ = w.length - 1, u = b - 1; u >= 0; u--) {
				let e = h + u, n = t[e], f = t[e + 1], p = e + 1 < d ? f.el || ga(f) : i;
				C[u] === 0 ? v(null, n, r, p, a, o, s, c, l) : x && (_ < 0 || u !== w[_] ? le(n, r, p, 2) : _--);
			}
		}
	}, le = (e, t, n, r, i = null) => {
		let { el: a, type: c, transition: l, children: u, shapeFlag: d } = e;
		if (d & 6) le(e.component.subTree, t, n, r);
		else if (d & 128) e.suspense.move(t, n, r);
		else if (d & 64) c.move(e, t, n, ge);
		else if (c === G) {
			o(a, t, n);
			for (let e = 0; e < u.length; e++) le(u[e], t, n, r);
			o(e.anchor, t, n);
		} else if (c === xa) S(e, t, n);
		else if (r !== 2 && d & 1 && l) {
			if (r === 0) l.persisted && !a[ur] ? o(a, t, n) : (l.beforeEnter(a), o(a, t, n), oa(() => l.enter(a), i));
			else {
				let { leave: r, delayLeave: i, afterLeave: c } = l, u = () => {
					e.ctx.isUnmounted ? s(a) : o(a, t, n);
				}, d = () => {
					let e = a._isLeaving || !!a[ur];
					a._isLeaving && a[ur](!0), l.persisted && !e ? u() : r(a, () => {
						u(), c && c();
					});
				};
				i ? i(a, u, d) : d();
			}
		} else o(a, t, n);
	}, ue = (e, t, n, r = !1, i = !1) => {
		let { type: a, props: o, ref: s, children: c, dynamicChildren: l, shapeFlag: u, patchFlag: d, dirs: f, cacheIndex: p, memo: m } = e;
		if ((d === -2 || l && l.hasOnce) && (i = !1), s != null && (Ge(), kr(s, null, n, e, !0), Ke()), p == null || e.ctx && e.ctx !== t || (t.renderCache[p] = void 0), u & 256 && t.ctx.deactivate(e)) return;
		let h = u & 1 && f, g = !jr(e), _;
		if (g && (_ = o && o.onVnodeBeforeUnmount) && Ua(_, t, e), u & 6) fe(e.component, n, r);
		else {
			if (u & 128) {
				e.suspense.unmount(n, r);
				return;
			}
			h && Hn(e, null, t, "beforeUnmount"), u & 64 ? e.type.remove(e, t, n, ge, r) : l && !l.hasOnce && (a !== G || d > 0 && d & 64) ? pe(l, t, n, !1, !0) : (a === G && d & 384 || !i && u & 16) && pe(c, t, n), r && de(e);
		}
		let v = m != null && p == null;
		(g && (_ = o && o.onVnodeUnmounted) || h || v) && oa(() => {
			_ && Ua(_, t, e), h && Hn(e, null, t, "unmounted"), v && (e.el = null);
		}, n);
	}, de = (e) => {
		let { type: t, el: n, anchor: r, transition: i } = e, a = t === G;
		if (a && !i) {
			P(n, r);
			return;
		}
		if (t === xa) {
			C(e), i && !i.persisted && i.afterLeave && i.afterLeave();
			return;
		}
		let o = a ? wr(e) : e, c = () => {
			a ? m(n) && P(n, r) : s(n), i && !i.persisted && i.afterLeave && i.afterLeave();
		};
		if (o && o.shapeFlag & 1 && i && !i.persisted) {
			let { leave: e, delayLeave: t } = i, n = o.el, r = () => e(n, c);
			t ? t(n, c, r) : r();
		} else c();
	}, P = (e, t) => {
		let n;
		for (; e !== t;) n = h(e), s(e), e = n;
		s(t);
	}, fe = (e, t, n) => {
		let { bum: r, scope: i, job: a, subTree: o, um: s, m: c, a: l } = e;
		ha(c), ha(l), r && N(r), i.stop(), a ? (a.flags |= 8, ue(o, e, t, n)) : o && (o.transition = e.vnode.transition, ue(o, e, t, n)), s && oa(s, t);
		let u = () => {
			e.isUnmounted = !0;
		};
		u.flags = 16, oa(u, t);
	}, pe = (e, t, n, r = !1, i = !1, a = 0) => {
		for (let o = a; o < e.length; o++) ue(e[o], t, n, r, i);
	}, me = (e) => {
		if (e.shapeFlag & 6) return me(e.component.subTree);
		if (e.shapeFlag & 128) return e.suspense.next();
		let t = h(e.anchor || e.el), n = t && t[Zn];
		return n ? h(n) : t;
	}, he = (e, t, n) => {
		Fn(() => {
			e == null ? t._vnode && ue(t._vnode, null, null, !0) : v(t._vnode || null, e, t, null, null, null, n), t._vnode = e;
		}, e && t._vnode ? void 0 : e && e.component ? e.component.uid : Ka());
	}, ge = {
		p: v,
		um: ue,
		m: le,
		r: de,
		mt: M,
		mc: O,
		pc: ae,
		pbc: A,
		n: me,
		o: e
	}, _e, ve;
	return i && ([_e, ve] = i(ge)), {
		render: he,
		hydrate: _e,
		createApp: Di(he, _e)
	};
}
function la({ type: e, props: t }, n) {
	return n === "svg" && e === "foreignObject" || n === "mathml" && e === "annotation-xml" && t && t.encoding && t.encoding.includes("html") ? void 0 : n;
}
function ua({ effect: e, job: t }, n) {
	n ? (e.flags |= 32, t.flags |= 4) : (e.flags &= -33, t.flags &= -5);
}
function da(e, t) {
	return (!e || e && !e.pendingBranch) && t && !t.persisted;
}
function fa(e, t, n = !1) {
	let r = e.children, i = t.children;
	if (d(r) && d(i)) for (let e = 0; e < r.length; e++) {
		let t = r[e], a = i[e];
		a.shapeFlag & 1 && !a.dynamicChildren && ((a.patchFlag <= 0 || a.patchFlag === 32) && (a = i[e] = Ba(i[e]), a.el = t.el), !n && a.patchFlag !== -2 && fa(t, a)), a.type === ba && (a.patchFlag === -1 && (a = i[e] = Ba(a)), a.el = t.el), a.type === K && !a.el && (a.el = t.el);
	}
}
function pa(e) {
	let t = e.slice(), n = [0], r, i, a, o, s, c = e.length;
	for (r = 0; r < c; r++) {
		let c = e[r];
		if (c !== 0) {
			if (i = n[n.length - 1], e[i] < c) {
				t[r] = i, n.push(r);
				continue;
			}
			for (a = 0, o = n.length - 1; a < o;) s = a + o >> 1, e[n[s]] < c ? a = s + 1 : o = s;
			c < e[n[a]] && (a > 0 && (t[r] = n[a - 1]), n[a] = r);
		}
	}
	for (a = n.length, o = n[a - 1]; a-- > 0;) n[a] = o, o = t[o];
	return n;
}
function ma(e) {
	let t = e.subTree.component;
	if (t) return t.asyncDep && !t.asyncResolved ? t : ma(t);
}
function ha(e) {
	if (e) for (let t = 0; t < e.length; t++) e[t].flags |= 8;
}
function ga(e) {
	if (e.placeholder) return e.placeholder;
	let t = e.component;
	if (t) return ga(t.subTree);
	let n = e.suspense;
	return n && n.activeBranch ? ga(n.activeBranch) : null;
}
var _a = (e) => e.__isSuspense, va = /* @__PURE__ */ Symbol("_deferredEnter");
function ya(e, t) {
	t && t.pendingBranch ? d(e) ? t.effects.push(...e) : t.effects.push(e) : jn(e);
}
var G = /* @__PURE__ */ Symbol.for("v-fgt"), ba = /* @__PURE__ */ Symbol.for("v-txt"), K = /* @__PURE__ */ Symbol.for("v-cmt"), xa = /* @__PURE__ */ Symbol.for("v-stc"), Sa = [], Ca = null;
function q(e = !1) {
	Sa.push(Ca = e ? null : []);
}
function wa() {
	Sa.pop(), Ca = Sa[Sa.length - 1] || null;
}
var Ta = 1;
function Ea(e, t = !1) {
	Ta += e, e < 0 && Ca && t && (Ca.hasOnce = !0);
}
function Da(e) {
	return e.dynamicChildren = Ta > 0 ? Ca || n : null, wa(), Ta > 0 && Ca && Ca.push(e), e;
}
function J(e, t, n, r, i, a) {
	return Da(Y(e, t, n, r, i, a, !0));
}
function Oa(e, t, n, r, i) {
	return Da(X(e, t, n, r, i, !0));
}
function ka(e) {
	return e ? e.__v_isVNode === !0 : !1;
}
function Aa(e, t) {
	return e.type === t.type && e.key === t.key;
}
var ja = ({ key: e }) => e ?? null, Ma = ({ ref: e, ref_key: t, ref_for: n }) => (typeof e == "number" && (e = "" + e), e == null ? null : g(e) || /* @__PURE__ */ z(e) || h(e) ? {
	i: H,
	r: e,
	k: t,
	f: !!n
} : e);
function Y(e, t = null, n = null, r = 0, i = null, a = e === G ? 0 : 1, o = !1, s = !1) {
	let c = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e,
		props: t,
		key: t && ja(t),
		ref: t && Ma(t),
		scopeId: Rn,
		slotScopeIds: null,
		children: n,
		component: null,
		suspense: null,
		ssContent: null,
		ssFallback: null,
		dirs: null,
		transition: null,
		el: null,
		anchor: null,
		target: null,
		targetStart: null,
		targetAnchor: null,
		staticCount: 0,
		shapeFlag: a,
		patchFlag: r,
		dynamicProps: i,
		dynamicChildren: null,
		appContext: null,
		ctx: H
	};
	return s ? (Va(c, n), a & 128 && e.normalize(c)) : n && (c.shapeFlag |= g(n) ? 8 : 16), Ta > 0 && !o && Ca && (c.patchFlag > 0 || a & 6) && c.patchFlag !== 32 && Ca.push(c), c;
}
var X = Na;
function Na(e, t = null, n = null, r = 0, i = null, a = !1) {
	if (e && e !== Xr || (e = K), ka(e)) {
		let r = Fa(e, t, !0);
		return n && Va(r, n), Ta > 0 && !a && Ca && (r.shapeFlag & 6 ? Ca[Ca.indexOf(e)] = r : Ca.push(r)), r.patchFlag = -2, r;
	}
	if (fo(e) && (e = e.__vccOpts), t) {
		t = Pa(t);
		let { class: e, style: n } = t;
		e && !g(e) && (t.class = P(e)), v(n) && (/* @__PURE__ */ Kt(n) && !d(n) && (n = s({}, n)), t.style = se(n));
	}
	let o = g(e) ? 1 : _a(e) ? 128 : Qn(e) ? 64 : v(e) ? 4 : h(e) ? 2 : 0;
	return Y(e, t, n, r, i, o, a, !0);
}
function Pa(e) {
	return e ? /* @__PURE__ */ Kt(e) ? s({}, e) : Wi(e) ? s({}, e[oo] || e) : e : null;
}
function Fa(e, t, n = !1, r = !1) {
	let { props: i, ref: a, patchFlag: o, children: s, transition: c } = e, l = t ? Ha(i || {}, t) : i, u = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e.type,
		props: l,
		key: l && ja(l),
		ref: t && t.ref ? n && a ? d(a) ? a.concat(Ma(t)) : [a, Ma(t)] : Ma(t) : a,
		scopeId: e.scopeId,
		slotScopeIds: e.slotScopeIds,
		children: s,
		target: e.target,
		targetStart: e.targetStart,
		targetAnchor: e.targetAnchor,
		staticCount: e.staticCount,
		shapeFlag: e.shapeFlag,
		patchFlag: t && e.type !== G ? o === -1 ? 16 : o | 16 : o,
		dynamicProps: e.dynamicProps,
		dynamicChildren: e.dynamicChildren,
		appContext: e.appContext,
		dirs: e.dirs,
		transition: c,
		component: e.component,
		suspense: e.suspense,
		ssContent: e.ssContent && Fa(e.ssContent),
		ssFallback: e.ssFallback && Fa(e.ssFallback),
		placeholder: e.placeholder,
		el: e.el,
		anchor: e.anchor,
		ctx: e.ctx,
		ce: e.ce,
		cacheIndex: e.cacheIndex
	};
	return c && r && Sr(u, c.clone(u)), u;
}
function Ia(e = " ", t = 0) {
	return X(ba, null, e, t);
}
function La(e, t) {
	let n = X(xa, null, e);
	return n.staticCount = t, n;
}
function Ra(e = "", t = !1) {
	return t ? (q(), Oa(K, null, e)) : X(K, null, e);
}
function za(e) {
	return e == null || typeof e == "boolean" ? X(K) : d(e) ? X(G, null, e.slice()) : ka(e) ? Ba(e) : X(ba, null, String(e));
}
function Ba(e) {
	return e.el === null && e.patchFlag !== -1 || e.memo ? e : Fa(e);
}
function Va(e, t) {
	let n = 0, { shapeFlag: r } = e;
	if (t == null) t = null;
	else if (d(t)) n = 16;
	else if (typeof t == "object") {
		if (r & 65) {
			let n = t.default;
			n && (n._c && (n._d = !1), Va(e, n()), n._c && (n._d = !0));
			return;
		}
		{
			n = 32;
			let r = t._;
			!r && !Wi(t) ? t._ctx = H : r === 3 && H && (H.slots._ === 1 ? t._ = 1 : (t._ = 2, e.patchFlag |= 1024));
		}
	} else if (h(t)) {
		if (r & 65) {
			Va(e, { default: t });
			return;
		}
		t = {
			default: t,
			_ctx: H
		}, n = 32;
	} else t = String(t), r & 64 ? (n = 16, t = [Ia(t)]) : n = 8;
	e.children = t, e.shapeFlag |= n;
}
function Ha(...e) {
	let t = {};
	for (let n = 0; n < e.length; n++) {
		let r = e[n];
		for (let e in r) if (e === "class") t.class !== r.class && (t.class = P([t.class, r.class]));
		else if (e === "style") t.style = se([t.style, r.style]);
		else if (a(e)) {
			let n = t[e], i = r[e];
			i && n !== i && !(d(n) && n.includes(i)) ? t[e] = n ? [].concat(n, i) : i : i == null && n == null && !o(e) && (t[e] = i);
		} else e !== "" && (t[e] = r[e]);
	}
	return t;
}
function Ua(e, t, n, r = null) {
	_n(e, t, 7, [n, r]);
}
var Wa = /* @__PURE__ */ Ti(), Ga = 0;
function Ka() {
	return Ga;
}
function qa(e, n, r) {
	let i = e.type, a = (n ? n.appContext : e.appContext) || Wa, o = {
		uid: Ga++,
		vnode: e,
		type: i,
		parent: n,
		appContext: a,
		root: null,
		next: null,
		subTree: null,
		effect: null,
		update: null,
		job: null,
		scope: new Ee(!0),
		render: null,
		proxy: null,
		exposed: null,
		exposeProxy: null,
		withProxy: null,
		provides: n ? n.provides : Object.create(a.provides),
		ids: n ? n.ids : [
			"",
			0,
			0
		],
		accessCache: null,
		renderCache: [],
		components: null,
		directives: null,
		propsOptions: Xi(i, a),
		emitsOptions: Mi(i, a),
		emit: null,
		emitted: null,
		propsDefaults: t,
		inheritAttrs: i.inheritAttrs,
		ctx: t,
		data: t,
		props: t,
		attrs: t,
		slots: t,
		refs: t,
		setupState: t,
		setupContext: null,
		suspense: r,
		suspenseId: r ? r.pendingId : 0,
		asyncDep: null,
		asyncResolved: !1,
		isMounted: !1,
		isUnmounted: !1,
		isDeactivated: !1,
		bc: null,
		c: null,
		bm: null,
		m: null,
		bu: null,
		u: null,
		um: null,
		bum: null,
		da: null,
		a: null,
		rtg: null,
		rtc: null,
		ec: null,
		sp: null
	};
	return o.ctx = { _: o }, o.root = n ? n.root : o, o.emit = Ai.bind(null, o), e.ce && e.ce(o), o;
}
var Ja = null, Ya = () => Ja || H, Xa, Za;
{
	let e = oe(), t = (t, n) => {
		let r;
		return (r = e[t]) || (r = e[t] = []), r.push(n), (e) => {
			r.length > 1 ? r.forEach((t) => t(e)) : r[0](e);
		};
	};
	Xa = t("__VUE_INSTANCE_SETTERS__", (e) => Ja = e), Za = t("__VUE_SSR_SETTERS__", (e) => to = e);
}
var Qa = (e) => {
	let t = Ja;
	return Xa(e), e.scope.on(), () => {
		e.scope.off(), Xa(t);
	};
}, $a = () => {
	Ja && Ja.scope.off(), Xa(null);
};
function eo(e) {
	return e.vnode.shapeFlag & 4;
}
var to = !1;
function no(e, t = !1, n = !1) {
	t && Za(t);
	let { props: r, children: i } = e.vnode, a = eo(e);
	Gi(e, r, a, t), ia(e, i, n || t);
	let o = a ? ro(e, t) : void 0;
	return t && Za(!1), o;
}
function ro(e, t) {
	let n = e.type;
	e.accessCache = /* @__PURE__ */ Object.create(null), e.proxy = new Proxy(e.ctx, oi);
	let { setup: r } = n;
	if (r) {
		Ge();
		let n = e.setupContext = r.length > 1 ? co(e) : null, i = Qa(e), a = gn(r, e, 0, [e.props, n]), o = y(a);
		if (Ke(), i(), (o || e.sp) && !jr(e) && Er(e), o) {
			if (a.then($a, $a), t) return a.then((n) => {
				Za(!0);
				try {
					io(e, n, t);
				} finally {
					Za(!1);
				}
			}).catch((t) => {
				vn(t, e, 0, void 0, !0), e.ssrRender = (e, t) => t("<!---->");
			});
			e.asyncDep = a;
		} else io(e, a, t);
	} else ao(e, t);
}
function io(e, t, n) {
	h(t) ? e.type.__ssrInlineRender ? e.ssrRender = t : e.render = t : v(t) && (e.setupState = tn(t)), ao(e, n);
}
function ao(e, t, n) {
	let i = e.type;
	e.render ||= i.render || r;
	{
		let t = Qa(e);
		Ge();
		try {
			di(e);
		} finally {
			Ke(), t();
		}
	}
}
var oo = /* @__PURE__ */ Symbol(), so = { get(e, t) {
	return L(e, "get", ""), t === oo ? e : e[t];
} };
function co(e) {
	return {
		attrs: new Proxy(e.attrs, so),
		slots: e.slots,
		emit: e.emit,
		expose: (t) => {
			e.exposed = t || {};
		}
	};
}
function lo(e) {
	return e.exposed ? e.exposeProxy ||= new Proxy(tn(qt(e.exposed)), {
		get(t, n) {
			if (n in t) return t[n];
			if (n in ii) return ii[n](e);
		},
		has(e, t) {
			return t in e || t in ii;
		}
	}) : e.proxy;
}
function uo(e, t = !0) {
	return h(e) ? e.displayName || e.name : e.name || t && e.__name;
}
function fo(e) {
	return h(e) && "__vccOpts" in e;
}
var Z = (e, t) => /* @__PURE__ */ ln(e, t, to);
function po(e, t, n) {
	try {
		Ea(-1);
		let r = arguments.length;
		return r === 2 ? v(t) && !d(t) ? ka(t) ? X(e, null, [t]) : X(e, t) : X(e, null, t) : (r > 3 ? n = Array.prototype.slice.call(arguments, 2) : r === 3 && ka(n) && (n = [n]), X(e, t, n));
	} finally {
		Ea(1);
	}
}
var mo = "3.5.47", ho = r, go = void 0, _o = typeof window < "u" && window.trustedTypes;
if (_o) try {
	go = /* @__PURE__ */ _o.createPolicy("vue", { createHTML: (e) => e });
} catch {}
var vo = go ? (e) => go.createHTML(e) : (e) => e, yo = "http://www.w3.org/2000/svg", bo = "http://www.w3.org/1998/Math/MathML", xo = typeof document < "u" ? document : null, So = xo && /* @__PURE__ */ xo.createElement("template"), Co = {
	insert: (e, t, n) => {
		t.insertBefore(e, n || null);
	},
	remove: (e) => {
		let t = e.parentNode;
		t && t.removeChild(e);
	},
	createElement: (e, t, n, r) => {
		let i = t === "svg" ? xo.createElementNS(yo, e) : t === "mathml" ? xo.createElementNS(bo, e) : n ? xo.createElement(e, { is: n }) : xo.createElement(e);
		return e === "select" && r && r.multiple != null && i.setAttribute("multiple", r.multiple), i;
	},
	createText: (e) => xo.createTextNode(e),
	createComment: (e) => xo.createComment(e),
	setText: (e, t) => {
		e.nodeValue = t;
	},
	setElementText: (e, t) => {
		e.textContent = t;
	},
	parentNode: (e) => e.parentNode,
	nextSibling: (e) => e.nextSibling,
	querySelector: (e) => xo.querySelector(e),
	setScopeId(e, t) {
		e.setAttribute(t, "");
	},
	insertStaticContent(e, t, n, r, i, a) {
		let o = n ? n.previousSibling : t.lastChild;
		if (i && (i === a || i.nextSibling)) for (; t.insertBefore(i.cloneNode(!0), n), i !== a && (i = i.nextSibling););
		else {
			So.innerHTML = vo(r === "svg" ? `<svg>${e}</svg>` : r === "mathml" ? `<math>${e}</math>` : e);
			let i = So.content;
			if (r === "svg" || r === "mathml") {
				let e = i.firstChild;
				for (; e.firstChild;) i.appendChild(e.firstChild);
				i.removeChild(e);
			}
			t.insertBefore(i, n);
		}
		return [o ? o.nextSibling : t.firstChild, n ? n.previousSibling : t.lastChild];
	}
}, wo = "transition", To = "animation", Eo = /* @__PURE__ */ Symbol("_vtc"), Do = {
	name: String,
	type: String,
	css: {
		type: Boolean,
		default: !0
	},
	duration: [
		String,
		Number,
		Object
	],
	enterFromClass: String,
	enterActiveClass: String,
	enterToClass: String,
	appearFromClass: String,
	appearActiveClass: String,
	appearToClass: String,
	leaveFromClass: String,
	leaveActiveClass: String,
	leaveToClass: String
}, Oo = /* @__PURE__ */ s({}, mr, Do), ko = /* @__PURE__ */ ((e) => (e.displayName = "Transition", e.props = Oo, e))((e, { slots: t }) => po(_r, Mo(e), t)), Ao = (e, t = []) => {
	d(e) ? e.forEach((e) => e(...t)) : e && e(...t);
}, jo = (e) => e ? d(e) ? e.some((e) => e.length > 1) : e.length > 1 : !1;
function Mo(e) {
	let t = {};
	for (let n in e) n in Do || (t[n] = e[n]);
	if (e.css === !1) return t;
	let { name: n = "v", type: r, duration: i, enterFromClass: a = `${n}-enter-from`, enterActiveClass: o = `${n}-enter-active`, enterToClass: c = `${n}-enter-to`, appearFromClass: l = a, appearActiveClass: u = o, appearToClass: d = c, leaveFromClass: f = `${n}-leave-from`, leaveActiveClass: p = `${n}-leave-active`, leaveToClass: m = `${n}-leave-to` } = e, h = No(i), g = h && h[0], _ = h && h[1], { onBeforeEnter: v, onEnter: y, onEnterCancelled: b, onLeave: x, onLeaveCancelled: S, onBeforeAppear: C = v, onAppear: w = y, onAppearCancelled: T = b } = t, E = (e, t, n, r) => {
		e._enterResolve = void 0, e._enterCancelled = r, Io(e, t ? d : c), Io(e, t ? u : o), n && n();
	}, D = (e, t) => {
		e._leaveResolve = void 0, e._isLeaving = !1, Io(e, f), Io(e, m), Io(e, p), t && t();
	}, O = (e) => (t, n) => {
		let i = e ? w : y, o = () => {
			t._enterResolve === o && E(t, e, n);
		};
		t._enterResolve = o, Ao(i, [t, o]), Lo(() => {
			Io(t, e ? l : a), t._enterResolve === o && (Fo(t, e ? d : c), jo(i) || zo(t, r, g, o));
		});
	};
	return s(t, {
		onBeforeEnter(e) {
			Ao(v, [e]), Fo(e, a), Fo(e, o);
		},
		onBeforeAppear(e) {
			Ao(C, [e]), Fo(e, l), Fo(e, u);
		},
		onEnter: O(!1),
		onAppear: O(!0),
		onLeave(e, t) {
			e._isLeaving = !0;
			let n = () => {
				e._leaveResolve === n && D(e, t);
			};
			e._leaveResolve = n, Fo(e, f), e._enterCancelled ? (Fo(e, p), Uo(e)) : (Uo(e), Fo(e, p)), Lo(() => {
				e._leaveResolve === n && (Io(e, f), Fo(e, m), jo(x) || zo(e, r, _, n));
			}), Ao(x, [e, n]);
		},
		onEnterCancelled(e) {
			E(e, !1, void 0, !0), Ao(b, [e]);
		},
		onAppearCancelled(e) {
			E(e, !0, void 0, !0), Ao(T, [e]);
		},
		onLeaveCancelled(e) {
			D(e), Ao(S, [e]);
		}
	});
}
function No(e) {
	if (e == null) return null;
	if (v(e)) return [Po(e.enter), Po(e.leave)];
	{
		let t = Po(e);
		return [t, t];
	}
}
function Po(e) {
	return ie(e);
}
function Fo(e, t) {
	t.split(/\s+/).forEach((t) => t && e.classList.add(t)), (e[Eo] || (e[Eo] = /* @__PURE__ */ new Set())).add(t);
}
function Io(e, t) {
	t.split(/\s+/).forEach((t) => t && e.classList.remove(t));
	let n = e[Eo];
	n && (n.delete(t), n.size || (e[Eo] = void 0));
}
function Lo(e) {
	requestAnimationFrame(() => {
		requestAnimationFrame(e);
	});
}
var Ro = 0;
function zo(e, t, n, r) {
	let i = e._endId = ++Ro, a = () => {
		i === e._endId && r();
	};
	if (n != null) return setTimeout(a, n);
	let { type: o, timeout: s, propCount: c } = Bo(e, t);
	if (!o) return r();
	let l = o + "end", u = 0, d = () => {
		e.removeEventListener(l, f), a();
	}, f = (t) => {
		t.target === e && ++u >= c && d();
	};
	setTimeout(() => {
		u < c && d();
	}, s + 1), e.addEventListener(l, f);
}
function Bo(e, t) {
	let n = window.getComputedStyle(e), r = (e) => (n[e] || "").split(", "), i = r(`${wo}Delay`), a = r(`${wo}Duration`), o = Vo(i, a), s = r(`${To}Delay`), c = r(`${To}Duration`), l = Vo(s, c), u = null, d = 0, f = 0;
	t === wo ? o > 0 && (u = wo, d = o, f = a.length) : t === To ? l > 0 && (u = To, d = l, f = c.length) : (d = Math.max(o, l), u = d > 0 ? o > l ? wo : To : null, f = u ? u === wo ? a.length : c.length : 0);
	let p = u === wo && /\b(?:transform|all)(?:,|$)/.test(r(`${wo}Property`).toString());
	return {
		type: u,
		timeout: d,
		propCount: f,
		hasTransform: p
	};
}
function Vo(e, t) {
	for (; e.length < t.length;) e = e.concat(e);
	return Math.max(...t.map((t, n) => Ho(t) + Ho(e[n])));
}
function Ho(e) {
	return e === "auto" ? 0 : Number(e.slice(0, -1).replace(",", ".")) * 1e3;
}
function Uo(e) {
	return (e ? e.ownerDocument : document).body.offsetHeight;
}
function Wo(e, t, n) {
	let r = e[Eo];
	r && (t = (t ? [t, ...r] : [...r]).join(" ")), t == null ? e.removeAttribute("class") : n ? e.setAttribute("class", t) : e.className = t;
}
var Go = /* @__PURE__ */ Symbol("_vod"), Ko = /* @__PURE__ */ Symbol("_vsh"), qo = {
	name: "show",
	beforeMount(e, { value: t }, { transition: n }) {
		e[Go] = e.style.display === "none" ? "" : e.style.display, n && t ? n.beforeEnter(e) : Jo(e, t);
	},
	mounted(e, { value: t }, { transition: n }) {
		n && t && n.enter(e);
	},
	updated(e, { value: t, oldValue: n }, { transition: r }) {
		!t != !n && (r ? t ? (r.beforeEnter(e), Jo(e, !0), r.enter(e)) : r.leave(e, () => {
			Jo(e, !1);
		}) : Jo(e, t));
	},
	beforeUnmount(e, { value: t }) {
		Jo(e, t);
	}
};
function Jo(e, t) {
	e.style.display = t ? e[Go] : "none", e[Ko] = !t;
}
var Yo = /* @__PURE__ */ Symbol(""), Xo = /(?:^|;)\s*display\s*:/;
function Zo(e, t, n) {
	let r = e.style, i = g(n), a = !1;
	if (n && !i) {
		if (t) {
			if (g(t)) for (let e of t.split(";")) {
				let t = e.slice(0, e.indexOf(":")).trim();
				n[t] ?? $o(r, t, "");
			}
			else for (let e in t) n[e] ?? $o(r, e, "");
		}
		for (let i in n) {
			i === "display" && (a = !0);
			let o = n[i];
			o == null ? $o(r, i, "") : rs(e, i, !g(t) && t ? t[i] : void 0, o) || $o(r, i, o);
		}
	} else if (i) {
		if (t !== n) {
			let e = r[Yo];
			e && (n += ";" + e), r.cssText = n, a = Xo.test(n);
		}
	} else t && e.removeAttribute("style");
	Go in e && (i && t === n || (e[Go] = a ? r.display : ""), e[Ko] && (r.display = "none"));
}
var Qo = /\s*!important$/;
function $o(e, t, n) {
	if (d(n)) n.forEach((n) => $o(e, t, n));
	else if (n ??= "", t.startsWith("--")) Qo.test(n) ? e.setProperty(t, n.replace(Qo, ""), "important") : e.setProperty(t, n);
	else {
		let r = ns(e, t);
		Qo.test(n) ? e.setProperty(j(r), n.replace(Qo, ""), "important") : e[r] = n;
	}
}
var es = [
	"Webkit",
	"Moz",
	"ms"
], ts = {};
function ns(e, t) {
	let n = ts[t];
	if (n) return n;
	let r = k(t);
	if (r !== "filter" && r in e) return ts[t] = r;
	r = ee(r);
	for (let n = 0; n < es.length; n++) {
		let i = es[n] + r;
		if (i in e) return ts[t] = i;
	}
	return t;
}
function rs(e, t, n, r) {
	return e.tagName === "TEXTAREA" && (t === "width" || t === "height") && g(r) && n === r;
}
var is = "http://www.w3.org/1999/xlink";
function as(e, t, n, r, i, a = pe(t)) {
	r && t.startsWith("xlink:") ? n == null ? e.removeAttributeNS(is, t.slice(6, t.length)) : e.setAttributeNS(is, t, n) : n == null || a && !me(n) ? e.removeAttribute(t) : e.setAttribute(t, a ? "" : _(n) ? String(n) : n);
}
function os(e, t, n, r, i) {
	if (t === "innerHTML" || t === "textContent") {
		n != null && (e[t] = t === "innerHTML" ? vo(n) : n);
		return;
	}
	let a = e.tagName;
	if (t === "value" && a !== "PROGRESS" && !a.includes("-")) {
		let r = a === "OPTION" ? e.getAttribute("value") || "" : e.value, i = n == null ? e.type === "checkbox" ? "on" : "" : String(n);
		r === i && "_value" in e || (e.value = i), n ?? e.removeAttribute(t), e._value = n;
		return;
	}
	let o = !1;
	if (n === "" || n == null) {
		let r = typeof e[t];
		r === "boolean" ? n = me(n) : n == null && r === "string" ? (n = "", o = !0) : r === "number" && (n = 0, o = !0);
	}
	try {
		e[t] = n;
	} catch {}
	o && e.removeAttribute(i || t);
}
function ss(e, t, n, r) {
	e.addEventListener(t, n, r);
}
function cs(e, t, n, r) {
	e.removeEventListener(t, n, r);
}
var ls = /* @__PURE__ */ Symbol("_vei");
function us(e, t, n, r, i = null) {
	let a = e[ls] || (e[ls] = {}), o = a[t];
	if (r && o) o.value = r;
	else {
		let [n, s] = ps(t);
		r ? ss(e, n, a[t] = _s(r, i), s) : o && (cs(e, n, o, s), a[t] = void 0);
	}
}
var ds = /(Once|Passive|Capture)$/, fs = /^on:?(?:Once|Passive|Capture)$/;
function ps(e) {
	let t, n;
	for (; (n = e.match(ds)) && !fs.test(e);) t ||= {}, e = e.slice(0, e.length - n[1].length), t[n[1].toLowerCase()] = !0;
	return [e[2] === ":" ? e.slice(3) : j(e.slice(2)), t];
}
var ms = 0, hs = /* @__PURE__ */ Promise.resolve(), gs = () => ms ||= (hs.then(() => ms = 0), Date.now());
function _s(e, t) {
	let n = (e) => {
		if (!e._vts) e._vts = Date.now();
		else if (e._vts <= n.attached) return;
		let r = n.value;
		if (d(r)) {
			let n = e.stopImmediatePropagation;
			e.stopImmediatePropagation = () => {
				n.call(e), e._stopped = !0;
			};
			let i = r.slice(), a = [e];
			for (let n = 0; n < i.length && !e._stopped; n++) {
				let e = i[n];
				e && _n(e, t, 5, a);
			}
		} else _n(r, t, 5, [e]);
	};
	return n.value = e, n.attached = gs(), n;
}
var vs = (e) => e.charCodeAt(0) === 111 && e.charCodeAt(1) === 110 && e.charCodeAt(2) > 96 && e.charCodeAt(2) < 123, ys = (e, t, n, r, i, s) => {
	let c = i === "svg";
	t === "class" ? Wo(e, r, c) : t === "style" ? Zo(e, n, r) : a(t) ? o(t) || us(e, t, n, r, s) : (t[0] === "." ? (t = t.slice(1), 1) : t[0] === "^" ? (t = t.slice(1), 0) : bs(e, t, r, c)) ? (os(e, t, r), e.tagName.includes("-") || t !== "value" && t !== "checked" && t !== "selected" || as(e, t, r, c, s, t !== "value")) : e._isVueCE && (xs(e, t) || e._def.__asyncLoader && (/[A-Z]/.test(t) || !g(r))) ? os(e, k(t), r, s, t) : (t === "true-value" ? e._trueValue = r : t === "false-value" && (e._falseValue = r), as(e, t, r, c));
};
function bs(e, t, n, r) {
	if (r) return !!(t === "innerHTML" || t === "textContent" || t in e && vs(t) && h(n));
	if (t === "spellcheck" || t === "draggable" || t === "translate" || t === "autocorrect" || t === "sandbox" && e.tagName === "IFRAME" || t === "form" || t === "list" && e.tagName === "INPUT" || t === "type" && e.tagName === "TEXTAREA") return !1;
	if (t === "width" || t === "height") {
		let t = e.tagName;
		if (t === "IMG" || t === "VIDEO" || t === "CANVAS" || t === "SOURCE") return !1;
	}
	return vs(t) && g(n) ? !1 : t in e;
}
function xs(e, t) {
	let n = e._def.props;
	if (!n) return !1;
	let r = k(t);
	return Array.isArray(n) ? n.some((e) => k(e) === r) : Object.keys(n).some((e) => k(e) === r);
}
var Ss = (e) => {
	let t = e.props["onUpdate:modelValue"] || !1;
	return d(t) ? (e) => N(t, e) : t;
}, Cs = /* @__PURE__ */ Symbol("_assign"), ws = {
	deep: !0,
	created(e, t, n) {
		e[Cs] = Ss(n), ss(e, "change", () => {
			let t = e._modelValue, n = Es(e), r = e.checked, i = e[Cs];
			if (d(t)) {
				let e = be(t, n), a = e !== -1;
				if (r && !a) i(t.concat(n));
				else if (!r && a) {
					let n = [...t];
					n.splice(e, 1), i(n);
				}
			} else if (p(t)) {
				let e = new Set(t);
				r ? e.add(n) : e.delete(n), i(e);
			} else i(Ds(e, r));
		});
	},
	mounted: Ts,
	beforeUpdate(e, t, n) {
		e[Cs] = Ss(n), Ts(e, t, n);
	}
};
function Ts(e, { value: t, oldValue: n }, r) {
	e._modelValue = t;
	let i;
	if (d(t)) i = be(t, r.props.value) > -1;
	else if (p(t)) i = t.has(r.props.value);
	else {
		if (t === n) return;
		i = ye(t, Ds(e, !0));
	}
	e.checked !== i && (e.checked = i);
}
function Es(e) {
	return "_value" in e ? e._value : e.value;
}
function Ds(e, t) {
	let n = t ? "_trueValue" : "_falseValue";
	return n in e ? e[n] : t;
}
var Os = [
	"ctrl",
	"shift",
	"alt",
	"meta"
], ks = {
	stop: (e) => e.stopPropagation(),
	prevent: (e) => e.preventDefault(),
	self: (e) => e.target !== e.currentTarget,
	ctrl: (e) => !e.ctrlKey,
	shift: (e) => !e.shiftKey,
	alt: (e) => !e.altKey,
	meta: (e) => !e.metaKey,
	left: (e) => "button" in e && e.button !== 0,
	middle: (e) => "button" in e && e.button !== 1,
	right: (e) => "button" in e && e.button !== 2,
	exact: (e, t) => Os.some((n) => e[`${n}Key`] && !t.includes(n))
}, As = (e, t) => {
	if (!e) return e;
	let n = e._withMods ||= {}, r = t.join(".");
	return n[r] || (n[r] = ((n, ...r) => {
		for (let e = 0; e < t.length; e++) {
			let r = ks[t[e]];
			if (r && r(n, t)) return;
		}
		return e(n, ...r);
	}));
}, js = /* @__PURE__ */ s({ patchProp: ys }, Co), Ms;
function Ns() {
	return Ms ||= sa(js);
}
var Ps = ((...e) => {
	let t = Ns().createApp(...e), { mount: n } = t;
	return t.mount = (e) => {
		let r = Is(e);
		if (!r) return;
		let i = t._component;
		h(i) || i.render || i.template || (i.template = r.innerHTML), r.nodeType === 1 && (r.textContent = "");
		let a = n(r, !1, Fs(r));
		return r instanceof Element && (r.removeAttribute("v-cloak"), r.setAttribute("data-v-app", "")), a;
	}, t;
});
function Fs(e) {
	if (e instanceof SVGElement) return "svg";
	if (typeof MathMLElement == "function" && e instanceof MathMLElement) return "mathml";
}
function Is(e) {
	return g(e) ? document.querySelector(e) : e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_freeGlobal.js
var Ls = typeof global == "object" && global && global.Object === Object && global, Rs = typeof self == "object" && self && self.Object === Object && self, zs = Ls || Rs || Function("return this")(), Bs = zs.Symbol, Vs = Object.prototype, Hs = Vs.hasOwnProperty, Us = Vs.toString, Ws = Bs ? Bs.toStringTag : void 0;
function Gs(e) {
	var t = Hs.call(e, Ws), n = e[Ws];
	try {
		e[Ws] = void 0;
		var r = !0;
	} catch {}
	var i = Us.call(e);
	return r && (t ? e[Ws] = n : delete e[Ws]), i;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_objectToString.js
var Ks = Object.prototype.toString;
function qs(e) {
	return Ks.call(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseGetTag.js
var Js = "[object Null]", Ys = "[object Undefined]", Xs = Bs ? Bs.toStringTag : void 0;
function Zs(e) {
	return e == null ? e === void 0 ? Ys : Js : Xs && Xs in Object(e) ? Gs(e) : qs(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isObjectLike.js
function Qs(e) {
	return typeof e == "object" && !!e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isSymbol.js
var $s = "[object Symbol]";
function ec(e) {
	return typeof e == "symbol" || Qs(e) && Zs(e) == $s;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayMap.js
function tc(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length, i = Array(r); ++n < r;) i[n] = t(e[n], n, e);
	return i;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isArray.js
var nc = Array.isArray, rc = 1 / 0, ic = Bs ? Bs.prototype : void 0, ac = ic ? ic.toString : void 0;
function oc(e) {
	if (typeof e == "string") return e;
	if (nc(e)) return tc(e, oc) + "";
	if (ec(e)) return ac ? ac.call(e) : "";
	var t = e + "";
	return t == "0" && 1 / e == -rc ? "-0" : t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isObject.js
function sc(e) {
	var t = typeof e;
	return e != null && (t == "object" || t == "function");
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/identity.js
function cc(e) {
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isFunction.js
var lc = "[object AsyncFunction]", uc = "[object Function]", dc = "[object GeneratorFunction]", fc = "[object Proxy]";
function pc(e) {
	if (!sc(e)) return !1;
	var t = Zs(e);
	return t == uc || t == dc || t == lc || t == fc;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_coreJsData.js
var mc = zs["__core-js_shared__"], hc = function() {
	var e = /[^.]+$/.exec(mc && mc.keys && mc.keys.IE_PROTO || "");
	return e ? "Symbol(src)_1." + e : "";
}();
function gc(e) {
	return !!hc && hc in e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_toSource.js
var _c = Function.prototype.toString;
function vc(e) {
	if (e != null) {
		try {
			return _c.call(e);
		} catch {}
		try {
			return e + "";
		} catch {}
	}
	return "";
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsNative.js
var yc = /[\\^$.*+?()[\]{}|]/g, bc = /^\[object .+?Constructor\]$/, xc = Function.prototype, Sc = Object.prototype, Cc = xc.toString, wc = Sc.hasOwnProperty, Tc = RegExp("^" + Cc.call(wc).replace(yc, "\\$&").replace(/hasOwnProperty|(function).*?(?=\\\()| for .+?(?=\\\])/g, "$1.*?") + "$");
function Ec(e) {
	return !sc(e) || gc(e) ? !1 : (pc(e) ? Tc : bc).test(vc(e));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getValue.js
function Dc(e, t) {
	return e?.[t];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getNative.js
function Oc(e, t) {
	var n = Dc(e, t);
	return Ec(n) ? n : void 0;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_WeakMap.js
var kc = Oc(zs, "WeakMap"), Ac = Object.create, jc = function() {
	function e() {}
	return function(t) {
		if (!sc(t)) return {};
		if (Ac) return Ac(t);
		e.prototype = t;
		var n = new e();
		return e.prototype = void 0, n;
	};
}();
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_apply.js
function Mc(e, t, n) {
	switch (n.length) {
		case 0: return e.call(t);
		case 1: return e.call(t, n[0]);
		case 2: return e.call(t, n[0], n[1]);
		case 3: return e.call(t, n[0], n[1], n[2]);
	}
	return e.apply(t, n);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copyArray.js
function Nc(e, t) {
	var n = -1, r = e.length;
	for (t ||= Array(r); ++n < r;) t[n] = e[n];
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_shortOut.js
var Pc = 800, Fc = 16, Ic = Date.now;
function Lc(e) {
	var t = 0, n = 0;
	return function() {
		var r = Ic(), i = Fc - (r - n);
		if (n = r, i > 0) {
			if (++t >= Pc) return arguments[0];
		} else t = 0;
		return e.apply(void 0, arguments);
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/constant.js
function Rc(e) {
	return function() {
		return e;
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_defineProperty.js
var zc = function() {
	try {
		var e = Oc(Object, "defineProperty");
		return e({}, "", {}), e;
	} catch {}
}(), Bc = Lc(zc ? function(e, t) {
	return zc(e, "toString", {
		configurable: !0,
		enumerable: !1,
		value: Rc(t),
		writable: !0
	});
} : cc);
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayEach.js
function Vc(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length; ++n < r && t(e[n], n, e) !== !1;);
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isIndex.js
var Hc = 0x1fffffffffffff, Uc = /^(?:0|[1-9]\d*)$/;
function Wc(e, t) {
	var n = typeof e;
	return t ??= Hc, !!t && (n == "number" || n != "symbol" && Uc.test(e)) && e > -1 && e % 1 == 0 && e < t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseAssignValue.js
function Gc(e, t, n) {
	t == "__proto__" && zc ? zc(e, t, {
		configurable: !0,
		enumerable: !0,
		value: n,
		writable: !0
	}) : e[t] = n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/eq.js
function Kc(e, t) {
	return e === t || e !== e && t !== t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_assignValue.js
var qc = Object.prototype.hasOwnProperty;
function Jc(e, t, n) {
	var r = e[t];
	(!(qc.call(e, t) && Kc(r, n)) || n === void 0 && !(t in e)) && Gc(e, t, n);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copyObject.js
function Yc(e, t, n, r) {
	var i = !n;
	n ||= {};
	for (var a = -1, o = t.length; ++a < o;) {
		var s = t[a], c = r ? r(n[s], e[s], s, n, e) : void 0;
		c === void 0 && (c = e[s]), i ? Gc(n, s, c) : Jc(n, s, c);
	}
	return n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_overRest.js
var Xc = Math.max;
function Zc(e, t, n) {
	return t = Xc(t === void 0 ? e.length - 1 : t, 0), function() {
		for (var r = arguments, i = -1, a = Xc(r.length - t, 0), o = Array(a); ++i < a;) o[i] = r[t + i];
		i = -1;
		for (var s = Array(t + 1); ++i < t;) s[i] = r[i];
		return s[t] = n(o), Mc(e, this, s);
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isLength.js
var Qc = 0x1fffffffffffff;
function $c(e) {
	return typeof e == "number" && e > -1 && e % 1 == 0 && e <= Qc;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isArrayLike.js
function el(e) {
	return e != null && $c(e.length) && !pc(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isPrototype.js
var tl = Object.prototype;
function nl(e) {
	var t = e && e.constructor;
	return e === (typeof t == "function" && t.prototype || tl);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseTimes.js
function rl(e, t) {
	for (var n = -1, r = Array(e); ++n < e;) r[n] = t(n);
	return r;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsArguments.js
var il = "[object Arguments]";
function al(e) {
	return Qs(e) && Zs(e) == il;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isArguments.js
var ol = Object.prototype, sl = ol.hasOwnProperty, cl = ol.propertyIsEnumerable, ll = al(function() {
	return arguments;
}()) ? al : function(e) {
	return Qs(e) && sl.call(e, "callee") && !cl.call(e, "callee");
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/stubFalse.js
function ul() {
	return !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isBuffer.js
var dl = typeof exports == "object" && exports && !exports.nodeType && exports, fl = dl && typeof module == "object" && module && !module.nodeType && module, pl = fl && fl.exports === dl ? zs.Buffer : void 0, ml = (pl ? pl.isBuffer : void 0) || ul, hl = "[object Arguments]", gl = "[object Array]", _l = "[object Boolean]", vl = "[object Date]", yl = "[object Error]", bl = "[object Function]", xl = "[object Map]", Sl = "[object Number]", Cl = "[object Object]", wl = "[object RegExp]", Tl = "[object Set]", El = "[object String]", Dl = "[object WeakMap]", Ol = "[object ArrayBuffer]", kl = "[object DataView]", Al = "[object Float32Array]", jl = "[object Float64Array]", Ml = "[object Int8Array]", Nl = "[object Int16Array]", Pl = "[object Int32Array]", Fl = "[object Uint8Array]", Il = "[object Uint8ClampedArray]", Ll = "[object Uint16Array]", Rl = "[object Uint32Array]", Q = {};
Q[Al] = Q[jl] = Q[Ml] = Q[Nl] = Q[Pl] = Q[Fl] = Q[Il] = Q[Ll] = Q[Rl] = !0, Q[hl] = Q[gl] = Q[Ol] = Q[_l] = Q[kl] = Q[vl] = Q[yl] = Q[bl] = Q[xl] = Q[Sl] = Q[Cl] = Q[wl] = Q[Tl] = Q[El] = Q[Dl] = !1;
function zl(e) {
	return Qs(e) && $c(e.length) && !!Q[Zs(e)];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseUnary.js
function Bl(e) {
	return function(t) {
		return e(t);
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nodeUtil.js
var Vl = typeof exports == "object" && exports && !exports.nodeType && exports, Hl = Vl && typeof module == "object" && module && !module.nodeType && module, Ul = Hl && Hl.exports === Vl && Ls.process, Wl = function() {
	try {
		return Hl && Hl.require && Hl.require("util").types || Ul && Ul.binding && Ul.binding("util");
	} catch {}
}(), Gl = Wl && Wl.isTypedArray, Kl = Gl ? Bl(Gl) : zl, ql = Object.prototype.hasOwnProperty;
function Jl(e, t) {
	var n = nc(e), r = !n && ll(e), i = !n && !r && ml(e), a = !n && !r && !i && Kl(e), o = n || r || i || a, s = o ? rl(e.length, String) : [], c = s.length;
	for (var l in e) (t || ql.call(e, l)) && !(o && (l == "length" || i && (l == "offset" || l == "parent") || a && (l == "buffer" || l == "byteLength" || l == "byteOffset") || Wc(l, c))) && s.push(l);
	return s;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_overArg.js
function Yl(e, t) {
	return function(n) {
		return e(t(n));
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nativeKeys.js
var Xl = Yl(Object.keys, Object), Zl = Object.prototype.hasOwnProperty;
function Ql(e) {
	if (!nl(e)) return Xl(e);
	var t = [];
	for (var n in Object(e)) Zl.call(e, n) && n != "constructor" && t.push(n);
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/keys.js
function $l(e) {
	return el(e) ? Jl(e) : Ql(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nativeKeysIn.js
function eu(e) {
	var t = [];
	if (e != null) for (var n in Object(e)) t.push(n);
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseKeysIn.js
var tu = Object.prototype.hasOwnProperty;
function nu(e) {
	if (!sc(e)) return eu(e);
	var t = nl(e), n = [];
	for (var r in e) (r != "constructor" || !t && tu.call(e, r)) && n.push(r);
	return n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/keysIn.js
function ru(e) {
	return el(e) ? Jl(e, !0) : nu(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isKey.js
var iu = /\.|\[(?:[^[\]]*|(["'])(?:(?!\1)[^\\]|\\.)*?\1)\]/, au = /^\w*$/;
function ou(e, t) {
	if (nc(e)) return !1;
	var n = typeof e;
	return n == "number" || n == "symbol" || n == "boolean" || e == null || ec(e) ? !0 : au.test(e) || !iu.test(e) || t != null && e in Object(t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nativeCreate.js
var su = Oc(Object, "create"), cu = "__lodash_hash_undefined__", lu = Object.prototype.hasOwnProperty, uu = Object.prototype.hasOwnProperty, du = "__lodash_hash_undefined__";
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Hash.js
function fu(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.clear(); ++t < n;) {
		var r = e[t];
		this.set(r[0], r[1]);
	}
}
fu.prototype.clear = function() {
	this.__data__ = su ? su(null) : {}, this.size = 0;
}, fu.prototype.delete = function(e) {
	var t = this.has(e) && delete this.__data__[e];
	return this.size -= +!!t, t;
}, fu.prototype.get = function(e) {
	var t = this.__data__;
	if (su) {
		var n = t[e];
		return n === cu ? void 0 : n;
	}
	return lu.call(t, e) ? t[e] : void 0;
}, fu.prototype.has = function(e) {
	var t = this.__data__;
	return su ? t[e] !== void 0 : uu.call(t, e);
}, fu.prototype.set = function(e, t) {
	var n = this.__data__;
	return this.size += +!this.has(e), n[e] = su && t === void 0 ? du : t, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_assocIndexOf.js
function pu(e, t) {
	for (var n = e.length; n--;) if (Kc(e[n][0], t)) return n;
	return -1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_listCacheDelete.js
var mu = Array.prototype.splice;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_ListCache.js
function hu(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.clear(); ++t < n;) {
		var r = e[t];
		this.set(r[0], r[1]);
	}
}
hu.prototype.clear = function() {
	this.__data__ = [], this.size = 0;
}, hu.prototype.delete = function(e) {
	var t = this.__data__, n = pu(t, e);
	return n < 0 ? !1 : (n == t.length - 1 ? t.pop() : mu.call(t, n, 1), --this.size, !0);
}, hu.prototype.get = function(e) {
	var t = this.__data__, n = pu(t, e);
	return n < 0 ? void 0 : t[n][1];
}, hu.prototype.has = function(e) {
	return pu(this.__data__, e) > -1;
}, hu.prototype.set = function(e, t) {
	var n = this.__data__, r = pu(n, e);
	return r < 0 ? (++this.size, n.push([e, t])) : n[r][1] = t, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Map.js
var gu = Oc(zs, "Map");
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isKeyable.js
function _u(e) {
	var t = typeof e;
	return t == "string" || t == "number" || t == "symbol" || t == "boolean" ? e !== "__proto__" : e === null;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getMapData.js
function vu(e, t) {
	var n = e.__data__;
	return _u(t) ? n[typeof t == "string" ? "string" : "hash"] : n.map;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_MapCache.js
function yu(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.clear(); ++t < n;) {
		var r = e[t];
		this.set(r[0], r[1]);
	}
}
yu.prototype.clear = function() {
	this.size = 0, this.__data__ = {
		hash: new fu(),
		map: new (gu || hu)(),
		string: new fu()
	};
}, yu.prototype.delete = function(e) {
	var t = vu(this, e).delete(e);
	return this.size -= +!!t, t;
}, yu.prototype.get = function(e) {
	return vu(this, e).get(e);
}, yu.prototype.has = function(e) {
	return vu(this, e).has(e);
}, yu.prototype.set = function(e, t) {
	var n = vu(this, e), r = n.size;
	return n.set(e, t), this.size += n.size == r ? 0 : 1, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/memoize.js
var bu = "Expected a function";
function xu(e, t) {
	if (typeof e != "function" || t != null && typeof t != "function") throw TypeError(bu);
	var n = function() {
		var r = arguments, i = t ? t.apply(this, r) : r[0], a = n.cache;
		if (a.has(i)) return a.get(i);
		var o = e.apply(this, r);
		return n.cache = a.set(i, o) || a, o;
	};
	return n.cache = new (xu.Cache || yu)(), n;
}
xu.Cache = yu;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_memoizeCapped.js
var Su = 500;
function Cu(e) {
	var t = xu(e, function(e) {
		return n.size === Su && n.clear(), e;
	}), n = t.cache;
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_stringToPath.js
var wu = /[^.[\]]+|\[(?:(-?\d+(?:\.\d+)?)|(["'])((?:(?!\2)[^\\]|\\.)*?)\2)\]|(?=(?:\.|\[\])(?:\.|\[\]|$))/g, Tu = /\\(\\)?/g, Eu = Cu(function(e) {
	var t = [];
	return e.charCodeAt(0) === 46 && t.push(""), e.replace(wu, function(e, n, r, i) {
		t.push(r ? i.replace(Tu, "$1") : n || e);
	}), t;
});
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/toString.js
function Du(e) {
	return e == null ? "" : oc(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_castPath.js
function Ou(e, t) {
	return nc(e) ? e : ou(e, t) ? [e] : Eu(Du(e));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_toKey.js
var ku = 1 / 0;
function Au(e) {
	if (typeof e == "string" || ec(e)) return e;
	var t = e + "";
	return t == "0" && 1 / e == -ku ? "-0" : t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseGet.js
function ju(e, t) {
	t = Ou(t, e);
	for (var n = 0, r = t.length; e != null && n < r;) e = e[Au(t[n++])];
	return n && n == r ? e : void 0;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayPush.js
function Mu(e, t) {
	for (var n = -1, r = t.length, i = e.length; ++n < r;) e[i + n] = t[n];
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isFlattenable.js
var Nu = Bs ? Bs.isConcatSpreadable : void 0;
function Pu(e) {
	return nc(e) || ll(e) || !!(Nu && e && e[Nu]);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseFlatten.js
function Fu(e, t, n, r, i) {
	var a = -1, o = e.length;
	for (n ||= Pu, i ||= []; ++a < o;) {
		var s = e[a];
		t > 0 && n(s) ? t > 1 ? Fu(s, t - 1, n, r, i) : Mu(i, s) : r || (i[i.length] = s);
	}
	return i;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/flatten.js
function Iu(e) {
	return e != null && e.length ? Fu(e, 1) : [];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_flatRest.js
function Lu(e) {
	return Bc(Zc(e, void 0, Iu), e + "");
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getPrototype.js
var Ru = Yl(Object.getPrototypeOf, Object), zu = "[object Object]", Bu = Function.prototype, Vu = Object.prototype, Hu = Bu.toString, Uu = Vu.hasOwnProperty, Wu = Hu.call(Object);
function Gu(e) {
	if (!Qs(e) || Zs(e) != zu) return !1;
	var t = Ru(e);
	if (t === null) return !0;
	var n = Uu.call(t, "constructor") && t.constructor;
	return typeof n == "function" && n instanceof n && Hu.call(n) == Wu;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseSlice.js
function Ku(e, t, n) {
	var r = -1, i = e.length;
	t < 0 && (t = -t > i ? 0 : i + t), n = n > i ? i : n, n < 0 && (n += i), i = t > n ? 0 : n - t >>> 0, t >>>= 0;
	for (var a = Array(i); ++r < i;) a[r] = e[r + t];
	return a;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_stackSet.js
var qu = 200;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Stack.js
function Ju(e) {
	var t = this.__data__ = new hu(e);
	this.size = t.size;
}
Ju.prototype.clear = function() {
	this.__data__ = new hu(), this.size = 0;
}, Ju.prototype.delete = function(e) {
	var t = this.__data__, n = t.delete(e);
	return this.size = t.size, n;
}, Ju.prototype.get = function(e) {
	return this.__data__.get(e);
}, Ju.prototype.has = function(e) {
	return this.__data__.has(e);
}, Ju.prototype.set = function(e, t) {
	var n = this.__data__;
	if (n instanceof hu) {
		var r = n.__data__;
		if (!gu || r.length < qu - 1) return r.push([e, t]), this.size = ++n.size, this;
		n = this.__data__ = new yu(r);
	}
	return n.set(e, t), this.size = n.size, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseAssign.js
function Yu(e, t) {
	return e && Yc(t, $l(t), e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseAssignIn.js
function Xu(e, t) {
	return e && Yc(t, ru(t), e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneBuffer.js
var Zu = typeof exports == "object" && exports && !exports.nodeType && exports, Qu = Zu && typeof module == "object" && module && !module.nodeType && module, $u = Qu && Qu.exports === Zu ? zs.Buffer : void 0, ed = $u ? $u.allocUnsafe : void 0;
function td(e, t) {
	if (t) return e.slice();
	var n = e.length, r = ed ? ed(n) : new e.constructor(n);
	return e.copy(r), r;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayFilter.js
function nd(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length, i = 0, a = []; ++n < r;) {
		var o = e[n];
		t(o, n, e) && (a[i++] = o);
	}
	return a;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/stubArray.js
function rd() {
	return [];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getSymbols.js
var id = Object.prototype.propertyIsEnumerable, ad = Object.getOwnPropertySymbols, od = ad ? function(e) {
	return e == null ? [] : (e = Object(e), nd(ad(e), function(t) {
		return id.call(e, t);
	}));
} : rd;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copySymbols.js
function sd(e, t) {
	return Yc(e, od(e), t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getSymbolsIn.js
var cd = Object.getOwnPropertySymbols ? function(e) {
	for (var t = []; e;) Mu(t, od(e)), e = Ru(e);
	return t;
} : rd;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copySymbolsIn.js
function ld(e, t) {
	return Yc(e, cd(e), t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseGetAllKeys.js
function ud(e, t, n) {
	var r = t(e);
	return nc(e) ? r : Mu(r, n(e));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getAllKeys.js
function dd(e) {
	return ud(e, $l, od);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getAllKeysIn.js
function fd(e) {
	return ud(e, ru, cd);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_DataView.js
var pd = Oc(zs, "DataView"), md = Oc(zs, "Promise"), hd = Oc(zs, "Set"), gd = "[object Map]", _d = "[object Object]", vd = "[object Promise]", yd = "[object Set]", bd = "[object WeakMap]", xd = "[object DataView]", Sd = vc(pd), Cd = vc(gu), wd = vc(md), Td = vc(hd), Ed = vc(kc), Dd = Zs;
(pd && Dd(new pd(/* @__PURE__ */ new ArrayBuffer(1))) != xd || gu && Dd(new gu()) != gd || md && Dd(md.resolve()) != vd || hd && Dd(new hd()) != yd || kc && Dd(new kc()) != bd) && (Dd = function(e) {
	var t = Zs(e), n = t == _d ? e.constructor : void 0, r = n ? vc(n) : "";
	if (r) switch (r) {
		case Sd: return xd;
		case Cd: return gd;
		case wd: return vd;
		case Td: return yd;
		case Ed: return bd;
	}
	return t;
});
var Od = Dd, kd = Object.prototype.hasOwnProperty;
function Ad(e) {
	var t = e.length, n = new e.constructor(t);
	return t && typeof e[0] == "string" && kd.call(e, "index") && (n.index = e.index, n.input = e.input), n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Uint8Array.js
var jd = zs.Uint8Array;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneArrayBuffer.js
function Md(e) {
	var t = new e.constructor(e.byteLength);
	return new jd(t).set(new jd(e)), t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneDataView.js
function Nd(e, t) {
	var n = t ? Md(e.buffer) : e.buffer;
	return new e.constructor(n, e.byteOffset, e.byteLength);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneRegExp.js
var Pd = /\w*$/;
function Fd(e) {
	var t = new e.constructor(e.source, Pd.exec(e));
	return t.lastIndex = e.lastIndex, t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneSymbol.js
var Id = Bs ? Bs.prototype : void 0, Ld = Id ? Id.valueOf : void 0;
function Rd(e) {
	return Ld ? Object(Ld.call(e)) : {};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneTypedArray.js
function zd(e, t) {
	var n = t ? Md(e.buffer) : e.buffer;
	return new e.constructor(n, e.byteOffset, e.length);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_initCloneByTag.js
var Bd = "[object Boolean]", Vd = "[object Date]", Hd = "[object Map]", Ud = "[object Number]", Wd = "[object RegExp]", Gd = "[object Set]", Kd = "[object String]", qd = "[object Symbol]", Jd = "[object ArrayBuffer]", Yd = "[object DataView]", Xd = "[object Float32Array]", Zd = "[object Float64Array]", Qd = "[object Int8Array]", $d = "[object Int16Array]", ef = "[object Int32Array]", tf = "[object Uint8Array]", nf = "[object Uint8ClampedArray]", rf = "[object Uint16Array]", af = "[object Uint32Array]";
function of(e, t, n) {
	var r = e.constructor;
	switch (t) {
		case Jd: return Md(e);
		case Bd:
		case Vd: return new r(+e);
		case Yd: return Nd(e, n);
		case Xd:
		case Zd:
		case Qd:
		case $d:
		case ef:
		case tf:
		case nf:
		case rf:
		case af: return zd(e, n);
		case Hd: return new r();
		case Ud:
		case Kd: return new r(e);
		case Wd: return Fd(e);
		case Gd: return new r();
		case qd: return Rd(e);
	}
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_initCloneObject.js
function sf(e) {
	return typeof e.constructor == "function" && !nl(e) ? jc(Ru(e)) : {};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsMap.js
var cf = "[object Map]";
function lf(e) {
	return Qs(e) && Od(e) == cf;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isMap.js
var uf = Wl && Wl.isMap, df = uf ? Bl(uf) : lf, ff = "[object Set]";
function pf(e) {
	return Qs(e) && Od(e) == ff;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isSet.js
var mf = Wl && Wl.isSet, hf = mf ? Bl(mf) : pf, gf = 1, _f = 2, vf = 4, yf = "[object Arguments]", bf = "[object Array]", xf = "[object Boolean]", Sf = "[object Date]", Cf = "[object Error]", wf = "[object Function]", Tf = "[object GeneratorFunction]", Ef = "[object Map]", Df = "[object Number]", Of = "[object Object]", kf = "[object RegExp]", Af = "[object Set]", jf = "[object String]", Mf = "[object Symbol]", Nf = "[object WeakMap]", Pf = "[object ArrayBuffer]", Ff = "[object DataView]", If = "[object Float32Array]", Lf = "[object Float64Array]", Rf = "[object Int8Array]", zf = "[object Int16Array]", Bf = "[object Int32Array]", Vf = "[object Uint8Array]", Hf = "[object Uint8ClampedArray]", Uf = "[object Uint16Array]", Wf = "[object Uint32Array]", $ = {};
$[yf] = $[bf] = $[Pf] = $[Ff] = $[xf] = $[Sf] = $[If] = $[Lf] = $[Rf] = $[zf] = $[Bf] = $[Ef] = $[Df] = $[Of] = $[kf] = $[Af] = $[jf] = $[Mf] = $[Vf] = $[Hf] = $[Uf] = $[Wf] = !0, $[Cf] = $[wf] = $[Nf] = !1;
function Gf(e, t, n, r, i, a) {
	var o, s = t & gf, c = t & _f, l = t & vf;
	if (n && (o = i ? n(e, r, i, a) : n(e)), o !== void 0) return o;
	if (!sc(e)) return e;
	var u = nc(e);
	if (u) {
		if (o = Ad(e), !s) return Nc(e, o);
	} else {
		var d = Od(e), f = d == wf || d == Tf;
		if (ml(e)) return td(e, s);
		if (d == Of || d == yf || f && !i) {
			if (o = c || f ? {} : sf(e), !s) return c ? ld(e, Xu(o, e)) : sd(e, Yu(o, e));
		} else {
			if (!$[d]) return i ? e : {};
			o = of(e, d, s);
		}
	}
	a ||= new Ju();
	var p = a.get(e);
	if (p) return p;
	a.set(e, o), hf(e) ? e.forEach(function(r) {
		o.add(Gf(r, t, n, r, e, a));
	}) : df(e) && e.forEach(function(r, i) {
		o.set(i, Gf(r, t, n, i, e, a));
	});
	var m = u ? void 0 : (l ? c ? fd : dd : c ? ru : $l)(e);
	return Vc(m || e, function(r, i) {
		m && (i = r, r = e[i]), Jc(o, i, Gf(r, t, n, i, e, a));
	}), o;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_setCacheAdd.js
var Kf = "__lodash_hash_undefined__";
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_SetCache.js
function qf(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.__data__ = new yu(); ++t < n;) this.add(e[t]);
}
qf.prototype.add = qf.prototype.push = function(e) {
	return this.__data__.set(e, Kf), this;
}, qf.prototype.has = function(e) {
	return this.__data__.has(e);
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arraySome.js
function Jf(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length; ++n < r;) if (t(e[n], n, e)) return !0;
	return !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cacheHas.js
function Yf(e, t) {
	return e.has(t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_equalArrays.js
var Xf = 1, Zf = 2;
function Qf(e, t, n, r, i, a) {
	var o = n & Xf, s = e.length, c = t.length;
	if (s != c && !(o && c > s)) return !1;
	var l = a.get(e), u = a.get(t);
	if (l && u) return l == t && u == e;
	var d = -1, f = !0, p = n & Zf ? new qf() : void 0;
	for (a.set(e, t), a.set(t, e); ++d < s;) {
		var m = e[d], h = t[d];
		if (r) var g = o ? r(h, m, d, t, e, a) : r(m, h, d, e, t, a);
		if (g !== void 0) {
			if (g) continue;
			f = !1;
			break;
		}
		if (p) {
			if (!Jf(t, function(e, t) {
				if (!Yf(p, t) && (m === e || i(m, e, n, r, a))) return p.push(t);
			})) {
				f = !1;
				break;
			}
		} else if (!(m === h || i(m, h, n, r, a))) {
			f = !1;
			break;
		}
	}
	return a.delete(e), a.delete(t), f;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_mapToArray.js
function $f(e) {
	var t = -1, n = Array(e.size);
	return e.forEach(function(e, r) {
		n[++t] = [r, e];
	}), n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_setToArray.js
function ep(e) {
	var t = -1, n = Array(e.size);
	return e.forEach(function(e) {
		n[++t] = e;
	}), n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_equalByTag.js
var tp = 1, np = 2, rp = "[object Boolean]", ip = "[object Date]", ap = "[object Error]", op = "[object Map]", sp = "[object Number]", cp = "[object RegExp]", lp = "[object Set]", up = "[object String]", dp = "[object Symbol]", fp = "[object ArrayBuffer]", pp = "[object DataView]", mp = Bs ? Bs.prototype : void 0, hp = mp ? mp.valueOf : void 0;
function gp(e, t, n, r, i, a, o) {
	switch (n) {
		case pp:
			if (e.byteLength != t.byteLength || e.byteOffset != t.byteOffset) return !1;
			e = e.buffer, t = t.buffer;
		case fp: return !(e.byteLength != t.byteLength || !a(new jd(e), new jd(t)));
		case rp:
		case ip:
		case sp: return Kc(+e, +t);
		case ap: return e.name == t.name && e.message == t.message;
		case cp:
		case up: return e == t + "";
		case op: var s = $f;
		case lp:
			var c = r & tp;
			if (s ||= ep, e.size != t.size && !c) return !1;
			var l = o.get(e);
			if (l) return l == t;
			r |= np, o.set(e, t);
			var u = Qf(s(e), s(t), r, i, a, o);
			return o.delete(e), u;
		case dp: if (hp) return hp.call(e) == hp.call(t);
	}
	return !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_equalObjects.js
var _p = 1, vp = Object.prototype.hasOwnProperty;
function yp(e, t, n, r, i, a) {
	var o = n & _p, s = dd(e), c = s.length;
	if (c != dd(t).length && !o) return !1;
	for (var l = c; l--;) {
		var u = s[l];
		if (!(o ? u in t : vp.call(t, u))) return !1;
	}
	var d = a.get(e), f = a.get(t);
	if (d && f) return d == t && f == e;
	var p = !0;
	a.set(e, t), a.set(t, e);
	for (var m = o; ++l < c;) {
		u = s[l];
		var h = e[u], g = t[u];
		if (r) var _ = o ? r(g, h, u, t, e, a) : r(h, g, u, e, t, a);
		if (!(_ === void 0 ? h === g || i(h, g, n, r, a) : _)) {
			p = !1;
			break;
		}
		m ||= u == "constructor";
	}
	if (p && !m) {
		var v = e.constructor, y = t.constructor;
		v != y && "constructor" in e && "constructor" in t && !(typeof v == "function" && v instanceof v && typeof y == "function" && y instanceof y) && (p = !1);
	}
	return a.delete(e), a.delete(t), p;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsEqualDeep.js
var bp = 1, xp = "[object Arguments]", Sp = "[object Array]", Cp = "[object Object]", wp = Object.prototype.hasOwnProperty;
function Tp(e, t, n, r, i, a) {
	var o = nc(e), s = nc(t), c = o ? Sp : Od(e), l = s ? Sp : Od(t);
	c = c == xp ? Cp : c, l = l == xp ? Cp : l;
	var u = c == Cp, d = l == Cp, f = c == l;
	if (f && ml(e)) {
		if (!ml(t)) return !1;
		o = !0, u = !1;
	}
	if (f && !u) return a ||= new Ju(), o || Kl(e) ? Qf(e, t, n, r, i, a) : gp(e, t, c, n, r, i, a);
	if (!(n & bp)) {
		var p = u && wp.call(e, "__wrapped__"), m = d && wp.call(t, "__wrapped__");
		if (p || m) {
			var h = p ? e.value() : e, g = m ? t.value() : t;
			return a ||= new Ju(), i(h, g, n, r, a);
		}
	}
	return f ? (a ||= new Ju(), yp(e, t, n, r, i, a)) : !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsEqual.js
function Ep(e, t, n, r, i) {
	return e === t ? !0 : e == null || t == null || !Qs(e) && !Qs(t) ? e !== e && t !== t : Tp(e, t, n, r, Ep, i);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseHasIn.js
function Dp(e, t) {
	return e != null && t in Object(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_hasPath.js
function Op(e, t, n) {
	t = Ou(t, e);
	for (var r = -1, i = t.length, a = !1; ++r < i;) {
		var o = Au(t[r]);
		if (!(a = e != null && n(e, o))) break;
		e = e[o];
	}
	return a || ++r != i ? a : (i = e == null ? 0 : e.length, !!i && $c(i) && Wc(o, i) && (nc(e) || ll(e)));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/hasIn.js
function kp(e, t) {
	return e != null && Op(e, t, Dp);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/last.js
function Ap(e) {
	var t = e == null ? 0 : e.length;
	return t ? e[t - 1] : void 0;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/fromPairs.js
function jp(e) {
	for (var t = -1, n = e == null ? 0 : e.length, r = {}; ++t < n;) {
		var i = e[t];
		Gc(r, i[0], i[1]);
	}
	return r;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_parent.js
function Mp(e, t) {
	return t.length < 2 ? e : ju(e, Ku(t, 0, -1));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isEqual.js
function Np(e, t) {
	return Ep(e, t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isNil.js
function Pp(e) {
	return e == null;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseUnset.js
var Fp = Object.prototype.hasOwnProperty;
function Ip(e, t) {
	t = Ou(t, e);
	var n = -1, r = t.length;
	if (!r) return !0;
	for (; ++n < r;) {
		var i = Au(t[n]);
		if (i === "__proto__" && !Fp.call(e, "__proto__") || (i === "constructor" || i === "prototype") && n < r - 1) return !1;
	}
	var a = Mp(e, t);
	return a == null || delete a[Au(Ap(t))];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_customOmitClone.js
function Lp(e) {
	return Gu(e) ? void 0 : e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/omit.js
var Rp = 1, zp = 2, Bp = 4, Vp = Lu(function(e, t) {
	var n = {};
	if (e == null) return n;
	var r = !1;
	t = tc(t, function(t) {
		return t = Ou(t, e), r ||= t.length > 1, t;
	}), Yc(e, fd(e), n), r && (n = Gf(n, Rp | zp | Bp, Lp));
	for (var i = t.length; i--;) Ip(n, t[i]);
	return n;
});
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseSet.js
function Hp(e, t, n, r) {
	if (!sc(e)) return e;
	t = Ou(t, e);
	for (var i = -1, a = t.length, o = a - 1, s = e; s != null && ++i < a;) {
		var c = Au(t[i]), l = n;
		if (c === "__proto__" || c === "constructor" || c === "prototype") return e;
		if (i != o) {
			var u = s[c];
			l = r ? r(u, c, s) : void 0, l === void 0 && (l = sc(u) ? u : Wc(t[i + 1]) ? [] : {});
		}
		Jc(s, c, l), s = s[c];
	}
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_basePickBy.js
function Up(e, t, n) {
	for (var r = -1, i = t.length, a = {}; ++r < i;) {
		var o = t[r], s = ju(e, o);
		n(s, o) && Hp(a, Ou(o, e), s);
	}
	return a;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_basePick.js
function Wp(e, t) {
	return Up(e, t, function(t, n) {
		return kp(e, n);
	});
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/pick.js
var Gp = Lu(function(e, t) {
	return e == null ? {} : Wp(e, t);
}), Kp = (e) => {
	let t = e.props, n = d(t) ? jp(t.map((e) => [e, {}])) : t;
	e.setPropsDefaults = (t) => {
		if (n) {
			for (let [e, r] of Object.entries(t)) {
				let t = n[e];
				u(n, e) && (Gu(t) ? n[e] = {
					...t,
					default: r
				} : n[e] = {
					type: t,
					default: r
				});
			}
			e.props = n;
		}
	};
}, qp = (e, t) => {
	if (e.install = (n) => {
		for (let r of [e, ...Object.values(t ?? {})]) n.component(r.name, r);
	}, t) for (let [n, r] of Object.entries(t)) e[n] = r;
	return Kp(e), e;
}, Jp = (e) => (e.install = r, Kp(e), e), Yp = (e) => e === void 0, Xp = (e) => typeof e == "boolean", Zp = (e) => typeof e == "number", Qp = (e) => Pp(e), $p = (e) => g(e) ? !Number.isNaN(Number(e)) : !1, em = "__epPropKey", tm = (e) => e, nm = (e) => v(e) && !!e.__epPropKey, rm = (e, t) => {
	if (!v(e) || nm(e)) return e;
	let { values: n, required: r, default: i, type: a, validator: o } = e, s = {
		type: a,
		required: !!r,
		validator: n || o ? (r) => {
			let a = !1, s = [];
			if (n && (s = Array.from(n), u(e, "default") && s.push(i), a ||= s.includes(r)), o && (a ||= o(r)), !a && s.length > 0) {
				let e = [...new Set(s)].map((e) => JSON.stringify(e)).join(", ");
				ho(`Invalid prop: validation failed${t ? ` for prop "${t}"` : ""}. Expected one of [${e}], got value ${JSON.stringify(r)}.`);
			}
			return a;
		} : void 0,
		[em]: !0
	};
	return u(e, "default") && (s.default = i), s;
}, im = (e) => jp(Object.entries(e).map(([e, t]) => [e, rm(t, e)])), am = im({
	ariaLabel: String,
	ariaOrientation: {
		type: String,
		values: [
			"horizontal",
			"vertical",
			"undefined"
		]
	},
	ariaControls: String
}), om = (e) => Gp(am, e), sm = im({
	distance: {
		type: Number,
		default: 0
	},
	height: {
		type: [String, Number],
		default: ""
	},
	maxHeight: {
		type: [String, Number],
		default: ""
	},
	native: Boolean,
	wrapStyle: {
		type: tm([
			String,
			Object,
			Array,
			Boolean
		]),
		default: ""
	},
	wrapClass: {
		type: tm([
			String,
			Array,
			Object,
			Boolean
		]),
		default: ""
	},
	viewClass: {
		type: tm([
			String,
			Array,
			Object,
			Boolean
		]),
		default: ""
	},
	viewStyle: {
		type: tm([
			String,
			Object,
			Array,
			Boolean
		]),
		default: ""
	},
	noresize: Boolean,
	tag: {
		type: String,
		default: "div"
	},
	always: Boolean,
	mask: {
		type: [Boolean, String],
		values: [
			!0,
			!1,
			"top",
			"bottom",
			"left",
			"right"
		],
		default: !1
	},
	minSize: {
		type: Number,
		default: 20
	},
	tabindex: {
		type: [String, Number],
		default: void 0
	},
	id: String,
	role: String,
	...om(["ariaLabel", "ariaOrientation"])
}), cm = {
	"end-reached": (e) => [
		"left",
		"right",
		"top",
		"bottom"
	].includes(e),
	scroll: ({ scrollTop: e, scrollLeft: t }) => [e, t].every(Zp)
}, lm = {
	vertical: {
		offset: "offsetHeight",
		scroll: "scrollTop",
		scrollSize: "scrollHeight",
		size: "height",
		key: "vertical",
		axis: "Y",
		client: "clientY",
		direction: "top"
	},
	horizontal: {
		offset: "offsetWidth",
		scroll: "scrollLeft",
		scrollSize: "scrollWidth",
		size: "width",
		key: "horizontal",
		axis: "X",
		client: "clientX",
		direction: "left"
	}
}, um = ({ move: e, size: t, bar: n }) => ({
	[n.size]: t,
	transform: `translate${n.axis}(${e}%)`
}), dm = im({
	vertical: Boolean,
	size: String,
	move: Number,
	ratio: {
		type: Number,
		required: !0
	},
	always: Boolean
}), fm = Symbol("scrollbarContextKey"), pm = class extends Error {
	constructor(e) {
		super(e), this.name = "ElementPlusError";
	}
};
function mm(e, t) {
	throw new pm(`[${e}] ${t}`);
}
function hm(e, t) {
	{
		let n = g(e) ? new pm(`[${e}] ${t}`) : e;
		console.warn(n);
	}
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47/node_modules/element-plus/es/utils/dom/aria.mjs
var gm = (e) => typeof ShadowRoot > "u" ? !1 : e instanceof ShadowRoot;
// node_modules/.pnpm/@vueuse+shared@15.0.0_vue@3.5.47/node_modules/@vueuse/shared/dist/index.js
function _m(e, t) {
	let n = /* @__PURE__ */ Xt();
	return Kn(() => {
		n.value = e();
	}, {
		...t,
		flush: t?.flush ?? "sync"
	}), /* @__PURE__ */ Vt(n);
}
function vm(e, t) {
	return De() ? (Oe(e, t), !0) : !1;
}
var ym = typeof window < "u" && typeof document < "u";
typeof WorkerGlobalScope < "u" && globalThis instanceof WorkerGlobalScope;
var bm = (e) => e != null, xm = Object.prototype.toString, Sm = (e) => xm.call(e) === "[object Object]", Cm = () => {};
function wm(e) {
	return Array.isArray(e) ? e : [e];
}
function Tm(e, t, n) {
	return W(e, t, {
		...n,
		immediate: !0
	});
}
// node_modules/.pnpm/@vueuse+core@15.0.0_vue@3.5.47/node_modules/@vueuse/core/dist/index.js
var Em = ym ? window : void 0;
ym && window.document, ym && window.navigator, ym && window.location;
function Dm(e) {
	let t = $t(e);
	return t?.$el ?? t;
}
function Om(...e) {
	let t = (e, t, n, r) => (e.addEventListener(t, n, r), () => e.removeEventListener(t, n, r)), n = Z(() => {
		let t = wm($t(e[0])).filter((e) => e != null);
		return t.every((e) => typeof e != "string") ? t : void 0;
	});
	return Tm(() => [
		n.value?.map((e) => Dm(e)) ?? [Em].filter((e) => e != null),
		wm($t(n.value ? e[1] : e[0])),
		wm(V(n.value ? e[2] : e[1])),
		$t(n.value ? e[3] : e[2])
	], ([e, n, r, i], a, o) => {
		if (!e?.length || !n?.length || !r?.length) return;
		let s = Sm(i) ? { ...i } : i, c = e.flatMap((e) => n.flatMap((n) => r.map((r) => t(e, n, r, s))));
		o(() => {
			c.forEach((e) => e());
		});
	}, { flush: "post" });
}
function km() {
	let e = /* @__PURE__ */ Xt(!1), t = Ya();
	return t && Br(() => {
		e.value = !0;
	}, t), e;
}
/* @__NO_SIDE_EFFECTS__ */
function Am(e) {
	let t = km();
	return Z(() => (t.value, !!e()));
}
function jm(e, t, n = {}) {
	let { window: r = Em, ...i } = n, a, o = /* @__PURE__ */ Am(() => r && "MutationObserver" in r), s = () => {
		a &&= (a.disconnect(), void 0);
	}, c = W(Z(() => {
		let t = wm($t(e)).map(Dm).filter(bm);
		return new Set(t);
	}), (e) => {
		s(), o.value && e.size && (a = new MutationObserver(t), e.forEach((e) => a.observe(e, i)));
	}, {
		immediate: !0,
		flush: "post"
	}), l = () => a?.takeRecords(), u = () => {
		c(), s();
	};
	return vm(u), {
		isSupported: o,
		stop: u,
		takeRecords: l
	};
}
function Mm(e, t, n = {}) {
	let { window: r = Em, document: i = r?.document, flush: a = "sync" } = n;
	if (!r || !i) return Cm;
	let o, s = (e) => {
		o?.(), o = e;
	}, c = Kn(() => {
		let n = Dm(e);
		if (n) {
			let { stop: e } = jm(i, (e) => {
				e.map((e) => [...e.removedNodes]).flat().some((e) => e === n || e.contains(n)) && t(e);
			}, {
				window: r,
				childList: !0,
				subtree: !0
			});
			s(e);
		}
	}, { flush: a }), l = () => {
		c(), s();
	};
	return vm(l), l;
}
function Nm(e = {}) {
	let { window: t = Em, deep: n = !0, triggerOnRemoval: r = !1 } = e, i = e.document ?? t?.document, a = () => {
		let e = i?.activeElement;
		if (n) for (var t; e?.shadowRoot;) e = e == null || (t = e.shadowRoot) == null ? void 0 : t.activeElement;
		return e;
	}, o = /* @__PURE__ */ Xt(), s = () => {
		o.value = a();
	};
	if (t) {
		let e = {
			capture: !0,
			passive: !0
		};
		Om(t, "blur", (e) => {
			e.relatedTarget === null && s();
		}, e), Om(t, "focus", s, e);
	}
	return r && Mm(o, s, { document: i }), s(), o;
}
function Pm(e, t, n = {}) {
	let { window: r = Em, ...i } = n, a, o = /* @__PURE__ */ Am(() => r && "ResizeObserver" in r), s = () => {
		a &&= (a.disconnect(), void 0);
	}, c = W(Z(() => {
		let t = $t(e);
		return Array.isArray(t) ? t.map((e) => Dm(e)) : [Dm(t)];
	}), (e) => {
		if (s(), o.value && r) {
			a = new ResizeObserver(t);
			for (let t of e) t instanceof Element && a.observe(t, i);
		}
	}, {
		immediate: !0,
		flush: "post"
	}), l = () => {
		s(), c();
	};
	return vm(l), {
		isSupported: o,
		stop: l
	};
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47/node_modules/element-plus/es/utils/browser.mjs
var Fm = () => ym && /android/i.test(window.navigator.userAgent), Im = "utils/dom/style", Lm = (e, t) => {
	if (!ym || !e || !t || gm(e)) return "";
	let n = k(t);
	n === "float" && (n = "cssFloat");
	try {
		let t = e.style[n];
		if (t) return t;
		let r = document.defaultView?.getComputedStyle(e, "");
		return r ? r[n] : "";
	} catch {
		return e.style[n];
	}
};
function Rm(e, t = "px") {
	if (!e && e !== 0) return "";
	if (Zp(e) || $p(e)) return `${e}${t}`;
	if (g(e)) return e;
	hm(Im, "binding value must be a string or number");
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47/node_modules/element-plus/es/utils/numbers.mjs
function zm(e, t, n = .03) {
	return e - t > n;
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47/node_modules/element-plus/es/hooks/use-namespace/index.mjs
var Bm = "is-", Vm = (e, t, n, r, i) => {
	let a = `${e}-${t}`;
	return n && (a += `-${n}`), r && (a += `__${r}`), i && (a += `--${i}`), a;
}, Hm = Symbol("namespaceContextKey"), Um = (e) => {
	let t = e || (Ya() ? U(Hm, /* @__PURE__ */ B("el")) : /* @__PURE__ */ B("el"));
	return Z(() => V(t) || "el");
}, Wm = (e, t) => {
	let n = Um(t);
	return {
		namespace: n,
		b: (t = "") => Vm(n.value, e, t, "", ""),
		e: (t) => t ? Vm(n.value, e, "", t, "") : "",
		m: (t) => t ? Vm(n.value, e, "", "", t) : "",
		be: (t, r) => t && r ? Vm(n.value, e, t, r, "") : "",
		em: (t, r) => t && r ? Vm(n.value, e, "", t, r) : "",
		bm: (t, r) => t && r ? Vm(n.value, e, t, "", r) : "",
		bem: (t, r, i) => t && r && i ? Vm(n.value, e, t, r, i) : "",
		is: (e, ...t) => {
			let n = t.length >= 1 ? t[0] : !0;
			return e && n ? `${Bm}${e}` : "";
		},
		cssVar: (e) => {
			let t = {};
			for (let r in e) e[r] && (t[`--${n.value}-${r}`] = e[r]);
			return t;
		},
		cssVarName: (e) => `--${n.value}-${e}`,
		cssVarBlock: (t) => {
			let r = {};
			for (let i in t) t[i] && (r[`--${n.value}-${e}-${i}`] = t[i]);
			return r;
		},
		cssVarBlockName: (t) => `--${n.value}-${e}-${t}`
	};
}, Gm = im({
	always: {
		type: Boolean,
		default: !0
	},
	minSize: {
		type: Number,
		required: !0
	}
}), Km = Math.min, qm = Math.max, Jm = Math.round, Ym = (e) => ({
	x: e,
	y: e
});
function Xm(e) {
	let { x: t, y: n, width: r, height: i } = e;
	return {
		width: r,
		height: i,
		top: n,
		left: t,
		right: t + r,
		bottom: n + i,
		x: t,
		y: n
	};
}
// node_modules/.pnpm/@floating-ui+utils@0.2.13/node_modules/@floating-ui/utils/dist/floating-ui.utils.dom.mjs
function Zm() {
	return typeof window < "u";
}
function Qm(e) {
	return th(e) ? (e.nodeName || "").toLowerCase() : "#document";
}
function $m(e) {
	var t;
	return (e == null || (t = e.ownerDocument) == null ? void 0 : t.defaultView) || window;
}
function eh(e) {
	return ((th(e) ? e.ownerDocument : e.document) || window.document)?.documentElement;
}
function th(e) {
	return Zm() ? e instanceof Node || e instanceof $m(e).Node : !1;
}
function nh(e) {
	return Zm() ? e instanceof Element || e instanceof $m(e).Element : !1;
}
function rh(e) {
	return Zm() ? e instanceof HTMLElement || e instanceof $m(e).HTMLElement : !1;
}
function ih(e) {
	return !Zm() || typeof ShadowRoot > "u" ? !1 : e instanceof ShadowRoot || e instanceof $m(e).ShadowRoot;
}
function ah(e) {
	let { overflow: t, overflowX: n, overflowY: r, display: i } = _h(e);
	return /auto|scroll|overlay|hidden|clip/.test(t + r + n) && i !== "inline" && i !== "contents";
}
function oh(e) {
	return /^(table|td|th)$/.test(Qm(e));
}
var sh = [":popover-open", ":modal"];
function ch(e) {
	if (typeof e.matches != "function") return !1;
	for (let t = 0; t < sh.length;) try {
		if (e.matches(sh[t])) return !0;
		t++;
	} catch {
		sh.splice(t, 1);
	}
	return !1;
}
var lh = /transform|translate|scale|rotate|perspective|filter/, uh = /paint|layout|strict|content/, dh = (e) => !!e && e !== "none", fh;
function ph(e) {
	let t = nh(e) ? _h(e) : e;
	return dh(t.transform) || dh(t.translate) || dh(t.scale) || dh(t.rotate) || dh(t.perspective) || !hh() && (dh(t.backdropFilter) || dh(t.filter)) || lh.test(t.willChange || "") || uh.test(t.contain || "");
}
function mh(e) {
	let t = yh(e);
	for (; rh(t) && !gh(t);) {
		if (ph(t)) return t;
		if (ch(t)) return null;
		t = yh(t);
	}
	return null;
}
function hh() {
	return fh ??= typeof CSS < "u" && CSS.supports && CSS.supports("-webkit-backdrop-filter", "none");
}
function gh(e) {
	return /^(html|body|#document)$/.test(Qm(e));
}
function _h(e) {
	return $m(e).getComputedStyle(e);
}
function vh(e) {
	return nh(e) ? {
		scrollLeft: e.scrollLeft,
		scrollTop: e.scrollTop
	} : {
		scrollLeft: e.scrollX,
		scrollTop: e.scrollY
	};
}
function yh(e) {
	if (Qm(e) === "html") return e;
	let t = e.assignedSlot || e.parentNode || ih(e) && e.host || eh(e);
	return ih(t) ? t.host : t;
}
function bh(e) {
	let t = yh(e);
	return gh(t) ? (e.ownerDocument || e).body || eh(e) : rh(t) && ah(t) ? t : bh(t);
}
function xh(e, t, n) {
	t === void 0 && (t = []), n === void 0 && (n = !0);
	let r = bh(e), i = r === e.ownerDocument?.body || r === eh(e), a = $m(r);
	if (i) {
		let e = Sh(a);
		return t.concat(a, a.visualViewport || [], r && ah(r) ? r : [], e && n ? xh(e) : []);
	}
	return t.concat(r, xh(r, [], n));
}
function Sh(e) {
	return e.parent && Object.getPrototypeOf(e.parent) ? e.frameElement : null;
}
// node_modules/.pnpm/@floating-ui+dom@1.8.1/node_modules/@floating-ui/dom/dist/floating-ui.dom.mjs
function Ch(e) {
	let t = _h(e), n = parseFloat(t.width) || 0, r = parseFloat(t.height) || 0, i = rh(e), a = i ? e.offsetWidth : n, o = i ? e.offsetHeight : r, s = Jm(n) !== a || Jm(r) !== o;
	return s && (n = a, r = o), {
		width: n,
		height: r,
		$: s
	};
}
function wh(e) {
	return nh(e) ? e : e.contextElement;
}
function Th(e) {
	let t = wh(e);
	if (!rh(t)) return Ym(1);
	let n = t.getBoundingClientRect(), { width: r, height: i, $: a } = Ch(t), o = (a ? Jm(n.width) : n.width) / r, s = (a ? Jm(n.height) : n.height) / i;
	return {
		x: o && Number.isFinite(o) ? o : 1,
		y: s && Number.isFinite(s) ? s : 1
	};
}
var Eh = /*#__PURE__*/ Ym(0);
function Dh(e) {
	let t = $m(e);
	return !hh() || !t.visualViewport ? Eh : {
		x: t.visualViewport.offsetLeft,
		y: t.visualViewport.offsetTop
	};
}
function Oh(e, t, n) {
	return t === void 0 && (t = !1), !!n && t && n === $m(e);
}
function kh(e, t, n, r) {
	t === void 0 && (t = !1), n === void 0 && (n = !1);
	let i = e.getBoundingClientRect(), a = wh(e), o = t && (!r || nh(r)) ? Th(r || e) : Ym(1), s = Oh(a, n, r) ? Dh(a) : Ym(0), c = (i.left + s.x) / o.x, l = (i.top + s.y) / o.y, u = i.width / o.x, d = i.height / o.y;
	if (a && r) {
		let e = $m(a), t = nh(r) ? $m(r) : r, n = e, i = Sh(n);
		for (; i && t !== n;) {
			let e = Th(i), t = i.getBoundingClientRect(), r = _h(i), a = t.left + (i.clientLeft + parseFloat(r.paddingLeft)) * e.x, o = t.top + (i.clientTop + parseFloat(r.paddingTop)) * e.y;
			c *= e.x, l *= e.y, u *= e.x, d *= e.y, c += a, l += o, n = $m(i), i = Sh(n);
		}
	}
	return Xm({
		width: u,
		height: d,
		x: c,
		y: l
	});
}
function Ah(e) {
	return e.currentCSSZoom || 1;
}
function jh(e, t) {
	return t === void 0 && (t = e.getBoundingClientRect()), t.left + e.scrollLeft;
}
function Mh(e, t) {
	let n = e.getBoundingClientRect();
	return {
		x: n.left + t.scrollLeft - jh(e, n),
		y: n.top + t.scrollTop
	};
}
function Nh(e) {
	let { elements: t, rect: n, offsetParent: r, strategy: i } = e, a = i === "fixed", o = eh(r);
	if (r === o) return n;
	let s = {
		scrollLeft: 0,
		scrollTop: 0
	}, c = Ym(1), l = 0, u = 0, d = rh(r);
	if ((d || !a) && ((Qm(r) !== "body" || ah(o)) && (s = vh(r)), d)) {
		let e = kh(r);
		c = Th(r), l = e.x + r.clientLeft * c.x, u = e.y + r.clientTop * c.y;
	}
	let f = !d && !a ? Mh(o, s) : Ym(0);
	return !nh(r) && t && (c = Ym(Ah(t.floating))), {
		width: n.width * c.x,
		height: n.height * c.y,
		x: n.x * c.x - s.scrollLeft * (d ? c.x : 1) + l + f.x,
		y: n.y * c.y - s.scrollTop * (d ? c.y : 1) + u + f.y
	};
}
function Ph(e) {
	return e.getClientRects ? Array.from(e.getClientRects()) : [];
}
function Fh(e) {
	let t = vh(e), n = e.ownerDocument.body || e, r = qm(e.scrollWidth, e.clientWidth, n.scrollWidth, n.clientWidth), i = qm(e.scrollHeight, e.clientHeight, n.scrollHeight, n.clientHeight), a = -t.scrollLeft + jh(e), o = -t.scrollTop;
	return _h(n).direction === "rtl" && (a += qm(e.clientWidth, n.clientWidth) - r), {
		width: r,
		height: i,
		x: a,
		y: o
	};
}
var Ih = 25;
function Lh(e, t, n) {
	n === void 0 && (n = "viewport");
	let r = n === "layoutViewport", i = $m(e), a = eh(e), o = i.visualViewport, s = a.clientWidth, c = a.clientHeight, l = 0, u = 0;
	if (o) {
		let e = !hh() || t === "fixed";
		r ? e || (l = -o.offsetLeft, u = -o.offsetTop) : (s = o.width, c = o.height, e && (l = o.offsetLeft, u = o.offsetTop));
	}
	let d = jh(a, a.getBoundingClientRect()), f = i.document.compatMode === "BackCompat" ? s - a.clientWidth : a.clientWidth - a.offsetWidth * Ah(a);
	if (d <= 0 && f > 0 && f / Ah(a.ownerDocument.body || a) <= Ih) {
		let e = _h(a).scrollbarGutter;
		e && e !== "auto" && (s -= f);
	}
	return {
		width: s,
		height: c,
		x: l,
		y: u
	};
}
function Rh(e, t) {
	let n = kh(e, !0, t === "fixed"), r = n.top + e.clientTop, i = n.left + e.clientLeft, a = Th(e);
	return {
		width: e.clientWidth * a.x,
		height: e.clientHeight * a.y,
		x: i * a.x,
		y: r * a.y
	};
}
function zh(e, t, n) {
	let r;
	if (t === "viewport" || t === "layoutViewport") r = Lh(e, n, t);
	else if (t === "document") r = Fh(eh(e));
	else if (nh(t)) r = Rh(t, n);
	else {
		let n = Dh(e);
		r = {
			x: t.x - n.x,
			y: t.y - n.y,
			width: t.width,
			height: t.height
		};
	}
	return Xm(r);
}
function Bh(e, t) {
	let n = t.get(e);
	if (n) return n;
	let r = xh(e, [], !1).filter((e) => nh(e) && !gh(e)), i = null, a = _h(e).position === "fixed", o = a ? yh(e) : e;
	for (; nh(o) && !gh(o);) {
		let e = _h(o), t = ph(o), n = i ? i.position : a ? "fixed" : "";
		if (!t && (n === "fixed" || n === "absolute" && e.position === "static") ? r = r.filter((e) => e !== o) : i = e, ch(o)) {
			let e = xh(o, [], !1);
			r = r.filter((t) => !e.includes(t));
			break;
		}
		o = yh(o);
	}
	return t.set(e, r), r;
}
function Vh(e) {
	let { element: t, boundary: n, rootBoundary: r, strategy: i } = e, a = [...n === "clippingAncestors" ? ch(t) ? [] : Bh(t, this._c) : [].concat(n), r], o = zh(t, a[0], i), s = o.top, c = o.right, l = o.bottom, u = o.left;
	for (let e = 1; e < a.length; e++) {
		let n = zh(t, a[e], i);
		s = qm(n.top, s), c = Km(n.right, c), l = Km(n.bottom, l), u = qm(n.left, u);
	}
	return {
		width: c - u,
		height: l - s,
		x: u,
		y: s
	};
}
function Hh(e) {
	let { width: t, height: n } = Ch(e);
	return {
		width: t,
		height: n
	};
}
function Uh(e, t, n, r) {
	let i = rh(t), a = eh(t), o = n === "fixed", s = kh(e, !0, o, t), c = {
		scrollLeft: 0,
		scrollTop: 0
	}, l = 0, u = 0;
	if ((i || !o) && ((Qm(t) !== "body" || ah(a)) && (c = vh(t)), i)) {
		let e = kh(t, !0, o, t);
		l = e.x + t.clientLeft, u = e.y + t.clientTop;
	}
	i || (l = jh(a));
	let d = !i && !o ? Mh(a, c) : Ym(0), f = nh(t) ? 1 : Ah(r);
	return {
		x: (s.left + c.scrollLeft - l - d.x) / f,
		y: (s.top + c.scrollTop - u - d.y) / f,
		width: s.width / f,
		height: s.height / f
	};
}
function Wh(e) {
	return _h(e).position === "static";
}
function Gh(e, t) {
	if (!rh(e) || _h(e).position === "fixed") return null;
	if (t) return t(e);
	let n = e.offsetParent;
	return eh(e) === n && (n = n.ownerDocument.body), n;
}
function Kh(e, t) {
	let n = $m(e);
	if (ch(e)) return n;
	if (!rh(e)) {
		let t = yh(e);
		for (; t && !gh(t);) {
			if (nh(t) && !Wh(t)) return t;
			t = yh(t);
		}
		return n;
	}
	let r = Gh(e, t);
	for (; r && oh(r) && Wh(r);) r = Gh(r, t);
	return r && gh(r) && Wh(r) && !ph(r) ? n : r || mh(e) || n;
}
var qh = async function(e) {
	let t = this.getOffsetParent || Kh, n = await (0, this.getDimensions)(e.floating);
	return {
		reference: Uh(e.reference, await t(e.floating), e.strategy, e.floating),
		floating: {
			x: 0,
			y: 0,
			width: n.width,
			height: n.height
		}
	};
};
function Jh(e) {
	return _h(e).direction === "rtl";
}
var Yh = {
	convertOffsetParentRelativeRectToViewportRelativeRect: Nh,
	getDocumentElement: eh,
	getClippingRect: Vh,
	getOffsetParent: Kh,
	getElementRects: qh,
	getClientRects: Ph,
	getDimensions: Hh,
	getScale: Th,
	isElement: nh,
	isRTL: Jh
}, Xh = "Thumb", Zh = /* @__PURE__ */ Tr({
	__name: "thumb",
	props: dm,
	setup(e) {
		let t = e, n = U(fm), r = Wm("scrollbar");
		n || mm(Xh, "can not inject scrollbar context");
		let i = /* @__PURE__ */ B(), a = /* @__PURE__ */ B(), o = /* @__PURE__ */ B({}), s = /* @__PURE__ */ B(!1), c = !1, l = !1, u = 0, d = 0, f = ym ? document.onselectstart : null, p = Z(() => lm[t.vertical ? "vertical" : "horizontal"]), m = Z(() => um({
			size: t.size,
			move: t.move,
			bar: p.value
		})), h = Z(() => i.value[p.value.offset] ** 2 / n.wrapElement[p.value.scrollSize] / t.ratio / a.value[p.value.offset]), g = () => {
			let { x: e, y: n } = Yh.getScale(i.value);
			return t.vertical ? n : e;
		}, _ = (e) => {
			if (e.stopPropagation(), e.ctrlKey || [1, 2].includes(e.button)) return;
			window.getSelection()?.removeAllRanges(), y(e);
			let t = e.currentTarget;
			t && (o.value[p.value.axis] = t[p.value.offset] - (e[p.value.client] - t.getBoundingClientRect()[p.value.direction]) / g());
		}, v = (e) => {
			if (!a.value || !i.value || !n.wrapElement) return;
			let t = (Math.abs(e.target.getBoundingClientRect()[p.value.direction] - e[p.value.client]) / g() - a.value[p.value.offset] / 2) * 100 * h.value / i.value[p.value.offset];
			n.wrapElement[p.value.scroll] = t * n.wrapElement[p.value.scrollSize] / 100;
		}, y = (e) => {
			e.stopImmediatePropagation(), c = !0, u = n.wrapElement.scrollHeight, d = n.wrapElement.scrollWidth, document.addEventListener("mousemove", b), document.addEventListener("mouseup", x), f = document.onselectstart, document.onselectstart = () => !1;
		}, b = (e) => {
			if (!i.value || !a.value || c === !1) return;
			let t = o.value[p.value.axis];
			if (!t) return;
			let r = ((e[p.value.client] - i.value.getBoundingClientRect()[p.value.direction]) / g() - (a.value[p.value.offset] - t)) * 100 * h.value / i.value[p.value.offset];
			p.value.scroll === "scrollLeft" ? n.wrapElement[p.value.scroll] = r * d / 100 : n.wrapElement[p.value.scroll] = r * u / 100;
		}, x = () => {
			c = !1, o.value[p.value.axis] = 0, document.removeEventListener("mousemove", b), document.removeEventListener("mouseup", x), w(), l && (s.value = !1);
		}, S = () => {
			l = !1, s.value = !!t.size;
		}, C = () => {
			l = !0, s.value = c;
		};
		Ur(() => {
			w(), document.removeEventListener("mouseup", x);
		});
		let w = () => {
			document.onselectstart !== f && (document.onselectstart = f);
		};
		return Om(/* @__PURE__ */ on(n, "scrollbarElement"), "mousemove", S), Om(/* @__PURE__ */ on(n, "scrollbarElement"), "mouseleave", C), (t, n) => (q(), Oa(ko, {
			name: V(r).b("fade"),
			persisted: ""
		}, {
			default: Bn(() => [Vn(Y("div", {
				ref_key: "instance",
				ref: i,
				class: P([V(r).e("bar"), V(r).is(p.value.key)]),
				onMousedown: v,
				onClick: n[0] ||= As(() => {}, ["stop"])
			}, [Y("div", {
				ref_key: "thumb",
				ref: a,
				class: P(V(r).e("thumb")),
				style: se(m.value),
				onMousedown: _
			}, null, 38)], 34), [[qo, e.always || s.value]])]),
			_: 1
		}, 8, ["name"]));
	}
}), Qh = /* @__PURE__ */ Tr({
	__name: "bar",
	props: Gm,
	setup(e, { expose: t }) {
		let n = e, r = U(fm), i = /* @__PURE__ */ B(0), a = /* @__PURE__ */ B(0), o = /* @__PURE__ */ B(""), s = /* @__PURE__ */ B(""), c = /* @__PURE__ */ B(1), l = /* @__PURE__ */ B(1);
		return t({
			handleScroll: (e) => {
				if (e) {
					let t = e.offsetHeight - 4, n = e.offsetWidth - 4;
					a.value = e.scrollTop * 100 / t * c.value, i.value = e.scrollLeft * 100 / n * l.value;
				}
			},
			update: () => {
				let e = r?.wrapElement;
				if (!e) return;
				let t = e.offsetHeight - 4, i = e.offsetWidth - 4, a = t ** 2 / e.scrollHeight, u = i ** 2 / e.scrollWidth, d = Math.max(a, n.minSize), f = Math.max(u, n.minSize);
				c.value = a / (t - a) / (d / (t - d)), l.value = u / (i - u) / (f / (i - f)), s.value = d + 4 < t ? `${d}px` : "", o.value = f + 4 < i ? `${f}px` : "";
			}
		}), (t, n) => (q(), J(G, null, [X(Zh, {
			move: i.value,
			ratio: l.value,
			size: o.value,
			always: e.always
		}, null, 8, [
			"move",
			"ratio",
			"size",
			"always"
		]), X(Zh, {
			move: a.value,
			ratio: c.value,
			size: s.value,
			vertical: "",
			always: e.always
		}, null, 8, [
			"move",
			"ratio",
			"size",
			"always"
		])], 64));
	}
}), $h = null;
function eg(e = !1) {
	if (!ym) return "negative";
	if ($h === null || e) {
		let e = document.createElement("div"), t = e.style;
		t.width = "50px", t.height = "50px", t.overflow = "scroll", t.direction = "rtl", t.position = "absolute", t.visibility = "hidden", t.top = "-9999px";
		let n = document.createElement("div"), r = n.style;
		r.width = "100px", r.height = "100px", e.appendChild(n), document.body.appendChild(e), e.scrollLeft > 0 ? $h = "positive-descending" : (e.scrollLeft = 1, $h = e.scrollLeft === 0 ? "negative" : "positive-ascending"), document.body.removeChild(e);
	}
	return $h;
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47/node_modules/element-plus/es/components/scrollbar/src/mask.mjs
var tg = /* @__PURE__ */ Tr({
	__name: "mask",
	props: { mask: {
		type: [Boolean, String],
		required: !0
	} },
	setup(e, { expose: t }) {
		let n = Wm("scrollbar"), r = U(fm), i = [
			"top",
			"bottom",
			"left",
			"right"
		], a = /* @__PURE__ */ Bt({
			top: !1,
			bottom: !1,
			left: !1,
			right: !1
		}), o = /* @__PURE__ */ Xt({}), s = () => {
			let e = r.wrapElement;
			if (!e) return;
			let { clientHeight: t, scrollHeight: n, scrollTop: i, clientWidth: o, scrollWidth: s, scrollLeft: c } = e, l = n - t, u = s - o, d = t > 0 && l > 1, f = o > 0 && u > 1, p = c;
			if (f && Lm(e, "direction") === "rtl") switch (eg()) {
				case "negative":
					p = u + c;
					break;
				case "positive-ascending": p = u - c;
			}
			a.top = d && i > 1, a.bottom = d && l - i > 1, a.left = f && p > 1, a.right = f && u - p > 1;
		};
		return t({
			update: () => {
				let { wrapElement: e, scrollbarElement: t } = r;
				if (!e || !t) return;
				let { offsetLeft: n, offsetTop: i, clientLeft: a, clientTop: c, clientWidth: l, clientHeight: u } = e, d = n + a, f = i + c, p = {
					left: `${d}px`,
					width: `${l}px`,
					maxHeight: `${u}px`
				}, m = {
					top: `${f}px`,
					height: `${u}px`,
					maxWidth: `${l}px`
				};
				o.value = {
					top: {
						...p,
						top: `${f}px`
					},
					bottom: {
						...p,
						bottom: `${t.clientHeight - f - u}px`
					},
					left: {
						...m,
						left: `${d}px`
					},
					right: {
						...m,
						right: `${t.clientWidth - d - l}px`
					}
				}, s();
			},
			handleScroll: s
		}), (t, r) => (q(), J("div", {
			class: P(V(n).e("mask")),
			"aria-hidden": "true"
		}, [(q(), J(G, null, ei(i, (t) => X(ko, {
			key: t,
			name: V(n).b("mask-fade")
		}, {
			default: Bn(() => [e.mask === !0 || e.mask === t ? Vn((q(), J("div", {
				key: 0,
				class: P(V(n).e(`${t}-mask`)),
				style: se(o.value[t]),
				"aria-hidden": "true"
			}, null, 6)), [[qo, V(a)[t]]]) : Ra("v-if", !0)]),
			_: 2
		}, 1032, ["name"])), 64))], 2));
	}
}), ng = ["tabindex"], rg = "ElScrollbar", ig = qp(/* @__PURE__ */ Tr({
	name: rg,
	__name: "scrollbar",
	props: sm,
	emits: cm,
	setup(e, { expose: t, emit: n }) {
		let r = e, i = n, a = Wm("scrollbar"), o, s, c, l = 0, u = 0, d = 0, f = "", p = {
			bottom: !1,
			top: !1,
			right: !1,
			left: !1
		}, m = /* @__PURE__ */ B(), h = /* @__PURE__ */ B(), g = /* @__PURE__ */ B(), _ = /* @__PURE__ */ B(), y = /* @__PURE__ */ B(), b = Z(() => {
			let e = {}, t = Rm(r.height), n = Rm(r.maxHeight);
			return t && (e.height = t), n && (e.maxHeight = n), [r.wrapStyle, e];
		}), x = Z(() => [
			r.wrapClass,
			a.e("wrap"),
			{ [a.em("wrap", "hidden-default")]: !r.native }
		]), S = Z(() => [a.e("view"), r.viewClass]), C = (e) => p[e] ?? !1, w = {
			top: "bottom",
			bottom: "top",
			left: "right",
			right: "left"
		}, T = (e) => {
			let t = w[f];
			if (!t) return;
			let n = e[f], r = e[t];
			n && !p[f] && (p[f] = !0), !r && p[t] && (p[t] = !1);
		}, E = () => {
			if (h.value) {
				_.value?.handleScroll(h.value), y.value?.handleScroll();
				let e = u, t = d;
				u = h.value.scrollTop, d = h.value.scrollLeft;
				let n = {
					bottom: !zm(h.value.scrollHeight - r.distance, h.value.clientHeight + u),
					top: u <= r.distance && e !== 0,
					right: !zm(h.value.scrollWidth - r.distance, h.value.clientWidth + d) && t !== d,
					left: d <= r.distance && t !== 0
				};
				if (i("scroll", {
					scrollTop: u,
					scrollLeft: d
				}), e !== u && (f = u > e ? "bottom" : "top"), t !== d && (f = d > t ? "right" : "left"), r.distance > 0) {
					if (C(f)) return;
					T(n);
				}
				n[f] && i("end-reached", f);
			}
		};
		function D(e, t) {
			v(e) ? h.value.scrollTo(e) : Zp(e) && Zp(t) && h.value.scrollTo(e, t);
		}
		let O = (e) => {
			Zp(e) ? h.value.scrollTop = e : hm(rg, "value must be a number");
		}, k = (e) => {
			Zp(e) ? h.value.scrollLeft = e : hm(rg, "value must be a number");
		}, A = () => {
			_.value?.update(), y.value?.update(), p[f] = !1, h.value && _.value?.handleScroll(h.value);
		}, j = () => {
			l ||= requestAnimationFrame(() => {
				l = 0, h.value && (_.value?.update(), _.value?.handleScroll(h.value), y.value?.update());
			});
		};
		return W(() => r.noresize, (e) => {
			e ? (o?.(), s?.(), c?.()) : ({stop: o} = Pm(g, A), {stop: s} = Pm(h, A), c = Om("resize", A));
		}, { immediate: !0 }), W(() => [r.maxHeight, r.height], () => {
			(!r.native || r.mask) && Dn(() => {
				A();
			});
		}), Un(fm, /* @__PURE__ */ zt({
			scrollbarElement: m,
			wrapElement: h
		})), Nr(() => {
			h.value && (h.value.scrollTop = u, h.value.scrollLeft = d, y.value?.update());
		}), Br(() => {
			(!r.native || r.mask) && Dn(() => {
				A();
			});
		}), Hr(() => A()), t({
			wrapRef: h,
			update: A,
			scrollTo: D,
			setScrollTop: O,
			setScrollLeft: k,
			handleScroll: E
		}), (t, n) => (q(), J("div", {
			ref_key: "scrollbarRef",
			ref: m,
			class: P(V(a).b())
		}, [
			Y("div", {
				ref_key: "wrapRef",
				ref: h,
				class: P(x.value),
				style: se(b.value),
				tabindex: e.tabindex,
				onScroll: E,
				onTransitionend: j,
				onAnimationend: j
			}, [(q(), Oa(Zr(e.tag), {
				id: e.id,
				ref_key: "resizeRef",
				ref: g,
				class: P(S.value),
				style: se(e.viewStyle),
				role: e.role,
				"aria-label": e.ariaLabel,
				"aria-orientation": e.ariaOrientation
			}, {
				default: Bn(() => [ti(t.$slots, "default")]),
				_: 3
			}, 8, [
				"id",
				"class",
				"style",
				"role",
				"aria-label",
				"aria-orientation"
			]))], 46, ng),
			X(ko, { name: V(a).b("mask-fade") }, {
				default: Bn(() => [e.mask ? (q(), Oa(tg, {
					key: 0,
					ref_key: "maskRef",
					ref: y,
					mask: e.mask
				}, null, 8, ["mask"])) : Ra("v-if", !0)]),
				_: 1
			}, 8, ["name"]),
			e.native ? Ra("v-if", !0) : (q(), Oa(Qh, {
				key: 0,
				ref_key: "barRef",
				ref: _,
				always: e.always,
				"min-size": e.minSize
			}, null, 8, ["always", "min-size"]))
		], 2));
	}
})), ag = "update:modelValue", og = "change", sg = rm({
	type: String,
	values: [
		"",
		"default",
		"small",
		"large"
	],
	required: !1
}), cg = Symbol("size"), lg = () => {
	let e = U(cg, {});
	return Z(() => V(e.size) || "");
}, ug = {
	modelValue: {
		type: [
			Number,
			String,
			Boolean
		],
		default: void 0
	},
	label: {
		type: [
			String,
			Boolean,
			Number,
			Object
		],
		default: void 0
	},
	value: {
		type: [
			String,
			Boolean,
			Number,
			Object
		],
		default: void 0
	},
	indeterminate: Boolean,
	disabled: {
		type: Boolean,
		default: void 0
	},
	checked: Boolean,
	name: {
		type: String,
		default: void 0
	},
	trueValue: {
		type: [String, Number],
		default: void 0
	},
	falseValue: {
		type: [String, Number],
		default: void 0
	},
	trueLabel: {
		type: [String, Number],
		default: void 0
	},
	falseLabel: {
		type: [String, Number],
		default: void 0
	},
	id: {
		type: String,
		default: void 0
	},
	border: Boolean,
	size: sg,
	tabindex: [String, Number],
	validateEvent: {
		type: Boolean,
		default: !0
	},
	ariaLabel: String,
	...om(["ariaControls"])
}, dg = {
	[ag]: (e) => g(e) || Zp(e) || Xp(e),
	change: (e) => g(e) || Zp(e) || Xp(e)
}, fg = Symbol("checkboxGroupContextKey"), pg = ({ from: e, replacement: t, scope: n, version: r, ref: i, type: a = "API" }, o) => {
	W(() => V(o), (o) => {
		o && hm(n, `[${a}] ${e} is about to be deprecated in version ${r}, please use ${t} instead.
For more detail, please visit: ${i}
`);
	}, { immediate: !0 });
}, mg = {
	prefix: Math.floor(Math.random() * 1e4),
	current: 0
}, hg = Symbol("elIdInjection"), gg = () => Ya() ? U(hg, mg) : mg, _g = (e) => {
	let t = gg();
	!ym && t === mg && hm("IdInjection", "Looks like you are using server rendering, you must provide a id provider to ensure the hydration process to be succeed\nusage: app.provide(ID_INJECTION_KEY, {\n  prefix: number,\n  current: number,\n})");
	let n = Um();
	return _m(() => V(e) || `${n.value}-id-${t.prefix}-${t.current++}`);
}, vg = Symbol("formContextKey"), yg = Symbol("formItemContextKey"), bg = () => ({
	form: U(vg, void 0),
	formItem: U(yg, void 0)
}), xg = (e, { formItemContext: t, disableIdGeneration: n, disableIdManagement: r }) => {
	n ||= /* @__PURE__ */ B(!1), r ||= /* @__PURE__ */ B(!1);
	let i = Ya(), a = () => {
		let e = i?.parent;
		for (; e;) {
			if (e.type.name === "ElFormItem") return !1;
			if (e.type.name === "ElLabelWrap") return !0;
			e = e.parent;
		}
		return !1;
	}, o = /* @__PURE__ */ B(), s, c = Z(() => !!(!(e.label || e.ariaLabel) && t && t.inputIds && t.inputIds?.length <= 1));
	return Br(() => {
		s = W([/* @__PURE__ */ on(e, "id"), n], ([e, n]) => {
			let i = e ?? (n ? void 0 : _g().value);
			i !== o.value && (t?.removeInputId && !a() && (o.value && t.removeInputId(o.value), !r?.value && !n && i && t.addInputId(i)), o.value = i);
		}, { immediate: !0 });
	}), Wr(() => {
		s && s(), t?.removeInputId && o.value && t.removeInputId(o.value);
	}), {
		isLabeledByFormItem: c,
		inputId: o
	};
}, Sg = (e) => {
	let t = Ya();
	return Z(() => t?.proxy?.$props?.[e]);
}, Cg = (e, t = {}) => {
	let n = /* @__PURE__ */ B(void 0), r = t.prop ? n : Sg("size"), i = t.global ? n : lg(), a = t.form ? { size: void 0 } : U(vg, void 0), o = t.formItem ? { size: void 0 } : U(yg, void 0);
	return Z(() => r.value || V(e) || o?.size || a?.size || i.value || "");
}, wg = (e) => {
	let t = Sg("disabled"), n = U(vg, void 0);
	return Z(() => t.value ?? V(e) ?? n?.disabled ?? !1);
}, Tg = ({ model: e, isChecked: t }) => {
	let n = U(fg, void 0), r = U(vg, void 0), i = Z(() => {
		let r = n?.max?.value, i = n?.min?.value;
		return !Yp(r) && e.value.length >= r && !t.value || !Yp(i) && e.value.length <= i && t.value;
	});
	return {
		isDisabled: wg(Z(() => n === void 0 ? r?.disabled ?? i.value : n.disabled?.value || i.value)),
		isLimitDisabled: i
	};
}, Eg = (e, { model: t, isLimitExceeded: n, hasOwnLabel: i, isDisabled: a, isLabeledByFormItem: o }) => {
	let s = U(fg, void 0), { formItem: c } = bg(), { emit: l } = Ya();
	function u(t) {
		return [
			!0,
			e.trueValue,
			e.trueLabel
		].includes(t) ? e.trueValue ?? e.trueLabel ?? !0 : e.falseValue ?? e.falseLabel ?? !1;
	}
	function d(e, t) {
		l(og, u(e), t);
	}
	function f(e) {
		if (n.value) return;
		let t = e.target;
		l(og, u(t.checked), e);
	}
	async function p(r) {
		n.value || i.value || a.value || !o.value || r.composedPath().some((e) => e.tagName === "LABEL") || (t.value = u([
			!1,
			e.falseValue,
			e.falseLabel
		].includes(t.value)), await Dn(), d(t.value, r));
	}
	let m = Z(() => s?.validateEvent || e.validateEvent);
	return W(() => e.modelValue, () => {
		m.value && c?.validate("change").catch(r);
	}), {
		handleChange: f,
		onClickRoot: p
	};
}, Dg = (e) => {
	let t = /* @__PURE__ */ B(!1), { emit: n, vnode: r } = Ya(), i = U(fg, void 0), a = Z(() => Yp(i) === !1), o = /* @__PURE__ */ B(!1), s = Z(() => {
		let e = r.props ?? {};
		return "modelValue" in e || "model-value" in e;
	}), c = Z({
		get() {
			return a.value ? i?.modelValue?.value : s.value ? e.modelValue : t.value;
		},
		set(e) {
			a.value && d(e) ? (o.value = i?.max?.value !== void 0 && e.length > i?.max.value && e.length > c.value.length, o.value === !1 && i?.changeEvent?.(e)) : (n(ag, e), t.value = e);
		}
	});
	return {
		model: c,
		isGroup: a,
		isLimitExceeded: o
	};
}, Og = (e, t, { model: n }) => {
	let r = U(fg, void 0), i = /* @__PURE__ */ B(!1), a = Z(() => Qp(e.value) ? e.label : e.value), o = Z(() => {
		let t = n.value;
		return Xp(t) ? t : d(t) ? v(a.value) ? t.map(R).some((e) => Np(e, a.value)) : t.map(R).includes(a.value) : t == null ? !!t : t === e.trueValue || t === e.trueLabel;
	});
	return {
		checkboxButtonSize: Cg(Z(() => r?.size?.value), { prop: !0 }),
		isChecked: o,
		isFocused: i,
		checkboxSize: Cg(Z(() => r?.size?.value)),
		hasOwnLabel: Z(() => !!t.default || !Qp(a.value)),
		actualValue: a
	};
}, kg = (e, t) => {
	let { formItem: n } = bg(), { model: r, isGroup: i, isLimitExceeded: a } = Dg(e), { isFocused: o, isChecked: s, checkboxButtonSize: c, checkboxSize: l, hasOwnLabel: u, actualValue: f } = Og(e, t, { model: r }), { isDisabled: p } = Tg({
		model: r,
		isChecked: s
	}), { inputId: m, isLabeledByFormItem: h } = xg(e, {
		formItemContext: n,
		disableIdGeneration: u,
		disableIdManagement: i
	}), { handleChange: g, onClickRoot: _ } = Eg(e, {
		model: r,
		isLimitExceeded: a,
		hasOwnLabel: u,
		isDisabled: p,
		isLabeledByFormItem: h
	});
	return (() => {
		function t() {
			d(r.value) && !r.value.includes(f.value) ? r.value.push(f.value) : r.value = e.trueValue ?? e.trueLabel ?? !0;
		}
		e.checked && t();
	})(), pg({
		from: "label act as value",
		replacement: "value",
		version: "3.0.0",
		scope: "el-checkbox",
		ref: "https://element-plus.org/en-US/component/checkbox.html"
	}, Z(() => i.value && Qp(e.value))), pg({
		from: "true-label",
		replacement: "true-value",
		version: "3.0.0",
		scope: "el-checkbox",
		ref: "https://element-plus.org/en-US/component/checkbox.html"
	}, Z(() => !!e.trueLabel)), pg({
		from: "false-label",
		replacement: "false-value",
		version: "3.0.0",
		scope: "el-checkbox",
		ref: "https://element-plus.org/en-US/component/checkbox.html"
	}, Z(() => !!e.falseLabel)), {
		inputId: m,
		isLabeledByFormItem: h,
		isChecked: s,
		isDisabled: p,
		isFocused: o,
		checkboxButtonSize: c,
		checkboxSize: l,
		hasOwnLabel: u,
		model: r,
		actualValue: f,
		handleChange: g,
		onClickRoot: _
	};
}, Ag = [
	"id",
	"indeterminate",
	"name",
	"tabindex",
	"disabled"
], jg = /* @__PURE__ */ Tr({
	name: "ElCheckbox",
	__name: "checkbox",
	props: ug,
	emits: dg,
	setup(e) {
		let t = e, { inputId: n, isLabeledByFormItem: r, isChecked: i, isDisabled: a, isFocused: o, checkboxSize: s, hasOwnLabel: c, model: l, actualValue: u, handleChange: d, onClickRoot: f } = kg(t, si()), p = Z(() => t.trueValue || t.falseValue || t.trueLabel || t.falseLabel ? {
			"true-value": t.trueValue ?? t.trueLabel ?? !0,
			"false-value": t.falseValue ?? t.falseLabel ?? !1
		} : { value: u.value }), m = Wm("checkbox"), h = Z(() => [
			m.b(),
			m.m(s.value),
			m.is("disabled", a.value),
			m.is("bordered", t.border),
			m.is("checked", i.value)
		]), g = Z(() => [
			m.e("input"),
			m.is("disabled", a.value),
			m.is("checked", i.value),
			m.is("indeterminate", t.indeterminate),
			m.is("focus", o.value)
		]);
		return (t, i) => (q(), Oa(Zr(!V(c) && V(r) ? "span" : "label"), {
			for: !V(c) && V(r) ? null : V(n),
			class: P(h.value),
			"aria-controls": e.indeterminate ? e.ariaControls : null,
			"aria-checked": e.indeterminate ? "mixed" : void 0,
			"aria-label": e.ariaLabel,
			onClick: V(f)
		}, {
			default: Bn(() => [Y("span", { class: P(g.value) }, [Vn(Y("input", Ha({
				id: V(n),
				"onUpdate:modelValue": i[0] ||= (e) => /* @__PURE__ */ z(l) ? l.value = e : null,
				class: V(m).e("original"),
				type: "checkbox",
				indeterminate: e.indeterminate,
				name: e.name,
				tabindex: e.tabindex,
				disabled: V(a)
			}, p.value, {
				onChange: i[1] ||= (...e) => V(d) && V(d)(...e),
				onFocus: i[2] ||= (e) => o.value = !0,
				onBlur: i[3] ||= (e) => o.value = !1,
				onClick: i[4] ||= As(() => {}, ["stop"])
			}), null, 16, Ag), [[ws, V(l)]]), Y("span", { class: P(V(m).e("inner")) }, null, 2)], 2), V(c) ? (q(), J("span", {
				key: 0,
				class: P(V(m).e("label"))
			}, [ti(t.$slots, "default"), t.$slots.default ? Ra("v-if", !0) : (q(), J(G, { key: 0 }, [Ia(Ce(e.label), 1)], 64))], 2)) : Ra("v-if", !0)]),
			_: 3
		}, 8, [
			"for",
			"class",
			"aria-controls",
			"aria-checked",
			"aria-label",
			"onClick"
		]));
	}
}), Mg = [
	"name",
	"tabindex",
	"disabled"
], Ng = /* @__PURE__ */ Tr({
	name: "ElCheckboxButton",
	__name: "checkbox-button",
	props: ug,
	emits: dg,
	setup(e) {
		let t = e, { isFocused: n, isChecked: r, isDisabled: i, checkboxButtonSize: a, model: o, actualValue: s, handleChange: c } = kg(t, si()), l = Z(() => t.trueValue || t.falseValue || t.trueLabel || t.falseLabel ? {
			"true-value": t.trueValue ?? t.trueLabel ?? !0,
			"false-value": t.falseValue ?? t.falseLabel ?? !1
		} : { value: s.value }), u = U(fg, void 0), d = Wm("checkbox"), f = Z(() => {
			let e = u?.fill?.value ?? "";
			return {
				backgroundColor: e,
				borderColor: e,
				color: u?.textColor?.value ?? "",
				boxShadow: e ? `-1px 0 0 0 ${e}` : void 0
			};
		}), p = Z(() => [
			d.b("button"),
			d.bm("button", a.value),
			d.is("disabled", i.value),
			d.is("checked", r.value),
			d.is("focus", n.value)
		]);
		return (t, a) => (q(), J("label", { class: P(p.value) }, [Vn(Y("input", Ha({
			"onUpdate:modelValue": a[0] ||= (e) => /* @__PURE__ */ z(o) ? o.value = e : null,
			class: V(d).be("button", "original"),
			type: "checkbox",
			name: e.name,
			tabindex: e.tabindex,
			disabled: V(i)
		}, l.value, {
			onChange: a[1] ||= (...e) => V(c) && V(c)(...e),
			onFocus: a[2] ||= (e) => n.value = !0,
			onBlur: a[3] ||= (e) => n.value = !1,
			onClick: a[4] ||= As(() => {}, ["stop"])
		}), null, 16, Mg), [[ws, V(o)]]), t.$slots.default || e.label ? (q(), J("span", {
			key: 0,
			class: P(V(d).be("button", "inner")),
			style: se(V(r) ? f.value : void 0)
		}, [ti(t.$slots, "default", {}, () => [Ia(Ce(e.label), 1)])], 6)) : Ra("v-if", !0)], 2));
	}
}), Pg = im({
	modelValue: {
		type: tm(Array),
		default: () => []
	},
	disabled: {
		type: Boolean,
		default: void 0
	},
	min: Number,
	max: Number,
	size: sg,
	fill: String,
	textColor: String,
	tag: {
		type: String,
		default: "div"
	},
	validateEvent: {
		type: Boolean,
		default: !0
	},
	options: { type: tm(Array) },
	props: {
		type: tm(Object),
		default: () => Ig
	},
	type: {
		type: String,
		values: ["checkbox", "button"],
		default: "checkbox"
	},
	...om(["ariaLabel"])
}), Fg = {
	[ag]: (e) => d(e),
	change: (e) => d(e)
}, Ig = {
	label: "label",
	value: "value",
	disabled: "disabled"
}, Lg = /* @__PURE__ */ Tr({
	name: "ElCheckboxGroup",
	__name: "checkbox-group",
	props: Pg,
	emits: Fg,
	setup(e, { emit: t }) {
		let n = e, i = t, a = Wm("checkbox"), o = wg(), { formItem: s } = bg(), { inputId: c, isLabeledByFormItem: l } = xg(n, { formItemContext: s }), u = async (e) => {
			i(ag, e), await Dn(), i(og, e);
		}, d = Z({
			get() {
				return n.modelValue;
			},
			set(e) {
				u(e);
			}
		}), f = Z(() => ({
			...Ig,
			...n.props
		})), p = (e) => {
			let { label: t, value: n, disabled: r } = f.value, i = {
				label: e[t],
				value: e[n],
				disabled: e[r]
			};
			return {
				...Vp(e, [
					t,
					n,
					r
				]),
				...i
			};
		}, m = Z(() => n.type === "button" ? Ng : jg);
		return Un(fg, {
			...Gp(/* @__PURE__ */ nn(n), [
				"size",
				"min",
				"max",
				"validateEvent",
				"fill",
				"textColor"
			]),
			disabled: o,
			modelValue: d,
			changeEvent: u
		}), W(() => n.modelValue, (e, t) => {
			n.validateEvent && !Np(e, t) && s?.validate("change").catch(r);
		}), (t, n) => (q(), Oa(Zr(e.tag), {
			id: V(c),
			class: P(V(a).b("group")),
			role: "group",
			"aria-label": V(l) ? void 0 : e.ariaLabel || "checkbox-group",
			"aria-labelledby": V(l) ? V(s)?.labelId : void 0
		}, {
			default: Bn(() => [ti(t.$slots, "default", {}, () => [(q(!0), J(G, null, ei(e.options, (e, t) => (q(), Oa(Zr(m.value), Ha({ key: t }, { ref_for: !0 }, p(e)), null, 16))), 128))])]),
			_: 3
		}, 8, [
			"id",
			"class",
			"aria-label",
			"aria-labelledby"
		]));
	}
}), Rg = qp(jg, {
	CheckboxButton: Ng,
	CheckboxGroup: Lg
});
Jp(Ng), Jp(Lg);
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47/node_modules/element-plus/es/constants/aria.mjs
var zg = {
	tab: "Tab",
	enter: "Enter",
	space: "Space",
	left: "ArrowLeft",
	up: "ArrowUp",
	right: "ArrowRight",
	down: "ArrowDown",
	esc: "Escape",
	delete: "Delete",
	backspace: "Backspace",
	numpadEnter: "NumpadEnter",
	pageUp: "PageUp",
	pageDown: "PageDown",
	home: "Home",
	end: "End"
}, Bg = (e) => {
	if (e.code && e.code !== "Unidentified") return e.code;
	let t = Vg(e);
	return t ? Object.values(zg).includes(t) ? t : t === " " ? zg.space : "" : "";
}, Vg = (e) => {
	let t = e.key && e.key !== "Unidentified" ? e.key : "";
	if (!t && e.type === "keyup" && Fm()) {
		let n = e.target;
		t = n.value.charAt(n.selectionStart - 1);
	}
	return t;
}, Hg = {
	ArrowLeft: "prev",
	ArrowUp: "prev",
	ArrowRight: "next",
	ArrowDown: "next",
	PageUp: "first",
	Home: "first",
	PageDown: "last",
	End: "last"
}, Ug = (e, t) => {
	if (t !== "rtl") return e;
	switch (e) {
		case zg.right: return zg.left;
		case zg.left: return zg.right;
		default: return e;
	}
}, Wg = (e, t, n) => {
	let r = Ug(Bg(e), n);
	if (!(t === "vertical" && [zg.left, zg.right].includes(r)) && !(t === "horizontal" && [zg.up, zg.down].includes(r))) return Hg[r];
}, Gg = matchMedia("(prefers-reduced-motion: reduce), (forced-colors: active)"), Kg = /* @__PURE__ */ new Set();
function qg(e, t, n) {
	if (Gg.matches || document.hidden || !e.isConnected || !e.animate) return;
	let r = e.animate(t, n);
	Kg.add(r);
	let i = () => Kg.delete(r);
	return r.finished.then(i, i), r;
}
function Jg() {
	if (Gg.matches || document.hidden) for (let e of Kg) e.cancel();
}
Gg.addEventListener("change", Jg), document.addEventListener("visibilitychange", Jg);
// src/artwork.ts
var Yg = [
	[[
		"#f4fbfb",
		"#cee9ee",
		"#95cddd",
		"#b8b3e0",
		"#ffe7c4",
		"#ffffff"
	], [
		"#0d1627",
		"#182b3e",
		"#246b7d",
		"#4f4d7a",
		"#a17e77",
		"#a9d5e6"
	]],
	[[
		"#fff7f2",
		"#f8ded3",
		"#f1b4a6",
		"#caaac8",
		"#fff2b9",
		"#ffffff"
	], [
		"#1e1628",
		"#3b2133",
		"#844b4f",
		"#653e65",
		"#af7b59",
		"#e6c7b9"
	]],
	[[
		"#f9fbf2",
		"#d7e7df",
		"#92c0b4",
		"#7fa3b5",
		"#ffd7a6",
		"#ffffff"
	], [
		"#071b24",
		"#16363b",
		"#31675f",
		"#20415c",
		"#a7835d",
		"#aad4cb"
	]],
	[[
		"#f6f5ff",
		"#dfdef8",
		"#a1bcf0",
		"#c5a5da",
		"#ffe1b3",
		"#ffffff"
	], [
		"#0e1129",
		"#222544",
		"#375b8c",
		"#684274",
		"#957570",
		"#c1cde6"
	]]
], Xg = [
	["潮汐丝绸", "Tidal Silk"],
	["瓷光花瓣", "Porcelain Petals"],
	["雾山", "Misty Hills"],
	["星环", "Orbital Light"],
	["极光峡湾", "Aurora Fjord"],
	["落日海湾", "Sunset Bay"],
	["星轨", "Star Trails"],
	["风中花野", "Wildflower Meadow"],
	["流金沙丘", "Golden Dunes"],
	["青瓷冰裂", "Celadon Glaze"],
	["玻璃雨幕", "Rain on Glass"],
	["浮冰群岛", "Ice Floes"],
	["睡莲水光", "Water Lilies"],
	["霓虹海港", "Neon Harbor"],
	["竹林", "Bamboo Grove"],
	["月下云海", "Moonlit Clouds"],
	["雪峰松林", "Alpine Pines"],
	["深海水母", "Jellyfish"],
	["青海波纹", "Seigaiha"],
	["热气球", "Balloons"]
], Zg = Xg.length;
function Qg(e) {
	let t = Number.isInteger(e) && e >= 0 && e < Zg, n = Math.floor(Math.random() * (Zg - Number(t)));
	return t && n >= e ? n + 1 : n;
}
var $g = [
	[
		"#1557ad",
		"#98c4ff",
		"#6860cc"
	],
	[
		"#00658c",
		"#81d4ff",
		"#00a5b1"
	],
	[
		"#206538",
		"#94e7a2",
		"#88a12c"
	],
	[
		"#00685c",
		"#68e2ce",
		"#248baa"
	],
	[
		"#8c5200",
		"#ffd080",
		"#dc8924"
	],
	[
		"#ab401c",
		"#ffb291",
		"#e57541"
	],
	[
		"#a51e54",
		"#ffabcb",
		"#ec6081"
	],
	[
		"#812590",
		"#e5acff",
		"#ab58d8"
	],
	[
		"#4932ad",
		"#bfafff",
		"#4a6bda"
	],
	[
		"#36455a",
		"#d0daeb",
		"#727b85"
	]
];
function e_(e) {
	let t = typeof e == "string" && /^#[a-f0-9]{6}$/i.test(e) ? [
		e,
		e,
		e
	] : $g[Number(e)];
	if (!t) return (e) => e;
	let n = /* @__PURE__ */ new Map(), r = (e) => [
		1,
		3,
		5
	].map((t) => parseInt(e.slice(t, t + 2), 16)), i = (e) => .3 * e[0] + .59 * e[1] + .11 * e[2], a = r(t[0]), o = r(t[2]);
	return (e) => {
		let t = n.get(e);
		if (t) return t;
		let s = r(e), c = i(s), l = a.map((e, t) => e + (o[t] - e) * c / 255), u = i(l), d = Math.min(1, c / Math.max(1, u - Math.min(...l)), (255 - c) / Math.max(1, Math.max(...l) - u)), f = "#" + s.map((e, t) => {
			let n = c + (l[t] - u) * d;
			return Math.round(e * .31 + n * .69).toString(16).padStart(2, "0");
		}).join("") + e.slice(7);
		return n.set(e, f), f;
	};
}
var t_;
function n_(e) {
	let { width: t, height: n } = e.canvas;
	if (t < 400) return;
	if (!t_) {
		let e = document.createElement("canvas");
		e.width = e.height = 192;
		let t = e.getContext("2d");
		if (!t) return;
		let n = t.createImageData(e.width, e.height), r = 7429;
		for (let e = 0; e < n.data.length; e += 4) {
			r = Math.imul(1664525, r) + 0x3c6ef35f >>> 0;
			let t = r >>> 24;
			n.data[e] = n.data[e + 1] = n.data[e + 2] = t, n.data[e + 3] = 255;
		}
		t.putImageData(n, 0, 0), t_ = e;
	}
	let r = e.createPattern(t_, "repeat");
	r && (e.save(), e.resetTransform(), e.globalAlpha = .033, e.fillStyle = r, e.fillRect(0, 0, t, n), e.restore());
}
function r_(e, t, n, r = -1) {
	let i = e.getContext("2d");
	if (!i || !e.width || !e.height) return;
	let a = e_(r), o = (Math.trunc(t) % Zg + Zg) % Zg, s = 1e3, c = s * e.height / e.width, l = Math.PI * 2;
	if (i.save(), i.globalAlpha = 1, i.setTransform(e.width / s, 0, 0, e.width / s, 0, 0), o >= Yg.length) {
		i_(i, o, n, s, c, a), i.restore(), n_(i);
		return;
	}
	let [u, d, f, p, m, h] = Yg[o][+!!n].map(a), g = i.createLinearGradient(0, 0, s * .3, c);
	[
		u,
		d,
		u,
		d,
		u
	].forEach((e, t) => g.addColorStop(t / 4, e)), i.fillStyle = g, i.fillRect(0, 0, s, c);
	function _(e, t, n, r, i, a) {
		let o = e.createRadialGradient(t, n, 0, t, n, r);
		o.addColorStop(0, i), o.addColorStop(1, i + "00"), e.fillStyle = o, e.globalAlpha = a, e.fillRect(t - r, n - r, 2 * r, 2 * r);
	}
	let v = Math.max(3, Math.round(c / 570)), y = c / v;
	for (let e = 0; e < v; e++) _(i, e % 2 ? 150 : 850, (e + .35) * y, 550, f, .47), _(i, e % 2 ? 810 : 190, (e + .7) * y, 470, m, n ? .19 : .42);
	let b = 71803 + o, x = () => (b = Math.imul(b, 1664525) + 0x3c6ef35f >>> 0, b / 4294967296), S = a(n ? "#ffdcac" : "#c27a48"), C = a(n ? "#060c24" : "#466388");
	if (o === 0) for (let e = -1; e <= v; e++) {
		i.save(), i.translate(e % 2 ? s : 0, (e + .42 + .13 * Math.sin(e * 2)) * y), i.scale(e % 2 ? -1 : 1, y / (400 + 85 * Math.cos(e * 2)));
		let t = 190 * Math.sin(e * 2.4 + .45), r = 145 * Math.cos(e * 2.4), a = i.createLinearGradient(0, 130, s, -180);
		a.addColorStop(0, p), a.addColorStop(.36, f), a.addColorStop(.51, d), a.addColorStop(.63, h), a.addColorStop(.71, m), a.addColorStop(.87, f), a.addColorStop(1, p), i.beginPath(), i.moveTo(-50, 100), i.bezierCurveTo(340, -440 + t, 610, 370 + r, 1050, -230), i.lineTo(1050, 55), i.bezierCurveTo(580, 450 + r, 370, -530 + t, -50, 380), i.closePath(), i.globalAlpha = n ? .37 : .58, i.fillStyle = a, i.fill();
		for (let e = -6; e <= 64; e++) {
			let n = e / 60 + .023 * Math.sin(e * .42);
			i.beginPath(), i.moveTo(-50, 100 + 280 * n), i.bezierCurveTo(340 + 30 * n, -440 + t - 90 * n, 610 - 30 * n, 370 + r + 80 * n, 1050, -230 + 285 * n), i.strokeStyle = e % 15 == 0 ? S : e % 5 ? h : C, i.globalAlpha = e % 15 ? .11 + x() * .29 : .68, i.lineWidth = e % 15 ? .6 + x() : 2, i.stroke(), e % 15 == 0 && (i.setLineDash([
				1,
				9,
				2,
				5
			]), i.lineWidth = 5, i.strokeStyle = h, i.stroke(), i.setLineDash([]));
		}
		i.restore();
	}
	else if (o === 1) for (let e = 0; e < v; e++) {
		i.save(), i.translate(e % 2 ? 846 : 85, (e + .53) * y), i.scale(e % 2 ? -1 : 1, y / 457);
		for (let t = 0; t < 7; t++) {
			i.save(), i.rotate((t - 3) * .32 + .22 * Math.sin(e * 2));
			let r = 515 + 170 * Math.cos(t * 1.3 + e), a = i.createLinearGradient(0, -155, 60, 112);
			a.addColorStop(0, h), a.addColorStop(.31, t % 2 ? f : p), a.addColorStop(.78, t % 3 ? d : m), a.addColorStop(1, u), i.beginPath(), i.moveTo(0, 0), i.bezierCurveTo(r * .26, -90, r * .77, -264, r, -61), i.bezierCurveTo(r * .88, 166, r * .43, 134, 0, 0), i.globalAlpha = n ? .58 : .72, i.fillStyle = a, i.fill(), i.strokeStyle = h, i.lineWidth = 2, i.stroke(), i.clip();
			let o = i.createLinearGradient(0, 0, r, 0);
			o.addColorStop(0, S), o.addColorStop(.48, h + "38"), o.addColorStop(.91, h), o.addColorStop(1, m), i.strokeStyle = o, i.beginPath();
			for (let e = -11; e <= 11; e++) i.moveTo(0, 0), i.bezierCurveTo(r * .3, e * 6, r * .62, e * 22, r, -61 + e * 3);
			i.lineWidth = .95, i.stroke(), i.beginPath(), i.moveTo(0, 0), i.bezierCurveTo(r * .32, -12, r * .69, 52, r, -61), i.quadraticCurveTo(r * .74, 104, 0, 0), i.fillStyle = o, i.globalAlpha = .52, i.fill(), i.restore();
		}
		_(i, 0, 0, 177, m, .56);
		for (let e = 0; e < 44; e++) {
			let t = (x() - .5) * 3.8, n = 36 + x() * 117, r = n * Math.cos(t), a = n * Math.sin(t);
			i.beginPath(), i.moveTo(0, 0), i.quadraticCurveTo(r * .6, a * .35, r, a), i.strokeStyle = S, i.globalAlpha = .48, i.stroke(), i.beginPath(), i.ellipse(r, a, 6, 3, t, 0, l), i.fillStyle = e % 2 ? h : S, i.globalAlpha = .82, i.fill();
		}
		i.restore();
	}
	else if (o === 2) {
		let e = y * .48, t = Math.min(88, y * .19);
		_(i, 276, e, t * 3.8, m, .67), i.beginPath(), i.arc(276, e, t, 0, l);
		let r = i.createLinearGradient(0, e - t, 0, e + t);
		r.addColorStop(0, h), r.addColorStop(1, S), i.fillStyle = r, i.globalAlpha = .91, i.fill();
		for (let t = 0; t < 11; t++) {
			let n = 460 + t * 26, r = e - 70 + Math.abs(t - 6) * 11 + x() * 33, a = 6 + x() * 11;
			i.beginPath(), i.moveTo(n - a, r - a * .42), i.quadraticCurveTo(n - 3, r - a * .56, n, r), i.quadraticCurveTo(n + 4, r - a * .75, n + a, r - a * .6), i.strokeStyle = C, i.lineWidth = 2.4, i.globalAlpha = .68, i.stroke();
		}
		for (let e = 0; e < v; e++) {
			let t = y * (e + .59);
			for (let r = 0; r < 4; r++) {
				let a = t + y * (.07 + .212 * r), o = i.createLinearGradient(0, a - y * .21, 0, a + y * .61);
				o.addColorStop(0, r % 2 ? C : p), o.addColorStop(.25, r % 2 ? p : f), o.addColorStop(.72, d), o.addColorStop(1, u);
				let l = new Path2D();
				i.beginPath();
				for (let t = 0; t <= s; t += 2) {
					let n = t * .006 + e * 2.1 + r * 1.76, o = Math.sin(n) + .39 * Math.sin(n * 2.8) + .13 * Math.cos(n * 8.6) + .044 * Math.sin(n * 23) + .014 * Math.cos(n * 61), s = a + y * (.14 + .041 * r) * o;
					if (i.lineTo(t, s), r >= 1 && x() < .36 + o * .14) {
						let e = (3 + 2 * r) * (.53 + x() * 2.4);
						l.moveTo(t - e * .19, s + 4), l.lineTo(t, s - e), l.lineTo(t + e * .19, s + 4);
					}
				}
				i.lineTo(s, c), i.lineTo(0, c), i.closePath(), i.globalAlpha = .56 + r * .12, i.fillStyle = o, i.fill(), i.fill(l), i.save(), i.translate(x() * s, a + .13 * y), i.scale(1, .11), _(i, 0, 0, 400, h, n ? .19 : .53), i.restore();
			}
		}
	} else {
		for (let e = 0; e < 520; e++) {
			let t = x() * s, n = x() * c, r = .6 + x() * 1.7;
			i.globalAlpha = x() * .7 + .21, i.fillStyle = e % 6 ? h : S, i.beginPath(), i.arc(t, n, r, 0, l), i.fill(), e % 22 == 0 && (i.fillRect(t - 6, n - .5, 12, 1), i.fillRect(t - .5, n - 9, 1, 18), _(i, t, n, 23, h, .48));
		}
		for (let e = 0; e < v - 1; e++) {
			i.save(), i.translate(e % 2 ? 833 : 275, (e + .43) * c / (v - 1)), i.rotate(e % 2 ? .53 : -.39);
			let t = Math.min(.63, y / 1150), r = e % 2 ? 86 : 162;
			_(i, 0, 0, r * 1.8, m, .54), i.save(), i.scale(1, t);
			for (let e = 0; e < 4; e++) {
				let t = 235 + 158 * e, r = i.createLinearGradient(-t, 0, t, 0);
				r.addColorStop(0, p), r.addColorStop(.28, f), r.addColorStop(.5, h), r.addColorStop(.76, e % 2 ? p : m), r.addColorStop(1, f), i.beginPath(), i.arc(0, 0, t, 0, l), i.arc(0, 32, t - 100, l, 0, !0), i.closePath(), i.globalAlpha = n ? .29 : .52, i.fillStyle = r, i.fill("evenodd");
				for (let e of [
					-59,
					-46,
					-23,
					0,
					9,
					16,
					38
				]) i.beginPath(), i.arc(0, 0, t + e, 0, l), i.lineWidth = e ? 1.9 : 4, i.strokeStyle = e === 9 ? S : e ? h : r, i.globalAlpha = e === 9 ? .83 : .5, i.stroke();
			}
			i.restore();
			let a = i.createRadialGradient(-r * .42, -r * .76, 0, 0, 0, r);
			a.addColorStop(0, h), a.addColorStop(.26, m), a.addColorStop(.58, p), a.addColorStop(.94, C), a.addColorStop(1, f), i.fillStyle = a, i.globalAlpha = .95, i.beginPath(), i.arc(0, 0, r, 0, l), i.fill(), i.strokeStyle = h, i.stroke(), i.clip();
			for (let e = 0; e < 40; e++) i.beginPath(), i.ellipse(0, r * (x() * 2 - 1.33), r * 1.24, r * .32, 0, 0, Math.PI), i.globalAlpha = x() * .18, i.lineWidth = x() * 7, i.strokeStyle = e % 2 ? m : f, i.stroke();
			i.scale(1, t);
			for (let e = 0; e < 6; e++) i.beginPath(), i.arc(0, 0, 178 + e * 17, 0, Math.PI), i.globalAlpha = e === 4 ? .8 : .36, i.strokeStyle = e === 4 ? S : h, i.lineWidth = e < 3 ? 16 : 3, i.stroke();
			i.restore();
		}
	}
	i.restore(), n_(i);
}
function i_(e, t, n, r, i, a) {
	let { cos: o, sin: s, PI: c, min: l, max: u } = Math, d = c * 2, f = l(1, i / 630), p = l(6, u(.6, i / r)), m = l(i * .46, u(210, i * .23)), h = t * 71993;
	function g() {
		return h = Math.imul(h, 1664525) + 0x3c6ef35f >>> 0, h / 4294967296;
	}
	let _ = (e, t) => e + (t - e) * g(), v = (e, t) => a(n ? t : e);
	function y(t, n, ...r) {
		let i = e.createLinearGradient(0, t, 0, n);
		return r.forEach((e, t) => i.addColorStop(t / (r.length - 1), e)), i;
	}
	function b(...t) {
		e.fillStyle = y(0, i, ...t), e.globalAlpha = 1, e.fillRect(0, 0, r, i);
	}
	function x(t, n, r, i, a) {
		let o = e.createRadialGradient(t, n, 0, t, n, r);
		o.addColorStop(0, i), o.addColorStop(1, i + "00"), e.globalAlpha = a, e.fillStyle = o, e.fillRect(t - r, n - r, r * 2, r * 2);
	}
	function S(t, n) {
		e.globalAlpha = n, e.fillStyle = t, e.fill();
	}
	function C(t, n, r) {
		e.globalAlpha = n, e.strokeStyle = t, e.lineWidth = r, e.stroke();
	}
	function w(t, n, r, i, a, o, s = 0) {
		e.beginPath(), e.ellipse(t, n, r, i, s, 0, d), S(a, o);
	}
	function T(t, n, r, i, a, o, s) {
		e.beginPath(), e.moveTo(t, n), e.lineTo(t + r, n + i), C(a, o, s);
	}
	function E(e) {
		for (let t = 0; t < 220 * p; t++) {
			let n = g() * r, i = g() * e, a = _(.5, 2.1);
			w(n, i, a, a, v("#fffbe9", "#e6e2cf"), _(.24, .88)), t % 17 == 0 && (T(n - a * 3, i, a * 6, 0, v("#fffdee", "#e6e4d4"), .66, 1), T(n, i - a * 5, 0, a * 10, v("#fffdee", "#e6e4d4"), .64, .8));
		}
	}
	function D(e, t, r, i) {
		x(e, t, r * 3.8, i, .48), w(e, t, r, r, y(t - r, t + r, v("#fffbe0", "#e6e2c7"), i), n ? .77 : .99);
	}
	function O(t, n, a, o) {
		e.fillStyle = y(t, i, a + "66", a + "08"), e.globalAlpha = 1, e.fillRect(0, t, r, i - t);
		for (let e = 0; e < p * 340; e++) {
			let a = g(), s = _(2, 15) + a * 38;
			T((e % 3 ? g() * r : n + (g() + g() - 1) * (80 + 310 * a)) - s / 2, t + a * (i - t), s, 0, e % 3 ? v("#fffffb", "#e6e6e2") : o, _(.07, .47), _(.6, 2.8));
		}
	}
	if (t === 16) {
		b(v("#98ceee", "#16253e"), v("#fbe7d3", "#3a3b5d"), v("#a0cdd2", "#0a172e"));
		let t = l(i * .63, u(360, i * .27)), a = v("#fffbfb", "#94b2d5");
		D(724, t * .38, 72 * f, v("#ffdba8", "#e6c28e")), n && E(t);
		for (let n = 0; n < 3; n++) {
			let r = t * (.93 + .11 * n);
			for (let i = -1; i < 4; i++) {
				let o = 105 + i * 350 + n * 68, s = r - l(380, t) * _(.38, .84), c = r - s;
				e.save(), e.translate(o, s), e.scale(c / 230, c / 230), e.beginPath(), e.moveTo(-282, 230);
				for (let [t, n] of [
					[-146, 105],
					[-120, 101],
					[-75, 55],
					[-56, 52],
					[0, 0],
					[49, 59],
					[65, 55],
					[134, 132],
					[161, 142],
					[244, 230]
				]) e.lineTo(t, n);
				e.closePath(), S(y(0, 220, v("#8fadd1", "#323d6c"), v("#ecf2ef", "#15213b")), 1), e.clip(), e.beginPath(), e.moveTo(0, 0), e.lineTo(22, 70), e.lineTo(-5, 98), e.lineTo(61, 210), e.lineTo(-290, 236), e.lineTo(-120, 0), S(v("#457399", "#050d20"), .46);
				for (let t = 0; t < 16; t++) {
					let n = t % 2 ? 1 : -1, r = _(0, 78);
					e.beginPath(), e.moveTo(n * r, -9), e.lineTo(n * (r + _(5, 69)), _(78, 162)), e.lineTo(n * (r + 44), 60), e.lineTo(n * (r + 73), -15), S(a, n > 0 ? .68 : .27);
				}
				for (let t = 0; t < 48; t++) {
					let n = _(-176, 176), r = Math.abs(n) * .87 + _(1, 95), i = _(7, 44) * Math.sign(n);
					e.beginPath(), e.moveTo(n, r), e.lineTo(n + i * .27, r + 15), e.lineTo(n + i, r + _(27, 78)), e.lineTo(n + i * .18, r + 19), S(t % 3 ? a : v("#355369", "#020c20"), _(.22, .66));
				}
				e.restore();
			}
			e.save(), e.translate(230 + 217 * n, r - 40), e.scale(1, .14), x(0, 0, 675, a, .42), e.restore();
		}
		let c = u(2, Math.ceil((i - t) / 190));
		for (let n = 0; n < c; n++) {
			let l = t * 1.04 + n * (i - t) / c, u = (e) => l + 48 * s(.006 * e + n * 2) + 15 * o(.011 * e - n), d = v("#477796", "#061726");
			e.beginPath();
			for (let t = 0; t <= r; t += 5) e.lineTo(t, u(t));
			e.lineTo(r, i), e.lineTo(0, i), S(y(l - 70, l + 185, d, v("#ccdee0", "#2d435b")), .94);
			for (let t = 0; t < r; t += _(8, 23)) {
				let r = _(15, 60) * (1 + .65 * n / c), i = u(t) + 10;
				e.beginPath(), e.moveTo(t, i - r);
				for (let n of [-1, 1]) {
					e.moveTo(t, i - r);
					for (let a = 1; a <= 9; a++) {
						let o = r * n * _(.012, .024) * a, s = i - r * (.84 - a * .094);
						e.lineTo(t + o, s), e.lineTo(t + o * .37, s - r * .046);
					}
					e.lineTo(t, i), e.closePath();
				}
				if (S(d, .97), r > 37) for (let e = 2; e <= 8; e += 2) T(t, i - r * (.93 - e * .094), r * e * .018, r * .083, a, .49, 1.3);
			}
		}
		for (let e = 0; e < p * 380; e++) {
			let e = _(.5, 2.5);
			w(g() * r, g() * i, e, e, a, _(.22, .86));
		}
	} else if (t === 17) {
		b(v("#a0e8f0", "#104252"), v("#98c2e2", "#0c1e40"), v("#ddcff0", "#20123c"));
		let t = v("#fafffe", "#93ffe6"), u = y(0, i * .75, t, t + "00");
		for (let t = 0; t < 17; t++) {
			let n = t * 79 % r, a = (n - 720) * .63;
			e.beginPath(), e.moveTo(n, 0), e.lineTo(n + 6 + 45 * o(t * 4) ** 2, 0), e.lineTo(n + a + 132, i * .75), e.lineTo(n + a, i * .75), S(u, .07);
		}
		for (let e = 0; e < 190 * p; e++) {
			let e = _(.7, 4);
			w(g() * r, g() * i, e, e, v("#ebffff", "#d2e6e6"), _(.12, .55));
		}
		for (let u = 0; u < Math.max(3, Math.ceil(i / 290)); u++) {
			let p = (u % 2 ? .75 : .24) * r + _(-75, 75), m = l(i * .37, 235) + u * 275, h = (u % 3 == 0 ? 1.19 : _(.5, .91)) * f, g = u % 2 ? v("#95ffff", "#7be6e6") : v("#ffd5f1", "#e6bbd7");
			x(p, m, h * 235, g, .26), e.save(), e.translate(p, m), e.rotate(u % 2 ? .34 : -.28), e.scale(h, h);
			for (let t = -7; t <= 7; t++) {
				e.beginPath();
				let r = _(180, 382);
				for (let n = 0; n <= 1; n += .014) e.lineTo(t * 13 * (1 - n * .58) + s(n * 10 + t * .37) * 26 * n + s(n * 26 + t) * 6, n * r);
				let i = n ? g : t % 3 ? a("#6267ae") : a("#885f9c");
				C(y(0, r, i, i + "00"), n ? .72 : .57, t % 3 ? 2 : 7);
			}
			for (let t = -2; t <= 2; t++) {
				e.beginPath();
				let n = 146 + 65 * o(t * 4);
				for (let r = 0; r <= 95; r++) {
					let i = r / 95, a = 26 * t + 12 * s(11 * i + t) + 9 * o(r * 1.1);
					e.moveTo(a, n * i), e.quadraticCurveTo(a - 8, n * i + 4, a + 16 * (1 - i), n * i + 12);
				}
				C(g, .29, 1.2);
			}
			w(0, 0, 134, 21, g, .32), e.beginPath(), e.moveTo(-138, 0), e.bezierCurveTo(-145, -193, 145, -193, 138, 0);
			for (let t = 0; t < 12; t++) e.quadraticCurveTo(126 - t * 23, 30, 115 - t * 23, 0);
			S(y(-148, 18, v("#ffffff", "#e6e6e6"), g, v("#8d7acc", "#40348c")), .65), C(v("#f1ffff", "#d7e6e6"), .84, 3), e.save(), e.clip(), x(-47, -88, 113, t, .52);
			for (let e = 0; e < 100; e++) {
				let n = .8 + 2.2 * s(e) ** 4;
				w(129 * s(e * 71), -66 + 69 * o(e * 8.87), n, n, t, .61);
			}
			for (let t = 0; t < 4; t++) e.beginPath(), e.ellipse(0, -t * 5, 146, 55 + t * 4, 0, c, d), C(g, .51, 1.4);
			e.restore();
			for (let t = -5; t <= 5; t++) e.beginPath(), e.moveTo(0, -142), e.bezierCurveTo(t * 19, -120, t * 26, -42, t * 23, 0), C(g, .64, 2.4);
			w(-40, -103, 37, 10, v("#ffffff", "#e6e6e6"), .5, -.41), e.restore();
		}
	} else if (t === 18) {
		b(v("#def1f2", "#14213c"), v("#b5c3d9", "#193e5b"), v("#fff1ce", "#0d1d29"));
		let t = 2 * Math.ceil(130 * e.canvas.width / r), n = [v("#91c5bd", "#234c5f"), v("#a1b5d5", "#1e314b")].map((e) => {
			let n = document.createElement("canvas");
			n.width = t, n.height = t / 2;
			let r = n.getContext("2d");
			if (!r) return null;
			r.scale(t / 260, t / 260);
			let i = (e, t, n) => {
				r.globalAlpha = t, r.strokeStyle = e, r.lineWidth = n, r.stroke();
			};
			r.beginPath(), r.arc(130, 130, 128, c, d), r.fillStyle = y(2, 130, e, v("#edf5f0", "#0b1729")), r.globalAlpha = .9, r.fill();
			let a = r.createLinearGradient(2, 130, 258, 130);
			a.addColorStop(0, v("#b48445", "#956b44")), a.addColorStop(.36, v("#fff9c7", "#ffe6a7")), a.addColorStop(.63, v("#cb8e56", "#b6734d")), a.addColorStop(1, v("#fff0bc", "#ffdba8")), r.beginPath();
			for (let e = 1; e < 47; e++) {
				let t = c * (1 + e / 47);
				r.moveTo(130 + 24 * o(t), 130 + 24 * s(t)), r.lineTo(130 + 121 * o(t), 130 + 121 * s(t));
			}
			i(a, .28, 1.1);
			for (let e = 0; e < 8; e++) r.beginPath(), r.arc(130, 130, 125 - e * 15, c, d), i(v("#376782", "#091a32"), .44, e ? 6 : 8), i(e % 4 == 0 ? a : v("#ffffff", "#a7cbd5"), e % 4 == 0 ? .96 : .63, e === 0 ? 4 : 2.5);
			return r.setLineDash([2, 5]), r.beginPath(), r.arc(130, 130, 117, c, d), r.moveTo(73, 130), r.arc(130, 130, 57, c, d), i(a, .93, 3), n;
		});
		e.globalAlpha = 1;
		for (let t = -1; t < i / 64 + 3; t++) for (let r = -1; r < 5; r++) {
			let i = (2 * r + (t & 1)) * 128, a = t * 64, o = n[g() < .2 ? 0 : 1];
			o && e.drawImage(o, i - 128 - 2, a - 128 - 2, 260, 130);
		}
		for (let e = 0; e < p * 460; e++) T(g() * r, g() * i, _(2, 14), 0, v("#ffedc6", "#e6d4ad"), .48, 1.2);
	} else if (t === 19) {
		b(v("#abd0ef", "#1d1e3d"), v("#ffe0da", "#4f3b52"), v("#fbeac5", "#163043"));
		let t = v("#fff8ca", "#ffd493");
		x(128, i * .68, 442, t, .51), n && E(i);
		for (let e = 0; e < 4 * p; e++) {
			let e = g() * r, t = g() * i;
			for (let r = 0; r < 9; r++) w(e + _(-130, 130), t + _(-20, 20), _(54, 136), _(12, 29), v("#fff7ec", "#e6ddd3"), n ? .06 : .21);
		}
		let a = i * .78;
		for (let n = 0; n < 5; n++) {
			e.beginPath();
			for (let t = 0; t <= r; t += 4) e.lineTo(t, a + (i - a) * n * .23 + f * (56 * s(t * .006 + n) + 24 * o(t * .015 + n * 2)));
			e.lineTo(r, i + 90), e.lineTo(0, i + 90), S(v("#699f92", "#102034"), .22 + n * .12);
			for (let e = 0; e < 65; e++) {
				let r = 500 + 485 * s(e * 7.5 + n);
				T(r, a + (i - a) * n * .23 + f * (56 * s(r * .006 + n) + 24 * o(r * .015 + n * 2)) + 5 + 17 * s(e * 23) ** 2, 4, 0, t, .68, 2);
			}
		}
		for (let r = 0; r < u(3, Math.ceil(i / 335)); r++) {
			let a = [
				640,
				204,
				882,
				392
			][r % 4] + _(-54, 54), o = r === 0 ? l(204, i * .3) : r * 302 + 68, s = (r % 3 == 0 ? 1 : _(.31, .69)) * f;
			e.save(), e.translate(a, o), e.scale(s, s), T(-21, 104, 7, 41, v("#6a5566", "#503b4d"), .7, 2), T(21, 104, -7, 41, v("#6a5566", "#503b4d"), .7, 2), e.globalAlpha = .96, e.fillStyle = v("#9d6a56", "#3c212c"), e.fillRect(-15, 143, 30, 22), e.fillStyle = v("#ffd7a7", "#e6bd8d"), e.fillRect(-17, 143, 34, 4);
			for (let e = -2; e <= 2; e++) T(e * 10, 103, -e * 3, 40, t, .88, 1.1), T(e * 5, 148, 0, 16, t, .52, 1.3);
			x(0, 118, 64, t, .87), w(0, 119, 4, 12, t, .94);
			for (let i = 6; i > 0; i--) {
				let a = i * 17;
				e.beginPath(), e.moveTo(0, -115), e.bezierCurveTo(-a * 1.5, -115, -a * 1.11, 31, -a * .23, 112), e.lineTo(a * .23, 112), e.bezierCurveTo(a * 1.11, 31, a * 1.5, -115, 0, -115), S(i % 2 ? y(-105, 112, v("#ffefbc", "#e6d5a3"), v("#fffce0", "#e6e3c7"), v("#e7b47e", "#cd9b65")) : y(-105, 112, v("#ffad90", "#e69477"), r % 2 ? v("#6298b5", "#487f9c") : v("#e36574", "#ca4c5a"), v("#b04d69", "#96334f")), n ? .71 : .99), C(t, .75, 1.3), i === 6 && (e.save(), e.clip());
			}
			let c = e.createRadialGradient(-43, -62, 5, 0, -27, 131);
			c.addColorStop(0, t), c.addColorStop(.52, t + "00"), c.addColorStop(.88, v("#62223d", "#2f1936")), c.addColorStop(1, t), e.globalAlpha = .52, e.fillStyle = c, e.fillRect(-130, -120, 260, 240);
			for (let n of [
				-65,
				-60,
				16,
				47,
				52,
				99
			]) e.beginPath(), e.moveTo(-123, n), e.quadraticCurveTo(0, n + 38, 123, n), C(t, .86, 2);
			for (let n = -5; n <= 5; n++) {
				let r = n * 17, i = 40 - r * r * .0012;
				e.beginPath(), e.moveTo(r, i - 12), e.lineTo(r + 7, i), e.lineTo(r, i + 12), e.lineTo(r - 7, i), e.closePath(), S(n % 2 ? t : v("#a73255", "#944271"), .92);
			}
			e.restore(), e.restore();
		}
	} else if (t === 4) {
		let t = l(i * .45, m * 1.8), n = v("#476384", "#071525"), a = v("#f0ffff", "#9adeeb");
		b(v("#7997d8", "#0c1238"), v("#c3faee", "#125665"), v("#8da5ca", "#171837")), x(600, t, 480, v("#fffdf0", "#377d9f"), .64), E(t);
		for (let n = 0; n < 3; n++) {
			let i = [
				v("#89ffce", "#56ffd0"),
				v("#e5c2ff", "#b992ff"),
				v("#5ee9f9", "#4ce8fe")
			][n], c = n * 2.1, u = (e) => t * (.41 + n * .115 + .17 * s(e * .006 + c) + .063 * o(e * .014 - c) + .016 * s(e * .038 + n)), d = l(500, t);
			for (let a of [!1, !0]) {
				let o = (e) => a ? t * 2 - u(e) : u(e);
				for (let t = 1; t <= 13; t++) {
					let c = d * (t / 13) ** 1.65 * (a ? 1.4 : -.67);
					e.beginPath();
					for (let t = -110; t <= r + 50; t += 5) e.lineTo(t, o(t));
					for (let t = r + 50; t >= -110; t -= 5) e.lineTo(t - c * .21, o(t) + c * (1 + .18 * s(t * .012 + n)));
					S(i, a ? .018 : .049);
				}
			}
			for (let e = -110; e <= r; e += _(1, 5)) {
				let t = u(e), r = d * (.36 + .15 * s(e * .029 + n) + g() * .24), o = .09 + .06 * s(e * .017 + c) + .11 * g();
				T(e, t, r * .21, -r, i, o, _(.6, 3)), T(e, t, 3, -15, a, o * .76, 2);
			}
		}
		O(t, 480, v("#92d0dc", "#105e68"), a);
		for (let i = 0; i < 4; i++) {
			let c = (e) => {
				let n = e * .018 + i * 2, a = Math.abs(e / r - .54) * .62 + .06 * s(n) + .023 * o(n * 2.1);
				return l(t, t * (.88 + i * .098 - a - .013 * s(n * 7)));
			};
			e.beginPath();
			for (let t = 0; t <= r; t += 4) e.lineTo(t, c(t));
			for (let n = r; n >= 0; n -= 4) e.lineTo(n, t * 2 - c(n) + 3 * s(n * .39));
			S(y(t * .6, t * 1.5, n, n, n + "00"), .43 + i * .17);
			for (let o = 0; o < r; o += _(3, 8)) {
				let r = c(o);
				if (!(r > t - 1)) {
					if (i < 2) T(o, r, 16, u(0, c(o + 16) - r) + g() * 9, a, g() * .32, 2);
					else {
						let t = _(4, 24) * f;
						e.beginPath(), e.moveTo(o - t * .21, r + 3), e.lineTo(o, r - t), e.lineTo(o + t * .21, r + 3), S(n, .85);
					}
				}
			}
		}
		for (let e = 0; e < 680 * p; e++) {
			let o = g();
			w(g() * r, t + o * (i - t), _(4, 37) * (.6 + 2.3 * o), _(.4, 1.7) * (1 + o), e % 3 ? n : a, _(.05, .28));
		}
	} else if (t === 5) {
		let t = v("#ffa698", "#a54258"), n = v("#ffcf83", "#ff804a"), a = v("#fffde1", "#ffdcac"), c = v("#716186", "#221d42"), u = l(i * .41, m * 1.46);
		b(v("#a7aadf", "#231d43"), t, v("#93d9e5", "#224967")), e.fillStyle = y(0, u, v("#9da6dc", "#251e49"), t, n), e.fillRect(0, 0, r, u), x(688, u * .74, 425, n, .86), D(688, u * .72, l(84, u * .23), a);
		for (let e = 0; e < 16; e++) {
			let e = _(-30, r + 30), n = u * _(.03, .91), i = _(58, 226);
			for (let r = 0; r < 17; r++) {
				let o = (g() + g() - 1) * i, s = n - o * .073 - g() ** 2 * .09 * i;
				w(e + o, s, i * _(.1, .54), _(.5, 5), r % 3 ? t : c, .12, -.073), r % 3 == 0 && w(e + o, s + 4, i * .29, .95, a, .46, -.073);
			}
		}
		e.fillStyle = y(u, i, t, v("#9fc8dd", "#425178"), v("#67b3c7", "#133655")), e.globalAlpha = 1, e.fillRect(0, u, r, i - u), x(688, u, 250, n, .54), O(u, 688, v("#ffc5ad", "#732f57"), a);
		for (let e = 0; e < 820 * p; e++) {
			let t = g() ** 1.7;
			w(688 + (g() + g() - 1) * (83 + 260 * t), u + t * (i - u), _(1, 14) * (.45 + t), _(.44, 1.7), e % 4 ? a : n, (1 - t) * _(.22, .99));
		}
		for (let t = 0; t < 5; t++) {
			let n = t % 2 ? -1 : 1, i = u + t ** 2 * 4 * f, a = [
				548,
				230,
				380,
				155,
				218
			][t];
			e.beginPath(), e.moveTo(n > 0 ? 0 : r, i);
			for (let c = 0; c <= a; c += 3) {
				let l = n > 0 ? c : r - c, u = 84 + 31 * o(c * .034 + 2 * t) + 11 * s(c * .074) + g() * 6, d = f * (1 - c / a) ** .65 * u;
				e.lineTo(l, i - d);
			}
			S(y(i - 85, i, c, v("#a57491", "#3c2e50")), .44 + t * .13);
			for (let e = 0; e < 100; e++) {
				let e = g() * a;
				w(n > 0 ? e : r - e, i + g() ** 2 * (1 - e / a) * 88, _(2, 30), 1.5, c, .26);
			}
		}
		let h = Math.ceil(9 * p);
		for (let t = 0; t < h; t++) {
			let n = (t + .5) / h, l = u + (i - u) * n ** 1.44, f = g() * d, p = (e) => l + n * (45 * s(e * .006 + f) + 14 * o(e * .015 + f) + 2 * s(e * .076));
			e.beginPath();
			for (let t = 0; t <= r; t += 4) e.lineTo(t, p(t));
			C(a, .56, .7 + n), e.lineTo(r, l + 160), e.lineTo(0, l + 160), S(y(l - 60, l + 135, v("#beeaff", "#67aec8"), c + "00"), .58);
			for (let e = 0; e < 95; e++) {
				let e = g() * r;
				w(e, p(e) + n * g() ** 3 * 22, _(.6, 5), _(.4, 1.6), a, g() * .64);
			}
		}
		for (let t = 0; t < 7; t++) {
			let n = 252 + 37 * t, r = u * .32 + (t - 4) ** 2 * 3 + _(-14, 14), i = _(6, 16);
			e.beginPath(), e.moveTo(n - i, r - i * .44), e.quadraticCurveTo(n - 4, r - 6, n, r), e.quadraticCurveTo(n + 4, r - 9, n + i, r - i * .54), C(c, .82, 1.8);
		}
	} else if (t === 6) {
		b(v("#7186bf", "#07102b"), v("#b3a6d3", "#312047"), v("#76adc8", "#08384b"));
		let t = l(i * .28, 560), n = v("#ffefc2", "#ffd997"), r = v("#f9ffff", "#d3f8ff"), a = v("#f7dffb", "#9e77f6");
		for (let e = 0; e < 80 * p; e++) {
			let t = g() * i, n = 860 - 730 * t / i + (g() + g() - 1) * 410;
			x(n, t, _(26, 184), e % 3 ? a : r, _(.04, .19));
			for (let e = 0; e < 12; e++) {
				let e = _(.2, 1.25);
				w(n + _(-94, 94), t + _(-76, 76), e, e, r, _(.24, .8));
			}
		}
		E(i), x(655, t, 235, v("#fff0e1", "#776de1"), .56);
		let u = Math.hypot(655, i - t);
		for (let i = 0; i < 440 * p; i++) {
			let c = _(18, u), l = g() * d, f = _(.09, 1.42), p = 655 + c * o(l), m = t + c * s(l), h = 655 + c * o(l + f), v = t + c * s(l + f), y = [
				n,
				r,
				r,
				a,
				r
			][i % 5], b = e.createLinearGradient(p, m, h, v);
			if (b.addColorStop(0, y), b.addColorStop(1, y + "00"), e.beginPath(), e.arc(655, t, c, l, l + f), i % 7 == 0 && C(b, .1, 6), C(b, _(.26, .94), _(.6, 2.1)), i % 5 == 0) {
				let e = _(.9, 2.4);
				x(p, m, 8 * e, y, .52), w(p, m, e, e, r, .93);
			}
		}
		x(655, t, 52, n, .8), w(655, t, 4, 4, r, 1);
		for (let e = 0; e < 8; e++) {
			let n = e % 2 ? 13 : 36;
			T(655, t, n * o(e * c / 4), n * s(e * c / 4), r, .77, 1.4);
		}
	} else if (t === 7) {
		b(v("#fef3dd", "#322544"), v("#c3dccb", "#1e3d44"), v("#87b7a7", "#102731"));
		let t = v("#48775f", "#408475"), a = v("#9cb968", "#99ba73"), c = v("#fff5b1", "#ffe699"), l = v("#fffdf3", "#ffe3cd"), u = v("#b16e4c", "#9c5943"), f = [
			v("#fc8272", "#f08780"),
			v("#fffdfa", "#fff4de"),
			v("#f6ac43", "#f5b355"),
			v("#ba92e8", "#bf94e6")
		];
		for (let e = 0; e < 32 * p; e++) x(g() * r, g() * i, _(72, 164), c, n ? .1 : .3);
		for (let n = 0; n < 430 * p; n++) {
			let o = _(-50, r + 90), c = _(0, i + 120), l = 76 + 48 * s(c * .009 + o * .003), u = _(55, 214);
			e.beginPath(), e.moveTo(o, c), e.quadraticCurveTo(o - l * .23, c - u * .69, o - l, c - u), e.quadraticCurveTo(o - l * .36, c - u * .58, o - 8, c), S(n % 4 ? t : a, _(.05, .29));
		}
		for (let n = 0; n < 99 * p; n++) {
			let m = g() * r, h = g() * i, v = n / (99 * p), b = _(7, 15) + 27 * v ** 3, x = 84 + 56 * s(h * .009 + m * .003);
			e.beginPath(), e.moveTo(m, h), e.quadraticCurveTo(m + x, h + b * 3, m + x * .65, h + b * 9), C(y(h, h + b * 9, t, t, t + "00"), .48 + v * .33, b * .07);
			for (let n of [.28, .52]) {
				let r = m + x * (2 * n - 1.35 * n * n), i = h + b * (6 * n + 3 * n * n), o = b * (n < .4 ? 1.4 : -1.96);
				e.beginPath(), e.moveTo(r, i), e.quadraticCurveTo(r + o * .16, i - b * 1.7, r + o, i - b * 1.9), e.quadraticCurveTo(r + o * .7, i - b * .42, r, i), S(y(i - b * 2, i, a, t), .68), T(r, i, o * .7, -b * 1.45, c, .31, .86);
			}
			let E = f[n % 4], D = [
				5,
				10,
				7,
				6
			][n % 4];
			e.save(), e.translate(m, h), e.rotate(_(-.68, .26)), e.scale(1, _(.47, .96));
			let O = e.createRadialGradient(0, 0, b * .12, 0, 0, b * 1.18);
			O.addColorStop(0, u), O.addColorStop(.44, E), O.addColorStop(.83, E), O.addColorStop(1, l);
			for (let t = 0; t < D; t++) {
				e.rotate(d / D);
				let t = b * _(.9, 1.18), n = b * 2.55 / D;
				e.beginPath(), e.moveTo(0, 0), e.bezierCurveTo(t * .63, -n, t * 1.16, -n, t, 0), e.bezierCurveTo(t * 1.14, n, t * .7, n, 0, 0), S(O, .47 + v * .45), C(l, .41, .85), b > 18 && T(0, 0, t * .81, 0, l, .43, .86);
			}
			w(0, 0, b * .26, b * .26, u, .87);
			for (let e = 0; e < 11; e++) {
				let t = e * 2.4, n = b * .071 * Math.sqrt(e);
				w(n * o(t), n * s(t), b * .044, b * .044, c, .89);
			}
			e.restore();
		}
		for (let e = 0; e < 140 * p; e++) {
			let e = _(.5, 2.4);
			w(g() * r, g() * i, e, e, c, _(.22, .77));
		}
	} else if (t === 8) {
		let t = v("#ffc98e", "#b66a40"), a = v("#d48077", "#823e4d"), c = v("#9e6079", "#38213e"), d = v("#fff4c4", "#f3bf83");
		b(v("#cdc3ee", "#221b42"), v("#ffdbaf", "#71384c"), t);
		let f = l(128, m * .5);
		if (x(323, f, 380, d, .33), n) {
			let e = h;
			E(m), h = e;
		}
		D(323, f, l(75, m * .29), v("#fff1bd", "#e6d7a4"));
		let p = u(4, Math.round(i / 172)), w = l(88, i * .046), O = (i - w) / p;
		for (let n = 0; n < p; n++) {
			let l = w + (n + 1.15) * O, u = n % 2 ? _(60, 544) : _(548, 952), f = _(183, 430), p = _(-.45, .45), m = _(.48, .82), h = (e) => {
				let t = (e - u) / f;
				return l + O * (.17 * s(3 * t + p) - m * Math.exp(-t * t) + .1 * o(e * .007 + n));
			};
			e.beginPath();
			for (let t = 0; t <= r; t += 5) e.lineTo(t, h(t));
			e.lineTo(r, i + O), e.lineTo(0, i + O), S(y(l - O, l + O, t, n % 2 ? a : t, c), 1), e.save(), e.clip();
			let v = u - f * .13, b = _(.08, .72) * f;
			e.beginPath(), e.moveTo(v, h(v) - 3), e.bezierCurveTo(v + b * .6, l, v - b * 2, l - 22, v - b * 3, l + O * 1.5), e.lineTo(r, l + O * 1.5), e.lineTo(r, l - O), e.lineTo(v, l - O), S(y(l - O, l + O, a, c, a), .73);
			for (let t = 0; t < 21; t++) {
				let i = (t / 20) ** 1.36;
				e.beginPath();
				for (let t = 0; t <= r; t += 6) {
					let r = 1 + i * O * (.93 + .37 * s(t * .009 + n));
					e.lineTo(t, h(t + 104 * i) + r);
				}
				C(d, t ? .29 * (1 - i) : .94, t ? .9 : 2.6);
			}
			e.restore();
			for (let e = 0; e < 128; e++) {
				let e = v + _(-222, 202);
				T(e, h(e) - 35 * g() ** 3, _(.8, 4), -.43, d, _(.12, .78), _(.6, 1.8));
			}
		}
	} else if (t === 9 || t === 11) {
		let a = t === 11, o = a ? v("#6689af", "#19486b") : v("#5b9394", "#407a78"), c = a ? v("#eeffff", "#d4e6e6") : v("#edffec", "#d4e6d3");
		b(v("#daf1ec", "#10393f"), o, v("#b7e0dc", "#13273f"));
		let l = a ? v("#367693", "#06223d") : v("#347675", "#133b41"), u = v("#ba8444", "#e5bf83");
		if (x(225, i * .27, 545, c, .36), x(895, i * .79, 560, l, .52), a) for (let e = 0; e < 520 * p; e++) {
			let t = g() * r, n = g() * i, a = _(1, 6);
			w(t, n, a, a * .5, c, _(.14, .71), s(n * .02)), e % 4 == 0 && T(t + 6, n, a * 5, -2, c, .23, 1);
		}
		let d = a ? 162 : 106, f = (e, t) => ({
			x: (e + g() * .86) * d,
			y: (t + g() * .86) * d
		}), m = Array.from({ length: Math.ceil(i / d) + 6 }, (e, t) => Array.from({ length: Math.ceil(r / d) + 6 }, (e, n) => f(n - 3, t - 3)));
		for (let t = 2; t < m.length - 2; t++) for (let r = 2; r < m[t].length - 2; r++) {
			let i = m[t][r], s = d * 1.6, f = [
				[-s, -s],
				[s, -s],
				[s, s],
				[-s, s]
			];
			for (let e = t - 2; e <= t + 2; e++) for (let t = r - 2; t <= r + 2; t++) {
				let n = m[e][t], r = n.x - i.x, a = n.y - i.y;
				if (i === n) continue;
				let o = ([e, t]) => e * r + t * a - (r * r + a * a) * .5, s = [];
				for (let e = 0; e < f.length; e++) {
					let t = f[e], n = f[(e + 1) % f.length], r = o(t), i = o(n);
					r <= 0 && s.push(t), r > 0 != i > 0 && s.push([t[0] + (n[0] - t[0]) * r / (r - i), t[1] + (n[1] - t[1]) * r / (r - i)]);
				}
				f = s;
			}
			let p = a ? g() < .18 ? _(.16, .36) : _(.55, .94) : 1, h = (t) => {
				e.beginPath();
				for (let [n, r] of f) e.lineTo(i.x + n * p, i.y + r * p + t);
				e.closePath();
			};
			if (a && (h(19 * p), S(l, .58), h(13 * p), S(v("#70cad3", "#56b0b9"), .72), C(c, .32, 1.4)), h(0), S(y(i.y - d * .6, i.y + d * .55, c, a ? v("#8fcdfb", "#76b3e1") : v("#9dd7b5", "#83bd9c")), (n ? .35 : .85) * _(.52, 1)), C(a ? c : o, a ? .47 : .55, a ? 2 : 1.7), a) {
				for (let t = 0; t < f.length; t++) {
					let [n, r] = f[t], [a, o] = f[(t + 1) % f.length], s = i.x + n * p, u = i.y + r * p;
					e.beginPath(), e.moveTo(s, u), e.lineTo(i.x + a * p, i.y + o * p), e.lineTo(i.x + (n + a) * p * .28, i.y + (r + o) * p * .28), S(r + o < 0 ? c : l, _(.11, .36)), T(s, u, (a - n) * p, (o - r) * p, c, .68, 1.6);
				}
				for (let e = 0; e < 13; e++) {
					let [t, n] = f[e % f.length], r = _(.14, .85) * p;
					w(i.x + t * r, i.y + n * r, _(1, 6), 1.3, c, g() * .65, -.4);
				}
			} else {
				h(2), C(c, .5, .76);
				let [t, n] = f[0], [r, a] = f[Math.floor(f.length / 2)], o = i.x + (t + r) * .26, s = i.y + (n + a) * .18;
				e.beginPath(), e.moveTo(i.x + t, i.y + n), e.lineTo(o, s), e.lineTo(i.x + r, i.y + a), e.moveTo(o, s), e.lineTo(i.x + f[1][0], i.y + f[1][1]), C(l, .36, .9), g() < .15 && (h(0), C(u, .61, 1.7), w(i.x + t, i.y + n, 3, 2, u, .85));
				for (let e = 0; e < 7; e++) {
					let e = _(.5, 2.1);
					w(i.x + _(-28, 28), i.y + _(-28, 28), e, e, c, .36);
				}
			}
		}
		a || (x(348, i * .31, 275, c, .34), x(716, i * .83, 438, o, .31));
	} else if (t === 10) {
		b(v("#bed9e9", "#132335"), v("#e0deee", "#2f2643"), v("#9fc1db", "#0e1b2c"));
		let t = v("#ffffff", "#e6f6ff"), a = v("#294368", "#061529");
		for (let t = 0; t < 16; t++) {
			let t = g() * r, n = g() * i * .66, o = _(20, 96);
			e.globalAlpha = _(.12, .39), e.fillStyle = y(n, i, a + "00", a, a + "00"), e.fillRect(t, n, o, i - n);
		}
		for (let t = 0; t < 60 * p; t++) {
			let a = g() * r, o = g() * i, s = _(8, 77), c = [
				v("#fffcef", "#e6e3d5"),
				v("#7acdff", "#60b3e6"),
				v("#ffae83", "#e69569"),
				v("#fe758e", "#e55c74")
			][t % 4];
			x(a, o, s * 2, c, .25);
			let l = e.createRadialGradient(a, o, 0, a, o, s);
			l.addColorStop(0, c + "91"), l.addColorStop(.83, c + "d6"), l.addColorStop(1, c + "00"), w(a, o, s, s, l, n ? .23 : .45), C(c, .32, 1.1);
		}
		for (let n = 0; n < 240 * p; n++) {
			let o = g() * r, s = g() * i, c = _(12, 98);
			n % 3 == 0 && T(o, s, c * .24, -c, t, .24, _(.6, 2.1));
			let l = n % 11 == 0 ? _(11, 19) : _(1.5, 8);
			if (w(o + l * .08, s + l * .16, l * .9, l * 1.19, a, .28, .31), w(o, s, l * .82, l * 1.15, y(s - l, s + l, a, a + "24", t), .72, .31), w(o - l * .25, s - l * .67, l * .32, l * .19, v("#ffffff", "#e6e6e6"), .8, -.4), l > 6) {
				e.beginPath(), e.ellipse(o, s, l * .69, l, .31, .18, 1.64), C(t, .69, 1.2);
				for (let e = 0; e < 4; e++) {
					let e = _(1, 2.5);
					w(o + _(-19, 19), s - _(16, 44), e, e * 1.18, t, .38);
				}
			}
		}
	} else if (t === 12) {
		b(v("#a4dbd7", "#15404c"), v("#d4d2ec", "#323256"), v("#a5cdde", "#17374b"));
		let t = v("#fff7cf", "#e8debc");
		x(365, i * .4, 401, t, .32), x(846, i * .75, 434, v("#277671", "#002434"), .58);
		let n = [
			v("#c6e2f5", "#adc9dc"),
			v("#77b4bf", "#5e9ba6"),
			v("#feedc5", "#e5d4ac"),
			v("#e1b5e6", "#c89ccc"),
			v("#adeacb", "#94d1b1")
		];
		for (let e = 0; e < 1500 * p; e++) w(g() * r, g() * i, _(5, 54), _(1, 7), n[e % 5], _(.08, .31), _(-.16, .16));
		for (let n = 0; n < 21 * p; n++) {
			let r = (n + g()) * i / Math.ceil(21 * p), a = 508 + s(r * .013 + s(n * 3.7) * .93) * 257 + _(-223, 223), c = _(39, 92) * (.76 + r * .54 / i), l = n % 4 == 2;
			if (l) for (let n = 1; n <= 3; n++) {
				let i = c * (1.3 + n * .43);
				e.beginPath(), e.ellipse(a, r, i, i * .37, -.045, -.32 * n, 2.22 + n * .39), C(t, .64 - n * .12, 2);
			}
			w(a + 4, r + 8, c, c * .48, v("#25565e", "#0c3c44"), .29);
			let u = _(0, d), f = _(-.23, .21);
			e.save(), e.translate(a, r), e.rotate(f), e.scale(1, .46), e.beginPath(), e.moveTo(0, 0), e.arc(0, 0, c, u + .34, u + d), e.closePath(), S(y(-c, c, v("#cce587", "#b0ce82"), v("#72ae77", "#42815e"), v("#308576", "#176b5d")), .93), C(v("#e1f7aa", "#c8dd90"), .75, 1.4);
			for (let e = u + .55; e < u + d; e += .41) {
				T(0, 0, o(e) * c * .94, s(e) * c * .94, t, .32, 1.6);
				let n = _(.38, .75) * c;
				g() < .23 && w(o(e) * n, s(e) * n, 2.3, 4, t, .83);
			}
			if (e.restore(), l) {
				let n = v("#ed7ca6", "#d76e9d"), i = v("#fffdf3", "#ffebeb");
				for (let t = 0; t < 15; t++) {
					let o = t < 9 ? (t - 4) * .39 : (t - 11.5) * .47, s = c * _(.83, 1.05) * (t < 9 ? 1 : .63);
					e.save(), e.translate(a, r), e.rotate(o), e.beginPath(), e.moveTo(0, 0), e.quadraticCurveTo(-s * .38, -s * .5, 0, -s), e.quadraticCurveTo(s * .42, -s * .31, 0, 0), S(y(-s, 0, i, t % 2 ? i : v("#ffcbdd", "#e8adbd"), n), .96), C(i, .88, 1.2), e.restore();
				}
				w(a, r, c * .15, c * .065, v("#ffd87e", "#e6bf65"), .9);
				for (let e = 0; e < 11; e++) T(a, r, _(-.18, .18) * c, _(-.18, -.04) * c, t, .91, 2);
			}
		}
	} else if (t === 13) {
		b(v("#b6b6eb", "#121530"), v("#f8c5d4", "#452449"), v("#9dc7f1", "#0e2843"));
		let t = v("#fff1d2", "#ffdfa0"), a = v("#505c92", "#0d162d");
		E(m), D(653, m * .48, l(115, m * .42), v("#ff81aa", "#e66891"));
		for (let e = 0; e < 12; e++) T(515, _(m * .37, m * .85), _(172, 320), 0, v("#c676ac", "#722753"), .32, _(1, 5));
		O(m, 650, v("#98b7e5", "#111732"), v("#ffd4f6", "#e6badd"));
		for (let n = 0; n < 3; n++) for (let o = -10; o < r;) {
			let s = _(18, 61), c = (.14 + .54 * Math.abs(o / r - .65) + .25 * g()) * l(490, m) * (.99 - n * .18), u = m - c, d = g() < .5 ? v("#4cf3ff", "#32dae6") : v("#ff74a7", "#e65a8d");
			if (c > 85 && g() < .48) {
				let e = u - _(11, 37), n = o + s / 2;
				T(n, u, 0, e - u, a, .8, 2), T(n, u, 0, -9, a, .8, s * .48), x(n, e, 11, d, .7), w(n, e, 1.8, 1.8, t, .95);
			}
			e.globalAlpha = .9, e.fillStyle = y(u, m, v("#878bc2", "#0e132a"), v("#b9c8ea", "#2f3357")), e.fillRect(o, u, s, c), T(o, u, s, 0, d, .83, 2.2), g() < .4 && T(o + 3, u, 0, c, d, .85, 1.6);
			for (let e = o + 6; e < o + s - 4; e += 8) for (let t = u + 9; t < m - 5; t += 10) g() < .42 && T(e, t, 3, 0, g() < .5 ? d : v("#ffebb5", "#e6d29c"), .72, 2);
			if (n === 2) {
				let e = _(m + 60, i);
				T(o + s * .5, m, 0, e - m, y(m, e, d, d + "00"), .16, s * .66);
				for (let t = 0; t < 32; t++) T(o + g() * s, _(m, e), _(3, 18), 0, d, .47, 1.4);
			}
			o += s + _(1, 6);
		}
		let s = m + 13;
		for (let e of [
			175,
			551,
			927
		]) T(e, s + 14, 0, -122, a, 1, 9), T(e + 4, s, 0, -109, t, .84, 2), x(e, s - 108, 20, t, .56);
		for (let e = -13; e < r; e += 8) {
			let n = s - 11 - 87 * o((e - 175) * c / 376) ** 2;
			T(e, n, 0, s - n, a, .88, 1.6), w(e, n, 1.8, 1.8, t, .98);
		}
		T(0, s, r, 0, a, 1, 8), T(0, s - 4, r, 0, t, .93, 2);
		for (let e = 0; e < 480 * p; e++) {
			let n = g();
			T(650 + (g() + g() - 1) * (95 + 334 * n), s + 12 + n * (i - s), _(1, 9) + 19 * n, 0, e % 3 ? v("#ff7ca8", "#f565a0") : t, _(.12, .61) * (1 - .77 * n), _(1, 3));
		}
		for (let [r, o, c] of [
			[
				815,
				.26,
				28
			],
			[
				232,
				.69,
				61
			],
			[
				151,
				.43,
				18
			]
		]) {
			let l = s + o * (i - s);
			T(r, l, 0, -c * 1.75, a, .92, 2), e.beginPath(), e.moveTo(r + 3, l - c * 1.68), e.quadraticCurveTo(r + c * .5, l - c, r + c * .78, l - c * .16), e.lineTo(r + 3, l - c * .26), S(y(l - c * 1.68, l, t, v("#b65a89", "#ce74a8")), .96), C(n ? t : a, .68, 1.6), w(r, l, c, c * .11, a, .94), x(r - c * .44, l, c * .59, t, .36), T(r - c * .68, l, c * .41, 0, t, .98, 3);
			for (let e = 0; e < 15; e++) T(r + _(-c, c * .6), l + _(.16, 1.2) * c, c * .44, 0, t, .37, 1.4);
		}
	} else if (t === 14) {
		b(v("#fbf9dc", "#102a2f"), v("#d0eace", "#1f443a"), v("#b6dcc5", "#152931"));
		let t = v("#fffdd2", "#ddd778"), a = v("#8fb270", "#6a9455");
		for (let e = 0; e < 21; e++) T(g() * r, 0, _(-.16, .16) * i, i, v("#598961", "#061723"), _(.05, .23), _(6, 32));
		x(715, i * .24, 392, t, n ? .24 : .78);
		for (let r = 0; r < 9; r++) {
			let r = _(560, 911), a = r - i * _(.46, .89);
			e.beginPath(), e.moveTo(r, 0), e.lineTo(r + _(4, 37), 0), e.lineTo(a + _(32, 184), i), e.lineTo(a, i), S(y(0, i, t, t + "00"), n ? .08 : .32);
		}
		for (let n = 0; n < 12; n++) {
			let c = (n % 2 ? .65 : 0) * r + g() * .38 * r, l = _(-.17, .17), u = _(7, 13) + n * 1.8, d = v("#579978", "#091f20");
			T(c, 0, i * l, i, d, .28 + n * .044, u);
			let f = c < 560 ? 1 : -1;
			T(c + f * u * .25, 0, i * l, i, a, .28, u * .34), T(c + f * u * .42, 0, i * l, i, t, .39, u * .066);
			for (let n = _(10, 180); n < i; n += _(156, 298)) {
				let r = c + l * n, i = g() < .5 ? -1 : 1;
				T(r - u * .62, n, u * 1.24, 0, d, .88, 6), T(r - u * .61, n - 4, u * 1.22, 0, v("#eaf1b2", "#d1d798"), .55, 2);
				let f = _(118, 221), p = _(49, 133);
				e.beginPath(), e.moveTo(r, n), e.quadraticCurveTo(r + i * f * .5, n - p, r + i * f, n - p), C(d, .64, 2.6);
				for (let c = 0; c < 9; c++) {
					let l = .28 + c * .09, u = (c % 2 ? 1 : -1) * _(.27, 1.23) - (1 - l) * .43, m = _(41, 108), h = r + i * f * l, g = n - p * (2 * l - l * l), v = i * o(u) * m, y = s(u) * m, b = _(5, 18);
					e.beginPath(), e.moveTo(h, g), e.quadraticCurveTo(h + v * .5 + i * y * .16, g + y * .5 - b - i * v * .16, h + v, g + y), e.quadraticCurveTo(h + v * .5 - i * y * .16, g + y * .5 - b + i * v * .16, h, g), S(c % 3 ? d : a, _(.54, .94)), e.beginPath(), e.moveTo(h, g), e.quadraticCurveTo(h + v * .5, g + y * .5 - b, h + v, g + y), C(t, .38, .93);
				}
			}
		}
		for (let e = 0; e < 137 * p; e++) {
			let n = g() * r, a = g() * i, o = _(.8, 3);
			e % 7 == 0 && x(n, a, o * 10, t, .38), w(n, a, o, o, t, _(.24, .91));
		}
	} else {
		b(v("#bfcef8", "#0e1629"), v("#f4d9ed", "#473255"), v("#c6ddfb", "#1d3861")), E(i * .72);
		let t = m * .54, n = 94 * f, a = v("#ffebcb", "#f3d8aa");
		D(700, t, n, v("#fceac5", "#e3d1ac"));
		for (let e = 0; e < 38; e++) {
			let e = g() * d, r = Math.sqrt(g()) * n * .76, i = _(1, 15) * f;
			w(700 + o(e) * r, t + s(e) * r, i, i * .88, v("#c89c83", "#926e77"), .096);
		}
		for (let r of [
			1.11,
			1.28,
			1.58
		]) e.beginPath(), e.arc(700, t, n * r, 0, d), C(a, .23, 1.2);
		for (let e = 0; e < 12; e++) w(_(318, 935), t + _(.28, 1.44) * n, _(33, 182), _(1, 6), a, _(.07, .24), -.048);
		let p = u(2, Math.ceil(i / 225));
		for (let t = 0; t < p; t++) {
			let n = (1.41 + t * .91) * i / p, u = t * 2.33, f = v("#fff9ee", "#9b8fb5"), m = v("#a5bce7", "#243357"), h = (e) => n + s(e * .006 + u) * 68 + o(e * .019 + u) * 31;
			for (let e = 0; e < 12; e++) {
				let t = (e + g()) * r / 12;
				x(t, h(t), _(72, 126), f, .37);
			}
			e.beginPath(), e.moveTo(-130, n);
			for (let t = -130; t < 1100;) {
				let n = t + _(29, 166), r = l(h(t), h(n)) - _(6, 49);
				e.bezierCurveTo(t + 4, r, n - 14, r, n, h(n)), t = n;
			}
			e.lineTo(1200, n + 270), e.lineTo(-130, n + 270), S(y(n - 125, n + 260, f, m, m + "00"), .88);
			let b = e.createLinearGradient(0, 0, r, 0);
			b.addColorStop(0, f + "22"), b.addColorStop(.7, a), b.addColorStop(1, f + "42"), C(b, .63 / (1 + t * .48), 2.8);
			for (let t = 0; t < 13; t++) {
				let n = (t + g()) * r / 13, i = _(18, 69), a = h(n) + i, o = e.createRadialGradient(n, a, i * .39, n, a, i);
				o.addColorStop(0, m + "00"), o.addColorStop(.88, f), o.addColorStop(1, f + "00"), e.beginPath(), e.arc(n, a, i, c, d), S(o, _(.08, .26));
			}
			for (let e = 0; e < 24; e++) {
				let t = (e + g()) * r / 24;
				x(t, h(t) + _(28, 96), _(54, 117), e % 3 ? m : f, .46);
			}
		}
	}
}
function a_(e, t) {
	let n = 0, r = 0, i = !0;
	function a(t) {
		let a = t ? Math.max(0, t.scrollHeight - t.clientHeight) : 0, o = t ? Math.max(0, t.scrollWidth - t.clientWidth) : 0, s = i ? 0 : a || o, c = t ? a ? t.scrollTop : Math.abs(t.scrollLeft) : 0, l = s ? Math.max(0, Math.min(1, c / s)) : 0, u = Math.min(Math.max(0, n - r), s * .14) * l, d = Math.max(0, r - n), f = Math.min(d, n * .14, s * .06), p = d / 2 + (l - .5) * f;
		e.style.top = -u + "px", e.style.left = -p + "px";
	}
	function o() {
		let t = e.currentCSSZoom || 1;
		n = innerWidth / t, r = innerHeight / t;
		let i = Math.max(1, n, r);
		return e.style.width = e.style.height = i + "px", i;
	}
	function s(e, r, a, s, c) {
		i = c || !!s;
		let l = o(), u = Math.min(2, Math.sqrt(6e6) / l), d = Math.max(1, Math.round(l * u));
		t.width = t.height = d;
		let f = t.getContext("2d");
		if (!f) return u;
		if (s) return f.fillStyle = s, f.fillRect(0, 0, d, d), u;
		let p = Number.isInteger(e) && e >= 0 && e < Zg ? e : 0, m = Math.min(d, Math.max(Math.ceil(n * 1.18 * u), Math.ceil(d / 2.5)));
		if (m === d) r_(t, p, r, a);
		else {
			let e = document.createElement("canvas");
			e.width = m, e.height = d, r_(e, p, r, a);
			let t = Math.floor((d - m) / 2), n = t + m;
			f.drawImage(e, 0, 0, 1, d, 0, 0, t, d), f.drawImage(e, m - 1, 0, 1, d, n, 0, d - n, d), f.drawImage(e, t, 0);
		}
		return u;
	}
	return {
		paint: s,
		position: a,
		layout: o
	};
}
// src/accent.ts
var o_ = (e) => e.reduce((e, t, n) => {
	let r = t / 255;
	return e + [
		.2126,
		.7152,
		.0722
	][n] * (r <= .04045 ? r / 12.92 : ((r + .055) / 1.055) ** 2.4);
}, 0);
function s_(e, t) {
	if (!/^#[0-9a-f]{6}$/i.test(e)) return e;
	let n = [
		1,
		3,
		5
	].map((t) => parseInt(e.slice(t, t + 2), 16)), r = o_(t ? [
		35,
		46,
		57
	] : [
		239,
		241,
		243
	]);
	for (let e = 0; e <= 100; e++) {
		let i = n.map((n) => Math.round(n + ((t ? 255 : 0) - n) * e / 100)), a = o_(i);
		if ((Math.max(a, r) + .05) / (Math.min(a, r) + .05) >= 4.5) return "#" + i.map((e) => e.toString(16).padStart(2, "0")).join("");
	}
	return t ? "#ffffff" : "#000000";
}
// src/ArtMenu.vue?vue&type=script&setup=true&lang.ts
var c_ = [
	"title",
	"aria-label",
	"aria-expanded"
], l_ = ["aria-label"], u_ = { class: "art-head" }, d_ = { class: "art-title" }, f_ = ["title"], p_ = ["aria-label"], m_ = ["aria-label"], h_ = [
	"title",
	"aria-label",
	"aria-pressed",
	"tabindex"
], g_ = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, __ = { class: "art-swatches" }, v_ = [
	"aria-label",
	"title",
	"aria-pressed",
	"tabindex",
	"onFocus",
	"onClick"
], y_ = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, b_ = { class: "art-head art-background-head" }, x_ = ["title"], S_ = { key: 0 }, C_ = ["aria-label"], w_ = [
	"aria-pressed",
	"tabindex",
	"onFocus",
	"onClick"
], T_ = { class: "art-preview" }, E_ = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, D_ = /* @__PURE__ */ Tr({
	__name: "ArtMenu",
	props: { customColorKey: {} },
	setup(e) {
		let t = e, n = document.documentElement, r = {
			zh: [
				"主题色",
				"背景",
				"恢复默认",
				"关闭",
				"OLED 模式使用纯黑背景",
				"蓝莓 湖蓝 松绿 青碧 琥珀 珊瑚 玫红 葡萄 靛紫 石墨"
			],
			en: [
				"Theme color",
				"Background",
				"Reset",
				"Close",
				"OLED uses a pure black background",
				"Blue Cyan Pine Teal Amber Coral Rose Grape Indigo Graphite"
			],
			ja: [
				"テーマカラー",
				"背景",
				"初期設定",
				"閉じる",
				"OLED では黒い背景を使用します",
				"青 水色 松 緑 琥珀 珊瑚 薔薇 葡萄 藍 黒鉛"
			],
			es: [
				"Color del tema",
				"Fondo",
				"Restablecer",
				"Cerrar",
				"OLED usa un fondo negro puro",
				"Azul Cian Pino Turquesa Ámbar Coral Rosa Uva Índigo Grafito"
			],
			pt: [
				"Cor do tema",
				"Fundo",
				"Restaurar",
				"Fechar",
				"OLED usa fundo preto puro",
				"Azul Ciano Pinho Turquesa Âmbar Coral Rosa Uva Índigo Grafite"
			],
			fr: [
				"Couleur du thème",
				"Fond",
				"Réinitialiser",
				"Fermer",
				"Le fond OLED est noir pur",
				"Bleu Cyan Sapin Turquoise Ambre Corail Rose Raisin Indigo Graphite"
			],
			ru: [
				"Цвет темы",
				"Фон",
				"Сбросить",
				"Закрыть",
				"OLED использует чёрный фон",
				"Синий Голубой Хвойный Бирюзовый Янтарь Коралл Роза Виноград Индиго Графит"
			]
		}, i = (e, t, n) => {
			try {
				let n = localStorage.getItem(e);
				if (n && /^(0|[1-9]\d*)$/.test(n) && +n < t) return +n;
			} catch {}
			return n;
		}, a = (e, t) => {
			try {
				t < 0 ? localStorage.removeItem(e) : localStorage.setItem(e, String(t));
			} catch {}
		}, o = /* @__PURE__ */ B(!!i("art-remember", 2, 0));
		function s() {
			if (n.dataset.artwork !== void 0) return Number(n.dataset.artwork);
			if (o.value) return i("journal-art", Xg.length, 0);
			let e = -1;
			try {
				e = Number(sessionStorage.getItem("art-last") ?? -1);
			} catch {}
			return Qg(e);
		}
		let c = /* @__PURE__ */ B(s());
		W(c, (e) => {
			try {
				sessionStorage.setItem("art-last", String(e));
			} catch {}
			o.value && a("journal-art", e);
		}, {
			immediate: !0,
			flush: "sync"
		});
		function l(e) {
			o.value = e, e && a("journal-art", c.value), a("art-remember", Number(e));
		}
		let u = /* @__PURE__ */ B(i("art-accent", $g.length, -1)), d = /* @__PURE__ */ B(n.lang), f = {
			ja: "潮の絹|磁器の花|霧の山|星環|オーロラ|夕日の湾|星の軌跡|花の草原|砂丘|青磁|雨の窓|流氷|睡蓮|ネオン港|竹林|月と雲海|雪峰と松林|深海のクラゲ|青海波|熱気球".split("|"),
			es: "Seda marina|Porcelana|Niebla|Órbitas|Aurora|Ocaso|Estelas|Pradera|Dunas|Celadón|Lluvia|Témpanos|Nenúfares|Neón|Bambú|Mar de nubes|Pinos alpinos|Medusas|Seigaiha|Globos".split("|"),
			pt: "Seda das marés|Porcelana|Neblina|Órbitas|Aurora|Pôr do sol|Rastros|Prado|Dunas|Celadon|Chuva|Gelo|Nenúfares|Néon|Bambu|Mar de nuvens|Pinhal alpino|Medusas|Seigaiha|Balões".split("|"),
			fr: "Soie marine|Porcelaine|Brume|Orbites|Aurore|Crépuscule|Étoiles|Prairie|Dunes|Céladon|Pluie|Banquise|Nénuphars|Néons|Bambou|Mer de nuages|Pins alpins|Méduses|Seigaiha|Montgolfières".split("|"),
			ru: "Шёлк|Фарфор|Туман|Орбиты|Сияние|Закат|Звёзды|Луг|Дюны|Селадон|Дождь|Льдины|Кувшинки|Неон|Бамбук|Облака|Горные сосны|Медузы|Сэйгайха|Аэростаты".split("|")
		}, p = Z(() => r[d.value.split("-")[0]] || r.en), m = matchMedia("(prefers-color-scheme: dark)"), h = /* @__PURE__ */ B(!1), g = /* @__PURE__ */ B(!1), _ = /* @__PURE__ */ B(!1), v = /* @__PURE__ */ B(!1), y = /* @__PURE__ */ B(), b = /* @__PURE__ */ B(), x = /* @__PURE__ */ B(u.value), S = /* @__PURE__ */ B(c.value), C = Z(() => f[d.value.split("-")[0]] ?? Xg.map((e) => e[+!d.value.startsWith("zh")]));
		function w(e) {
			if (e.altKey || e.ctrlKey || e.metaKey || e.shiftKey || e.isComposing) return;
			let t = Wg(e), n = e.currentTarget, r = e.target;
			if (!t || !(n instanceof HTMLElement) || !(r instanceof HTMLButtonElement)) return;
			e.preventDefault();
			let i = Array.from(n.querySelectorAll("button")), a = i.indexOf(r), o = i.length - 1, s = 1;
			if (e.key === "ArrowUp" || e.key === "ArrowDown") {
				let e = n.querySelector(".art-swatches") ?? n, t = getComputedStyle(e).gridTemplateColumns.split(" ").length;
				r.parentElement === e && t < e.childElementCount && (s = t);
			}
			let c = t === "first" ? 0 : t === "last" ? o : a + (t === "prev" ? -s : s);
			i[Math.max(0, Math.min(o, c))].focus();
		}
		function T() {
			let e = y.value?.querySelector(".art-gallery button[aria-pressed=true]");
			e?.focus({ preventScroll: !0 }), e?.scrollIntoView({
				block: "nearest",
				behavior: Gg.matches ? "instant" : "smooth"
			});
		}
		let E = /* @__PURE__ */ B(!!i("art-follow", 2, 0)), D = {
			zh: "记住背景",
			en: "Remember background",
			ja: "背景を記憶",
			es: "Recordar fondo",
			pt: "Lembrar fundo",
			fr: "Mémoriser le fond",
			ru: "Запомнить фон"
		}, O = Z(() => {
			let e = {
				zh: [
					"跟随系统主题色",
					"背景跟随主题色",
					"跟随主题色"
				],
				en: [
					"Use system accent",
					"Tint background with theme color",
					"Match theme"
				],
				ja: [
					"システムのアクセントカラーを使う",
					"背景にテーマカラーを反映",
					"テーマ色に連動"
				],
				es: [
					"Usar el color del sistema",
					"Teñir el fondo con el color del tema",
					"Color del tema"
				],
				pt: [
					"Usar a cor do sistema",
					"Aplicar a cor do tema ao fundo",
					"Cor do tema"
				],
				fr: [
					"Utiliser la couleur du système",
					"Teinter le fond avec la couleur du thème",
					"Couleur du thème"
				],
				ru: [
					"Цвет системы",
					"Окрашивать фон в цвет темы",
					"В цвет темы"
				]
			};
			return e[d.value.split("-")[0]] || e.en;
		}), k = /* @__PURE__ */ B(""), A = /* @__PURE__ */ B("-1"), j = /* @__PURE__ */ B(""), ee = Z(() => j.value || (u.value < 0 ? O.value[0] : p.value[5].split(" ")[u.value]));
		try {
			let e = t.customColorKey && localStorage.getItem(t.customColorKey) || "";
			/^#[a-f0-9]{6}$/i.test(e) && (j.value = e);
		} catch {}
		function te() {
			let e = $g[0][Number(h.value)];
			if (!CSS.supports("color", "AccentColor")) return e;
			let t = document.createElement("span");
			t.style.cssText = "position:fixed;visibility:hidden;color:AccentColor!important", n.append(t);
			let r = getComputedStyle(t).color;
			t.remove();
			let i = r.match(/^rgb\((\d+), (\d+), (\d+)\)$/);
			return i ? s_("#" + i.slice(1).map((e) => Number(e).toString(16).padStart(2, "0")).join(""), h.value) : e;
		}
		function M() {
			d.value = n.lang;
			let e = getComputedStyle(n).colorScheme.replace(/\bonly\b/g, "").trim();
			h.value = e === "dark" || e !== "light" && m.matches, g.value = (n.dataset.mode || n.dataset.theme) === "oled", _.value = !!n.dataset.background, k.value = te();
			let t = j.value || (u.value < 0 ? k.value : $g[u.value][Number(h.value)]);
			n.style.setProperty("--art-accent", s_(t, h.value)), A.value = E.value ? j.value || (u.value < 0 ? t : String(u.value)) : "-1", n.dataset.artColor !== A.value && (n.dataset.artColor = A.value), window.dispatchEvent(new Event("palette-updated")), v.value && Dn(oe);
		}
		function N(e) {
			E.value = e, a("art-follow", Number(e)), M();
		}
		function ne() {
			x.value = -1, S.value = 0, l(!1), a("journal-art", 0), E.value = !1, a("art-follow", 0), re(-1), ie(0);
		}
		function re(e) {
			j.value = "", u.value = e, a("art-accent", e), M(), window.dispatchEvent(new Event("art-color"));
		}
		function ie(e) {
			if (c.value !== e || n.dataset.artwork !== String(e)) c.value = e, n.dataset.artwork = String(e);
			else if (!n.dataset.background) return;
			window.dispatchEvent(new Event("art-background"));
		}
		function ae(e) {
			j.value = e.detail || "", u.value = -1, a("art-accent", -1), M();
		}
		window.addEventListener("custom-accent", ae);
		function oe() {
			if (g.value) return;
			let e = String(h.value) + ":" + A.value;
			y.value?.querySelectorAll(".art-gallery canvas").forEach((t, n) => {
				t.dataset.variant !== e && (r_(t, n, h.value, A.value), t.dataset.variant = e);
			});
		}
		function ce() {
			if (!v.value || !y.value || !b.value) return;
			let e = b.value.getBoundingClientRect(), t = y.value;
			t.style.zoom = String(1 / (document.body.currentCSSZoom || 1));
			let n = t.currentCSSZoom || 1;
			t.style.left = Math.max(4, Math.min((innerWidth - 4) / n, e.right / n + 24) - t.offsetWidth) + "px", t.style.top = Math.max(8, Math.min((innerHeight - 8) / n - t.offsetHeight, e.bottom / n + 10)) + "px";
		}
		let le = [{
			opacity: 0,
			transform: "translateY(-8px) scale(.95)"
		}, {
			opacity: 1,
			transform: "none"
		}], ue, de = !1;
		async function fe() {
			let e = y.value;
			if (e?.open && !de) {
				if (de = !0, e.classList.add("art-closing"), !Gg.matches) {
					let { opacity: t, transform: n } = getComputedStyle(e);
					ue?.cancel(), await qg(e, [{
						opacity: t,
						transform: n
					}, le[0]], {
						duration: 145,
						easing: "ease-in"
					})?.finished.catch(() => {});
				}
				e.close(), e.classList.remove("art-closing"), de = !1;
			}
		}
		function pe(e) {
			let t = y.value;
			if (!t?.open || Gg.matches) return;
			let n = t.querySelector(e)?.getBoundingClientRect();
			n && Dn(() => {
				let r = t.querySelector(e);
				if (!r || !t.open || de || Gg.matches) return;
				let i = r.getBoundingClientRect();
				if (!i.width || !i.height) return;
				let a = n.left - i.left, o = n.top - i.top;
				qg(r, [{
					transform: "translate(" + a + "px," + o + "px)",
					width: n.width + "px",
					height: n.height + "px"
				}, {
					transform: "translate(0,0)",
					width: i.width + "px",
					height: i.height + "px"
				}], {
					duration: 280,
					easing: "cubic-bezier(.2,.8,.2,1)"
				});
			});
		}
		W(u, () => pe(".art-colors .art-marker")), W(c, () => pe(".art-gallery .art-marker"));
		function me() {
			y.value?.open || (ue = void 0, v.value = !1);
		}
		async function he() {
			if (v.value || de) return;
			x.value = u.value, S.value = c.value, v.value = !0, await Dn();
			let e = y.value;
			e?.isConnected && (e.showModal(), M(), ce(), oe(), ue = qg(e, le, {
				duration: 230,
				easing: "cubic-bezier(.2,.8,.25,1)"
			}));
		}
		function ge({ scrollTop: e }) {
			y.value?.querySelector(".art-options")?.classList.toggle("art-scrolled", e > 0);
		}
		function _e(e) {
			if (!y.value || e.target !== y.value) return;
			let t = y.value.getBoundingClientRect();
			(e.clientX < t.left || e.clientX > t.right || e.clientY < t.top || e.clientY > t.bottom) && fe();
		}
		n.dataset.artwork = String(c.value), M();
		let ve = new MutationObserver(M);
		return ve.observe(n, {
			attributes: !0,
			attributeFilter: [
				"data-mode",
				"data-theme",
				"data-background",
				"lang",
				"data-darkreader-scheme"
			]
		}), m.addEventListener("change", M), window.addEventListener("focus", M), document.addEventListener("visibilitychange", M), window.addEventListener("resize", ce), Ur(() => {
			ue?.cancel(), y.value?.close(), window.removeEventListener("custom-accent", ae), window.removeEventListener("focus", M), document.removeEventListener("visibilitychange", M), ve.disconnect(), m.removeEventListener("change", M), window.removeEventListener("resize", ce);
		}), (e, t) => (q(), J(G, null, [Y("button", {
			ref_key: "trigger",
			ref: b,
			type: "button",
			class: "art-trigger",
			title: p.value[0],
			"aria-label": p.value[0],
			"aria-haspopup": "dialog",
			"aria-expanded": v.value,
			onClick: he
		}, [...t[5] ||= [La("<svg width=\"21\" height=\"21\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.7\" aria-hidden=\"true\"><path d=\"M12 2a10 10 0 1 0 0 20c2 0 2.8-1.4 1.8-3.2-1.2-2.2.3-3.8 2.3-3.8H18c2.7 0 4-1.7 4-4 0-5-5-9-10-9Z\"></path><g stroke=\"none\"><circle cx=\"7\" cy=\"10\" r=\"1.6\" fill=\"#22b99e\"></circle><circle cx=\"11\" cy=\"6.8\" r=\"1.6\" fill=\"#629eff\"></circle><circle cx=\"16\" cy=\"8\" r=\"1.6\" fill=\"#ff7595\"></circle><circle cx=\"7.7\" cy=\"15\" r=\"1.6\" fill=\"#f7af38\"></circle></g></svg>", 1)]], 8, c_), (q(), Oa(sr, { to: "body" }, [Y("dialog", {
			class: P(["art-popup", { "art-dim": h.value }]),
			ref_key: "popup",
			ref: y,
			translate: "no",
			"aria-label": p.value[0],
			onClick: _e,
			onCancel: As(fe, ["prevent"]),
			onClose: me
		}, [v.value ? (q(), Oa(V(ig), {
			key: 0,
			class: "art-scroll",
			"wrap-class": "art-content",
			"view-class": "art-options",
			tabindex: -1,
			"max-height": "calc(100dvh - 18px)",
			onScroll: ge
		}, {
			default: Bn(() => [
				Y("div", u_, [
					Y("div", d_, [Y("strong", null, Ce(p.value[0]), 1), Y("small", { title: ee.value }, Ce(ee.value), 9, f_)]),
					Y("button", {
						type: "button",
						class: "art-reset",
						onClick: ne
					}, Ce(p.value[2]), 1),
					Y("button", {
						type: "button",
						class: "art-close",
						autofocus: "",
						"aria-label": p.value[3],
						onClick: t[0] ||= (e) => fe()
					}, "×", 8, p_)
				]),
				Y("div", {
					class: "art-colors",
					role: "toolbar",
					"aria-label": p.value[0],
					onKeydown: w
				}, [Y("button", {
					type: "button",
					class: "art-system",
					title: O.value[0],
					"aria-label": O.value[0],
					"aria-pressed": !j.value && u.value < 0,
					tabindex: x.value === -1 ? 0 : -1,
					onFocus: t[1] ||= (e) => x.value = -1,
					onClick: t[2] ||= (e) => re(-1)
				}, [Y("i", { style: se({ "--swatch": k.value }) }, [t[6] ||= Ia("AUTO", -1), !j.value && u.value < 0 ? (q(), J("b", g_)) : Ra("v-if", !0)], 4)], 40, h_), Y("div", __, [(q(!0), J(G, null, ei(V($g), (e, t) => (q(), J("button", {
					key: t,
					type: "button",
					style: se({ "--swatch": e[Number(h.value)] }),
					"aria-label": p.value[5].split(" ")[t],
					title: p.value[5].split(" ")[t],
					"aria-pressed": !j.value && u.value === t,
					tabindex: x.value === t ? 0 : -1,
					onFocus: (e) => x.value = t,
					onClick: (e) => re(t)
				}, [Y("i", null, [!j.value && u.value === t ? (q(), J("b", y_)) : Ra("v-if", !0)])], 44, v_))), 128))])], 40, m_),
				Y("div", b_, [
					Y("strong", null, Ce(p.value[1]), 1),
					!g.value && !_.value ? (q(), J("button", {
						key: 0,
						type: "button",
						class: "art-current",
						onClick: T,
						title: C.value[c.value]
					}, [Y("span", null, Ce(C.value[c.value]), 1), Y("small", null, Ce(c.value + 1) + "/" + Ce(V(Xg).length), 1)], 8, x_)) : Ra("v-if", !0),
					X(V(Rg), {
						class: "art-remember",
						"model-value": o.value,
						onChange: t[3] ||= (e) => l(!!e)
					}, {
						default: Bn(() => [Ia(Ce(D[d.value.split("-")[0]] || D.en), 1)]),
						_: 1
					}, 8, ["model-value"]),
					X(V(Rg), {
						class: "art-follow",
						title: O.value[1],
						"model-value": E.value,
						"aria-label": O.value[1],
						onChange: t[4] ||= (e) => N(!!e)
					}, {
						default: Bn(() => [Ia(Ce(O.value[2]), 1)]),
						_: 1
					}, 8, [
						"title",
						"model-value",
						"aria-label"
					])
				]),
				g.value ? (q(), J("p", S_, Ce(p.value[4]), 1)) : (q(), J("div", {
					key: 1,
					class: "art-gallery",
					role: "toolbar",
					"aria-label": p.value[1],
					onKeydown: w
				}, [(q(!0), J(G, null, ei(C.value, (e, n) => (q(), J("button", {
					key: n,
					type: "button",
					"aria-pressed": c.value === n && !_.value,
					tabindex: S.value === n ? 0 : -1,
					onFocus: (e) => S.value = n,
					onClick: (e) => ie(n)
				}, [Y("span", T_, [t[7] ||= Y("canvas", {
					width: "240",
					height: "150",
					"aria-hidden": "true"
				}, null, -1), c.value === n && !_.value ? (q(), J("b", E_)) : Ra("v-if", !0)]), Y("span", null, Ce(e), 1)], 40, w_))), 128))], 40, C_))
			]),
			_: 1
		})) : Ra("v-if", !0)], 42, l_)]))], 64));
	}
}), O_ = {
	label: "label",
	value: "value",
	disabled: "disabled"
}, k_ = im({
	direction: {
		type: tm(String),
		default: "horizontal"
	},
	options: {
		type: tm(Array),
		default: () => []
	},
	modelValue: {
		type: [
			String,
			Number,
			Boolean
		],
		default: void 0
	},
	props: {
		type: tm(Object),
		default: () => O_
	},
	block: Boolean,
	size: sg,
	disabled: {
		type: Boolean,
		default: void 0
	},
	validateEvent: {
		type: Boolean,
		default: !0
	},
	id: String,
	name: String,
	...om(["ariaLabel"])
}), A_ = {
	[ag]: (e) => g(e) || Zp(e) || Xp(e),
	[og]: (e) => g(e) || Zp(e) || Xp(e)
}, j_ = [
	"id",
	"aria-label",
	"aria-labelledby"
], M_ = [
	"name",
	"disabled",
	"checked",
	"onChange"
], N_ = qp(/* @__PURE__ */ Tr({
	name: "ElSegmented",
	__name: "segmented",
	props: k_,
	emits: A_,
	setup(e, { emit: t }) {
		let n = e, i = t, a = Wm("segmented"), o = _g(), s = Cg(), c = wg(), { formItem: l } = bg(), { inputId: u, isLabeledByFormItem: d } = xg(n, { formItemContext: l }), f = /* @__PURE__ */ B(null), p = Nm(), m = /* @__PURE__ */ zt({
			isInit: !1,
			width: 0,
			height: 0,
			translateX: 0,
			translateY: 0,
			focusVisible: !1
		}), h = (e, t) => {
			let r = _(t);
			i(ag, r), i(og, r), e.target.checked = r === n.modelValue;
		}, g = Z(() => ({
			...O_,
			...n.props
		})), _ = (e) => v(e) ? e[g.value.value] : e, y = (e) => v(e) ? e[g.value.label] : e, b = (e) => !!(c.value || v(e) && e[g.value.disabled]), x = (e) => n.modelValue === _(e), S = (e) => n.options.find((t) => _(t) === e), C = (e) => [
			a.e("item"),
			a.is("selected", x(e)),
			a.is("disabled", b(e))
		], w = () => {
			if (!f.value) return;
			let e = f.value.querySelector(".is-selected"), t = f.value.querySelector(".is-selected input");
			if (!e || !t) m.width = 0, m.height = 0, m.translateX = 0, m.translateY = 0, m.focusVisible = !1;
			else {
				m.isInit = !0, n.direction === "vertical" ? (m.height = e.offsetHeight, m.translateY = e.offsetTop) : (m.width = e.offsetWidth, m.translateX = e.offsetLeft);
				try {
					m.focusVisible = t.matches(":focus-visible");
				} catch {}
			}
		}, T = Z(() => [
			a.b(),
			a.m(s.value),
			a.is("block", n.block)
		]), E = Z(() => ({
			width: n.direction === "vertical" ? "100%" : `${m.width}px`,
			height: n.direction === "vertical" ? `${m.height}px` : "100%",
			transform: n.direction === "vertical" ? `translateY(${m.translateY}px)` : `translateX(${m.translateX}px)`,
			display: m.isInit ? "block" : "none"
		})), D = Z(() => [
			a.e("item-selected"),
			a.is("disabled", b(S(n.modelValue))),
			a.is("focus-visible", m.focusVisible)
		]), O = Z(() => n.name || o.value);
		return Pm(f, w), W(p, w), W(() => n.options, w, {
			deep: !0,
			flush: "post"
		}), W(() => n.modelValue, () => {
			w(), n.validateEvent && l?.validate?.("change").catch(r);
		}, { flush: "post" }), (t, n) => e.options.length ? (q(), J("div", {
			key: 0,
			id: V(u),
			ref_key: "segmentedRef",
			ref: f,
			class: P(T.value),
			role: "radiogroup",
			"aria-label": V(d) ? void 0 : e.ariaLabel || "segmented",
			"aria-labelledby": V(d) ? V(l).labelId : void 0
		}, [Y("div", { class: P([V(a).e("group"), V(a).m(e.direction)]) }, [Y("div", {
			style: se(E.value),
			class: P(D.value)
		}, null, 6), (q(!0), J(G, null, ei(e.options, (e, n) => (q(), J("label", {
			key: n,
			class: P(C(e))
		}, [Y("input", {
			class: P(V(a).e("item-input")),
			type: "radio",
			name: O.value,
			disabled: b(e),
			checked: x(e),
			onChange: (t) => h(t, e)
		}, null, 42, M_), Y("div", { class: P(V(a).e("item-label")) }, [ti(t.$slots, "default", { item: e }, () => [Ia(Ce(y(e)), 1)])], 2)], 2))), 128))], 2)], 10, j_)) : Ra("v-if", !0);
	}
})), P_ = ["data-choice", "data-tone"], F_ = ["title"], I_ = {
	"aria-hidden": "true",
	viewBox: "0 0 24 24"
}, L_ = ["d"], R_ = { class: "hh-caption" }, z_ = ["aria-label"], B_ = ["d"], V_ = /* @__PURE__ */ Tr({
	__name: "ThemeChoice",
	props: {
		modelValue: {},
		labels: {}
	},
	emits: ["update:modelValue"],
	setup(e, { emit: t }) {
		let n = e, r = t, i = [
			"light",
			"dark",
			"oled"
		], a = [
			"M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0ZM12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5",
			"M20.8 14.2A9 9 0 1 1 9.8 3.2a8.4 8.4 0 0 0 11 11ZM17 3v5m-2.5-2.5h5",
			"M20.5 12a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0ZM18 12a6 6 0 0 1-6 6"
		], o = Z(() => i.map((e, t) => ({
			value: e,
			label: n.labels[t],
			icon: a[t]
		}))), s = matchMedia("(max-width:760px)"), c = /* @__PURE__ */ B(s.matches), l = /* @__PURE__ */ B(), u = matchMedia("(prefers-color-scheme: dark)"), d = /* @__PURE__ */ B(u.matches), f = Z(() => i.includes(n.modelValue) ? n.modelValue : d.value ? "dark" : "light"), p = Z(() => (i.indexOf(f.value) + 1) % i.length);
		function m(e) {
			n.modelValue === "system" && e.target instanceof Element && e.target.closest("input:checked") && r("update:modelValue", f.value);
		}
		function h() {
			let e = s.matches !== c.value && l.value?.contains(document.activeElement);
			c.value = s.matches, d.value = u.matches, e && Dn(() => l.value?.querySelector("button,input:checked")?.focus({ preventScroll: !0 }));
		}
		return Br(() => {
			h(), s.addEventListener("change", h), u.addEventListener("change", h);
		}), Ur(() => {
			s.removeEventListener("change", h), u.removeEventListener("change", h);
		}), (t, n) => (q(), J("div", {
			ref_key: "container",
			ref: l,
			class: "hh-choice",
			"data-choice": f.value,
			"data-tone": f.value
		}, [c.value ? (q(), J("button", {
			key: 1,
			type: "button",
			class: "hh-cycle",
			"aria-label": e.labels[3] + " · " + e.labels[i.indexOf(f.value)] + " → " + e.labels[p.value],
			onClick: n[1] ||= (e) => r("update:modelValue", i[p.value])
		}, [(q(), J("svg", {
			key: f.value,
			"aria-hidden": "true",
			viewBox: "0 0 24 24"
		}, [Y("path", { d: a[i.indexOf(f.value)] }, null, 8, B_)]))], 8, z_)) : (q(), Oa(V(N_), {
			key: 0,
			"model-value": f.value,
			options: o.value,
			"aria-label": e.labels[3],
			onClickCapture: m,
			onChange: n[0] ||= (e) => r("update:modelValue", String(e))
		}, {
			default: Bn(({ item: e }) => [Y("span", {
				class: "hh-symbol",
				title: e.label
			}, [(q(), J("svg", I_, [Y("path", { d: e.icon }, null, 8, L_)])), Y("span", R_, Ce(e.label), 1)], 8, F_)]),
			_: 1
		}, 8, [
			"model-value",
			"options",
			"aria-label"
		]))], 8, P_));
	}
}), H_ = {
	refraction: .007,
	bevelDepth: .084,
	bevelWidth: .108,
	frost: 4.2,
	shadow: !1,
	tilt: !0,
	tiltFactor: 1.2,
	tiltEase: 500,
	magnify: 1.04,
	interaction: "fluid",
	interactionStrength: .22,
	interactionRadius: .64,
	interactionViscosity: .5,
	reveal: "none"
}, U_ = {
	...H_,
	shadow: !0,
	tilt: !1,
	tiltFactor: 0,
	interaction: "none"
}, W_ = {
	...H_,
	tiltFactor: 1.5,
	tiltEase: 650
}, G_ = {
	...H_,
	tilt: !1,
	tiltFactor: .6,
	magnify: 1.02
}, K_ = {
	...G_,
	magnify: 1,
	refraction: .003,
	bevelDepth: .028,
	bevelWidth: .04,
	tiltFactor: .12,
	interactionStrength: .045,
	interactionRadius: .32
};
function q_(e) {
	return e ? "rgba(0,0,0,0.32)" : "rgba(255,255,255,0.32)";
}
// src/static.ts
function J_(e) {
	return Ps(D_).mount(e);
}
function Y_(e) {
	let t = [...e.childNodes], n = Ps(ig, { tabindex: 0 }), r = n.mount(e), i = e.querySelector(".el-scrollbar__view");
	return i.append(...t), r.update(), () => {
		let t = [...i.childNodes];
		n.unmount(), e.replaceChildren(...t);
	};
}
function X_(e, t) {
	let n = /* @__PURE__ */ zt({ ...t }), r = Ps(() => po(V_, {
		modelValue: n.mode,
		labels: n.labels,
		"onUpdate:modelValue": (e) => {
			n.mode = e, n.onChange(e);
		}
	}));
	return r.mount(e), {
		update: (e) => Object.assign(n, e),
		unmount: () => r.unmount()
	};
}
export { qg as animateUI, a_ as createArtSurface, H_ as display, r_ as drawArtwork, q_ as glassTint, J_ as mountPalette, Y_ as mountScrollbar, X_ as mountThemeChoice, Gg as reducedMotion, W_ as shortcut, U_ as slim, G_ as stable, K_ as viewportProfile };
