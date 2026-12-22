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
}, O = /-\w/g, k = /* @__PURE__ */ D((e) => e.replace(O, (e) => e.slice(1).toUpperCase())), ee = /\B([A-Z])/g, A = /* @__PURE__ */ D((e) => e.replace(ee, "-$1").toLowerCase()), te = /* @__PURE__ */ D((e) => e.charAt(0).toUpperCase() + e.slice(1)), ne = /* @__PURE__ */ D((e) => e ? `on${te(e)}` : ""), j = (e, t) => !Object.is(e, t), M = (e, ...t) => {
	for (let n = 0; n < e.length; n++) e[n](...t);
}, re = (e, t, n, r = !1) => {
	Object.defineProperty(e, t, {
		configurable: !0,
		enumerable: !1,
		writable: r,
		value: n
	});
}, ie = (e) => {
	let t = parseFloat(e);
	return isNaN(t) ? e : t;
}, ae, oe = () => ae ||= typeof globalThis < "u" ? globalThis : typeof self < "u" ? self : typeof window < "u" ? window : typeof global < "u" ? global : {};
function se(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) {
			let r = e[n], i = g(r) ? N(r) : se(r);
			if (i) for (let e in i) t[e] = i[e];
		}
		return t;
	}
	if (g(e) || v(e)) return e;
}
var ce = /;(?![^(]*\))/g, le = /:([^]+)/, ue = /"(?:[^"\\]|\\[^])*"|'(?:[^'\\]|\\[^])*'|\\[^]|\/\*[^]*?\*\//g;
function N(e) {
	let t = {};
	return e.replace(ue, (e) => e.startsWith("/*") ? "" : e).split(ce).forEach((e) => {
		if (e) {
			let n = e.split(le);
			n.length > 1 && (t[n[0].trim()] = n[1].trim());
		}
	}), t;
}
function de(e) {
	let t = "";
	if (g(e)) t = e;
	else if (d(e)) for (let n = 0; n < e.length; n++) {
		let r = de(e[n]);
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
	return be(e) === be(t);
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
function be(e) {
	return Object.getPrototypeOf(e) === null && e[Symbol.toPrimitive] == null && typeof e.toString != "function" && typeof e.valueOf != "function" ? x(e) : String(e);
}
var xe = (e) => !!(e && e.__v_isRef === !0), Se = (e) => g(e) ? e : e == null ? "" : d(e) || v(e) && (e.toString === b || !h(e.toString)) ? xe(e) ? Se(e.value) : JSON.stringify(e, Ce, 2) : String(e), Ce = (e, t) => xe(t) ? Ce(e, t.value) : f(t) ? { [`Map(${t.size})`]: [...t.entries()].reduce((e, [t, n], r) => (e[we(t, r) + " =>"] = n, e), {}) } : p(t) ? { [`Set(${t.size})`]: [...t.values()].map((e) => we(e)) } : _(t) ? we(t) : v(t) && !d(t) && !C(t) ? String(t) : t, we = (e, t = "") => _(e) ? `Symbol(${e.description ?? t})` : e, P, Te = class {
	constructor(e = !1) {
		this.detached = e, this._active = !0, this._on = 0, this.effects = [], this.cleanups = [], this._isPaused = !1, this._warnOnRun = !0, this.__v_skip = !0, !e && P && (P.active ? (this.parent = P, this.index = (P.scopes || (P.scopes = [])).push(this) - 1) : (this._active = !1, this._warnOnRun = !1));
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
			let t = P;
			try {
				return P = this, e();
			} finally {
				P = t;
			}
		}
	}
	on() {
		++this._on === 1 && (this.prevScope = P, P = this);
	}
	off() {
		if (this._on > 0 && --this._on === 0) {
			if (P === this) P = this.prevScope;
			else {
				let e = P;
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
function Ee() {
	return P;
}
function De(e, t = !1) {
	P && (P.active ? P.cleanups.push(e) : e());
}
var F, Oe = /* @__PURE__ */ new WeakSet(), ke = class {
	constructor(e) {
		this.fn = e, this.deps = void 0, this.depsTail = void 0, this.flags = 5, this.next = void 0, this.cleanup = void 0, this.scheduler = void 0, P && (P.active ? P.effects.push(this) : this.flags &= -2);
	}
	pause() {
		this.flags |= 64;
	}
	resume() {
		this.flags & 64 && (this.flags &= -65, Oe.has(this) && (Oe.delete(this), this.trigger()));
	}
	notify() {
		this.flags & 2 && !(this.flags & 32) || this.flags & 8 || Ne(this);
	}
	run() {
		if (!(this.flags & 1)) return this.fn();
		this.flags |= 2, Ge(this), Ie(this);
		let e = F, t = I;
		F = this, I = !0;
		try {
			return this.fn();
		} finally {
			Le(this), F = e, I = t, this.flags &= -3;
		}
	}
	stop() {
		if (this.flags & 1) {
			for (let e = this.deps; e; e = e.nextDep) Be(e);
			this.deps = this.depsTail = void 0, Ge(this), this.onStop && this.onStop(), this.flags &= -2;
		}
	}
	trigger() {
		this.flags & 64 ? Oe.add(this) : this.scheduler ? this.scheduler() : this.runIfDirty();
	}
	runIfDirty() {
		Re(this) && this.run();
	}
	get dirty() {
		return Re(this);
	}
}, Ae = 0, je, Me;
function Ne(e, t = !1) {
	e.flags |= 8, t ? (e.next = Me, Me = e) : (e.next = je, je = e);
}
function Pe() {
	Ae++;
}
function Fe() {
	if (--Ae > 0) return;
	if (Me) {
		let e = Me;
		for (Me = void 0; e;) {
			let t = e.next;
			e.next = void 0, e.flags &= -9, e = t;
		}
	}
	let e;
	for (; je;) {
		let t = je;
		for (je = void 0; t;) {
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
function Ie(e) {
	for (let t = e.deps; t; t = t.nextDep) t.version = -1, t.prevActiveLink = t.dep.activeLink, t.dep.activeLink = t;
}
function Le(e) {
	let t, n = e.depsTail, r = n;
	for (; r;) {
		let e = r.prevDep;
		r.version === -1 ? (r === n && (n = e), Be(r), Ve(r)) : t = r, r.dep.activeLink = r.prevActiveLink, r.prevActiveLink = void 0, r = e;
	}
	e.deps = t, e.depsTail = n;
}
function Re(e) {
	for (let t = e.deps; t; t = t.nextDep) if (t.dep.version !== t.version || t.dep.computed && (ze(t.dep.computed) || t.dep.version !== t.version)) return !0;
	return !!e._dirty;
}
function ze(e) {
	if (e.flags & 4 && !(e.flags & 16) || (e.flags &= -17, e.globalVersion === Ke) || (e.globalVersion = Ke, !e.isSSR && e.flags & 128 && (!e.deps && !e._dirty || !Re(e)))) return;
	e.flags |= 2;
	let t = e.dep, n = F, r = I;
	F = e, I = !0;
	try {
		Ie(e);
		let n = e.fn(e._value);
		(t.version === 0 || j(n, e._value)) && (e.flags |= 128, e._value = n, t.version++);
	} catch (e) {
		throw t.version++, e;
	} finally {
		F = n, I = r, Le(e), e.flags &= -3;
	}
}
function Be(e, t = !1) {
	let { dep: n, prevSub: r, nextSub: i } = e;
	if (r && (r.nextSub = i, e.prevSub = void 0), i && (i.prevSub = r, e.nextSub = void 0), n.subs === e && (n.subs = r, !r && n.computed)) {
		n.computed.flags &= -5;
		for (let e = n.computed.deps; e; e = e.nextDep) Be(e, !0);
	}
	!t && !--n.sc && n.map && n.map.delete(n.key);
}
function Ve(e) {
	let { prevDep: t, nextDep: n } = e;
	t && (t.nextDep = n, e.prevDep = void 0), n && (n.prevDep = t, e.nextDep = void 0);
}
var I = !0, He = [];
function Ue() {
	He.push(I), I = !1;
}
function We() {
	let e = He.pop();
	I = e === void 0 || e;
}
function Ge(e) {
	let { cleanup: t } = e;
	if (e.cleanup = void 0, t) {
		let e = F;
		F = void 0;
		try {
			t();
		} finally {
			F = e;
		}
	}
}
var Ke = 0, qe = class {
	constructor(e, t) {
		this.sub = e, this.dep = t, this.version = t.version, this.nextDep = this.prevDep = this.nextSub = this.prevSub = this.prevActiveLink = void 0;
	}
}, Je = class {
	constructor(e) {
		this.computed = e, this.version = 0, this.activeLink = void 0, this.subs = void 0, this.map = void 0, this.key = void 0, this.sc = 0, this.__v_skip = !0;
	}
	track(e) {
		if (!F || !I || F === this.computed) return;
		let t = this.activeLink;
		if (t === void 0 || t.sub !== F) t = this.activeLink = new qe(F, this), F.deps ? (t.prevDep = F.depsTail, F.depsTail.nextDep = t, F.depsTail = t) : F.deps = F.depsTail = t, Ye(t);
		else if (t.version === -1 && (t.version = this.version, t.nextDep)) {
			let e = t.nextDep;
			e.prevDep = t.prevDep, t.prevDep && (t.prevDep.nextDep = e), t.prevDep = F.depsTail, t.nextDep = void 0, F.depsTail.nextDep = t, F.depsTail = t, F.deps === t && (F.deps = e);
		}
		return t;
	}
	trigger(e) {
		this.version++, Ke++, this.notify(e);
	}
	notify(e) {
		Pe();
		try {
			for (let e = this.subs; e; e = e.prevSub) e.sub.notify() && e.sub.dep.notify();
		} finally {
			Fe();
		}
	}
};
function Ye(e) {
	if (e.dep.sc++, e.sub.flags & 4) {
		let t = e.dep.computed;
		if (t && !e.dep.subs) {
			t.flags |= 20;
			for (let e = t.deps; e; e = e.nextDep) Ye(e);
		}
		let n = e.dep.subs;
		n !== e && (e.prevSub = n, n && (n.nextSub = e)), e.dep.subs = e;
	}
}
var Xe = /* @__PURE__ */ new WeakMap(), Ze = /* @__PURE__ */ Symbol(""), Qe = /* @__PURE__ */ Symbol(""), $e = /* @__PURE__ */ Symbol("");
function L(e, t, n) {
	if (I && F) {
		let t = Xe.get(e);
		t || Xe.set(e, t = /* @__PURE__ */ new Map());
		let r = t.get(n);
		r || (t.set(n, r = new Je()), r.map = t, r.key = n), r.track();
	}
}
function et(e, t, n, r, i, a) {
	let o = Xe.get(e);
	if (!o) {
		Ke++;
		return;
	}
	let s = (e) => {
		e && e.trigger();
	};
	if (Pe(), t === "clear") o.forEach(s);
	else {
		let i = d(e), a = i && w(n);
		if (i && n === "length") {
			let e = Number(r);
			o.forEach((t, n) => {
				(n === "length" || n === $e || !_(n) && n >= e) && s(t);
			});
		} else switch ((n !== void 0 || o.has(void 0)) && s(o.get(n)), a && s(o.get($e)), t) {
			case "add":
				i ? a && s(o.get("length")) : (s(o.get(Ze)), f(e) && s(o.get(Qe)));
				break;
			case "delete":
				i || (s(o.get(Ze)), f(e) && s(o.get(Qe)));
				break;
			case "set": f(e) && s(o.get(Ze));
		}
	}
	Fe();
}
function tt(e) {
	let t = /* @__PURE__ */ B(e);
	return t === e || (L(t, "iterate", $e), /* @__PURE__ */ z(e)) ? t : /* @__PURE__ */ R(e) ? /* @__PURE__ */ Bt(e) ? t.map((e) => Ut(V(e))) : t.map(Ut) : t.map(V);
}
function nt(e) {
	return L(e = /* @__PURE__ */ B(e), "iterate", $e), e;
}
var rt = (e) => Ut(V(e));
function it(e) {
	return /* @__PURE__ */ R(e) ? /* @__PURE__ */ Bt(e) ? rt : Ut : V;
}
var at = {
	__proto__: null,
	[Symbol.iterator]() {
		return ot(this, Symbol.iterator, it(this));
	},
	concat(...e) {
		return tt(this).concat(...e.map((e) => d(e) ? tt(e) : e));
	},
	entries() {
		let e = it(this);
		return ot(this, "entries", (t) => (t[1] = e(t[1]), t));
	},
	every(e, t) {
		return lt(this, "every", e, t, void 0, arguments);
	},
	filter(e, t) {
		return lt(this, "filter", e, t, (e) => e.map(it(this)), arguments);
	},
	find(e, t) {
		return lt(this, "find", e, t, (e) => it(this)(e), arguments);
	},
	findIndex(e, t) {
		return lt(this, "findIndex", e, t, void 0, arguments);
	},
	findLast(e, t) {
		return lt(this, "findLast", e, t, (e) => it(this)(e), arguments);
	},
	findLastIndex(e, t) {
		return lt(this, "findLastIndex", e, t, void 0, arguments);
	},
	forEach(e, t) {
		return lt(this, "forEach", e, t, void 0, arguments);
	},
	includes(...e) {
		return dt(this, "includes", e);
	},
	indexOf(...e) {
		return dt(this, "indexOf", e);
	},
	join(e) {
		return tt(this).join(e);
	},
	lastIndexOf(...e) {
		return dt(this, "lastIndexOf", e);
	},
	map(e, t) {
		return lt(this, "map", e, t, void 0, arguments);
	},
	pop() {
		return ft(this, "pop");
	},
	push(...e) {
		return ft(this, "push", e);
	},
	reduce(e, ...t) {
		return ut(this, "reduce", e, t);
	},
	reduceRight(e, ...t) {
		return ut(this, "reduceRight", e, t);
	},
	shift() {
		return ft(this, "shift");
	},
	some(e, t) {
		return lt(this, "some", e, t, void 0, arguments);
	},
	splice(...e) {
		return ft(this, "splice", e);
	},
	toReversed() {
		return tt(this).toReversed();
	},
	toSorted(e) {
		return tt(this).toSorted(e);
	},
	toSpliced(...e) {
		return tt(this).toSpliced(...e);
	},
	unshift(...e) {
		return ft(this, "unshift", e);
	},
	values() {
		return ot(this, "values", it(this));
	}
};
function ot(e, t, n) {
	let r = nt(e), i = r[t], a = i.call(r);
	if (r !== e && !/* @__PURE__ */ z(e)) {
		if (a[Symbol.toStringTag] === "Array Iterator") {
			let e = Object.create(Object.getPrototypeOf(a));
			return e.next = () => st(a.next(), n), i !== ct[t] && Object.defineProperties(e, {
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
		a._next = a.next, a.next = () => st(a._next(), n);
	}
	return a;
}
function st(e, t) {
	return e.done || (e.value = t(e.value)), e;
}
var ct = Array.prototype;
function lt(e, t, n, r, i, a) {
	let o = nt(e), s = o !== e && !/* @__PURE__ */ z(e), c = o[t];
	if (c !== ct[t]) {
		let t = c.apply(e, a);
		return s ? V(t) : t;
	}
	let l = n;
	if (o !== e) {
		if (s) {
			let t = it(e);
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
function ut(e, t, n, r) {
	let i = nt(e), a = i !== e && !/* @__PURE__ */ z(e), o = n, s = !1;
	if (i !== e) {
		if (a) {
			let t = it(e);
			s = r.length === 0, o = function(r, i, a) {
				return s && (s = !1, r = t(r)), n.call(this, r, t(i), a, e);
			};
		} else n.length > 3 && (o = function(t, r, i) {
			return n.call(this, t, r, i, e);
		});
	}
	let c = i[t](o, ...r);
	return s ? it(e)(c) : c;
}
function dt(e, t, n) {
	let r = /* @__PURE__ */ B(e);
	L(r, "iterate", $e);
	let i = r[t](...n);
	return (i === -1 || i === !1) && /* @__PURE__ */ Vt(n[0]) ? (n[0] = /* @__PURE__ */ B(n[0]), r[t](...n)) : i;
}
function ft(e, t, n = []) {
	Ue(), Pe();
	let r = (/* @__PURE__ */ B(e))[t].apply(e, n);
	return Fe(), We(), r;
}
var pt = /* @__PURE__ */ e("__proto__,__v_isRef,__isVue"), mt = /* @__PURE__ */ new Set(/* @__PURE__ */ Object.getOwnPropertyNames(Symbol).filter((e) => e !== "arguments" && e !== "caller").map((e) => Symbol[e]).filter(_));
function ht(e) {
	_(e) || (e = String(e));
	let t = /* @__PURE__ */ B(this);
	return L(t, "has", e), t.hasOwnProperty(e);
}
var gt = class {
	constructor(e = !1, t = !1) {
		this._isReadonly = e, this._isShallow = t;
	}
	get(e, t, n) {
		if (t === "__v_skip") return e.__v_skip;
		let r = this._isReadonly, i = this._isShallow;
		if (t === "__v_isReactive") return !r;
		if (t === "__v_isReadonly") return r;
		if (t === "__v_isShallow") return i;
		if (t === "__v_raw") return n === (r ? i ? Pt : Nt : i ? Mt : jt).get(e) || Object.getPrototypeOf(e) === Object.getPrototypeOf(n) ? e : void 0;
		let a = d(e);
		if (!r) {
			let e;
			if (a && (e = at[t])) return e;
			if (t === "hasOwnProperty") return ht;
		}
		let o = Reflect.get(e, t, /* @__PURE__ */ H(e) ? e : n);
		if ((_(t) ? mt.has(t) : pt(t)) || (r || L(e, "get", t), i)) return o;
		if (/* @__PURE__ */ H(o)) {
			let e = a && w(t) ? o : o.value;
			return r && v(e) ? /* @__PURE__ */ Rt(e) : e;
		}
		return v(o) ? r ? /* @__PURE__ */ Rt(o) : /* @__PURE__ */ It(o) : o;
	}
}, _t = class extends gt {
	constructor(e = !1) {
		super(!1, e);
	}
	set(e, t, n, r) {
		let i = e[t], a = d(e) && w(t);
		if (!this._isShallow) {
			let e = /* @__PURE__ */ R(i);
			if (!/* @__PURE__ */ z(n) && !/* @__PURE__ */ R(n) && (i = /* @__PURE__ */ B(i), n = /* @__PURE__ */ B(n)), !a && /* @__PURE__ */ H(i) && !/* @__PURE__ */ H(n)) return e || (i.value = n), !0;
		}
		let o = a ? Number(t) < e.length : u(e, t), s = Reflect.set(e, t, n, /* @__PURE__ */ H(e) ? e : r);
		return e === /* @__PURE__ */ B(r) && s && (o ? j(n, i) && et(e, "set", t, n, i) : et(e, "add", t, n)), s;
	}
	deleteProperty(e, t) {
		let n = u(e, t), r = e[t], i = Reflect.deleteProperty(e, t);
		return i && n && et(e, "delete", t, void 0, r), i;
	}
	has(e, t) {
		let n = Reflect.has(e, t);
		return _(t) && mt.has(t) || L(e, "has", t), n;
	}
	ownKeys(e) {
		return L(e, "iterate", d(e) ? "length" : Ze), Reflect.ownKeys(e);
	}
}, vt = class extends gt {
	constructor(e = !1) {
		super(!0, e);
	}
	set(e, t) {
		return !0;
	}
	deleteProperty(e, t) {
		return !0;
	}
}, yt = /* @__PURE__ */ new _t(), bt = /* @__PURE__ */ new vt(), xt = /* @__PURE__ */ new _t(!0), St = (e) => e, Ct = (e) => Reflect.getPrototypeOf(e);
function wt(e, t, n) {
	return function(...r) {
		let i = this.__v_raw, a = /* @__PURE__ */ B(i), o = f(a), c = e === "entries" || e === Symbol.iterator && o, l = e === "keys" && o, u = i[e](...r), d = n ? St : t ? Ut : V;
		return !t && L(a, "iterate", l ? Qe : Ze), s(Object.create(u), { next() {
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
function Tt(e) {
	return function(...t) {
		return e === "delete" ? !1 : e === "clear" ? void 0 : this;
	};
}
function Et(e, t) {
	let n = {
		get(n) {
			let r = this.__v_raw, i = /* @__PURE__ */ B(r), a = /* @__PURE__ */ B(n);
			e || (j(n, a) && L(i, "get", n), L(i, "get", a));
			let { has: o } = Ct(i), s = t ? St : e ? Ut : V;
			if (o.call(i, n)) return s(r.get(n));
			if (o.call(i, a)) return s(r.get(a));
			r !== i && r.get(n);
		},
		get size() {
			let t = this.__v_raw;
			return !e && L(/* @__PURE__ */ B(t), "iterate", Ze), t.size;
		},
		has(t) {
			let n = this.__v_raw, r = /* @__PURE__ */ B(n), i = /* @__PURE__ */ B(t);
			return e || (j(t, i) && L(r, "has", t), L(r, "has", i)), t === i ? n.has(t) : n.has(t) || n.has(i);
		},
		forEach(n, r) {
			let i = this, a = i.__v_raw, o = /* @__PURE__ */ B(a), s = t ? St : e ? Ut : V;
			return !e && L(o, "iterate", Ze), a.forEach((e, t) => n.call(r, s(e), s(t), i));
		}
	};
	return s(n, e ? {
		add: Tt("add"),
		set: Tt("set"),
		delete: Tt("delete"),
		clear: Tt("clear")
	} : {
		add(e) {
			let n = /* @__PURE__ */ B(this), r = Ct(n), i = /* @__PURE__ */ B(e), a = !t && !/* @__PURE__ */ z(e) && !/* @__PURE__ */ R(e) ? i : e;
			return r.has.call(n, a) || j(e, a) && r.has.call(n, e) || j(i, a) && r.has.call(n, i) || (n.add(a), et(n, "add", a, a)), this;
		},
		set(e, n) {
			t || /* @__PURE__ */ z(n) || /* @__PURE__ */ R(n) || (n = /* @__PURE__ */ B(n));
			let r = /* @__PURE__ */ B(this), { has: i, get: a } = Ct(r), o = i.call(r, e);
			o ||= (e = /* @__PURE__ */ B(e), i.call(r, e));
			let s = a.call(r, e);
			return r.set(e, n), o ? j(n, s) && et(r, "set", e, n, s) : et(r, "add", e, n), this;
		},
		delete(e) {
			let t = /* @__PURE__ */ B(this), { has: n, get: r } = Ct(t), i = n.call(t, e);
			i ||= (e = /* @__PURE__ */ B(e), n.call(t, e));
			let a = r ? r.call(t, e) : void 0, o = t.delete(e);
			return i && et(t, "delete", e, void 0, a), o;
		},
		clear() {
			let e = /* @__PURE__ */ B(this), t = e.size !== 0, n = e.clear();
			return t && et(e, "clear", void 0, void 0, void 0), n;
		}
	}), [
		"keys",
		"values",
		"entries",
		Symbol.iterator
	].forEach((r) => {
		n[r] = wt(r, e, t);
	}), n;
}
function Dt(e, t) {
	let n = Et(e, t);
	return (r, i, a) => i === "__v_isReactive" ? !e : i === "__v_isReadonly" ? e : i === "__v_isShallow" ? t : i === "__v_raw" ? r : Reflect.get(u(n, i) && i in r ? n : r, i, a);
}
var Ot = { get: /* @__PURE__ */ Dt(!1, !1) }, kt = { get: /* @__PURE__ */ Dt(!1, !0) }, At = { get: /* @__PURE__ */ Dt(!0, !1) }, jt = /* @__PURE__ */ new WeakMap(), Mt = /* @__PURE__ */ new WeakMap(), Nt = /* @__PURE__ */ new WeakMap(), Pt = /* @__PURE__ */ new WeakMap();
function Ft(e) {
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
function It(e) {
	return /* @__PURE__ */ R(e) ? e : zt(e, !1, yt, Ot, jt);
}
// @__NO_SIDE_EFFECTS__
function Lt(e) {
	return zt(e, !1, xt, kt, Mt);
}
// @__NO_SIDE_EFFECTS__
function Rt(e) {
	return zt(e, !0, bt, At, Nt);
}
function zt(e, t, n, r, i) {
	if (!v(e) || e.__v_raw && !(t && e.__v_isReactive) || e.__v_skip || !Object.isExtensible(e)) return e;
	let a = i.get(e);
	if (a) return a;
	let o = Ft(S(e));
	if (o === 0) return e;
	let s = new Proxy(e, o === 2 ? r : n);
	return i.set(e, s), s;
}
// @__NO_SIDE_EFFECTS__
function Bt(e) {
	return /* @__PURE__ */ R(e) ? /* @__PURE__ */ Bt(e.__v_raw) : !!(e && e.__v_isReactive);
}
// @__NO_SIDE_EFFECTS__
function R(e) {
	return !!(e && e.__v_isReadonly);
}
// @__NO_SIDE_EFFECTS__
function z(e) {
	return !!(e && e.__v_isShallow);
}
// @__NO_SIDE_EFFECTS__
function Vt(e) {
	return e ? !!e.__v_raw : !1;
}
// @__NO_SIDE_EFFECTS__
function B(e) {
	let t = e && e.__v_raw;
	return t ? /* @__PURE__ */ B(t) : e;
}
function Ht(e) {
	return !u(e, "__v_skip") && Object.isExtensible(e) && re(e, "__v_skip", !0), e;
}
var V = (e) => v(e) ? /* @__PURE__ */ It(e) : e, Ut = (e) => v(e) ? /* @__PURE__ */ Rt(e) : e;
// @__NO_SIDE_EFFECTS__
function H(e) {
	return e ? e.__v_isRef === !0 : !1;
}
// @__NO_SIDE_EFFECTS__
function U(e) {
	return Wt(e, !1);
}
function Wt(e, t) {
	return /* @__PURE__ */ H(e) ? e : new Gt(e, t);
}
var Gt = class {
	constructor(e, t) {
		this.dep = new Je(), this.__v_isRef = !0, this.__v_isShallow = !1, this._rawValue = t ? e : /* @__PURE__ */ B(e), this._value = t ? e : V(e), this.__v_isShallow = t;
	}
	get value() {
		return this.dep.track(), this._value;
	}
	set value(e) {
		let t = this._rawValue, n = this.__v_isShallow || /* @__PURE__ */ z(e) || /* @__PURE__ */ R(e);
		e = n ? e : /* @__PURE__ */ B(e), j(e, t) && (this._rawValue = e, this._value = n ? e : V(e), this.dep.trigger());
	}
};
function Kt(e) {
	return /* @__PURE__ */ H(e) ? e.value : e;
}
var qt = {
	get: (e, t, n) => t === "__v_raw" ? e : Kt(Reflect.get(e, t, n)),
	set: (e, t, n, r) => {
		let i = e[t];
		return /* @__PURE__ */ H(i) && !/* @__PURE__ */ H(n) ? (i.value = n, !0) : Reflect.set(e, t, n, r);
	}
};
function Jt(e) {
	return /* @__PURE__ */ Bt(e) ? e : new Proxy(e, qt);
}
var Yt = class {
	constructor(e, t, n) {
		this.fn = e, this.setter = t, this._value = void 0, this.dep = new Je(this), this.__v_isRef = !0, this.deps = void 0, this.depsTail = void 0, this.flags = 16, this.globalVersion = Ke - 1, this.next = void 0, this.effect = this, this.__v_isReadonly = !t, this.isSSR = n;
	}
	notify() {
		if (this.flags |= 16, !(this.flags & 8) && F !== this) return Ne(this, !0), !0;
	}
	get value() {
		let e = this.dep.track();
		return ze(this), e && (e.version = this.dep.version), this._value;
	}
	set value(e) {
		this.setter && this.setter(e);
	}
};
// @__NO_SIDE_EFFECTS__
function Xt(e, t, n = !1) {
	let r, i;
	return h(e) ? r = e : (r = e.get, i = e.set), new Yt(r, i, n);
}
var Zt = {}, Qt = /* @__PURE__ */ new WeakMap(), $t = void 0;
function en(e, t = !1, n = $t) {
	if (n) {
		let t = Qt.get(n);
		t || Qt.set(n, t = []), t.push(e);
	}
}
function tn(e, n, i = t) {
	let { immediate: a, deep: o, once: s, scheduler: l, augmentJob: u, call: f, onStop: p } = i, m = (e) => o ? e : /* @__PURE__ */ z(e) || o === !1 || o === 0 ? nn(e, 1) : nn(e), g, _, v, y, b = !1, x = !1;
	if (/* @__PURE__ */ H(e) ? (_ = () => e.value, b = /* @__PURE__ */ z(e)) : /* @__PURE__ */ Bt(e) ? (_ = () => m(e), b = !0) : d(e) ? (x = !0, b = e.some((e) => /* @__PURE__ */ Bt(e) || /* @__PURE__ */ z(e)), _ = () => e.map((e) => {
		if (/* @__PURE__ */ H(e)) return e.value;
		if (/* @__PURE__ */ Bt(e)) return m(e);
		if (h(e)) return f ? f(e, 2) : e();
	})) : _ = h(e) ? n ? f ? () => f(e, 2) : e : () => {
		if (v) {
			Ue();
			try {
				v();
			} finally {
				We();
			}
		}
		let t = $t;
		$t = g;
		try {
			return f ? f(e, 3, [y]) : e(y);
		} finally {
			$t = t;
		}
	} : r, n && o) {
		let e = _, t = o === !0 ? 1e400 : o;
		_ = () => nn(e(), x ? t + 1 : t);
	}
	let S = Ee(), C = () => {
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
	let T = x ? Array(e.length).fill(Zt) : Zt, E = (e) => {
		if (!w && g.flags & 1 && (g.dirty || e)) {
			if (n) {
				let t = g.run();
				if (e || o || b || (x ? t.some((e, t) => j(e, T[t])) : j(t, T))) {
					let e = $t;
					Ue();
					try {
						v && v(), $t = g;
						let e = [
							t,
							T === Zt ? void 0 : x && T[0] === Zt ? [] : T,
							y
						];
						T = t, f ? f(n, 3, e) : n(...e);
					} finally {
						$t = e, We();
					}
				}
			} else g.run();
		}
	};
	return u && u(E), g = new ke(_), g.scheduler = l ? () => l(E, !1) : E, y = (e) => en(e, !1, g), v = g.onStop = () => {
		let e = Qt.get(g);
		if (e) {
			if (f) f(e, 4);
			else for (let t of e) t();
			Qt.delete(g);
		}
	}, p && (g.onStop = () => {
		v(), p();
	}), n ? a ? E(!0) : T = g.run() : l ? l(E.bind(null, !0), !0) : g.run(), C.pause = g.pause.bind(g), C.resume = g.resume.bind(g), C.stop = C, C;
}
function nn(e, t = 1e400, n) {
	if (t <= 0 || !v(e) || e.__v_skip || (n ||= /* @__PURE__ */ new Map(), (n.get(e) || 0) >= t)) return e;
	if (n.set(e, t), t--, /* @__PURE__ */ H(e)) nn(e.value, t, n);
	else if (d(e)) {
		if (/* @__PURE__ */ Bt(e) && !/* @__PURE__ */ R(e) && !/* @__PURE__ */ z(e)) {
			let r = /* @__PURE__ */ B(e);
			L(r, "iterate", $e);
			for (let e = 0; e < r.length; e++) {
				let i = r[e];
				nn(/* @__PURE__ */ H(i) ? i : V(i), t, n);
			}
		} else for (let r = 0; r < e.length; r++) nn(e[r], t, n);
	} else if (p(e) || f(e)) e.forEach((e) => {
		nn(e, t, n);
	});
	else if (C(e)) {
		for (let r in e) nn(e[r], t, n);
		let r = /* @__PURE__ */ B(e);
		for (let i of Object.getOwnPropertySymbols(r)) Object.prototype.propertyIsEnumerable.call(r, i) && nn(e[i], t, n);
	}
	return e;
}
// node_modules/.pnpm/@vue+runtime-core@3.5.47/node_modules/@vue/runtime-core/dist/runtime-core.esm-bundler.js
function rn(e, t, n, r) {
	try {
		return r ? e(...r) : e();
	} catch (e) {
		an(e, t, n);
	}
}
function W(e, t, n, r) {
	if (h(e)) {
		let i = rn(e, t, n, r);
		return i && y(i) && i.catch((e) => {
			an(e, t, n, void 0, !0);
		}), i;
	}
	if (d(e)) {
		let i = [];
		for (let a = 0; a < e.length; a++) i.push(W(e[a], t, n, r));
		return i;
	}
}
function an(e, n, r, i = !0, a = !1) {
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
			Ue(), rn(s, null, 10, [
				e,
				i,
				o
			]), We();
			return;
		}
	}
	on(e, r, o, i, c);
}
function on(e, t, n, r = !0, i = !1) {
	if (i) throw e;
	console.error(e);
}
var G = [], sn = -1, cn = [], ln = null, un = 0, dn = /* @__PURE__ */ Promise.resolve(), fn = null;
function pn(e) {
	let t = fn || dn;
	return e ? t.then(this ? e.bind(this) : e) : t;
}
function mn(e) {
	let t = sn + 1, n = G.length;
	for (; t < n;) {
		let r = t + n >>> 1, i = G[r], a = Sn(i);
		a < e || a === e && i.flags & 2 ? t = r + 1 : n = r;
	}
	return t;
}
function hn(e) {
	if (!(e.flags & 1)) {
		let t = Sn(e), n = G[G.length - 1];
		!n || !(e.flags & 2) && t >= Sn(n) ? G.push(e) : G.splice(mn(t), 0, e), e.flags |= 1, gn();
	}
}
function gn() {
	fn ||= dn.then(Cn);
}
function _n(e) {
	if (!d(e)) ln && e.id === -1 ? ln.splice(un + 1, 0, e) : e.flags & 1 || (cn.push(e), e.flags |= 1);
	else for (let t = 0; t < e.length; t++) cn.push(e[t]);
	gn();
}
function vn(e, t, n, r = sn + 1) {
	for (; r < G.length; r++) {
		let n = G[r];
		if (n && n.flags & 2) {
			if (e && n.id !== e.uid || t !== void 0 && !(n.id >= t)) continue;
			G.splice(r, 1), r = e ? r - 1 : sn, n.flags & 4 && (n.flags &= -2), n(), n.flags & 4 || (n.flags &= -2);
		}
	}
}
function yn(e, t, n = 0) {
	if (cn.length) {
		let e = cn, r = 0;
		if (t) {
			e = [];
			for (let i = 0; i < cn.length; i++) {
				let a = cn[i];
				(a.i === void 0 ? t.has(a) : !a.i || a.i.uid < n) ? cn[r++] = a : e.push(a);
			}
		}
		let i = [...new Set(e)].sort((e, t) => Sn(e) - Sn(t));
		if (cn.length = r, ln) {
			for (let e = 0; e < i.length; e++) ln.push(i[e]);
			return;
		}
		for (ln = i, un = 0; un < ln.length; un++) {
			let e = ln[un];
			e.flags & 4 && (e.flags &= -2), e.flags & 8 || e(), e.flags &= -2;
		}
		ln = null, un = 0;
	}
}
var bn = !1;
function xn(e, t) {
	if (bn) {
		e();
		return;
	}
	let n = t === void 0 ? void 0 : new Set(cn);
	e(), bn = !0;
	try {
		vn(void 0, t), yn(void 0, n, t);
	} finally {
		bn = !1;
	}
}
var Sn = (e) => e.id == null ? e.flags & 2 ? -1 : 1e400 : e.id;
function Cn(e) {
	try {
		for (sn = 0; sn < G.length; sn++) {
			let e = G[sn];
			e && !(e.flags & 8) && (e.flags & 4 && (e.flags &= -2), rn(e, e.i, e.i ? 15 : 14), e.flags & 4 || (e.flags &= -2));
		}
	} finally {
		for (; sn < G.length; sn++) {
			let e = G[sn];
			e && (e.flags &= -2);
		}
		sn = -1, G.length = 0, yn(e), fn = null, (G.length || cn.length) && Cn(e);
	}
}
var wn = null, Tn = null;
function En(e) {
	let t = wn;
	return wn = e, Tn = e && e.type.__scopeId || null, t;
}
function Dn(e, t = wn, n) {
	if (!t || e._n) return e;
	let r = (...n) => {
		r._d && Ki(-1);
		let i = En(t), a = Ui.length, o;
		try {
			o = e(...n);
		} finally {
			for (let e = Ui.length; e > a; e--) Wi();
			En(i), r._d && Ki(1);
		}
		return o;
	};
	return r._n = !0, r._c = !0, r._d = !0, r;
}
function On(e, t, n, r) {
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
		u && (Ue(), W(u, n, 8, [
			e.el,
			l,
			i,
			t
		]), We());
	}
}
function kn(e, t) {
	if ($) {
		let n = $.provides, r = $.parent && $.parent.provides;
		r === n && (n = $.provides = Object.create(r)), n[e] = t;
	}
}
function An(e, t, n = !1) {
	let r = ha();
	if (r || Yr) {
		let i = Yr ? Yr._context.provides : r ? r.parent == null || r.ce ? r.vnode.appContext && r.vnode.appContext.provides : r.parent.provides : void 0;
		if (i && e in i) return i[e];
		if (arguments.length > 1) return n && h(t) ? t.call(r && r.proxy) : t;
	}
}
var jn = /* @__PURE__ */ Symbol.for("v-scx"), Mn = () => An(jn);
function Nn(e, t, n) {
	return Pn(e, t, n);
}
function Pn(e, n, i = t) {
	let { immediate: a, deep: o, flush: c, once: l } = i, u = s({}, i), d = n && a || !n && c !== "post", f;
	if (xa) {
		if (c === "sync") {
			let e = Mn();
			f = e.__watcherHandles ||= [];
		} else if (!d) {
			let e = () => {};
			return e.stop = r, e.resume = r, e.pause = r, e;
		}
	}
	let p = $, m;
	if (p && Ee() !== p.scope) {
		if (p.scope.active) {
			let e = p.scope.run(() => new Te());
			e.run(() => De(() => Promise.resolve().then(() => {
				p = null, m && (m.i = null);
			}))), u.onStop = () => e.stop();
		} else p = null;
	}
	u.call = (e, t, n) => W(e, p, t, n);
	let h = !1;
	c === "post" ? u.scheduler = (e) => {
		e.i = p, q(e, p && p.suspense);
	} : c !== "sync" && (h = !0, u.scheduler = (e, t) => {
		t ? e() : hn(e);
	}), u.augmentJob = (e) => {
		m = e, n && (e.flags |= 4), h && (e.flags |= 2, p && (e.id = p.uid, e.i = p));
	};
	let g = tn(e, n, u);
	return xa && (f ? f.push(g) : d && g()), g;
}
function Fn(e, t, n) {
	let r = this.proxy, i = g(e) ? e.includes(".") ? In(r, e) : () => r[e] : e.bind(r, r), a;
	h(t) ? a = t : (a = t.handler, n = t);
	let o = va(this), s = Pn(i, a.bind(r), n);
	return o(), s;
}
function In(e, t) {
	let n = t.split(".");
	return () => {
		let t = e;
		for (let e = 0; e < n.length && t; e++) t = t[n[e]];
		return t;
	};
}
var Ln = /* @__PURE__ */ new WeakMap(), Rn = /* @__PURE__ */ Symbol("_vte"), zn = (e) => e.__isTeleport, Bn = (e) => e && (e.disabled || e.disabled === ""), Vn = (e) => e && (e.defer || e.defer === ""), Hn = (e) => typeof SVGElement < "u" && e instanceof SVGElement, Un = (e) => typeof MathMLElement == "function" && e instanceof MathMLElement, Wn = (e, t) => {
	let n = e && e.to;
	return g(n) ? t ? t(n) : null : n;
};
function Gn(e, t, n, { o: { insert: r }, m: i }, a = 2) {
	a === 0 && (e.targetStart && r(e.targetStart, t, n), r(e.targetAnchor, t, n), n = e.targetAnchor);
	let { el: o, anchor: s, shapeFlag: c, children: l, props: u } = e, d = a === 2;
	if (d && r(o, t, n), !Ln.has(e) && (!d || Bn(u)) && c & 16) for (let e = 0; e < l.length; e++) i(l[e], t, n, 2);
	d && r(s, t, n);
}
function Kn(e, t, n, r, i, a, { o: { nextSibling: o, parentNode: s, querySelector: c, insert: l, createText: u } }, d) {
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
	let m = t.target = Wn(t.props, c), h = Bn(t.props);
	if (m) {
		let c = m._lpa || m.firstChild;
		if (t.shapeFlag & 16) {
			if (h) f(m, c), p(e, t), t.targetAnchor || Yn(m, t, u, l, s(e) === m ? e : null);
			else {
				t.anchor = o(e), f(m, c);
				let s = !!t.targetAnchor;
				s || Yn(m, t, u, l), d(s ? c && o(c) : null, t, m, n, r, i, a, t.targetAnchor);
			}
		}
		Jn(t, h);
	} else h && t.shapeFlag & 16 && (p(e, t), t.targetStart = e, t.targetAnchor = o(e));
	return t.anchor && o(t.anchor);
}
var qn = {
	name: "Teleport",
	__isTeleport: !0,
	process(e, t, n, r, i, a, o, s, c, l) {
		let { mc: u, pc: d, pbc: f, o: { insert: p, querySelector: m, createText: h, createComment: g, parentNode: _ } } = l, v = Bn(t.props), { dynamicChildren: y } = t, b = (e, t, n) => {
			e.shapeFlag & 16 && u(e.children, t, n, i, a, o, s, c);
		}, x = (e = t) => {
			let n = Bn(e.props), r = e.target = Wn(e.props, m), a = Yn(r, e, h, p);
			r && (o !== "svg" && Hn(r) ? o = "svg" : o !== "mathml" && Un(r) && (o = "mathml"), i && i.isCE && (i.ce._teleportTargets || (i.ce._teleportTargets = /* @__PURE__ */ new Set())).add(r), n || (b(e, r, a), Jn(e, !1)));
		}, S = (e) => {
			let t = () => {
				if (Ln.get(e) === t) {
					if (Ln.delete(e), Bn(e.props)) {
						let t = _(e.el) || n;
						b(e, t, e.anchor), Jn(e, !0);
					}
					x(e);
				}
			};
			Ln.set(e, t), q(t, a);
		};
		if (e == null) {
			let e = t.el = h(""), i = t.anchor = h("");
			if (p(e, n, r), p(i, n, r), Vn(t.props) || a && a.pendingBranch) {
				S(t);
				return;
			}
			v && (b(t, n, i), Jn(t, !0)), x();
		} else {
			t.el = e.el;
			let r = t.anchor = e.anchor, u = Ln.get(e);
			if (u) {
				u.flags |= 8, Ln.delete(e), S(t);
				return;
			}
			t.targetStart = e.targetStart;
			let p = t.target = e.target, h = t.targetAnchor = e.targetAnchor, g = Bn(e.props), _ = g ? n : p, b = g ? r : h;
			if (o === "svg" || Hn(p) ? o = "svg" : (o === "mathml" || Un(p)) && (o = "mathml"), y ? (f(e.dynamicChildren, y, _, i, a, o, s), Mi(e, t, !0)) : c || d(e, t, _, b, i, a, o, s, !1), v) g ? t.props && e.props && t.props.to !== e.props.to && (t.props.to = e.props.to) : Gn(t, n, r, l, 1);
			else if ((t.props && t.props.to) !== (e.props && e.props.to)) {
				let e = Wn(t.props, m);
				e && (t.target = e, Gn(t, e, null, l, 0));
			} else g && Gn(t, p, h, l, 1);
			Jn(t, v);
		}
	},
	remove(e, t, n, { um: r, o: { remove: i } }, a) {
		let { shapeFlag: o, children: s, anchor: c, targetStart: l, targetAnchor: u, target: d, props: f } = e, p = Bn(f), m = a || !p, h = Ln.get(e);
		if (h && (h.flags |= 8, Ln.delete(e)), d && (i(l), i(u)), a && i(c), !h && (p || d) && o & 16) for (let e = 0; e < s.length; e++) {
			let i = s[e];
			r(i, t, n, m, !!i.dynamicChildren);
		}
	},
	move: Gn,
	hydrate: Kn
};
function Jn(e, t) {
	let n = e.ctx;
	n && n.ut && (t ? n.ut(e.el, e.anchor) : n.ut(e.targetStart, e.targetAnchor));
}
function Yn(e, t, n, r, i = null) {
	let a = t.targetStart = n(""), o = t.targetAnchor = n("");
	return a[Rn] = o, e && (r(a, e, i), r(o, e, i)), o;
}
var Xn = /* @__PURE__ */ Symbol("_leaveCb");
function Zn(e) {
	let t = e[0];
	if (e.length > 1) {
		for (let n of e) if (n.type !== Vi) {
			t = n;
			break;
		}
	}
	return t;
}
function Qn(e) {
	if (!cr(e)) return zn(e.type) && e.children ? Zn(e.children) : e;
	if (e.component) return e.component.subTree;
	let { shapeFlag: t, children: n } = e;
	if (n) {
		if (t & 16) return n[0];
		if (t & 32 && h(n.default)) return n.default();
	}
}
function $n(e, t) {
	if (e.shapeFlag & 6 && e.component) {
		e.transition = t;
		let n = e.component.subTree;
		$n(zn(n.type) && Qn(n) || n, t);
	} else if (e.shapeFlag & 128) {
		let n = e.suspense;
		if (n) {
			let e = n.isHydrating ? n.pendingBranch : n.activeBranch;
			e && $n(e, t.clone(e));
		} else e.ssContent.transition = t.clone(e.ssContent), e.ssFallback.transition = t.clone(e.ssFallback);
	} else if (e.transition = t, e.type === J && d(e.children)) {
		let n = ni(e.children, !1);
		n && $n(n, t);
	}
}
function er(e) {
	if (e.component) return er(e.component.subTree);
	if (e.type === J) {
		let t = d(e.children) && ni(e.children, !1);
		return t ? er(t) : void 0;
	}
	if (e.type !== Vi) return e;
}
// @__NO_SIDE_EFFECTS__
function tr(e, t) {
	return h(e) ? /* @__PURE__ */ s({ name: e.name }, t, { setup: e }) : e;
}
function nr(e) {
	e.ids = [
		e.ids[0] + e.ids[2]++ + "-",
		0,
		0
	];
}
function rr(e, t) {
	let n;
	return !!((n = Object.getOwnPropertyDescriptor(e, t)) && !n.configurable);
}
var ir = /* @__PURE__ */ new WeakMap();
function ar(e, n, r, a, o = !1) {
	if (d(e)) {
		e.forEach((e, t) => ar(e, n && (d(n) ? n[t] : n), r, a, o));
		return;
	}
	if (sr(a) && !o) {
		a.shapeFlag & 512 && a.type.__asyncResolved && a.component.subTree.component && ar(e, n, r, a.component.subTree);
		return;
	}
	let s = a.shapeFlag & 4 ? ka(a.component) : a.el, l = o ? null : s, { i: f, r: p } = e, m = n && n.r, _ = f.refs === t ? f.refs = {} : f.refs, v = f.setupState, y = /* @__PURE__ */ B(v), b = v === t ? i : (e) => !rr(_, e) && u(y, e), x = (e, t) => !(t && rr(_, t));
	if (m != null && m !== p) {
		if (or(n), g(m)) _[m] = null, b(m) && (v[m] = null);
		else if (/* @__PURE__ */ H(m)) {
			let e = n;
			x(m, e.k) && (m.value = null), e.k && (_[e.k] = null);
		}
	}
	if (h(p)) rn(p, f, 12, [l, _]);
	else {
		let t = g(p), n = /* @__PURE__ */ H(p);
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
					i(), ir.delete(e);
				};
				t.id = -1, ir.set(e, t), q(t, r);
			} else or(e), i();
		}
	}
}
function or(e) {
	let t = ir.get(e);
	t && (t.flags |= 8, ir.delete(e));
}
oe().requestIdleCallback, oe().cancelIdleCallback;
var sr = (e) => !!e.type.__asyncLoader, cr = (e) => e.type.__isKeepAlive;
function lr(e, t) {
	dr(e, "a", t);
}
function ur(e, t) {
	dr(e, "da", t);
}
function dr(e, t, n = $) {
	let r = e.__wdc ||= () => {
		let t = n;
		for (; t;) {
			if (t.isDeactivated) return;
			t = t.parent;
		}
		return e();
	};
	if (pr(t, r, n), n) {
		let e = n.parent;
		for (; e && e.parent;) cr(e.parent.vnode) && fr(r, t, n, e), e = e.parent;
	}
}
function fr(e, t, n, r) {
	let i = pr(t, e, r, !0), a = pr("um", () => c(r[t], i), n);
	a.flags = 16;
}
function pr(e, t, n = $, r = !1) {
	if (n) {
		let i = n[e] || (n[e] = []), a = t.__weh ||= (...r) => {
			Ue();
			let i = va(n), a = W(t, n, e, r);
			return i(), We(), a;
		};
		return r ? i.unshift(a) : i.push(a), a;
	}
}
var mr = (e) => (t, n = $) => {
	xa && e !== "sp" || pr(e, (...e) => t(...e), n);
}, hr = mr("bm"), gr = mr("m"), _r = mr("bu"), vr = mr("u"), yr = mr("bum"), br = mr("um"), xr = mr("sp"), Sr = mr("rtg"), Cr = mr("rtc");
function wr(e, t = $) {
	pr("ec", e, t);
}
var Tr = /* @__PURE__ */ Symbol.for("v-ndc");
function Er(e, t, n, r) {
	let i, a = n && n[r], o = d(e);
	if (o || g(e)) {
		let n = o && /* @__PURE__ */ Bt(e), r = !1, s = !1;
		n && (r = !/* @__PURE__ */ z(e), s = /* @__PURE__ */ R(e), e = nt(e)), i = Array(e.length);
		for (let n = 0, o = e.length; n < o; n++) i[n] = t(r ? s ? Ut(V(e[n])) : V(e[n]) : e[n], n, void 0, a && a[n]);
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
var Dr = (e) => e ? ba(e) ? ka(e) : Dr(e.parent) : null, Or = /* @__PURE__ */ s(/* @__PURE__ */ Object.create(null), {
	$: (e) => e,
	$el: (e) => e.vnode.el,
	$data: (e) => e.data,
	$props: (e) => e.props,
	$attrs: (e) => e.attrs,
	$slots: (e) => e.slots,
	$refs: (e) => e.refs,
	$parent: (e) => Dr(e.parent),
	$root: (e) => Dr(e.root),
	$host: (e) => e.ce,
	$emit: (e) => e.emit,
	$options: (e) => Lr(e),
	$forceUpdate: (e) => e.f ||= () => {
		hn(e.update);
	},
	$nextTick: (e) => e.n ||= pn.bind(e.proxy),
	$watch: (e) => Fn.bind(e)
}), kr = (e, n) => e !== t && !e.__isScriptSetup && u(e, n), Ar = {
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
			else if (kr(i, n)) return s[n] = 1, i[n];
			else if (a !== t && u(a, n)) return s[n] = 2, a[n];
			else if (u(o, n)) return s[n] = 3, o[n];
			else if (r !== t && u(r, n)) return s[n] = 4, r[n];
			else Mr && (s[n] = 0);
		}
		let d = Or[n], f, p;
		if (d) return n === "$attrs" && L(e.attrs, "get", ""), d(e);
		if ((f = c.__cssModules) && (f = f[n])) return f;
		if (r !== t && u(r, n)) return s[n] = 4, r[n];
		if (p = l.config.globalProperties, u(p, n)) return p[n];
	},
	set({ _: e }, n, r) {
		let { data: i, setupState: a, ctx: o } = e;
		return kr(a, n) ? (a[n] = r, !0) : i !== t && u(i, n) ? (i[n] = r, !0) : u(e.props, n) || n[0] === "$" && n.slice(1) in e ? !1 : (o[n] = r, !0);
	},
	has({ _: { data: e, setupState: n, accessCache: r, ctx: i, appContext: a, props: o, type: s } }, c) {
		let l;
		return !!(r[c] || e !== t && c[0] !== "$" && u(e, c) || kr(n, c) || u(o, c) || u(i, c) || u(Or, c) || u(a.config.globalProperties, c) || (l = s.__cssModules) && l[c]);
	},
	defineProperty(e, t, n) {
		return n.get == null ? u(n, "value") && this.set(e, t, n.value, null) : e._.accessCache[t] = 0, Reflect.defineProperty(e, t, n);
	}
};
function jr(e) {
	return d(e) ? e.reduce((e, t) => (e[t] = null, e), {}) : e;
}
var Mr = !0;
function Nr(e) {
	let t = Lr(e), n = e.proxy, i = e.ctx;
	Mr = !1, t.beforeCreate && Fr(t.beforeCreate, e, "bc");
	let { data: a, computed: o, methods: s, watch: c, provide: l, inject: u, created: f, beforeMount: p, mounted: m, beforeUpdate: g, updated: _, activated: y, deactivated: b, beforeDestroy: x, beforeUnmount: S, destroyed: C, unmounted: w, render: T, renderTracked: E, renderTriggered: D, errorCaptured: O, serverPrefetch: k, expose: ee, inheritAttrs: A, components: te, directives: ne, filters: j } = t;
	if (u && Pr(u, i, null), s) for (let e in s) {
		let t = s[e];
		h(t) && (i[e] = t.bind(n));
	}
	if (a) {
		let t = a.call(n, n);
		v(t) && (e.data = /* @__PURE__ */ It(t));
	}
	if (Mr = !0, o) for (let e in o) {
		let t = o[e], a = ja({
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
	if (c) for (let e in c) Ir(c[e], i, n, e);
	if (l) {
		let e = h(l) ? l.call(n) : l;
		Reflect.ownKeys(e).forEach((t) => {
			kn(t, e[t]);
		});
	}
	f && Fr(f, e, "c");
	function M(e, t) {
		d(t) ? t.forEach((t) => e(t.bind(n))) : t && e(t.bind(n));
	}
	if (M(hr, p), M(gr, m), M(_r, g), M(vr, _), M(lr, y), M(ur, b), M(wr, O), M(Cr, E), M(Sr, D), M(yr, S), M(br, w), M(xr, k), d(ee)) {
		if (ee.length) {
			let t = e.exposed ||= {};
			ee.forEach((e) => {
				Object.defineProperty(t, e, {
					get: () => n[e],
					set: (t) => n[e] = t,
					enumerable: !0
				});
			});
		} else e.exposed ||= {};
	}
	T && e.render === r && (e.render = T), A != null && (e.inheritAttrs = A), te && (e.components = te), ne && (e.directives = ne), k && nr(e);
}
function Pr(e, t, n = r) {
	d(e) && (e = Hr(e));
	for (let n in e) {
		let r = e[n], i;
		i = v(r) ? "default" in r ? An(r.from || n, r.default, !0) : An(r.from || n) : An(r), /* @__PURE__ */ H(i) ? Object.defineProperty(t, n, {
			enumerable: !0,
			configurable: !0,
			get: () => i.value,
			set: (e) => i.value = e
		}) : t[n] = i;
	}
}
function Fr(e, t, n) {
	W(d(e) ? e.map((e) => e.bind(t.proxy)) : e.bind(t.proxy), t, n);
}
function Ir(e, t, n, r) {
	let i = r.includes(".") ? In(n, r) : () => n[r];
	if (g(e)) {
		let n = t[e];
		h(n) && Nn(i, n);
	} else if (h(e)) Nn(i, e.bind(n));
	else if (v(e)) {
		if (d(e)) e.forEach((e) => Ir(e, t, n, r));
		else {
			let r = h(e.handler) ? e.handler.bind(n) : t[e.handler];
			h(r) && Nn(i, r, e);
		}
	}
}
function Lr(e) {
	let t = e.type, { mixins: n, extends: r } = t, { mixins: i, optionsCache: a, config: { optionMergeStrategies: o } } = e.appContext, s = a.get(t), c;
	return s ? c = s : !i.length && !n && !r ? c = t : (c = {}, i.length && i.forEach((e) => Rr(c, e, o, !0)), Rr(c, t, o)), v(t) && a.set(t, c), c;
}
function Rr(e, t, n, r = !1) {
	let { mixins: i, extends: a } = t;
	a && Rr(e, a, n, !0), i && i.forEach((t) => Rr(e, t, n, !0));
	for (let i in t) if (!(r && i === "expose")) {
		let r = zr[i] || n && n[i];
		e[i] = r ? r(e[i], t[i]) : t[i];
	}
	return e;
}
var zr = {
	data: Br,
	props: Wr,
	emits: Wr,
	methods: Ur,
	computed: Ur,
	beforeCreate: K,
	created: K,
	beforeMount: K,
	mounted: K,
	beforeUpdate: K,
	updated: K,
	beforeDestroy: K,
	beforeUnmount: K,
	destroyed: K,
	unmounted: K,
	activated: K,
	deactivated: K,
	errorCaptured: K,
	serverPrefetch: K,
	components: Ur,
	directives: Ur,
	watch: Gr,
	provide: Br,
	inject: Vr
};
function Br(e, t) {
	return t ? e ? function() {
		return s(h(e) ? e.call(this, this) : e, h(t) ? t.call(this, this) : t);
	} : t : e;
}
function Vr(e, t) {
	return Ur(Hr(e), Hr(t));
}
function Hr(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) t[e[n]] = e[n];
		return t;
	}
	return e;
}
function K(e, t) {
	return e ? [...new Set([].concat(e, t))] : t;
}
function Ur(e, t) {
	return e ? s(/* @__PURE__ */ Object.create(null), e, t) : t;
}
function Wr(e, t) {
	return e ? d(e) && d(t) ? [.../* @__PURE__ */ new Set([...e, ...t])] : s(/* @__PURE__ */ Object.create(null), jr(e), jr(t ?? {})) : t;
}
function Gr(e, t) {
	if (!e) return t;
	if (!t) return e;
	let n = s(/* @__PURE__ */ Object.create(null), e);
	for (let r in t) n[r] = K(e[r], t[r]);
	return n;
}
function Kr() {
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
var qr = 0;
function Jr(e, t) {
	return function(n, r = null) {
		h(n) || (n = s({}, n)), r != null && !v(r) && (r = null);
		let i = Kr(), a = /* @__PURE__ */ new WeakSet(), o = [], c = !1, l = i.app = {
			_uid: qr++,
			_component: n,
			_props: r,
			_container: null,
			_context: i,
			_instance: null,
			version: Ma,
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
					let u = l._ceVNode || $i(n, r);
					return u.appContext = i, s === !0 ? s = "svg" : s === !1 && (s = void 0), o && t ? t(u, a) : e(u, a, s), c = !0, l._container = a, a.__vue_app__ = l, ka(u.component);
				}
			},
			onUnmount(e) {
				o.push(e);
			},
			unmount() {
				c && (W(o, l._instance, 16), e(null, l._container), delete l._container.__vue_app__);
			},
			provide(e, t) {
				return i.provides[e] = t, l;
			},
			runWithContext(e) {
				let t = Yr;
				Yr = l;
				try {
					return e();
				} finally {
					Yr = t;
				}
			}
		};
		return l;
	};
}
var Yr = null, Xr = (e, t) => t === "modelValue" || t === "model-value" ? e.modelModifiers : e[`${t}Modifiers`] || e[`${k(t)}Modifiers`] || e[`${A(t)}Modifiers`];
function Zr(e, n, ...r) {
	if (e.isUnmounted) return;
	let i = e.vnode.props || t, a = r, o = n.startsWith("update:"), s = o && Xr(i, n.slice(7));
	s && (s.trim && (a = r.map((e) => g(e) ? e.trim() : e)), s.number && (a = a.map(ie)));
	let c, l = i[c = ne(n)] || i[c = ne(k(n))];
	!l && o && (l = i[c = ne(A(n))]), l && W(l, e, 6, a);
	let u = i[c + "Once"];
	if (u) {
		if (!e.emitted) e.emitted = {};
		else if (e.emitted[c]) return;
		e.emitted[c] = !0, W(u, e, 6, a);
	}
}
var Qr = /* @__PURE__ */ new WeakMap();
function $r(e, t, n = !1) {
	let r = n ? Qr : t.emitsCache, i = r.get(e);
	if (i !== void 0) return i;
	let a = e.emits, o = {}, c = !1;
	if (!h(e)) {
		let r = (e) => {
			let n = $r(e, t, !0);
			n && (c = !0, s(o, n));
		};
		!n && t.mixins.length && t.mixins.forEach(r), e.extends && r(e.extends), e.mixins && e.mixins.forEach(r);
	}
	return !a && !c ? (v(e) && r.set(e, null), null) : (d(a) ? a.forEach((e) => o[e] = null) : s(o, a), v(e) && r.set(e, o), o);
}
function ei(e, t) {
	return !e || !a(t) ? !1 : (t = t.slice(2), t = t === "Once" ? t : t.replace(/Once$/, ""), u(e, t[0].toLowerCase() + t.slice(1)) || u(e, A(t)) || u(e, t));
}
function ti(e) {
	let { type: t, vnode: n, proxy: r, withProxy: i, propsOptions: [a], slots: s, attrs: c, emit: l, render: u, renderCache: d, props: f, data: p, setupState: m, ctx: h, inheritAttrs: g } = e, _ = En(e), v, y;
	try {
		if (n.shapeFlag & 4) {
			let e = i || r, t = e;
			v = oa(u.call(t, e, d, f, m, p, h)), y = c;
		} else {
			let e = t;
			v = oa(e.length > 1 ? e(f, {
				attrs: c,
				slots: s,
				emit: l
			}) : e(f, null)), y = t.props ? c : ri(c);
		}
	} catch (t) {
		Ui.length = 0, an(t, e, 1), v = $i(Vi);
	}
	let b = v;
	if (y && g !== !1) {
		let e = Object.keys(y), { shapeFlag: t } = b;
		e.length && t & 7 && (a && e.some(o) && (y = ii(y, a)), b = na(b, y, !1, !0));
	}
	return n.dirs && (b = na(b, null, !1, !0), b.dirs = b.dirs ? b.dirs.concat(n.dirs) : n.dirs), n.transition && $n(zn(b.type) && Qn(b) || b, n.transition), v = b, En(_), v;
}
function ni(e, t = !0) {
	let n;
	for (let t = 0; t < e.length; t++) {
		let r = e[t];
		if (Yi(r)) {
			if (r.type !== Vi || r.children === "v-if") {
				if (n) return;
				n = r;
			}
		} else return;
	}
	return n;
}
var ri = (e) => {
	let t;
	for (let n in e) (n === "class" || n === "style" || a(n)) && ((t ||= {})[n] = e[n]);
	return t;
}, ii = (e, t) => {
	let n = {};
	for (let r in e) o(r) && r.slice(9) in t || (n[r] = e[r]);
	return n;
};
function ai(e, t, n) {
	let { props: r, children: i, component: a } = e, { props: o, children: s, patchFlag: c } = t, l = a.emitsOptions;
	if (t.dirs || t.transition) return !0;
	if (n && c >= 0) {
		if (c & 1024) return !0;
		if (c & 16) return r ? oi(r, o, l) : !!o;
		if (c & 8) {
			let e = t.dynamicProps;
			for (let t = 0; t < e.length; t++) {
				let n = e[t];
				if (si(o, r, n) && !ei(l, n)) return !0;
			}
		}
	} else return (i || s) && (!s || !s.$stable) ? !0 : r === o ? !1 : r ? !o || oi(r, o, l) : !!o;
	return !1;
}
function oi(e, t, n) {
	let r = Object.keys(t);
	if (r.length !== Object.keys(e).length) return !0;
	for (let i = 0; i < r.length; i++) {
		let a = r[i];
		if (!u(e, a) || si(t, e, a) && !ei(n, a)) return !0;
	}
	return !1;
}
function si(e, t, n) {
	let r = e[n], i = t[n];
	return n === "style" && v(r) && v(i) ? !ye(r, i) : r !== i;
}
function ci({ vnode: e, parent: t, suspense: n }, r) {
	for (; t;) {
		let n = t.subTree;
		if (n.suspense && n.suspense.activeBranch === e && (n.suspense.vnode.el = n.el = r, e = n), n === e) (e = t.vnode).el = r, t = t.parent;
		else break;
	}
	n && n.activeBranch === e && (n.vnode.el = r);
}
var li = {}, ui = () => Object.create(li), di = (e) => Object.getPrototypeOf(e) === li;
function fi(e, t, n, r = !1) {
	let i = {}, a = ui();
	e.propsDefaults = /* @__PURE__ */ Object.create(null), mi(e, t, i, a);
	for (let t in e.propsOptions[0]) t in i || (i[t] = void 0);
	e.props = n ? r ? i : /* @__PURE__ */ Lt(i) : e.type.props ? i : a, e.attrs = a;
}
function pi(e, t, n, r) {
	let { props: i, attrs: a, vnode: { patchFlag: o } } = e, s = /* @__PURE__ */ B(i), [c] = e.propsOptions, l = !1;
	if ((r || o > 0) && !(o & 16)) {
		if (o & 8) {
			let n = e.vnode.dynamicProps;
			for (let r = 0; r < n.length; r++) {
				let o = n[r];
				if (ei(e.emitsOptions, o)) continue;
				let d = t[o];
				if (c) {
					if (u(a, o)) d !== a[o] && (a[o] = d, l = !0);
					else {
						let t = k(o);
						i[t] = hi(c, s, t, d, e, !1);
					}
				} else d !== a[o] && (a[o] = d, l = !0);
			}
		}
	} else {
		mi(e, t, i, a) && (l = !0);
		let r;
		for (let a in s) t && (u(t, a) || (r = A(a)) !== a && u(t, r)) || (c ? n && (n[a] !== void 0 || n[r] !== void 0) && (i[a] = hi(c, s, a, void 0, e, !0)) : delete i[a]);
		if (a !== s) for (let e in a) t && u(t, e) || (delete a[e], l = !0);
	}
	l && et(e.attrs, "set", "");
}
function mi(e, n, r, i) {
	let [a, o] = e.propsOptions, s = !1, c;
	if (n) for (let t in n) {
		if (T(t)) continue;
		let l = n[t], d;
		a && u(a, d = k(t)) ? !o || !o.includes(d) ? r[d] = l : (c ||= {})[d] = l : ei(e.emitsOptions, t) || t in i && l === i[t] || (i[t] = l, s = !0);
	}
	if (o) {
		let n = /* @__PURE__ */ B(r), i = c || t;
		for (let t = 0; t < o.length; t++) {
			let s = o[t];
			r[s] = hi(a, n, s, i[s], e, !u(i, s));
		}
	}
	return s;
}
function hi(e, t, n, r, i, a) {
	let o = e[n];
	if (o != null) {
		let e = u(o, "default");
		if (e && r === void 0) {
			let e = o.default;
			if (o.type !== Function && !o.skipFactory && h(e)) {
				let { propsDefaults: a } = i;
				if (n in a) r = a[n];
				else {
					let o = va(i);
					r = a[n] = e.call(null, t), o();
				}
			} else r = e;
			i.ce && i.ce._setProp(n, r);
		}
		o[0] && (a && !e ? r = !1 : o[1] && (r === "" || r === A(n)) && (r = !0));
	}
	return r;
}
var gi = /* @__PURE__ */ new WeakMap();
function _i(e, r, i = !1) {
	let a = i ? gi : r.propsCache, o = a.get(e);
	if (o) return o;
	let c = e.props, l = {}, f = [], p = !1;
	if (!h(e)) {
		let t = (e) => {
			p = !0;
			let [t, n] = _i(e, r, !0);
			s(l, t), n && f.push(...n);
		};
		!i && r.mixins.length && r.mixins.forEach(t), e.extends && t(e.extends), e.mixins && e.mixins.forEach(t);
	}
	if (!c && !p) return v(e) && a.set(e, n), n;
	if (d(c)) for (let e = 0; e < c.length; e++) {
		let n = k(c[e]);
		vi(n) && (l[n] = t);
	}
	else if (c) for (let e in c) {
		let t = k(e);
		if (vi(t)) {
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
function vi(e) {
	return e[0] !== "$" && !T(e);
}
var yi = (e) => e === "_" || e === "_ctx" || e === "$stable", bi = (e) => d(e) ? e.map(oa) : [oa(e)], xi = (e, t, n) => {
	if (t._n) return t;
	let r = Dn((...e) => bi(t(...e)), n);
	return r._c = !1, r;
}, Si = (e, t, n) => {
	let r = e._ctx;
	for (let n in e) {
		if (yi(n)) continue;
		let i = e[n];
		if (h(i)) t[n] = xi(n, i, r);
		else if (i != null) {
			let e = bi(i);
			t[n] = () => e;
		}
	}
}, Ci = (e, t) => {
	let n = bi(t);
	e.slots.default = () => n;
}, wi = (e, t, n) => {
	for (let r in t) (n || !yi(r)) && (e[r] = t[r]);
}, Ti = (e, t, n) => {
	let r = e.slots = ui();
	if (e.vnode.shapeFlag & 32) {
		let e = t._;
		e ? (wi(r, t, n), n && re(r, "_", e, !0)) : Si(t, r);
	} else t && Ci(e, t);
}, Ei = (e, n, r) => {
	let { vnode: i, slots: a } = e, o = !0, s = t;
	if (i.shapeFlag & 32) {
		let e = n._;
		e ? r && e === 1 ? o = !1 : wi(a, n, r) : (o = !n.$stable, Si(n, a)), s = n;
	} else n && (Ci(e, n), s = { default: 1 });
	if (o) for (let e in a) !yi(e) && s[e] == null && delete a[e];
}, q = zi;
function Di(e) {
	return Oi(e);
}
function Oi(e, i) {
	let a = oe();
	a.__VUE__ = !0;
	let { insert: o, remove: s, patchProp: c, createElement: l, createText: u, createComment: d, setText: f, setElementText: p, parentNode: m, nextSibling: h, setScopeId: g = r, insertStaticContent: _ } = e, v = (e, t, r, i = null, a = null, o = null, s = void 0, c = null, l = !!t.dynamicChildren) => {
		if (e === t) return;
		e && !Xi(e, t) && (i = he(e), N(e, a, o, !0), e = null), t.patchFlag === -2 && (l = !1, t.dynamicChildren = null), t.dynamicChildren && e && e.dynamicChildren && e.dynamicChildren.hasOnce && (t.dynamicChildren === n && (t.dynamicChildren = []), t.dynamicChildren.hasOnce = !0);
		let { type: u, ref: d, shapeFlag: f } = t;
		switch (u) {
			case Bi:
				y(e, t, r, i);
				break;
			case Vi:
				b(e, t, r, i);
				break;
			case Hi:
				e ?? x(t, r, i, s);
				break;
			case J:
				te(e, t, r, i, a, o, s, c, l);
				break;
			default: f & 1 ? w(e, t, r, i, a, o, s, c, l) : f & 6 ? ne(e, t, r, i, a, o, s, c, l) : (f & 64 || f & 128) && u.process(e, t, r, i, a, o, s, c, l, _e);
		}
		d != null && a ? ar(d, e && e.ref, o, t || e, !t) : d == null && e && e.ref != null && ar(e.ref, null, o, e, !0);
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
		if (d = e.el = l(e.type, a, m && m.is, m), h & 8 ? p(d, e.children) : h & 16 && O(e.children, d, null, r, i, ki(e, a), s, u), _ && On(e, null, r, "created"), D(d, e, e.scopeId, s, r), m) {
			for (let e in m) e !== "value" && !T(e) && c(d, e, null, m[e], a, r);
			"value" in m && c(d, "value", null, m.value, a), (f = m.onVnodeBeforeMount) && ua(f, r, e);
		}
		_ && On(e, null, r, "beforeMount");
		let v = ji(i, g);
		v ? g.beforeEnter(d) : g && !g.persisted && (d[Ri] = !0), o(d, t, n), ((f = m && m.onVnodeMounted) || v || _) && q(() => {
			try {
				f && ua(f, r, e), v && g.enter(d), _ && On(e, null, r, "mounted");
			} finally {}
		}, i);
	}, D = (e, t, n, r, i) => {
		if (n && g(e, n), r) for (let t = 0; t < r.length; t++) g(e, r[t]);
		if (i) {
			let n = i.subTree;
			if (t === n || Li(n.type) && (n.ssContent === t || n.ssFallback === t)) {
				let t = i.vnode;
				D(e, t, t.scopeId, t.slotScopeIds, i.parent);
			}
		}
	}, O = (e, t, n, r, i, a, o, s, c = 0) => {
		for (let l = c; l < e.length; l++) {
			let c = e[l] = s ? sa(e[l]) : oa(e[l]);
			v(null, c, t, n, r, i, a, o, s);
		}
	}, k = (e, n, r, i, a, o, s) => {
		let l = n.el = e.el, { patchFlag: u, dynamicChildren: d, dirs: f } = n;
		u |= e.patchFlag & 16;
		let m = e.props || t, h = n.props || t, g;
		if (r && Ai(r, !1), (g = h.onVnodeBeforeUpdate) && ua(g, r, n, e), f && On(n, e, r, "beforeUpdate"), r && Ai(r, !0), d && (!e.dynamicChildren || e.dynamicChildren.length !== d.length) && (u = 0, s = !1, d = null), (m.innerHTML && h.innerHTML == null || m.textContent && h.textContent == null) && p(l, ""), d ? ee(e.dynamicChildren, d, l, r, i, ki(n, a), o) : s || se(e, n, l, null, r, i, ki(n, a), o, !1), u > 0) {
			if (u & 16) A(l, m, h, r, a);
			else if (u & 2 && m.class !== h.class && c(l, "class", null, h.class, a), u & 4 && c(l, "style", m.style, h.style, a), u & 8) {
				let e = n.dynamicProps;
				for (let t = 0; t < e.length; t++) {
					let n = e[t], i = m[n], o = h[n];
					(o !== i || n === "value") && c(l, n, i, o, a, r);
				}
			}
			u & 1 && e.children !== n.children && p(l, n.children);
		} else !s && d == null && A(l, m, h, r, a);
		((g = h.onVnodeUpdated) || f) && q(() => {
			g && ua(g, r, n, e), f && On(n, e, r, "updated");
		}, i);
	}, ee = (e, t, n, r, i, a, o) => {
		for (let s = 0; s < t.length; s++) {
			let c = e[s], l = t[s], u = c.el || Ii(c), d = u && (c.type === J || !Xi(c, l) || c.shapeFlag & 198) ? m(u) : n;
			v(c, l, d, null, r, i, a, o, !0);
		}
	}, A = (e, n, r, i, a) => {
		if (n !== r) {
			if (n !== t) for (let t in n) !T(t) && !(t in r) && c(e, t, n[t], null, a, i);
			for (let t in r) {
				if (T(t)) continue;
				let o = r[t], s = n[t];
				o !== s && t !== "value" && c(e, t, s, o, a, i);
			}
			"value" in r && c(e, "value", n.value, r.value, a);
		}
	}, te = (e, t, n, r, i, a, s, c, l) => {
		let d = t.el = e ? e.el : u(""), f = t.anchor = e ? e.anchor : u(""), { patchFlag: p, dynamicChildren: m, slotScopeIds: h } = t;
		h && (c = c ? c.concat(h) : h), e == null ? (o(d, n, r), o(f, n, r), O(t.children || [], n, f, i, a, s, c, l)) : p > 0 && p & 64 && m && e.dynamicChildren && e.dynamicChildren.length === m.length ? (ee(e.dynamicChildren, m, n, i, a, s, c), (t.key != null || i && t === i.subTree) && Mi(e, t, !0)) : se(e, t, n, f, i, a, s, c, l);
	}, ne = (e, t, n, r, i, a, o, s, c) => {
		t.slotScopeIds = s, e == null ? t.shapeFlag & 512 ? i.ctx.activate(t, n, r, o, c) : j(t, n, r, i, a, o, c) : re(e, t, c);
	}, j = (e, t, n, r, i, a, o) => {
		let s = e.component = ma(e, r, i);
		if (cr(e) && (s.ctx.renderer = _e), Sa(s, !1, o), s.asyncDep) {
			if (i && i.registerDep(s, ie, o, a), !e.el) {
				let r = s.subTree = $i(Vi);
				b(null, r, t, n), e.placeholder = r.el;
			}
		} else ie(s, e, t, n, i, a, o);
	}, re = (e, t, n) => {
		let r = t.component = e.component;
		if (ai(e, t, n)) {
			if (r.asyncDep && !r.asyncResolved) {
				t.el = e.el, t.placeholder = e.placeholder, ae(r, t, n);
				return;
			}
			r.next = t, r.update();
		} else t.el = e.el, t.placeholder = e.placeholder, r.vnode = t;
	}, ie = (e, t, n, r, i, a, o) => {
		let s = () => {
			if (e.isMounted) {
				let { next: t, bu: n, u: r, parent: s, vnode: c } = e;
				{
					let n = Pi(e);
					if (n) {
						t && (t.el = c.el, ae(e, t, o)), n.asyncDep.then(() => {
							let t = () => {
								e.job.flags & 8 || (i && i.pendingBranch ? q(t, i) : l());
							};
							t.flags = 48, q(t, i);
						});
						return;
					}
				}
				let u = t, d;
				Ai(e, !1), t ? (t.el = c.el, ae(e, t, o)) : t = c, n && M(n), (d = t.props && t.props.onVnodeBeforeUpdate) && ua(d, s, t, c), Ai(e, !0);
				let f = ti(e), p = e.subTree;
				e.subTree = f, v(p, f, m(p.el || Ii(p)), he(p), e, i, a), t.el = f.el, u === null && ci(e, f.el), r && q(r, i), (d = t.props && t.props.onVnodeUpdated) && q(() => ua(d, s, t, c), i);
			} else {
				let o, { el: s, props: c } = t, { bm: l, m: u, parent: d, root: f, type: p } = e, m = sr(t);
				if (Ai(e, !1), l && M(l), !m && (o = c && c.onVnodeBeforeMount) && ua(o, d, t), Ai(e, !0), s && ye) {
					let t = () => {
						e.subTree = ti(e), ye(s, e.subTree, e, i, null);
					};
					m && p.__asyncHydrate ? p.__asyncHydrate(s, e, t) : t();
				} else {
					f.ce && f.ce._hasShadowRoot() && f.ce._injectChildStyle(p, e.parent ? e.parent.type : void 0);
					let o = e.subTree = ti(e);
					v(null, o, n, r, e, i, a), t.el = o.el;
				}
				if (u && q(u, i), !m && (o = c && c.onVnodeMounted)) {
					let e = t;
					q(() => ua(o, d, e), i);
				}
				(t.shapeFlag & 256 || d && sr(d.vnode) && d.vnode.shapeFlag & 256) && e.a && q(e.a, i), e.isMounted = !0, t = n = r = null;
			}
		};
		e.scope.on();
		let c = e.effect = new ke(s);
		e.scope.off();
		let l = e.update = c.run.bind(c), u = e.job = c.runIfDirty.bind(c);
		u.i = e, u.id = e.uid, c.scheduler = () => hn(u), Ai(e, !0), l();
	}, ae = (e, t, n) => {
		t.component = e;
		let r = e.vnode.props;
		e.vnode = t, e.next = null, pi(e, t.props, r, n), Ei(e, t.children, n), Ue(), vn(e), We();
	}, se = (e, t, n, r, i, a, o, s, c = !1) => {
		let l = e && e.children, u = e ? e.shapeFlag : 0, d = t.children, { patchFlag: f, shapeFlag: m } = t;
		if (f > 0) {
			if (f & 128) {
				le(l, d, n, r, i, a, o, s, c);
				return;
			}
			if (f & 256) {
				ce(l, d, n, r, i, a, o, s, c);
				return;
			}
		}
		m & 8 ? (u & 16 && me(l, i, a), d !== l && p(n, d)) : u & 16 ? m & 16 ? le(l, d, n, r, i, a, o, s, c) : me(l, i, a, !0) : (u & 8 && p(n, ""), m & 16 && O(d, n, r, i, a, o, s, c));
	}, ce = (e, t, r, i, a, o, s, c, l) => {
		e ||= n, t ||= n;
		let u = e.length, d = t.length, f = Math.min(u, d), p = 0;
		for (; p < f; p++) {
			let n = t[p] = l ? sa(t[p]) : oa(t[p]);
			v(e[p], n, r, null, a, o, s, c, l);
		}
		u > d ? me(e, a, o, !0, !1, f) : O(t, r, i, a, o, s, c, l, f);
	}, le = (e, t, r, i, a, o, s, c, l) => {
		let u = 0, d = t.length, f = e.length - 1, p = d - 1;
		for (; u <= f && u <= p;) {
			let n = e[u], i = t[u] = l ? sa(t[u]) : oa(t[u]);
			if (Xi(n, i)) v(n, i, r, null, a, o, s, c, l);
			else break;
			u++;
		}
		for (; u <= f && u <= p;) {
			let n = e[f], i = t[p] = l ? sa(t[p]) : oa(t[p]);
			if (Xi(n, i)) v(n, i, r, null, a, o, s, c, l);
			else break;
			f--, p--;
		}
		if (u > f) {
			if (u <= p) {
				let e = p + 1, n = e < d ? t[e].el : i;
				for (; u <= p;) v(null, t[u] = l ? sa(t[u]) : oa(t[u]), r, n, a, o, s, c, l), u++;
			}
		} else if (u > p) for (; u <= f;) N(e[u], a, o, !0), u++;
		else {
			let m = u, h = u, g = /* @__PURE__ */ new Map();
			for (u = h; u <= p; u++) {
				let e = t[u] = l ? sa(t[u]) : oa(t[u]);
				e.key != null && g.set(e.key, u);
			}
			let _, y = 0, b = p - h + 1, x = !1, S = 0, C = Array(b);
			for (u = 0; u < b; u++) C[u] = 0;
			for (u = m; u <= f; u++) {
				let n = e[u];
				if (y >= b) {
					N(n, a, o, !0);
					continue;
				}
				let i;
				if (n.key != null) i = g.get(n.key);
				else for (_ = h; _ <= p; _++) if (C[_ - h] === 0 && Xi(n, t[_])) {
					i = _;
					break;
				}
				i === void 0 ? N(n, a, o, !0) : (C[i - h] = u + 1, i >= S ? S = i : x = !0, v(n, t[i], r, null, a, o, s, c, l), y++);
			}
			let w = x ? Ni(C) : n;
			for (_ = w.length - 1, u = b - 1; u >= 0; u--) {
				let e = h + u, n = t[e], f = t[e + 1], p = e + 1 < d ? f.el || Ii(f) : i;
				C[u] === 0 ? v(null, n, r, p, a, o, s, c, l) : x && (_ < 0 || u !== w[_] ? ue(n, r, p, 2) : _--);
			}
		}
	}, ue = (e, t, n, r, i = null) => {
		let { el: a, type: c, transition: l, children: u, shapeFlag: d } = e;
		if (d & 6) ue(e.component.subTree, t, n, r);
		else if (d & 128) e.suspense.move(t, n, r);
		else if (d & 64) c.move(e, t, n, _e);
		else if (c === J) {
			o(a, t, n);
			for (let e = 0; e < u.length; e++) ue(u[e], t, n, r);
			o(e.anchor, t, n);
		} else if (c === Hi) S(e, t, n);
		else if (r !== 2 && d & 1 && l) {
			if (r === 0) l.persisted && !a[Xn] ? o(a, t, n) : (l.beforeEnter(a), o(a, t, n), q(() => l.enter(a), i));
			else {
				let { leave: r, delayLeave: i, afterLeave: c } = l, u = () => {
					e.ctx.isUnmounted ? s(a) : o(a, t, n);
				}, d = () => {
					let e = a._isLeaving || !!a[Xn];
					a._isLeaving && a[Xn](!0), l.persisted && !e ? u() : r(a, () => {
						u(), c && c();
					});
				};
				i ? i(a, u, d) : d();
			}
		} else o(a, t, n);
	}, N = (e, t, n, r = !1, i = !1) => {
		let { type: a, props: o, ref: s, children: c, dynamicChildren: l, shapeFlag: u, patchFlag: d, dirs: f, cacheIndex: p, memo: m } = e;
		if ((d === -2 || l && l.hasOnce) && (i = !1), s != null && (Ue(), ar(s, null, n, e, !0), We()), p == null || e.ctx && e.ctx !== t || (t.renderCache[p] = void 0), u & 256 && t.ctx.deactivate(e)) return;
		let h = u & 1 && f, g = !sr(e), _;
		if (g && (_ = o && o.onVnodeBeforeUnmount) && ua(_, t, e), u & 6) pe(e.component, n, r);
		else {
			if (u & 128) {
				e.suspense.unmount(n, r);
				return;
			}
			h && On(e, null, t, "beforeUnmount"), u & 64 ? e.type.remove(e, t, n, _e, r) : l && !l.hasOnce && (a !== J || d > 0 && d & 64) ? me(l, t, n, !1, !0) : (a === J && d & 384 || !i && u & 16) && me(c, t, n), r && de(e);
		}
		let v = m != null && p == null;
		(g && (_ = o && o.onVnodeUnmounted) || h || v) && q(() => {
			_ && ua(_, t, e), h && On(e, null, t, "unmounted"), v && (e.el = null);
		}, n);
	}, de = (e) => {
		let { type: t, el: n, anchor: r, transition: i } = e, a = t === J;
		if (a && !i) {
			fe(n, r);
			return;
		}
		if (t === Hi) {
			C(e), i && !i.persisted && i.afterLeave && i.afterLeave();
			return;
		}
		let o = a ? er(e) : e, c = () => {
			a ? m(n) && fe(n, r) : s(n), i && !i.persisted && i.afterLeave && i.afterLeave();
		};
		if (o && o.shapeFlag & 1 && i && !i.persisted) {
			let { leave: e, delayLeave: t } = i, n = o.el, r = () => e(n, c);
			t ? t(n, c, r) : r();
		} else c();
	}, fe = (e, t) => {
		let n;
		for (; e !== t;) n = h(e), s(e), e = n;
		s(t);
	}, pe = (e, t, n) => {
		let { bum: r, scope: i, job: a, subTree: o, um: s, m: c, a: l } = e;
		Fi(c), Fi(l), r && M(r), i.stop(), a ? (a.flags |= 8, N(o, e, t, n)) : o && (o.transition = e.vnode.transition, N(o, e, t, n)), s && q(s, t);
		let u = () => {
			e.isUnmounted = !0;
		};
		u.flags = 16, q(u, t);
	}, me = (e, t, n, r = !1, i = !1, a = 0) => {
		for (let o = a; o < e.length; o++) N(e[o], t, n, r, i);
	}, he = (e) => {
		if (e.shapeFlag & 6) return he(e.component.subTree);
		if (e.shapeFlag & 128) return e.suspense.next();
		let t = h(e.anchor || e.el), n = t && t[Rn];
		return n ? h(n) : t;
	}, ge = (e, t, n) => {
		xn(() => {
			e == null ? t._vnode && N(t._vnode, null, null, !0) : v(t._vnode || null, e, t, null, null, null, n), t._vnode = e;
		}, e && t._vnode ? void 0 : e && e.component ? e.component.uid : pa());
	}, _e = {
		p: v,
		um: N,
		m: ue,
		r: de,
		mt: j,
		mc: O,
		pc: se,
		pbc: ee,
		n: he,
		o: e
	}, ve, ye;
	return i && ([ve, ye] = i(_e)), {
		render: ge,
		hydrate: ve,
		createApp: Jr(ge, ve)
	};
}
function ki({ type: e, props: t }, n) {
	return n === "svg" && e === "foreignObject" || n === "mathml" && e === "annotation-xml" && t && t.encoding && t.encoding.includes("html") ? void 0 : n;
}
function Ai({ effect: e, job: t }, n) {
	n ? (e.flags |= 32, t.flags |= 4) : (e.flags &= -33, t.flags &= -5);
}
function ji(e, t) {
	return (!e || e && !e.pendingBranch) && t && !t.persisted;
}
function Mi(e, t, n = !1) {
	let r = e.children, i = t.children;
	if (d(r) && d(i)) for (let e = 0; e < r.length; e++) {
		let t = r[e], a = i[e];
		a.shapeFlag & 1 && !a.dynamicChildren && ((a.patchFlag <= 0 || a.patchFlag === 32) && (a = i[e] = sa(i[e]), a.el = t.el), !n && a.patchFlag !== -2 && Mi(t, a)), a.type === Bi && (a.patchFlag === -1 && (a = i[e] = sa(a)), a.el = t.el), a.type === Vi && !a.el && (a.el = t.el);
	}
}
function Ni(e) {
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
function Pi(e) {
	let t = e.subTree.component;
	if (t) return t.asyncDep && !t.asyncResolved ? t : Pi(t);
}
function Fi(e) {
	if (e) for (let t = 0; t < e.length; t++) e[t].flags |= 8;
}
function Ii(e) {
	if (e.placeholder) return e.placeholder;
	let t = e.component;
	if (t) return Ii(t.subTree);
	let n = e.suspense;
	return n && n.activeBranch ? Ii(n.activeBranch) : null;
}
var Li = (e) => e.__isSuspense, Ri = /* @__PURE__ */ Symbol("_deferredEnter");
function zi(e, t) {
	t && t.pendingBranch ? d(e) ? t.effects.push(...e) : t.effects.push(e) : _n(e);
}
var J = /* @__PURE__ */ Symbol.for("v-fgt"), Bi = /* @__PURE__ */ Symbol.for("v-txt"), Vi = /* @__PURE__ */ Symbol.for("v-cmt"), Hi = /* @__PURE__ */ Symbol.for("v-stc"), Ui = [], Y = null;
function X(e = !1) {
	Ui.push(Y = e ? null : []);
}
function Wi() {
	Ui.pop(), Y = Ui[Ui.length - 1] || null;
}
var Gi = 1;
function Ki(e, t = !1) {
	Gi += e, e < 0 && Y && t && (Y.hasOnce = !0);
}
function qi(e) {
	return e.dynamicChildren = Gi > 0 ? Y || n : null, Wi(), Gi > 0 && Y && Y.push(e), e;
}
function Z(e, t, n, r, i, a) {
	return qi(Q(e, t, n, r, i, a, !0));
}
function Ji(e, t, n, r, i) {
	return qi($i(e, t, n, r, i, !0));
}
function Yi(e) {
	return e ? e.__v_isVNode === !0 : !1;
}
function Xi(e, t) {
	return e.type === t.type && e.key === t.key;
}
var Zi = ({ key: e }) => e ?? null, Qi = ({ ref: e, ref_key: t, ref_for: n }) => (typeof e == "number" && (e = "" + e), e == null ? null : g(e) || /* @__PURE__ */ H(e) || h(e) ? {
	i: wn,
	r: e,
	k: t,
	f: !!n
} : e);
function Q(e, t = null, n = null, r = 0, i = null, a = e === J ? 0 : 1, o = !1, s = !1) {
	let c = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e,
		props: t,
		key: t && Zi(t),
		ref: t && Qi(t),
		scopeId: Tn,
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
		ctx: wn
	};
	return s ? (ca(c, n), a & 128 && e.normalize(c)) : n && (c.shapeFlag |= g(n) ? 8 : 16), Gi > 0 && !o && Y && (c.patchFlag > 0 || a & 6) && c.patchFlag !== 32 && Y.push(c), c;
}
var $i = ea;
function ea(e, t = null, n = null, r = 0, i = null, a = !1) {
	if (e && e !== Tr || (e = Vi), Yi(e)) {
		let r = na(e, t, !0);
		return n && ca(r, n), Gi > 0 && !a && Y && (r.shapeFlag & 6 ? Y[Y.indexOf(e)] = r : Y.push(r)), r.patchFlag = -2, r;
	}
	if (Aa(e) && (e = e.__vccOpts), t) {
		t = ta(t);
		let { class: e, style: n } = t;
		e && !g(e) && (t.class = de(e)), v(n) && (/* @__PURE__ */ Vt(n) && !d(n) && (n = s({}, n)), t.style = se(n));
	}
	let o = g(e) ? 1 : Li(e) ? 128 : zn(e) ? 64 : v(e) ? 4 : h(e) ? 2 : 0;
	return Q(e, t, n, r, i, o, a, !0);
}
function ta(e) {
	return e ? /* @__PURE__ */ Vt(e) ? s({}, e) : di(e) ? s({}, e[Ea] || e) : e : null;
}
function na(e, t, n = !1, r = !1) {
	let { props: i, ref: a, patchFlag: o, children: s, transition: c } = e, l = t ? la(i || {}, t) : i, u = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e.type,
		props: l,
		key: l && Zi(l),
		ref: t && t.ref ? n && a ? d(a) ? a.concat(Qi(t)) : [a, Qi(t)] : Qi(t) : a,
		scopeId: e.scopeId,
		slotScopeIds: e.slotScopeIds,
		children: s,
		target: e.target,
		targetStart: e.targetStart,
		targetAnchor: e.targetAnchor,
		staticCount: e.staticCount,
		shapeFlag: e.shapeFlag,
		patchFlag: t && e.type !== J ? o === -1 ? 16 : o | 16 : o,
		dynamicProps: e.dynamicProps,
		dynamicChildren: e.dynamicChildren,
		appContext: e.appContext,
		dirs: e.dirs,
		transition: c,
		component: e.component,
		suspense: e.suspense,
		ssContent: e.ssContent && na(e.ssContent),
		ssFallback: e.ssFallback && na(e.ssFallback),
		placeholder: e.placeholder,
		el: e.el,
		anchor: e.anchor,
		ctx: e.ctx,
		ce: e.ce,
		cacheIndex: e.cacheIndex
	};
	return c && r && $n(u, c.clone(u)), u;
}
function ra(e = " ", t = 0) {
	return $i(Bi, null, e, t);
}
function ia(e, t) {
	let n = $i(Hi, null, e);
	return n.staticCount = t, n;
}
function aa(e = "", t = !1) {
	return t ? (X(), Ji(Vi, null, e)) : $i(Vi, null, e);
}
function oa(e) {
	return e == null || typeof e == "boolean" ? $i(Vi) : d(e) ? $i(J, null, e.slice()) : Yi(e) ? sa(e) : $i(Bi, null, String(e));
}
function sa(e) {
	return e.el === null && e.patchFlag !== -1 || e.memo ? e : na(e);
}
function ca(e, t) {
	let n = 0, { shapeFlag: r } = e;
	if (t == null) t = null;
	else if (d(t)) n = 16;
	else if (typeof t == "object") {
		if (r & 65) {
			let n = t.default;
			n && (n._c && (n._d = !1), ca(e, n()), n._c && (n._d = !0));
			return;
		}
		{
			n = 32;
			let r = t._;
			!r && !di(t) ? t._ctx = wn : r === 3 && wn && (wn.slots._ === 1 ? t._ = 1 : (t._ = 2, e.patchFlag |= 1024));
		}
	} else if (h(t)) {
		if (r & 65) {
			ca(e, { default: t });
			return;
		}
		t = {
			default: t,
			_ctx: wn
		}, n = 32;
	} else t = String(t), r & 64 ? (n = 16, t = [ra(t)]) : n = 8;
	e.children = t, e.shapeFlag |= n;
}
function la(...e) {
	let t = {};
	for (let n = 0; n < e.length; n++) {
		let r = e[n];
		for (let e in r) if (e === "class") t.class !== r.class && (t.class = de([t.class, r.class]));
		else if (e === "style") t.style = se([t.style, r.style]);
		else if (a(e)) {
			let n = t[e], i = r[e];
			i && n !== i && !(d(n) && n.includes(i)) ? t[e] = n ? [].concat(n, i) : i : i == null && n == null && !o(e) && (t[e] = i);
		} else e !== "" && (t[e] = r[e]);
	}
	return t;
}
function ua(e, t, n, r = null) {
	W(e, t, 7, [n, r]);
}
var da = /* @__PURE__ */ Kr(), fa = 0;
function pa() {
	return fa;
}
function ma(e, n, r) {
	let i = e.type, a = (n ? n.appContext : e.appContext) || da, o = {
		uid: fa++,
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
		scope: new Te(!0),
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
		propsOptions: _i(i, a),
		emitsOptions: $r(i, a),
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
	return o.ctx = { _: o }, o.root = n ? n.root : o, o.emit = Zr.bind(null, o), e.ce && e.ce(o), o;
}
var $ = null, ha = () => $ || wn, ga, _a;
{
	let e = oe(), t = (t, n) => {
		let r;
		return (r = e[t]) || (r = e[t] = []), r.push(n), (e) => {
			r.length > 1 ? r.forEach((t) => t(e)) : r[0](e);
		};
	};
	ga = t("__VUE_INSTANCE_SETTERS__", (e) => $ = e), _a = t("__VUE_SSR_SETTERS__", (e) => xa = e);
}
var va = (e) => {
	let t = $;
	return ga(e), e.scope.on(), () => {
		e.scope.off(), ga(t);
	};
}, ya = () => {
	$ && $.scope.off(), ga(null);
};
function ba(e) {
	return e.vnode.shapeFlag & 4;
}
var xa = !1;
function Sa(e, t = !1, n = !1) {
	t && _a(t);
	let { props: r, children: i } = e.vnode, a = ba(e);
	fi(e, r, a, t), Ti(e, i, n || t);
	let o = a ? Ca(e, t) : void 0;
	return t && _a(!1), o;
}
function Ca(e, t) {
	let n = e.type;
	e.accessCache = /* @__PURE__ */ Object.create(null), e.proxy = new Proxy(e.ctx, Ar);
	let { setup: r } = n;
	if (r) {
		Ue();
		let n = e.setupContext = r.length > 1 ? Oa(e) : null, i = va(e), a = rn(r, e, 0, [e.props, n]), o = y(a);
		if (We(), i(), (o || e.sp) && !sr(e) && nr(e), o) {
			if (a.then(ya, ya), t) return a.then((n) => {
				_a(!0);
				try {
					wa(e, n, t);
				} finally {
					_a(!1);
				}
			}).catch((t) => {
				an(t, e, 0, void 0, !0), e.ssrRender = (e, t) => t("<!---->");
			});
			e.asyncDep = a;
		} else wa(e, a, t);
	} else Ta(e, t);
}
function wa(e, t, n) {
	h(t) ? e.type.__ssrInlineRender ? e.ssrRender = t : e.render = t : v(t) && (e.setupState = Jt(t)), Ta(e, n);
}
function Ta(e, t, n) {
	let i = e.type;
	e.render ||= i.render || r;
	{
		let t = va(e);
		Ue();
		try {
			Nr(e);
		} finally {
			We(), t();
		}
	}
}
var Ea = /* @__PURE__ */ Symbol(), Da = { get(e, t) {
	return L(e, "get", ""), t === Ea ? e : e[t];
} };
function Oa(e) {
	return {
		attrs: new Proxy(e.attrs, Da),
		slots: e.slots,
		emit: e.emit,
		expose: (t) => {
			e.exposed = t || {};
		}
	};
}
function ka(e) {
	return e.exposed ? e.exposeProxy ||= new Proxy(Jt(Ht(e.exposed)), {
		get(t, n) {
			if (n in t) return t[n];
			if (n in Or) return Or[n](e);
		},
		has(e, t) {
			return t in e || t in Or;
		}
	}) : e.proxy;
}
function Aa(e) {
	return h(e) && "__vccOpts" in e;
}
var ja = (e, t) => /* @__PURE__ */ Xt(e, t, xa), Ma = "3.5.47", Na = void 0, Pa = typeof window < "u" && window.trustedTypes;
if (Pa) try {
	Na = /* @__PURE__ */ Pa.createPolicy("vue", { createHTML: (e) => e });
} catch {}
var Fa = Na ? (e) => Na.createHTML(e) : (e) => e, Ia = "http://www.w3.org/2000/svg", La = "http://www.w3.org/1998/Math/MathML", Ra = typeof document < "u" ? document : null, za = Ra && /* @__PURE__ */ Ra.createElement("template"), Ba = {
	insert: (e, t, n) => {
		t.insertBefore(e, n || null);
	},
	remove: (e) => {
		let t = e.parentNode;
		t && t.removeChild(e);
	},
	createElement: (e, t, n, r) => {
		let i = t === "svg" ? Ra.createElementNS(Ia, e) : t === "mathml" ? Ra.createElementNS(La, e) : n ? Ra.createElement(e, { is: n }) : Ra.createElement(e);
		return e === "select" && r && r.multiple != null && i.setAttribute("multiple", r.multiple), i;
	},
	createText: (e) => Ra.createTextNode(e),
	createComment: (e) => Ra.createComment(e),
	setText: (e, t) => {
		e.nodeValue = t;
	},
	setElementText: (e, t) => {
		e.textContent = t;
	},
	parentNode: (e) => e.parentNode,
	nextSibling: (e) => e.nextSibling,
	querySelector: (e) => Ra.querySelector(e),
	setScopeId(e, t) {
		e.setAttribute(t, "");
	},
	insertStaticContent(e, t, n, r, i, a) {
		let o = n ? n.previousSibling : t.lastChild;
		if (i && (i === a || i.nextSibling)) for (; t.insertBefore(i.cloneNode(!0), n), i !== a && (i = i.nextSibling););
		else {
			za.innerHTML = Fa(r === "svg" ? `<svg>${e}</svg>` : r === "mathml" ? `<math>${e}</math>` : e);
			let i = za.content;
			if (r === "svg" || r === "mathml") {
				let e = i.firstChild;
				for (; e.firstChild;) i.appendChild(e.firstChild);
				i.removeChild(e);
			}
			t.insertBefore(i, n);
		}
		return [o ? o.nextSibling : t.firstChild, n ? n.previousSibling : t.lastChild];
	}
}, Va = /* @__PURE__ */ Symbol("_vtc");
function Ha(e, t, n) {
	let r = e[Va];
	r && (t = (t ? [t, ...r] : [...r]).join(" ")), t == null ? e.removeAttribute("class") : n ? e.setAttribute("class", t) : e.className = t;
}
var Ua = /* @__PURE__ */ Symbol("_vod"), Wa = /* @__PURE__ */ Symbol("_vsh"), Ga = /* @__PURE__ */ Symbol(""), Ka = /(?:^|;)\s*display\s*:/;
function qa(e, t, n) {
	let r = e.style, i = g(n), a = !1;
	if (n && !i) {
		if (t) {
			if (g(t)) for (let e of t.split(";")) {
				let t = e.slice(0, e.indexOf(":")).trim();
				n[t] ?? Ya(r, t, "");
			}
			else for (let e in t) n[e] ?? Ya(r, e, "");
		}
		for (let i in n) {
			i === "display" && (a = !0);
			let o = n[i];
			o == null ? Ya(r, i, "") : $a(e, i, !g(t) && t ? t[i] : void 0, o) || Ya(r, i, o);
		}
	} else if (i) {
		if (t !== n) {
			let e = r[Ga];
			e && (n += ";" + e), r.cssText = n, a = Ka.test(n);
		}
	} else t && e.removeAttribute("style");
	Ua in e && (i && t === n || (e[Ua] = a ? r.display : ""), e[Wa] && (r.display = "none"));
}
var Ja = /\s*!important$/;
function Ya(e, t, n) {
	if (d(n)) n.forEach((n) => Ya(e, t, n));
	else if (n ??= "", t.startsWith("--")) Ja.test(n) ? e.setProperty(t, n.replace(Ja, ""), "important") : e.setProperty(t, n);
	else {
		let r = Qa(e, t);
		Ja.test(n) ? e.setProperty(A(r), n.replace(Ja, ""), "important") : e[r] = n;
	}
}
var Xa = [
	"Webkit",
	"Moz",
	"ms"
], Za = {};
function Qa(e, t) {
	let n = Za[t];
	if (n) return n;
	let r = k(t);
	if (r !== "filter" && r in e) return Za[t] = r;
	r = te(r);
	for (let n = 0; n < Xa.length; n++) {
		let i = Xa[n] + r;
		if (i in e) return Za[t] = i;
	}
	return t;
}
function $a(e, t, n, r) {
	return e.tagName === "TEXTAREA" && (t === "width" || t === "height") && g(r) && n === r;
}
var eo = "http://www.w3.org/1999/xlink";
function to(e, t, n, r, i, a = pe(t)) {
	r && t.startsWith("xlink:") ? n == null ? e.removeAttributeNS(eo, t.slice(6, t.length)) : e.setAttributeNS(eo, t, n) : n == null || a && !me(n) ? e.removeAttribute(t) : e.setAttribute(t, a ? "" : _(n) ? String(n) : n);
}
function no(e, t, n, r, i) {
	if (t === "innerHTML" || t === "textContent") {
		n != null && (e[t] = t === "innerHTML" ? Fa(n) : n);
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
function ro(e, t, n, r) {
	e.addEventListener(t, n, r);
}
function io(e, t, n, r) {
	e.removeEventListener(t, n, r);
}
var ao = /* @__PURE__ */ Symbol("_vei");
function oo(e, t, n, r, i = null) {
	let a = e[ao] || (e[ao] = {}), o = a[t];
	if (r && o) o.value = r;
	else {
		let [n, s] = lo(t);
		r ? ro(e, n, a[t] = mo(r, i), s) : o && (io(e, n, o, s), a[t] = void 0);
	}
}
var so = /(Once|Passive|Capture)$/, co = /^on:?(?:Once|Passive|Capture)$/;
function lo(e) {
	let t, n;
	for (; (n = e.match(so)) && !co.test(e);) t ||= {}, e = e.slice(0, e.length - n[1].length), t[n[1].toLowerCase()] = !0;
	return [e[2] === ":" ? e.slice(3) : A(e.slice(2)), t];
}
var uo = 0, fo = /* @__PURE__ */ Promise.resolve(), po = () => uo ||= (fo.then(() => uo = 0), Date.now());
function mo(e, t) {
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
				e && W(e, t, 5, a);
			}
		} else W(r, t, 5, [e]);
	};
	return n.value = e, n.attached = po(), n;
}
var ho = (e) => e.charCodeAt(0) === 111 && e.charCodeAt(1) === 110 && e.charCodeAt(2) > 96 && e.charCodeAt(2) < 123, go = (e, t, n, r, i, s) => {
	let c = i === "svg";
	t === "class" ? Ha(e, r, c) : t === "style" ? qa(e, n, r) : a(t) ? o(t) || oo(e, t, n, r, s) : (t[0] === "." ? (t = t.slice(1), 1) : t[0] === "^" ? (t = t.slice(1), 0) : _o(e, t, r, c)) ? (no(e, t, r), e.tagName.includes("-") || t !== "value" && t !== "checked" && t !== "selected" || to(e, t, r, c, s, t !== "value")) : e._isVueCE && (vo(e, t) || e._def.__asyncLoader && (/[A-Z]/.test(t) || !g(r))) ? no(e, k(t), r, s, t) : (t === "true-value" ? e._trueValue = r : t === "false-value" && (e._falseValue = r), to(e, t, r, c));
};
function _o(e, t, n, r) {
	if (r) return !!(t === "innerHTML" || t === "textContent" || t in e && ho(t) && h(n));
	if (t === "spellcheck" || t === "draggable" || t === "translate" || t === "autocorrect" || t === "sandbox" && e.tagName === "IFRAME" || t === "form" || t === "list" && e.tagName === "INPUT" || t === "type" && e.tagName === "TEXTAREA") return !1;
	if (t === "width" || t === "height") {
		let t = e.tagName;
		if (t === "IMG" || t === "VIDEO" || t === "CANVAS" || t === "SOURCE") return !1;
	}
	return ho(t) && g(n) ? !1 : t in e;
}
function vo(e, t) {
	let n = e._def.props;
	if (!n) return !1;
	let r = k(t);
	return Array.isArray(n) ? n.some((e) => k(e) === r) : Object.keys(n).some((e) => k(e) === r);
}
var yo = [
	"ctrl",
	"shift",
	"alt",
	"meta"
], bo = {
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
	exact: (e, t) => yo.some((n) => e[`${n}Key`] && !t.includes(n))
}, xo = (e, t) => {
	if (!e) return e;
	let n = e._withMods ||= {}, r = t.join(".");
	return n[r] || (n[r] = ((n, ...r) => {
		for (let e = 0; e < t.length; e++) {
			let r = bo[t[e]];
			if (r && r(n, t)) return;
		}
		return e(n, ...r);
	}));
}, So = /* @__PURE__ */ s({ patchProp: go }, Ba), Co;
function wo() {
	return Co ||= Di(So);
}
var To = ((...e) => {
	let t = wo().createApp(...e), { mount: n } = t;
	return t.mount = (e) => {
		let r = Do(e);
		if (!r) return;
		let i = t._component;
		h(i) || i.render || i.template || (i.template = r.innerHTML), r.nodeType === 1 && (r.textContent = "");
		let a = n(r, !1, Eo(r));
		return r instanceof Element && (r.removeAttribute("v-cloak"), r.setAttribute("data-v-app", "")), a;
	}, t;
});
function Eo(e) {
	if (e instanceof SVGElement) return "svg";
	if (typeof MathMLElement == "function" && e instanceof MathMLElement) return "mathml";
}
function Do(e) {
	return g(e) ? document.querySelector(e) : e;
}
// src/ui/artwork.ts
var Oo = [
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
], ko = [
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
], Ao = ko.length, jo = [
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
function Mo(e) {
	let t = typeof e == "string" && /^#[a-f0-9]{6}$/i.test(e) ? [
		e,
		e,
		e
	] : jo[Number(e)];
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
function No(e, t, n, r = -1) {
	let i = e.getContext("2d");
	if (!i || !e.width || !e.height) return;
	let a = Mo(r), o = (Math.trunc(t) % Ao + Ao) % Ao, s = 1e3, c = s * e.height / e.width, l = Math.PI * 2;
	if (i.save(), i.globalAlpha = 1, i.setTransform(e.width / s, 0, 0, e.width / s, 0, 0), o >= Oo.length) {
		Po(i, o, n, s, c, a), i.restore();
		return;
	}
	let [u, d, f, p, m, h] = Oo[o][+!!n].map(a), g = i.createLinearGradient(0, 0, s * .3, c);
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
	if (o === 0) for (let e = -1; e <= v; e++) {
		i.save(), i.translate(e % 2 ? s : 0, (e + .48) * y), i.scale(e % 2 ? -1 : 1, y / 520);
		let t = i.createLinearGradient(0, 130, s, -180);
		t.addColorStop(0, p), t.addColorStop(.36, f), t.addColorStop(.63, h), t.addColorStop(.87, f), t.addColorStop(1, p), i.beginPath(), i.moveTo(-50, 100), i.bezierCurveTo(340, -440, 610, 370, 1050, -230), i.lineTo(1050, 55), i.bezierCurveTo(580, 450, 370, -530, -50, 380), i.closePath(), i.globalAlpha = n ? .37 : .58, i.fillStyle = t, i.fill();
		for (let e = 0; e <= 28; e++) {
			let t = e / 28;
			i.beginPath(), i.moveTo(-50, 100 + 280 * t), i.bezierCurveTo(340 + 30 * t, -440 - 90 * t, 610 - 30 * t, 370 + 80 * t, 1050, -230 + 285 * t), i.strokeStyle = e % 7 ? h : e % 14 ? m : h, i.globalAlpha = (e % 7 ? .25 : .75) * (n ? .56 : 1), i.lineWidth = e % 7 ? .9 : 2.8, i.stroke();
		}
		i.restore();
	}
	else if (o === 1) for (let e = 0; e < v; e++) {
		i.save(), i.translate(e % 2 ? 1030 : -30, (e + .52) * y), i.scale(e % 2 ? -1 : 1, y / 600);
		for (let t = 0; t < 7; t++) {
			i.save(), i.rotate((t - 3) * .245 + .09 * Math.sin(e * 2));
			let r = 685 + 155 * Math.cos(t * 1.3 + e), a = i.createLinearGradient(0, -155, 60, 112);
			a.addColorStop(0, h), a.addColorStop(.31, t % 2 ? f : p), a.addColorStop(.78, t % 3 ? d : m), a.addColorStop(1, u), i.beginPath(), i.moveTo(0, 0), i.bezierCurveTo(r * .26, -90, r * .77, -264, r, -61), i.bezierCurveTo(r * .88, 166, r * .43, 134, 0, 0), i.globalAlpha = n ? .33 : .54, i.fillStyle = a, i.fill(), i.strokeStyle = h, i.lineWidth = 1.5, i.stroke(), i.restore();
		}
		i.restore();
	}
	else if (o === 2) for (let e = 0; e < v; e++) {
		let t = y * (e + .38), r = e % 2 ? 730 : 270, a = Math.min(88, y * .13);
		_(i, r, t, a * 2.7, m, .48), i.beginPath(), i.arc(r, t, a, 0, l), i.fillStyle = n ? m : h, i.globalAlpha = n ? .54 : .88, i.fill();
		for (let n = 0; n < 4; n++) {
			let r = t + y * (.038 + .112 * n), a = i.createLinearGradient(0, r - y * .13, 0, r + y * .3);
			a.addColorStop(0, n % 2 ? f : p), a.addColorStop(.57, d), a.addColorStop(1, u + "00"), i.beginPath();
			for (let t = 0; t <= s; t += 2) {
				let a = t * .006 + e * 2.1 + n * 1.76, o = Math.sin(a) + .39 * Math.sin(a * 2.8) + .13 * Math.cos(a * 8.6) + .044 * Math.sin(a * 23) + .014 * Math.cos(a * 61);
				i.lineTo(t, r + y * .089 * o);
			}
			i.lineTo(s, r + y * .31), i.lineTo(0, r + y * .31), i.closePath(), i.globalAlpha = .45 + n * .1, i.fillStyle = a, i.fill();
		}
	}
	else for (let e = 0; e < v; e++) {
		i.save(), i.translate(e % 2 ? 815 : 185, (e + .56) * y), i.rotate((e % 2 ? 1 : -1) * .39), i.scale(1, Math.min(.85, y / 1050));
		for (let e = 0; e < 4; e++) {
			let t = 235 + 158 * e, r = i.createLinearGradient(-t, 0, t, 0);
			r.addColorStop(0, p), r.addColorStop(.28, f), r.addColorStop(.5, h), r.addColorStop(.76, e % 2 ? p : m), r.addColorStop(1, f), i.beginPath(), i.arc(0, 0, t, 0, l), i.arc(0, 32, t - 100, l, 0, !0), i.closePath(), i.globalAlpha = n ? .29 : .52, i.fillStyle = r, i.fill("evenodd");
			for (let e of [
				0,
				9,
				16
			]) i.beginPath(), i.arc(0, 0, t + e, 0, l), i.lineWidth = e ? 1 : 3, i.strokeStyle = e ? h : r, i.stroke();
		}
		i.restore();
	}
	i.restore();
}
function Po(e, t, n, r, i, a) {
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
				e.restore();
			}
		}
		let c = u(2, Math.ceil((i - t) / 190));
		for (let n = 0; n < c; n++) {
			let a = t * 1.04 + n * (i - t) / c, l = (e) => a + 48 * s(.006 * e + n * 2) + 15 * o(.011 * e - n), u = v("#477796", "#061726");
			e.beginPath();
			for (let t = 0; t <= r; t += 5) e.lineTo(t, l(t));
			e.lineTo(r, i), e.lineTo(0, i), S(y(a - 70, a + 185, u, v("#ccdee0", "#2d435b")), .94);
			for (let t = 0; t < r; t += _(8, 23)) {
				let r = _(15, 60) * (1 + .65 * n / c), i = l(t) + 10;
				for (let n = 0; n < 3; n++) {
					let a = r * (.095 + .039 * n);
					e.beginPath(), e.moveTo(t, i - r * (1 - n * .23)), e.lineTo(t - a, i - r * (.48 - n * .25)), e.lineTo(t + a, i - r * (.48 - n * .25)), S(u, .88);
				}
			}
		}
	} else if (t === 17) {
		b(v("#a0e8f0", "#104252"), v("#98c2e2", "#0c1e40"), v("#ddcff0", "#20123c"));
		for (let e = 0; e < 190 * p; e++) {
			let e = _(.7, 4);
			w(g() * r, g() * i, e, e, v("#ebffff", "#d2e6e6"), _(.12, .55));
		}
		for (let t = 0; t < Math.max(3, Math.ceil(i / 290)); t++) {
			let n = (t % 2 ? .75 : .24) * r + _(-75, 75), a = l(i * .37, 235) + t * 275, o = (t % 3 == 0 ? 1.19 : _(.5, .91)) * f, c = t % 2 ? v("#95ffff", "#7be6e6") : v("#ffd5f1", "#e6bbd7");
			x(n, a, o * 235, c, .26), e.save(), e.translate(n, a), e.rotate(t % 2 ? .34 : -.28), e.scale(o, o);
			for (let t = -7; t <= 7; t++) {
				e.beginPath();
				let n = _(180, 382);
				for (let r = 0; r <= 1; r += .014) e.lineTo(t * 13 * (1 - r * .58) + s(r * 10 + t * .37) * 26 * r + s(r * 26 + t) * 6, r * n);
				C(y(0, n, c, c + "00"), .72, t % 3 ? 2 : 7);
			}
			e.beginPath(), e.moveTo(-138, 0), e.bezierCurveTo(-145, -193, 145, -193, 138, 0);
			for (let t = 0; t < 12; t++) e.quadraticCurveTo(126 - t * 23, 30, 115 - t * 23, 0);
			S(y(-148, 18, v("#ffffff", "#e6e6e6"), c, v("#8d7acc", "#40348c")), .65), C(v("#f1ffff", "#d7e6e6"), .84, 3);
			for (let t = -5; t <= 5; t++) e.beginPath(), e.moveTo(0, -142), e.bezierCurveTo(t * 19, -120, t * 26, -42, t * 23, 0), C(c, .64, 2.4);
			w(-40, -103, 37, 10, v("#ffffff", "#e6e6e6"), .5, -.41), e.restore();
		}
	} else if (t === 18) {
		b(v("#def1f2", "#14213c"), v("#b5c3d9", "#193e5b"), v("#fff1ce", "#0d1d29"));
		for (let t = -1; t < i / 64 + 3; t++) for (let n = -1; n < 5; n++) {
			let r = (2 * n + (t & 1)) * 128, i = t * 64, a = g() < .2 ? v("#91c5bd", "#234c5f") : v("#a1b5d5", "#1e314b");
			e.beginPath(), e.arc(r, i, 128, c, d), S(y(i - 128, i, a, v("#edf5f0", "#0b1729")), .9);
			for (let t = 0; t < 8; t++) e.beginPath(), e.arc(r, i, 125 - t * 15, c, d), C(t === 0 ? v("#ffd48d", "#e6ba73") : v("#ffffff", "#a7cbd5"), t === 0 ? .85 : .46, t === 0 ? 4 : 2.5);
		}
		for (let e = 0; e < p * 460; e++) T(g() * r, g() * i, _(2, 14), 0, v("#ffedc6", "#e6d4ad"), .48, 1.2);
	} else if (t === 19) {
		b(v("#abd0ef", "#1d1e3d"), v("#ffe0da", "#4f3b52"), v("#fbeac5", "#163043")), n && E(i);
		for (let e = 0; e < 4 * p; e++) {
			let e = g() * r, t = g() * i;
			for (let r = 0; r < 9; r++) w(e + _(-130, 130), t + _(-20, 20), _(54, 136), _(12, 29), v("#fff7ec", "#e6ddd3"), n ? .06 : .21);
		}
		let t = i * .78;
		for (let n = 0; n < 5; n++) {
			e.beginPath();
			for (let a = 0; a <= r; a += 4) e.lineTo(a, t + (i - t) * n * .23 + f * (56 * s(a * .006 + n) + 24 * o(a * .015 + n * 2)));
			e.lineTo(r, i + 90), e.lineTo(0, i + 90), S(v("#699f92", "#102034"), .22 + n * .12);
		}
		for (let t = 0; t < u(3, Math.ceil(i / 335)); t++) {
			let r = [
				640,
				204,
				882,
				392
			][t % 4] + _(-54, 54), a = t === 0 ? l(204, i * .3) : t * 302 + 68, o = (t % 3 == 0 ? 1 : _(.31, .69)) * f;
			e.save(), e.translate(r, a), e.scale(o, o), T(-21, 104, 7, 41, v("#6a5566", "#503b4d"), .7, 2), T(21, 104, -7, 41, v("#6a5566", "#503b4d"), .7, 2), e.globalAlpha = .96, e.fillStyle = v("#9d6a56", "#3c212c"), e.fillRect(-15, 143, 30, 22), e.fillStyle = v("#ffd7a7", "#e6bd8d"), e.fillRect(-17, 143, 34, 4);
			for (let r = 6; r > 0; r--) {
				let i = r * 17;
				e.beginPath(), e.moveTo(0, -115), e.bezierCurveTo(-i * 1.5, -115, -i * 1.11, 31, -i * .23, 112), e.lineTo(i * .23, 112), e.bezierCurveTo(i * 1.11, 31, i * 1.5, -115, 0, -115), S(r % 2 ? y(-105, 112, v("#ffefbc", "#e6d5a3"), v("#fffce0", "#e6e3c7"), v("#e7b47e", "#cd9b65")) : y(-105, 112, v("#ffad90", "#e69477"), t % 2 ? v("#6298b5", "#487f9c") : v("#e36574", "#ca4c5a"), v("#b04d69", "#96334f")), n ? .71 : .99);
			}
			e.restore();
		}
	} else if (t === 4) {
		b(v("#aec5e1", "#0f193d"), v("#c5ebe8", "#0e3a4d"), v("#f0ecfb", "#1d224c")), E(m);
		for (let t = 0; t < 3; t++) {
			let n = [
				v("#84ffcb", "#6ae6b1"),
				v("#bcb6ff", "#a29de6"),
				v("#5ee9f9", "#44cfdf")
			][t], i = l(450, m * .84), a = t * 2.1, c = (e) => m * (.42 + t * .14) + i * (.18 * s(e * .006 + a) + .07 * o(e * .011 - a));
			e.beginPath();
			for (let t = 0; t <= r; t += 4) e.lineTo(t, c(t));
			for (let t = r; t >= 0; t -= 4) e.lineTo(t + i * .15, c(t) - i * .65);
			S(y(m * .03, m * .82, n + "00", n + "22", n + "99"), .66);
			for (let e = 0; e <= r; e += 3) {
				let t = c(e), r = i * _(.29, .81);
				T(e, t, r * .18, -r, y(t - r, t, n + "00", n), _(.05, .32), 2.6);
			}
		}
		let t = v("#7392b9", "#081628");
		for (let n = 0; n < 3; n++) {
			e.beginPath();
			for (let t = 0; t <= r; t += 5) {
				let i = t * .018 + n * 2, a = Math.abs(t / r - .54) * .48 + .045 * s(i) + .02 * o(i * 2.1) + .014 * g();
				e.lineTo(t, m * (.88 + n * .06 - a));
			}
			e.lineTo(r, m), e.lineTo(0, m), S(t, .4 + n * .17);
		}
		O(m, 480, v("#92d0dc", "#105e68"), v("#bdffff", "#a4e6e6"));
		for (let e = 0; e < 14 * p; e++) w(g() * r, _(m, i), _(40, 180), _(2, 14), t, .42);
	} else if (t === 5) {
		let t = v("#ffb5b8", "#7a365a"), n = v("#ffda96", "#cf684a");
		b(v("#d9d3f7", "#2d2245"), t, v("#9ddde8", "#224967"), v("#c9eff2", "#162f4b")), x(710, m, 530, n, .8), D(710, m * .76, l(102, m * .28), v("#ffd59d", "#e6bb83"));
		for (let e = 0; e < 24; e++) w(g() * r, m * g(), _(30, 220), _(.5, 5), v("#fff7e2", "#e6ddc9"), _(.08, .34), -.035);
		O(m, 710, v("#a2d7e0", "#20294e"), v("#fff2b3", "#e6d99a"));
		for (let t = 0; t < 6 * p; t++) {
			let t = _(m, i);
			e.beginPath(), e.moveTo(-10, t), e.bezierCurveTo(300, t - 88, 720, t + 74, 1030, t - 98), e.lineTo(1030, t + 180), e.lineTo(-10, t + 180), S(y(t - 90, t + 160, v("#c2eeff", "#3d829a"), v("#ffffff00", "#e6e6e600")), .46), C(v("#fff4e2", "#e6dbc9"), .45, 1.4);
		}
		for (let t = 0; t < 9; t++) {
			let t = _(64, 455), n = _(.26, .78) * m, r = _(6, 17);
			e.beginPath(), e.moveTo(t - r, n - 4), e.quadraticCurveTo(t - 4, n - 6, t, n), e.quadraticCurveTo(t + 4, n - 9, t + r, n - 10), C(v("#986a7d", "#e5cab7"), .69, 1.6);
		}
	} else if (t === 6) {
		b(v("#adc4e9", "#0a102c"), v("#e9dbf9", "#301f46"), v("#c6eaf8", "#10304a")), E(i);
		let t = l(i * .25, 540);
		x(670, t, 580, v("#fff0e1", "#776de1"), .42);
		for (let n = 0; n < 420 * p; n++) {
			let r = _(18, Math.hypot(700, i - t)), a = g() * d, c = _(.07, 1.6);
			e.beginPath(), e.arc(670, t, r, a, a + c), C(n % 5 ? v("#edfcff", "#d4e3e6") : v("#ffdea4", "#e6c48b"), _(.17, .85), _(.6, 2)), n % 6 == 0 && w(670 + r * o(a), t + r * s(a), 2, 2, v("#ffffff", "#e6e6e6"), .91);
		}
	} else if (t === 7) {
		b(v("#fef3dd", "#322544"), v("#d2e9d7", "#1e3d44"), v("#b4dbc7", "#0e2931"));
		let t = v("#6a9a7f", "#60a77f");
		for (let e = 0; e < 29 * p; e++) x(g() * r, g() * i, _(72, 150), e % 2 ? v("#fbd077", "#e1b75e") : v("#fff5c8", "#e6dcaf"), n ? .08 : .3);
		for (let a = 0; a < 135 * p; a++) {
			let c = g() * r, l = g() * i, u = _(6, 31), f = 60 * s(l * .008) + 50;
			e.beginPath(), e.moveTo(c, l), e.quadraticCurveTo(c + f, l + u * 3, c + f * .5, l + u * 10), C(t, .47, u * .058), w(c + f * .66, l + u * 4, u * .35, u * 1.32, t, .4, .83);
			let p = [
				v("#fa9391", "#e07a78"),
				v("#fbf8ee", "#e1ded4"),
				v("#f3c36e", "#daa955"),
				v("#d7b5fb", "#bd9ce2")
			][a % 4];
			for (let e = 0; e < 6; e++) {
				let t = e * d / 6 + a;
				w(c + u * .57 * o(t), l + u * .4 * s(t), u * .52, u * .31, p, n ? .48 : .78, t);
			}
			w(c, l, u * .26, u * .19, v("#b16e4c", "#975532"), .82), w(c - u * .06, l - u * .09, u * .14, u * .09, v("#ffdc73", "#e6c259"), .92);
		}
	} else if (t === 8) {
		let t = v("#ffc98e", "#884d32"), n = v("#de988a", "#683748");
		b(v("#e6e1f9", "#2d2244"), v("#ffe9c8", "#452b3c"), t), D(323, m * .5, l(95, m * .31), v("#fff1bd", "#e6d7a4"));
		let a = u(4, Math.round(i / 198)), c = i / a;
		for (let l = 0; l < a; l++) {
			let a = (l + 1) * c, u = _(0, d);
			for (let d = 0; d < 10; d++) {
				e.beginPath();
				for (let t = 0; t <= r; t += 5) {
					let n = t * .004 + u;
					e.lineTo(t, a + c * (.44 * s(n) + .15 * o(2 * n) + .033 * d + .02 * d * s(n)));
				}
				d === 0 ? (e.lineTo(r, i + c), e.lineTo(0, i + c), S(y(a - c * .52, a + c * .75, l % 2 ? n : t, v("#ffefc3", "#5c3b52"), l % 2 ? t : n), 1)) : C(v("#fff2d3", "#e6d8b9"), .45 / d ** .65, d === 1 ? 2.1 : 1);
			}
		}
	} else if (t === 9 || t === 11) {
		let a = t === 11, o = a ? v("#6689af", "#19486b") : v("#5b9394", "#407a78"), s = a ? v("#eeffff", "#d4e6e6") : v("#edffec", "#d4e6d3");
		b(v("#daf1ec", "#10393f"), o, v("#b7e0dc", "#13273f"));
		let c = a ? 162 : 106, l = (e, t) => ({
			x: (e + g() * .86) * c,
			y: (t + g() * .86) * c
		}), u = Array.from({ length: Math.ceil(i / c) + 6 }, (e, t) => Array.from({ length: Math.ceil(r / c) + 6 }, (e, n) => l(n - 3, t - 3)));
		for (let t = 2; t < u.length - 2; t++) for (let r = 2; r < u[t].length - 2; r++) {
			let i = u[t][r], l = c * 1.6, d = [
				[-l, -l],
				[l, -l],
				[l, l],
				[-l, l]
			];
			for (let e = t - 2; e <= t + 2; e++) for (let t = r - 2; t <= r + 2; t++) {
				let n = u[e][t], r = n.x - i.x, a = n.y - i.y;
				if (i === n) continue;
				let o = ([e, t]) => e * r + t * a - (r * r + a * a) * .5, s = [];
				for (let e = 0; e < d.length; e++) {
					let t = d[e], n = d[(e + 1) % d.length], r = o(t), i = o(n);
					r <= 0 && s.push(t), r > 0 != i > 0 && s.push([t[0] + (n[0] - t[0]) * r / (r - i), t[1] + (n[1] - t[1]) * r / (r - i)]);
				}
				d = s;
			}
			let f = a ? _(.52, .95) : 1, p = (t) => {
				e.beginPath();
				for (let [n, r] of d) e.lineTo(i.x + n * f, i.y + r * f + t);
				e.closePath();
			};
			a && (p(11), S(v("#70cad3", "#56b0b9"), .53)), p(0), S(y(i.y - c * .6, i.y + c * .55, s, a ? v("#8fcdfb", "#76b3e1") : v("#9dd7b5", "#83bd9c")), (n ? .35 : .85) * _(.52, 1)), C(a ? s : o, a ? .47 : .55, a ? 2 : 1.7), a || (p(2), C(s, .5, .76));
		}
	} else if (t === 10) {
		b(v("#bed9e9", "#132335"), v("#e0deee", "#2f2643"), v("#9fc1db", "#0e1b2c"));
		for (let e = 0; e < 60 * p; e++) {
			let t = g() * r, a = g() * i, o = _(8, 77), s = [
				v("#fffcef", "#e6e3d5"),
				v("#7acdff", "#60b3e6"),
				v("#ffae83", "#e69569"),
				v("#fe758e", "#e55c74")
			][e % 4];
			x(t, a, o * 2, s, .25), w(t, a, o, o, s, n ? .14 : .29), C(s, .32, 1.1);
		}
		for (let e = 0; e < 240 * p; e++) {
			let e = g() * r, t = g() * i, n = _(12, 98);
			T(e, t, -n * .28, n, v("#dcf2ff", "#c2d8e6"), .36, 1.3);
			let a = _(2, 11);
			w(e, t, a * .82, a * 1.15, y(t - a, t + a, v("#355a75", "#1c415c"), v("#f5fdff", "#dce4e6")), .45, .31), w(e - a * .25, t - a * .67, a * .32, a * .19, v("#ffffff", "#e6e6e6"), .8, -.4);
		}
	} else if (t === 12) {
		b(v("#a4dbd7", "#15404c"), v("#d4d2ec", "#323256"), v("#a5cdde", "#17374b"));
		let t = [
			v("#c6e2f5", "#adc9dc"),
			v("#77b4bf", "#5e9ba6"),
			v("#feedc5", "#e5d4ac"),
			v("#e1b5e6", "#c89ccc"),
			v("#adeacb", "#94d1b1")
		];
		for (let e = 0; e < 1500 * p; e++) w(g() * r, g() * i, _(5, 54), _(1, 7), t[e % 5], _(.08, .31), _(-.16, .16));
		for (let t = 0; t < 15 * p; t++) {
			let a = g() * r, c = g() * i, l = _(34, 97);
			if (w(a + 4, c + 8, l, l * .48, v("#25565e", "#0c3c44"), .29), e.beginPath(), e.moveTo(a, c), e.ellipse(a, c, l, l * .46, -.19, .33, d), S(y(c - l * .46, c + l * .46, v("#adce91", "#94b478"), v("#308576", "#176b5d")), .82), C(v("#e1f7aa", "#c8dd90"), .75, 1.4), t % 3 == 0) {
				for (let e = 0; e < 9; e++) {
					let t = (e - 4) * .36;
					w(a + s(t) * l * .31, c - o(t) * l * .29, l * .125, l * .36, e % 2 ? v("#f6b1cc", "#dd97b2") : v("#ffedee", "#e6d4d4"), n ? .62 : .92, t);
				}
				w(a, c, l * .15, l * .065, v("#ffd87e", "#e6bf65"), .9);
			}
		}
	} else if (t === 13) {
		b(v("#b6b6eb", "#121530"), v("#f8c5d4", "#452449"), v("#9dc7f1", "#0e2843")), D(653, m * .48, l(115, m * .42), v("#ff81aa", "#e66891")), O(m, 650, v("#98b7e5", "#111732"), v("#ffd4f6", "#e6badd"));
		for (let t = 0; t < 3; t++) for (let n = -10; n < r;) {
			let a = _(18, 61), o = (.14 + .54 * Math.abs(n / r - .65) + .25 * g()) * l(490, m) * (.99 - t * .18), s = m - o, c = g() < .5 ? v("#4cf3ff", "#32dae6") : v("#ff74a7", "#e65a8d");
			e.globalAlpha = .9, e.fillStyle = y(s, m, v("#878bc2", "#0e132a"), v("#b9c8ea", "#2f3357")), e.fillRect(n, s, a, o), T(n, s, a, 0, c, .83, 2.2), g() < .4 && T(n + 3, s, 0, o, c, .85, 1.6);
			for (let e = n + 6; e < n + a - 4; e += 8) for (let t = s + 9; t < m - 5; t += 10) g() < .42 && T(e, t, 3, 0, g() < .5 ? c : v("#ffebb5", "#e6d29c"), .72, 2);
			if (t === 2) {
				let e = _(m + 60, i);
				T(n + a * .5, m, 0, e - m, y(m, e, c, c + "00"), .29, a * .66);
				for (let t = 0; t < 32; t++) T(n + g() * a, _(m, e), _(3, 18), 0, c, .47, 1.4);
			}
			n += a + _(1, 6);
		}
	} else if (t === 14) {
		b(v("#fbf9dc", "#102a2f"), v("#d0eace", "#1f443a"), v("#b6dcc5", "#152931"));
		for (let t = 0; t < 12; t++) {
			let n = g() * r, a = _(-.17, .17), c = _(7, 24), l = v("#579978", "#091f20");
			T(n, 0, i * a, i, l, .28 + t * .044, c), T(n - c * .28, 0, i * a, i, v("#d6ee9d", "#bcd483"), .27, c * .16);
			for (let t = _(10, 180); t < i; t += _(156, 298)) {
				let r = n + a * t, i = g() < .5 ? -1 : 1;
				T(r - c * .62, t, c * 1.24, 0, l, .88, 6), T(r - c * .61, t - 4, c * 1.22, 0, v("#eaf1b2", "#d1d798"), .55, 2), e.beginPath(), e.moveTo(r, t), e.quadraticCurveTo(r + i * 68, t - 94, r + i * 203, t - 104), C(l, .64, 2.6);
				for (let n = 0; n < 9; n++) {
					let a = _(-1.33, 1.04), c = _(35, 123), u = r + i * (46 + n * 15), d = t - 62 - n * 4.5;
					e.beginPath(), e.moveTo(u, d), e.quadraticCurveTo(u + i * c * .5, d - 24, u + i * o(a) * c, d + s(a) * c), e.quadraticCurveTo(u + i * c * .47, d + 9, u, d), S(n % 3 ? l : v("#8fb270", "#51794e"), _(.4, .9));
				}
			}
		}
	} else {
		b(v("#bfcef8", "#0e1629"), v("#f4d9ed", "#473255"), v("#c6ddfb", "#1d3861")), E(i * .72), D(700, m * .54, 102 * f, v("#fceac5", "#e3d1ac"));
		let t = u(2, Math.ceil(i / 225));
		for (let n = 0; n < t; n++) {
			let a = (1.36 + n) * i / t, c = n * 2.33, u = v("#fff9ee", "#9b8fb5"), d = v("#c6d8fb", "#243357"), f = (e) => a + s(e * .006 + c) * 68 + o(e * .019 + c) * 31;
			for (let e = 0; e < 27; e++) {
				let e = g() * r;
				x(e, f(e), _(46, 146), u, .25);
			}
			e.beginPath(), e.moveTo(-130, a);
			for (let t = -130; t < 1100;) {
				let n = t + _(36, 122), r = l(f(t), f(n)) - _(6, 49);
				e.bezierCurveTo(t + 4, r, n - 14, r, n, f(n)), t = n;
			}
			e.lineTo(1200, a + 270), e.lineTo(-130, a + 270), S(y(a - 125, a + 260, u, d, d + "00"), .88), e.save(), e.clip();
			for (let e = 0; e < 50; e++) {
				let t = g() * r;
				x(t, f(t) + _(15, 96), _(42, 132), e % 3 ? d : u, .38);
			}
			e.restore();
		}
	}
}
function Fo(e, t) {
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
		let p = Number.isInteger(e) && e >= 0 && e < Ao ? e : 0, m = Math.min(d, Math.ceil(n * 1.18 * u));
		if (m === d) return No(t, p, r, a), u;
		let h = document.createElement("canvas");
		h.width = h.height = m, No(h, p, r, a);
		let g = document.createElement("canvas");
		g.width = g.height = 12;
		let _ = g.getContext("2d");
		_.imageSmoothingQuality = "high", _.drawImage(h, 0, 0, 12, 12), f.drawImage(g, 0, 0, d, d);
		let v = Math.floor((d - m) / 2), y = Math.min(m * .09, v);
		if (y > 0) {
			let e = h.getContext("2d"), t = e.createLinearGradient(0, 0, 0, m);
			t.addColorStop(0, "transparent"), t.addColorStop(y / m, "black"), t.addColorStop(1 - y / m, "black"), t.addColorStop(1, "transparent"), e.globalCompositeOperation = "destination-in", e.fillStyle = t, e.fillRect(0, 0, m, m);
		}
		return f.drawImage(h, v, v), u;
	}
	return {
		paint: s,
		position: a,
		layout: o
	};
}
// src/ui/ArtMenu.vue?vue&type=script&setup=true&lang.ts
var Io = [
	"title",
	"aria-label",
	"aria-expanded"
], Lo = ["aria-label"], Ro = { class: "art-head" }, zo = ["aria-label"], Bo = { class: "art-colors" }, Vo = [
	"title",
	"aria-label",
	"aria-pressed"
], Ho = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, Uo = { class: "art-swatches" }, Wo = [
	"aria-label",
	"title",
	"aria-pressed",
	"onClick"
], Go = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, Ko = { class: "art-head art-background-head" }, qo = { key: 0 }, Jo = ["title"], Yo = ["checked", "aria-label"], Xo = { key: 0 }, Zo = {
	key: 1,
	class: "art-gallery"
}, Qo = ["aria-pressed", "onClick"], $o = { class: "art-preview" }, es = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, ts = /* @__PURE__ */ tr({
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
				if (n !== null && Number.isInteger(+n) && +n >= 0 && +n < t) return +n;
			} catch {}
			return n;
		}, a = (e, t) => {
			try {
				t < 0 ? localStorage.removeItem(e) : localStorage.setItem(e, String(t));
			} catch {}
		}, o = /* @__PURE__ */ U(i("journal-art", ko.length, 0)), s = /* @__PURE__ */ U(i("art-accent", jo.length, -1)), c = /* @__PURE__ */ U(n.lang), l = {
			ja: "潮の絹|磁器の花|霧の山|星環|オーロラ|夕日の湾|星の軌跡|花の草原|砂丘|青磁|雨の窓|流氷|睡蓮|ネオン港|竹林|月と雲海|雪峰と松林|深海のクラゲ|青海波|熱気球".split("|"),
			es: "Seda marina|Porcelana|Niebla|Órbitas|Aurora|Ocaso|Estelas|Pradera|Dunas|Celadón|Lluvia|Témpanos|Nenúfares|Neón|Bambú|Mar de nubes|Pinos alpinos|Medusas|Seigaiha|Globos".split("|"),
			pt: "Seda das marés|Porcelana|Neblina|Órbitas|Aurora|Pôr do sol|Rastros|Prado|Dunas|Celadon|Chuva|Gelo|Nenúfares|Néon|Bambu|Mar de nuvens|Pinhal alpino|Medusas|Seigaiha|Balões".split("|"),
			fr: "Soie marine|Porcelaine|Brume|Orbites|Aurore|Crépuscule|Étoiles|Prairie|Dunes|Céladon|Pluie|Banquise|Nénuphars|Néons|Bambou|Mer de nuages|Pins alpins|Méduses|Seigaiha|Montgolfières".split("|"),
			ru: "Шёлк|Фарфор|Туман|Орбиты|Сияние|Закат|Звёзды|Луг|Дюны|Селадон|Дождь|Льдины|Кувшинки|Неон|Бамбук|Облака|Горные сосны|Медузы|Сэйгайха|Аэростаты".split("|")
		}, u = ja(() => r[c.value.split("-")[0]] || r.en), d = matchMedia("(prefers-color-scheme: dark)"), f = /* @__PURE__ */ U(!1), p = /* @__PURE__ */ U(!1), m = /* @__PURE__ */ U(!1), h = /* @__PURE__ */ U(), g = /* @__PURE__ */ U(), _ = /* @__PURE__ */ U(!!i("art-follow", 2, 1)), v = ja(() => {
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
			return e[c.value.split("-")[0]] || e.en;
		}), y = /* @__PURE__ */ U(""), b = /* @__PURE__ */ U("-1"), x = /* @__PURE__ */ U("");
		try {
			let e = t.customColorKey && localStorage.getItem(t.customColorKey) || "";
			/^#[a-f0-9]{6}$/i.test(e) && (x.value = e);
		} catch {}
		function S() {
			let e = jo[0][Number(f.value)];
			if (!CSS.supports("color", "AccentColor")) return e;
			let t = document.createElement("span");
			t.style.cssText = "position:fixed;visibility:hidden;color:AccentColor!important", n.append(t);
			let r = getComputedStyle(t).color;
			t.remove();
			let i = r.match(/^rgb\((\d+), (\d+), (\d+)\)$/);
			if (!i) return e;
			let a = i.slice(1).map(Number), o = a[0] * .299 + a[1] * .587 + a[2] * .114, s = f.value ? Math.max(0, (166 - o) / (255 - o || 1)) : Math.max(0, 1 - 105 / (o || 1));
			return "#" + a.map((e) => Math.round(e * (1 - s) + (f.value ? 255 : 0) * s).toString(16).padStart(2, "0")).join("");
		}
		function C() {
			c.value = n.lang;
			let e = getComputedStyle(n).colorScheme.replace(/\bonly\b/g, "").trim();
			f.value = e === "dark" || e !== "light" && d.matches, p.value = (n.dataset.mode || n.dataset.theme) === "oled", y.value = S();
			let t = x.value || (s.value < 0 ? y.value : jo[s.value][Number(f.value)]);
			n.style.setProperty("--art-accent", t), b.value = _.value ? x.value || (s.value < 0 ? t : String(s.value)) : "-1", n.dataset.artColor !== b.value && (n.dataset.artColor = b.value), window.dispatchEvent(new Event("palette-updated")), m.value && pn(k);
		}
		function w(e) {
			_.value = e, a("art-follow", Number(e)), C();
		}
		function T() {
			_.value = !0, a("art-follow", 1), E(-1), D(0);
		}
		function E(e) {
			x.value = "", s.value = e, a("art-accent", e), C(), window.dispatchEvent(new Event("art-color"));
		}
		function D(e) {
			o.value = e, n.dataset.artwork = String(e), a("journal-art", e), window.dispatchEvent(new Event("art-background"));
		}
		function O(e) {
			x.value = e.detail || "", s.value = -1, a("art-accent", -1), C();
		}
		window.addEventListener("custom-accent", O);
		function k() {
			if (p.value) return;
			let e = String(f.value) + ":" + b.value;
			h.value?.querySelectorAll(".art-gallery canvas").forEach((t, n) => {
				t.dataset.variant !== e && (No(t, n, f.value, b.value), t.dataset.variant = e);
			});
		}
		function ee() {
			if (!m.value || !h.value || !g.value) return;
			let e = g.value.getBoundingClientRect(), t = h.value;
			t.style.zoom = String(1 / (document.body.currentCSSZoom || 1));
			let n = t.currentCSSZoom || 1;
			t.style.left = Math.max(4, Math.min((innerWidth - 4) / n, e.right / n + 24) - t.offsetWidth) + "px", t.style.top = Math.max(8, Math.min((innerHeight - 8) / n - t.offsetHeight, e.bottom / n + 10)) + "px";
		}
		let A = matchMedia("(prefers-reduced-motion: reduce)"), te = [{
			opacity: 0,
			transform: "translateY(-8px) scale(.95)"
		}, {
			opacity: 1,
			transform: "none"
		}], ne, j = !1;
		async function M() {
			let e = h.value;
			if (e?.open && !j) {
				if (j = !0, e.classList.add("art-closing"), !A.matches) {
					let { opacity: t, transform: n } = getComputedStyle(e);
					ne?.cancel(), await e.animate([{
						opacity: t,
						transform: n
					}, te[0]], {
						duration: 145,
						easing: "ease-in"
					}).finished.catch(() => {});
				}
				e.close(), e.classList.remove("art-closing"), j = !1;
			}
		}
		function re(e) {
			let t = h.value;
			if (!t?.open || A.matches) return;
			let n = t.querySelector(e)?.getBoundingClientRect();
			n && pn(() => {
				let r = t.querySelector(e);
				if (!r || !t.open) return;
				let i = r.getBoundingClientRect();
				if (!i.width || !i.height) return;
				let a = n.left - i.left, o = n.top - i.top;
				r.animate([{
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
		Nn(s, () => re(".art-colors .art-marker")), Nn(o, () => re(".art-gallery .art-marker"));
		let ie = matchMedia("(prefers-reduced-transparency: reduce)"), ae = matchMedia("(forced-colors: active)"), oe;
		function ce() {
			let e = oe;
			oe = void 0, h.value && delete h.value.dataset.glass, e?.destroy();
		}
		function le() {
			let e = h.value;
			if (!e?.open || j || A.matches || ie.matches || ae.matches) {
				ce();
				return;
			}
			let t = window.liquidGL;
			if (!t || n.dataset.optics !== "liquid") return;
			if (oe) {
				oe.renderer?.captureSnapshot();
				return;
			}
			let r = document.querySelector(".hh-sky canvas");
			if (r) try {
				let n = t({
					target: "dialog.art-popup[open] > .art-pane",
					snapshot: ".hh-sky",
					resolution: Math.min(2, r.width / Math.max(1, r.clientWidth)),
					zIndex: 1,
					refraction: .008,
					aberration: 0,
					bevelDepth: .08,
					bevelWidth: .15,
					frost: 4,
					shadow: !1,
					specular: !p.value,
					magnify: 1.15,
					tilt: !1,
					interaction: "none",
					reveal: "none",
					tint: f.value ? "rgba(0,0,0,0.32)" : "rgba(255,255,255,0.32)",
					on: { init(t) {
						t === oe && e.open && (e.dataset.glass = "liquid");
					} }
				});
				oe = n;
				let i = e.querySelector(":scope > canvas");
				if (!i || !n?.renderer) {
					ce();
					return;
				}
				let a = () => {
					oe === n && ce();
				};
				i.setAttribute("aria-hidden", "true"), i.addEventListener("webglcontextlost", a, { once: !0 }), n.renderer._backendReady?.then((e) => {
					e || a();
				}, a);
			} catch {
				ce();
			}
		}
		let ue = new MutationObserver(() => {
			h.value?.open && n.dataset.optics === "liquid" && le();
		});
		ue.observe(n, {
			attributes: !0,
			attributeFilter: ["data-optics"]
		});
		let N = [
			A,
			ie,
			ae
		];
		for (let e of N) e.addEventListener("change", le);
		Nn([f, p], () => {
			ce(), pn(le);
		});
		function fe() {
			h.value?.open || (ce(), m.value = !1);
		}
		async function pe() {
			m.value = !0, await pn();
			let e = h.value;
			e.showModal(), C(), ee(), k(), le(), A.matches || (ne = e.animate(te, {
				duration: 230,
				easing: "cubic-bezier(.2,.8,.25,1)"
			}));
		}
		function me(e) {
			let t = e.currentTarget;
			t.classList.toggle("art-scrolled", t.scrollTop > 0);
		}
		function he(e) {
			if (!h.value || e.target !== h.value) return;
			let t = h.value.getBoundingClientRect();
			(e.clientX < t.left || e.clientX > t.right || e.clientY < t.top || e.clientY > t.bottom) && M();
		}
		n.dataset.artwork = String(o.value), C();
		let ge = new MutationObserver(C);
		return ge.observe(n, {
			attributes: !0,
			attributeFilter: [
				"data-mode",
				"data-theme",
				"lang",
				"data-darkreader-scheme"
			]
		}), d.addEventListener("change", C), window.addEventListener("focus", C), document.addEventListener("visibilitychange", C), window.addEventListener("resize", ee), yr(() => {
			window.removeEventListener("custom-accent", O), window.removeEventListener("focus", C), document.removeEventListener("visibilitychange", C), ue.disconnect();
			for (let e of N) e.removeEventListener("change", le);
			ce(), ge.disconnect(), d.removeEventListener("change", C), window.removeEventListener("resize", ee);
		}), (e, t) => (X(), Z(J, null, [Q("button", {
			ref_key: "trigger",
			ref: g,
			type: "button",
			class: "art-trigger",
			title: u.value[0],
			"aria-label": u.value[0],
			"aria-haspopup": "dialog",
			"aria-expanded": m.value,
			onClick: pe
		}, [...t[3] ||= [ia("<svg width=\"21\" height=\"21\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.7\" aria-hidden=\"true\"><path d=\"M12 2a10 10 0 1 0 0 20c2 0 2.8-1.4 1.8-3.2-1.2-2.2.3-3.8 2.3-3.8H18c2.7 0 4-1.7 4-4 0-5-5-9-10-9Z\"></path><g stroke=\"none\"><circle cx=\"7\" cy=\"10\" r=\"1.6\" fill=\"#22b99e\"></circle><circle cx=\"11\" cy=\"6.8\" r=\"1.6\" fill=\"#629eff\"></circle><circle cx=\"16\" cy=\"8\" r=\"1.6\" fill=\"#ff7595\"></circle><circle cx=\"7.7\" cy=\"15\" r=\"1.6\" fill=\"#f7af38\"></circle></g></svg>", 1)]], 8, Io), (X(), Ji(qn, { to: "body" }, [Q("dialog", {
			class: de(["art-popup", { "art-dim": f.value }]),
			ref_key: "popup",
			ref: h,
			translate: "no",
			"aria-label": u.value[0],
			onClick: he,
			onCancel: xo(M, ["prevent"]),
			onClose: fe
		}, [t[6] ||= Q("div", {
			class: "art-pane",
			"aria-hidden": "true"
		}, null, -1), m.value ? (X(), Z("div", {
			key: 0,
			class: "art-content",
			onScroll: me
		}, [
			Q("div", Ro, [
				Q("strong", null, Se(u.value[0]), 1),
				Q("button", {
					type: "button",
					class: "art-reset",
					onClick: T
				}, Se(u.value[2]), 1),
				Q("button", {
					type: "button",
					class: "art-close",
					"aria-label": u.value[3],
					onClick: t[0] ||= (e) => M()
				}, "×", 8, zo)
			]),
			Q("div", Bo, [Q("button", {
				type: "button",
				class: "art-system",
				title: v.value[0],
				"aria-label": v.value[0],
				"aria-pressed": !x.value && s.value < 0,
				onClick: t[1] ||= (e) => E(-1)
			}, [Q("i", { style: se({ "--swatch": y.value }) }, [t[4] ||= ra("AUTO", -1), !x.value && s.value < 0 ? (X(), Z("b", Ho)) : aa("v-if", !0)], 4)], 8, Vo), Q("div", Uo, [(X(!0), Z(J, null, Er(Kt(jo), (e, t) => (X(), Z("button", {
				key: t,
				type: "button",
				style: se({ "--swatch": e[Number(f.value)] }),
				"aria-label": u.value[5].split(" ")[t],
				title: u.value[5].split(" ")[t],
				"aria-pressed": !x.value && s.value === t,
				onClick: (e) => E(t)
			}, [Q("i", null, [!x.value && s.value === t ? (X(), Z("b", Go)) : aa("v-if", !0)])], 12, Wo))), 128))])]),
			Q("div", Ko, [
				Q("strong", null, Se(u.value[1]), 1),
				p.value ? aa("v-if", !0) : (X(), Z("small", qo, Se(o.value + 1) + "/" + Se(Kt(ko).length), 1)),
				Q("label", {
					class: "art-follow",
					title: v.value[1]
				}, [Q("input", {
					type: "checkbox",
					checked: _.value,
					"aria-label": v.value[1],
					onChange: t[2] ||= (e) => w(!_.value)
				}, null, 40, Yo), ra(" " + Se(v.value[2]), 1)], 8, Jo)
			]),
			p.value ? (X(), Z("p", Xo, Se(u.value[4]), 1)) : (X(), Z("div", Zo, [(X(!0), Z(J, null, Er(Kt(ko), (e, n) => (X(), Z("button", {
				key: n,
				type: "button",
				"aria-pressed": o.value === n,
				onClick: (e) => D(n)
			}, [Q("span", $o, [t[5] ||= Q("canvas", {
				width: "200",
				height: "200",
				"aria-hidden": "true"
			}, null, -1), o.value === n ? (X(), Z("b", es)) : aa("v-if", !0)]), Q("span", null, Se(l[c.value.split("-")[0]]?.[n] ?? e[+!c.value.startsWith("zh")]), 1)], 8, Qo))), 128))]))
		], 32)) : aa("v-if", !0)], 42, Lo)]))], 64));
	}
});
// src/ui/palette.ts
function ns(e) {
	return To(ts).mount(e);
}
export { Fo as createArtSurface, No as drawArtwork, ns as mountPalette };
