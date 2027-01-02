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
}, O = /-\w/g, k = /* @__PURE__ */ D((e) => e.replace(O, (e) => e.slice(1).toUpperCase())), A = /\B([A-Z])/g, j = /* @__PURE__ */ D((e) => e.replace(A, "-$1").toLowerCase()), M = /* @__PURE__ */ D((e) => e.charAt(0).toUpperCase() + e.slice(1)), N = /* @__PURE__ */ D((e) => e ? `on${M(e)}` : ""), P = (e, t) => !Object.is(e, t), F = (e, ...t) => {
	for (let n = 0; n < e.length; n++) e[n](...t);
}, I = (e, t, n, r = !1) => {
	Object.defineProperty(e, t, {
		configurable: !0,
		enumerable: !1,
		writable: r,
		value: n
	});
}, L = (e) => {
	let t = parseFloat(e);
	return isNaN(t) ? e : t;
}, R = (e) => {
	let t = g(e) ? Number(e) : NaN;
	return isNaN(t) ? e : t;
}, ee, te = () => ee ||= typeof globalThis < "u" ? globalThis : typeof self < "u" ? self : typeof window < "u" ? window : typeof global < "u" ? global : {};
function ne(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) {
			let r = e[n], i = g(r) ? oe(r) : ne(r);
			if (i) for (let e in i) t[e] = i[e];
		}
		return t;
	}
	if (g(e) || v(e)) return e;
}
var re = /;(?![^(]*\))/g, ie = /:([^]+)/, ae = /"(?:[^"\\]|\\[^])*"|'(?:[^'\\]|\\[^])*'|\\[^]|\/\*[^]*?\*\//g;
function oe(e) {
	let t = {};
	return e.replace(ae, (e) => e.startsWith("/*") ? "" : e).split(re).forEach((e) => {
		if (e) {
			let n = e.split(ie);
			n.length > 1 && (t[n[0].trim()] = n[1].trim());
		}
	}), t;
}
function z(e) {
	let t = "";
	if (g(e)) t = e;
	else if (d(e)) for (let n = 0; n < e.length; n++) {
		let r = z(e[n]);
		r && (t += r + " ");
	}
	else if (v(e)) for (let n in e) e[n] && (t += n + " ");
	return t.trim();
}
var se = "itemscope,allowfullscreen,disablepictureinpicture,disableremoteplayback,formnovalidate,ismap,nomodule,novalidate,playsinline,readonly", ce = /* @__PURE__ */ e(se);
se + "";
function le(e) {
	return !!e || e === "";
}
function ue(e, t, n) {
	if (e.length !== t.length) return !1;
	let r = !0;
	for (let i = 0; r && i < e.length; i++) r = me(e[i], t[i], n);
	return r;
}
function de(e, t, n) {
	if (e.size !== t.size) return !1;
	let r = Array.from(t), i = new Uint8Array(r.length);
	for (let t of e) {
		let e = -1;
		for (let a = 0; a < r.length; a++) if (!i[a] && me(t, r[a], n)) {
			e = a;
			break;
		}
		if (e < 0) return !1;
		i[e] = 1;
	}
	return !0;
}
function fe(e, t, n) {
	let r = f(e), i = f(t);
	if (r || i || (r = p(e), i = p(t), r || i)) return r && i ? de(e, t, n) : !1;
	if (Object.keys(e).length !== Object.keys(t).length) return !1;
	for (let r in e) {
		let i = u(e, r), a = u(t, r);
		if (i && !a || !i && a || !me(e[r], t[r], n)) return !1;
	}
	return ge(e) === ge(t);
}
function pe(e, t, n, r) {
	n ||= [/* @__PURE__ */ new Map(), /* @__PURE__ */ new Map()];
	let [i, a] = n;
	if (i.has(e) || a.has(t)) return i.get(e) === t && a.get(t) === e;
	i.set(e, t), a.set(t, e);
	let o = r(e, t, n);
	return i.delete(e), a.delete(t), o;
}
function me(e, t, n) {
	if (e === t) return !0;
	let r = m(e), i = m(t);
	return r || i ? r && i ? e.getTime() === t.getTime() : !1 : (r = _(e), i = _(t), r || i ? e === t : (r = d(e), i = d(t), r || i ? r && i ? pe(e, t, n, ue) : !1 : (r = v(e), i = v(t), r || i ? !r || !i ? !1 : pe(e, t, n, fe) : String(e) === String(t))));
}
function he(e, t) {
	return e.findIndex((e) => me(e, t));
}
function ge(e) {
	return Object.getPrototypeOf(e) === null && e[Symbol.toPrimitive] == null && typeof e.toString != "function" && typeof e.valueOf != "function" ? x(e) : String(e);
}
var _e = (e) => !!(e && e.__v_isRef === !0), ve = (e) => g(e) ? e : e == null ? "" : d(e) || v(e) && (e.toString === b || !h(e.toString)) ? _e(e) ? ve(e.value) : JSON.stringify(e, ye, 2) : String(e), ye = (e, t) => _e(t) ? ye(e, t.value) : f(t) ? { [`Map(${t.size})`]: [...t.entries()].reduce((e, [t, n], r) => (e[be(t, r) + " =>"] = n, e), {}) } : p(t) ? { [`Set(${t.size})`]: [...t.values()].map((e) => be(e)) } : _(t) ? be(t) : v(t) && !d(t) && !C(t) ? String(t) : t, be = (e, t = "") => _(e) ? `Symbol(${e.description ?? t})` : e, xe, Se = class {
	constructor(e = !1) {
		this.detached = e, this._active = !0, this._on = 0, this.effects = [], this.cleanups = [], this._isPaused = !1, this._warnOnRun = !0, this.__v_skip = !0, !e && xe && (xe.active ? (this.parent = xe, this.index = (xe.scopes || (xe.scopes = [])).push(this) - 1) : (this._active = !1, this._warnOnRun = !1));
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
			let t = xe;
			try {
				return xe = this, e();
			} finally {
				xe = t;
			}
		}
	}
	on() {
		++this._on === 1 && (this.prevScope = xe, xe = this);
	}
	off() {
		if (this._on > 0 && --this._on === 0) {
			if (xe === this) xe = this.prevScope;
			else {
				let e = xe;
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
function Ce() {
	return xe;
}
function we(e, t = !1) {
	xe && (xe.active ? xe.cleanups.push(e) : e());
}
var B, Te = /* @__PURE__ */ new WeakSet(), Ee = class {
	constructor(e) {
		this.fn = e, this.deps = void 0, this.depsTail = void 0, this.flags = 5, this.next = void 0, this.cleanup = void 0, this.scheduler = void 0, xe && (xe.active ? xe.effects.push(this) : this.flags &= -2);
	}
	pause() {
		this.flags |= 64;
	}
	resume() {
		this.flags & 64 && (this.flags &= -65, Te.has(this) && (Te.delete(this), this.trigger()));
	}
	notify() {
		this.flags & 2 && !(this.flags & 32) || this.flags & 8 || Ae(this);
	}
	run() {
		if (!(this.flags & 1)) return this.fn();
		this.flags |= 2, Ue(this), Ne(this);
		let e = B, t = ze;
		B = this, ze = !0;
		try {
			return this.fn();
		} finally {
			Pe(this), B = e, ze = t, this.flags &= -3;
		}
	}
	stop() {
		if (this.flags & 1) {
			for (let e = this.deps; e; e = e.nextDep) Le(e);
			this.deps = this.depsTail = void 0, Ue(this), this.onStop && this.onStop(), this.flags &= -2;
		}
	}
	trigger() {
		this.flags & 64 ? Te.add(this) : this.scheduler ? this.scheduler() : this.runIfDirty();
	}
	runIfDirty() {
		Fe(this) && this.run();
	}
	get dirty() {
		return Fe(this);
	}
}, De = 0, Oe, ke;
function Ae(e, t = !1) {
	e.flags |= 8, t ? (e.next = ke, ke = e) : (e.next = Oe, Oe = e);
}
function je() {
	De++;
}
function Me() {
	if (--De > 0) return;
	if (ke) {
		let e = ke;
		for (ke = void 0; e;) {
			let t = e.next;
			e.next = void 0, e.flags &= -9, e = t;
		}
	}
	let e;
	for (; Oe;) {
		let t = Oe;
		for (Oe = void 0; t;) {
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
function Ne(e) {
	for (let t = e.deps; t; t = t.nextDep) t.version = -1, t.prevActiveLink = t.dep.activeLink, t.dep.activeLink = t;
}
function Pe(e) {
	let t, n = e.depsTail, r = n;
	for (; r;) {
		let e = r.prevDep;
		r.version === -1 ? (r === n && (n = e), Le(r), Re(r)) : t = r, r.dep.activeLink = r.prevActiveLink, r.prevActiveLink = void 0, r = e;
	}
	e.deps = t, e.depsTail = n;
}
function Fe(e) {
	for (let t = e.deps; t; t = t.nextDep) if (t.dep.version !== t.version || t.dep.computed && (Ie(t.dep.computed) || t.dep.version !== t.version)) return !0;
	return !!e._dirty;
}
function Ie(e) {
	if (e.flags & 4 && !(e.flags & 16) || (e.flags &= -17, e.globalVersion === We) || (e.globalVersion = We, !e.isSSR && e.flags & 128 && (!e.deps && !e._dirty || !Fe(e)))) return;
	e.flags |= 2;
	let t = e.dep, n = B, r = ze;
	B = e, ze = !0;
	try {
		Ne(e);
		let n = e.fn(e._value);
		(t.version === 0 || P(n, e._value)) && (e.flags |= 128, e._value = n, t.version++);
	} catch (e) {
		throw t.version++, e;
	} finally {
		B = n, ze = r, Pe(e), e.flags &= -3;
	}
}
function Le(e, t = !1) {
	let { dep: n, prevSub: r, nextSub: i } = e;
	if (r && (r.nextSub = i, e.prevSub = void 0), i && (i.prevSub = r, e.nextSub = void 0), n.subs === e && (n.subs = r, !r && n.computed)) {
		n.computed.flags &= -5;
		for (let e = n.computed.deps; e; e = e.nextDep) Le(e, !0);
	}
	!t && !--n.sc && n.map && n.map.delete(n.key);
}
function Re(e) {
	let { prevDep: t, nextDep: n } = e;
	t && (t.nextDep = n, e.prevDep = void 0), n && (n.prevDep = t, e.nextDep = void 0);
}
var ze = !0, Be = [];
function Ve() {
	Be.push(ze), ze = !1;
}
function He() {
	let e = Be.pop();
	ze = e === void 0 || e;
}
function Ue(e) {
	let { cleanup: t } = e;
	if (e.cleanup = void 0, t) {
		let e = B;
		B = void 0;
		try {
			t();
		} finally {
			B = e;
		}
	}
}
var We = 0, Ge = class {
	constructor(e, t) {
		this.sub = e, this.dep = t, this.version = t.version, this.nextDep = this.prevDep = this.nextSub = this.prevSub = this.prevActiveLink = void 0;
	}
}, Ke = class {
	constructor(e) {
		this.computed = e, this.version = 0, this.activeLink = void 0, this.subs = void 0, this.map = void 0, this.key = void 0, this.sc = 0, this.__v_skip = !0;
	}
	track(e) {
		if (!B || !ze || B === this.computed) return;
		let t = this.activeLink;
		if (t === void 0 || t.sub !== B) t = this.activeLink = new Ge(B, this), B.deps ? (t.prevDep = B.depsTail, B.depsTail.nextDep = t, B.depsTail = t) : B.deps = B.depsTail = t, qe(t);
		else if (t.version === -1 && (t.version = this.version, t.nextDep)) {
			let e = t.nextDep;
			e.prevDep = t.prevDep, t.prevDep && (t.prevDep.nextDep = e), t.prevDep = B.depsTail, t.nextDep = void 0, B.depsTail.nextDep = t, B.depsTail = t, B.deps === t && (B.deps = e);
		}
		return t;
	}
	trigger(e) {
		this.version++, We++, this.notify(e);
	}
	notify(e) {
		je();
		try {
			for (let e = this.subs; e; e = e.prevSub) e.sub.notify() && e.sub.dep.notify();
		} finally {
			Me();
		}
	}
};
function qe(e) {
	if (e.dep.sc++, e.sub.flags & 4) {
		let t = e.dep.computed;
		if (t && !e.dep.subs) {
			t.flags |= 20;
			for (let e = t.deps; e; e = e.nextDep) qe(e);
		}
		let n = e.dep.subs;
		n !== e && (e.prevSub = n, n && (n.nextSub = e)), e.dep.subs = e;
	}
}
var Je = /* @__PURE__ */ new WeakMap(), Ye = /* @__PURE__ */ Symbol(""), Xe = /* @__PURE__ */ Symbol(""), Ze = /* @__PURE__ */ Symbol("");
function Qe(e, t, n) {
	if (ze && B) {
		let t = Je.get(e);
		t || Je.set(e, t = /* @__PURE__ */ new Map());
		let r = t.get(n);
		r || (t.set(n, r = new Ke()), r.map = t, r.key = n), r.track();
	}
}
function $e(e, t, n, r, i, a) {
	let o = Je.get(e);
	if (!o) {
		We++;
		return;
	}
	let s = (e) => {
		e && e.trigger();
	};
	if (je(), t === "clear") o.forEach(s);
	else {
		let i = d(e), a = i && w(n);
		if (i && n === "length") {
			let e = Number(r);
			o.forEach((t, n) => {
				(n === "length" || n === Ze || !_(n) && n >= e) && s(t);
			});
		} else switch ((n !== void 0 || o.has(void 0)) && s(o.get(n)), a && s(o.get(Ze)), t) {
			case "add":
				i ? a && s(o.get("length")) : (s(o.get(Ye)), f(e) && s(o.get(Xe)));
				break;
			case "delete":
				i || (s(o.get(Ye)), f(e) && s(o.get(Xe)));
				break;
			case "set": f(e) && s(o.get(Ye));
		}
	}
	Me();
}
function et(e, t) {
	let n = Je.get(e);
	return n && n.get(t);
}
function tt(e) {
	let t = /* @__PURE__ */ V(e);
	return t === e || (Qe(t, "iterate", Ze), /* @__PURE__ */ Ht(e)) ? t : /* @__PURE__ */ Vt(e) ? /* @__PURE__ */ Bt(e) ? t.map((e) => Kt(Gt(e))) : t.map(Kt) : t.map(Gt);
}
function nt(e) {
	return Qe(e = /* @__PURE__ */ V(e), "iterate", Ze), e;
}
var rt = (e) => Kt(Gt(e));
function it(e) {
	return /* @__PURE__ */ Vt(e) ? /* @__PURE__ */ Bt(e) ? rt : Kt : Gt;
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
	if (r !== e && !/* @__PURE__ */ Ht(e)) {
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
	let o = nt(e), s = o !== e && !/* @__PURE__ */ Ht(e), c = o[t];
	if (c !== ct[t]) {
		let t = c.apply(e, a);
		return s ? Gt(t) : t;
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
	let i = nt(e), a = i !== e && !/* @__PURE__ */ Ht(e), o = n, s = !1;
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
	let r = /* @__PURE__ */ V(e);
	Qe(r, "iterate", Ze);
	let i = r[t](...n);
	return (i === -1 || i === !1) && /* @__PURE__ */ Ut(n[0]) ? (n[0] = /* @__PURE__ */ V(n[0]), r[t](...n)) : i;
}
function ft(e, t, n = []) {
	Ve(), je();
	let r = (/* @__PURE__ */ V(e))[t].apply(e, n);
	return Me(), He(), r;
}
var pt = /* @__PURE__ */ e("__proto__,__v_isRef,__isVue"), mt = /* @__PURE__ */ new Set(/* @__PURE__ */ Object.getOwnPropertyNames(Symbol).filter((e) => e !== "arguments" && e !== "caller").map((e) => Symbol[e]).filter(_));
function ht(e) {
	_(e) || (e = String(e));
	let t = /* @__PURE__ */ V(this);
	return Qe(t, "has", e), t.hasOwnProperty(e);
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
		if ((_(t) ? mt.has(t) : pt(t)) || (r || Qe(e, "get", t), i)) return o;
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
			let e = /* @__PURE__ */ Vt(i);
			if (!/* @__PURE__ */ Ht(n) && !/* @__PURE__ */ Vt(n) && (i = /* @__PURE__ */ V(i), n = /* @__PURE__ */ V(n)), !a && /* @__PURE__ */ H(i) && !/* @__PURE__ */ H(n)) return e || (i.value = n), !0;
		}
		let o = a ? Number(t) < e.length : u(e, t), s = Reflect.set(e, t, n, /* @__PURE__ */ H(e) ? e : r);
		return e === /* @__PURE__ */ V(r) && s && (o ? P(n, i) && $e(e, "set", t, n, i) : $e(e, "add", t, n)), s;
	}
	deleteProperty(e, t) {
		let n = u(e, t), r = e[t], i = Reflect.deleteProperty(e, t);
		return i && n && $e(e, "delete", t, void 0, r), i;
	}
	has(e, t) {
		let n = Reflect.has(e, t);
		return _(t) && mt.has(t) || Qe(e, "has", t), n;
	}
	ownKeys(e) {
		return Qe(e, "iterate", d(e) ? "length" : Ye), Reflect.ownKeys(e);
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
		let i = this.__v_raw, a = /* @__PURE__ */ V(i), o = f(a), c = e === "entries" || e === Symbol.iterator && o, l = e === "keys" && o, u = i[e](...r), d = n ? St : t ? Kt : Gt;
		return !t && Qe(a, "iterate", l ? Xe : Ye), s(Object.create(u), { next() {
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
			let r = this.__v_raw, i = /* @__PURE__ */ V(r), a = /* @__PURE__ */ V(n);
			e || (P(n, a) && Qe(i, "get", n), Qe(i, "get", a));
			let { has: o } = Ct(i), s = t ? St : e ? Kt : Gt;
			if (o.call(i, n)) return s(r.get(n));
			if (o.call(i, a)) return s(r.get(a));
			r !== i && r.get(n);
		},
		get size() {
			let t = this.__v_raw;
			return !e && Qe(/* @__PURE__ */ V(t), "iterate", Ye), t.size;
		},
		has(t) {
			let n = this.__v_raw, r = /* @__PURE__ */ V(n), i = /* @__PURE__ */ V(t);
			return e || (P(t, i) && Qe(r, "has", t), Qe(r, "has", i)), t === i ? n.has(t) : n.has(t) || n.has(i);
		},
		forEach(n, r) {
			let i = this, a = i.__v_raw, o = /* @__PURE__ */ V(a), s = t ? St : e ? Kt : Gt;
			return !e && Qe(o, "iterate", Ye), a.forEach((e, t) => n.call(r, s(e), s(t), i));
		}
	};
	return s(n, e ? {
		add: Tt("add"),
		set: Tt("set"),
		delete: Tt("delete"),
		clear: Tt("clear")
	} : {
		add(e) {
			let n = /* @__PURE__ */ V(this), r = Ct(n), i = /* @__PURE__ */ V(e), a = !t && !/* @__PURE__ */ Ht(e) && !/* @__PURE__ */ Vt(e) ? i : e;
			return r.has.call(n, a) || P(e, a) && r.has.call(n, e) || P(i, a) && r.has.call(n, i) || (n.add(a), $e(n, "add", a, a)), this;
		},
		set(e, n) {
			t || /* @__PURE__ */ Ht(n) || /* @__PURE__ */ Vt(n) || (n = /* @__PURE__ */ V(n));
			let r = /* @__PURE__ */ V(this), { has: i, get: a } = Ct(r), o = i.call(r, e);
			o ||= (e = /* @__PURE__ */ V(e), i.call(r, e));
			let s = a.call(r, e);
			return r.set(e, n), o ? P(n, s) && $e(r, "set", e, n, s) : $e(r, "add", e, n), this;
		},
		delete(e) {
			let t = /* @__PURE__ */ V(this), { has: n, get: r } = Ct(t), i = n.call(t, e);
			i ||= (e = /* @__PURE__ */ V(e), n.call(t, e));
			let a = r ? r.call(t, e) : void 0, o = t.delete(e);
			return i && $e(t, "delete", e, void 0, a), o;
		},
		clear() {
			let e = /* @__PURE__ */ V(this), t = e.size !== 0, n = e.clear();
			return t && $e(e, "clear", void 0, void 0, void 0), n;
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
	return /* @__PURE__ */ Vt(e) ? e : zt(e, !1, yt, Ot, jt);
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
	return /* @__PURE__ */ Vt(e) ? /* @__PURE__ */ Bt(e.__v_raw) : !!(e && e.__v_isReactive);
}
// @__NO_SIDE_EFFECTS__
function Vt(e) {
	return !!(e && e.__v_isReadonly);
}
// @__NO_SIDE_EFFECTS__
function Ht(e) {
	return !!(e && e.__v_isShallow);
}
// @__NO_SIDE_EFFECTS__
function Ut(e) {
	return e ? !!e.__v_raw : !1;
}
// @__NO_SIDE_EFFECTS__
function V(e) {
	let t = e && e.__v_raw;
	return t ? /* @__PURE__ */ V(t) : e;
}
function Wt(e) {
	return !u(e, "__v_skip") && Object.isExtensible(e) && I(e, "__v_skip", !0), e;
}
var Gt = (e) => v(e) ? /* @__PURE__ */ It(e) : e, Kt = (e) => v(e) ? /* @__PURE__ */ Rt(e) : e;
// @__NO_SIDE_EFFECTS__
function H(e) {
	return e ? e.__v_isRef === !0 : !1;
}
// @__NO_SIDE_EFFECTS__
function U(e) {
	return Jt(e, !1);
}
// @__NO_SIDE_EFFECTS__
function qt(e) {
	return Jt(e, !0);
}
function Jt(e, t) {
	return /* @__PURE__ */ H(e) ? e : new Yt(e, t);
}
var Yt = class {
	constructor(e, t) {
		this.dep = new Ke(), this.__v_isRef = !0, this.__v_isShallow = !1, this._rawValue = t ? e : /* @__PURE__ */ V(e), this._value = t ? e : Gt(e), this.__v_isShallow = t;
	}
	get value() {
		return this.dep.track(), this._value;
	}
	set value(e) {
		let t = this._rawValue, n = this.__v_isShallow || /* @__PURE__ */ Ht(e) || /* @__PURE__ */ Vt(e);
		e = n ? e : /* @__PURE__ */ V(e), P(e, t) && (this._rawValue = e, this._value = n ? e : Gt(e), this.dep.trigger());
	}
};
function W(e) {
	return /* @__PURE__ */ H(e) ? e.value : e;
}
function Xt(e) {
	return h(e) ? e() : W(e);
}
var Zt = {
	get: (e, t, n) => t === "__v_raw" ? e : W(Reflect.get(e, t, n)),
	set: (e, t, n, r) => {
		let i = e[t];
		return /* @__PURE__ */ H(i) && !/* @__PURE__ */ H(n) ? (i.value = n, !0) : Reflect.set(e, t, n, r);
	}
};
function Qt(e) {
	return /* @__PURE__ */ Bt(e) ? e : new Proxy(e, Zt);
}
// @__NO_SIDE_EFFECTS__
function $t(e) {
	let t = d(e) ? Array(e.length) : {};
	for (let n in e) t[n] = rn(e, n);
	return t;
}
var en = class {
	constructor(e, t, n) {
		this._object = e, this._defaultValue = n, this.__v_isRef = !0, this._value = void 0, this._key = _(t) ? t : String(t), this._raw = /* @__PURE__ */ V(e);
		let r = !0, i = e;
		if (!d(e) || _(this._key) || !w(this._key)) do
			r = !/* @__PURE__ */ Ut(i) || /* @__PURE__ */ Ht(i);
		while (r && (i = i.__v_raw));
		this._shallow = r;
	}
	get value() {
		let e = this._object[this._key];
		return this._shallow && (e = W(e)), this._value = e === void 0 ? this._defaultValue : e;
	}
	set value(e) {
		if (this._shallow && /* @__PURE__ */ H(this._raw[this._key])) {
			let t = this._object[this._key];
			if (/* @__PURE__ */ H(t)) {
				t.value = e;
				return;
			}
		}
		this._object[this._key] = e;
	}
	get dep() {
		return et(this._raw, this._key);
	}
}, tn = class {
	constructor(e) {
		this._getter = e, this.__v_isRef = !0, this.__v_isReadonly = !0, this._value = void 0;
	}
	get value() {
		return this._value = this._getter();
	}
};
// @__NO_SIDE_EFFECTS__
function nn(e, t, n) {
	return /* @__PURE__ */ H(e) ? e : h(e) ? new tn(e) : v(e) && arguments.length > 1 ? rn(e, t, n) : /* @__PURE__ */ U(e);
}
function rn(e, t, n) {
	return new en(e, t, n);
}
var an = class {
	constructor(e, t, n) {
		this.fn = e, this.setter = t, this._value = void 0, this.dep = new Ke(this), this.__v_isRef = !0, this.deps = void 0, this.depsTail = void 0, this.flags = 16, this.globalVersion = We - 1, this.next = void 0, this.effect = this, this.__v_isReadonly = !t, this.isSSR = n;
	}
	notify() {
		if (this.flags |= 16, !(this.flags & 8) && B !== this) return Ae(this, !0), !0;
	}
	get value() {
		let e = this.dep.track();
		return Ie(this), e && (e.version = this.dep.version), this._value;
	}
	set value(e) {
		this.setter && this.setter(e);
	}
};
// @__NO_SIDE_EFFECTS__
function on(e, t, n = !1) {
	let r, i;
	return h(e) ? r = e : (r = e.get, i = e.set), new an(r, i, n);
}
var sn = {}, cn = /* @__PURE__ */ new WeakMap(), ln = void 0;
function un(e, t = !1, n = ln) {
	if (n) {
		let t = cn.get(n);
		t || cn.set(n, t = []), t.push(e);
	}
}
function dn(e, n, i = t) {
	let { immediate: a, deep: o, once: s, scheduler: l, augmentJob: u, call: f, onStop: p } = i, m = (e) => o ? e : /* @__PURE__ */ Ht(e) || o === !1 || o === 0 ? fn(e, 1) : fn(e), g, _, v, y, b = !1, x = !1;
	if (/* @__PURE__ */ H(e) ? (_ = () => e.value, b = /* @__PURE__ */ Ht(e)) : /* @__PURE__ */ Bt(e) ? (_ = () => m(e), b = !0) : d(e) ? (x = !0, b = e.some((e) => /* @__PURE__ */ Bt(e) || /* @__PURE__ */ Ht(e)), _ = () => e.map((e) => {
		if (/* @__PURE__ */ H(e)) return e.value;
		if (/* @__PURE__ */ Bt(e)) return m(e);
		if (h(e)) return f ? f(e, 2) : e();
	})) : _ = h(e) ? n ? f ? () => f(e, 2) : e : () => {
		if (v) {
			Ve();
			try {
				v();
			} finally {
				He();
			}
		}
		let t = ln;
		ln = g;
		try {
			return f ? f(e, 3, [y]) : e(y);
		} finally {
			ln = t;
		}
	} : r, n && o) {
		let e = _, t = o === !0 ? 1e400 : o;
		_ = () => fn(e(), x ? t + 1 : t);
	}
	let S = Ce(), C = () => {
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
	let T = x ? Array(e.length).fill(sn) : sn, E = (e) => {
		if (!w && g.flags & 1 && (g.dirty || e)) {
			if (n) {
				let t = g.run();
				if (e || o || b || (x ? t.some((e, t) => P(e, T[t])) : P(t, T))) {
					let e = ln;
					Ve();
					try {
						v && v(), ln = g;
						let e = [
							t,
							T === sn ? void 0 : x && T[0] === sn ? [] : T,
							y
						];
						T = t, f ? f(n, 3, e) : n(...e);
					} finally {
						ln = e, He();
					}
				}
			} else g.run();
		}
	};
	return u && u(E), g = new Ee(_), g.scheduler = l ? () => l(E, !1) : E, y = (e) => un(e, !1, g), v = g.onStop = () => {
		let e = cn.get(g);
		if (e) {
			if (f) f(e, 4);
			else for (let t of e) t();
			cn.delete(g);
		}
	}, p && (g.onStop = () => {
		v(), p();
	}), n ? a ? E(!0) : T = g.run() : l ? l(E.bind(null, !0), !0) : g.run(), C.pause = g.pause.bind(g), C.resume = g.resume.bind(g), C.stop = C, C;
}
function fn(e, t = 1e400, n) {
	if (t <= 0 || !v(e) || e.__v_skip || (n ||= /* @__PURE__ */ new Map(), (n.get(e) || 0) >= t)) return e;
	if (n.set(e, t), t--, /* @__PURE__ */ H(e)) fn(e.value, t, n);
	else if (d(e)) {
		if (/* @__PURE__ */ Bt(e) && !/* @__PURE__ */ Vt(e) && !/* @__PURE__ */ Ht(e)) {
			let r = /* @__PURE__ */ V(e);
			Qe(r, "iterate", Ze);
			for (let e = 0; e < r.length; e++) {
				let i = r[e];
				fn(/* @__PURE__ */ H(i) ? i : Gt(i), t, n);
			}
		} else for (let r = 0; r < e.length; r++) fn(e[r], t, n);
	} else if (p(e) || f(e)) e.forEach((e) => {
		fn(e, t, n);
	});
	else if (C(e)) {
		for (let r in e) fn(e[r], t, n);
		let r = /* @__PURE__ */ V(e);
		for (let i of Object.getOwnPropertySymbols(r)) Object.prototype.propertyIsEnumerable.call(r, i) && fn(e[i], t, n);
	}
	return e;
}
// node_modules/.pnpm/@vue+runtime-core@3.5.47/node_modules/@vue/runtime-core/dist/runtime-core.esm-bundler.js
function pn(e, t, n, r) {
	try {
		return r ? e(...r) : e();
	} catch (e) {
		hn(e, t, n);
	}
}
function mn(e, t, n, r) {
	if (h(e)) {
		let i = pn(e, t, n, r);
		return i && y(i) && i.catch((e) => {
			hn(e, t, n, void 0, !0);
		}), i;
	}
	if (d(e)) {
		let i = [];
		for (let a = 0; a < e.length; a++) i.push(mn(e[a], t, n, r));
		return i;
	}
}
function hn(e, n, r, i = !0, a = !1) {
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
			Ve(), pn(s, null, 10, [
				e,
				i,
				o
			]), He();
			return;
		}
	}
	gn(e, r, o, i, c);
}
function gn(e, t, n, r = !0, i = !1) {
	if (i) throw e;
	console.error(e);
}
var _n = [], vn = -1, yn = [], bn = null, xn = 0, Sn = /* @__PURE__ */ Promise.resolve(), Cn = null;
function wn(e) {
	let t = Cn || Sn;
	return e ? t.then(this ? e.bind(this) : e) : t;
}
function Tn(e) {
	let t = vn + 1, n = _n.length;
	for (; t < n;) {
		let r = t + n >>> 1, i = _n[r], a = Nn(i);
		a < e || a === e && i.flags & 2 ? t = r + 1 : n = r;
	}
	return t;
}
function En(e) {
	if (!(e.flags & 1)) {
		let t = Nn(e), n = _n[_n.length - 1];
		!n || !(e.flags & 2) && t >= Nn(n) ? _n.push(e) : _n.splice(Tn(t), 0, e), e.flags |= 1, Dn();
	}
}
function Dn() {
	Cn ||= Sn.then(Pn);
}
function On(e) {
	if (!d(e)) bn && e.id === -1 ? bn.splice(xn + 1, 0, e) : e.flags & 1 || (yn.push(e), e.flags |= 1);
	else for (let t = 0; t < e.length; t++) yn.push(e[t]);
	Dn();
}
function kn(e, t, n, r = vn + 1) {
	for (; r < _n.length; r++) {
		let n = _n[r];
		if (n && n.flags & 2) {
			if (e && n.id !== e.uid || t !== void 0 && !(n.id >= t)) continue;
			_n.splice(r, 1), r = e ? r - 1 : vn, n.flags & 4 && (n.flags &= -2), n(), n.flags & 4 || (n.flags &= -2);
		}
	}
}
function An(e, t, n = 0) {
	if (yn.length) {
		let e = yn, r = 0;
		if (t) {
			e = [];
			for (let i = 0; i < yn.length; i++) {
				let a = yn[i];
				(a.i === void 0 ? t.has(a) : !a.i || a.i.uid < n) ? yn[r++] = a : e.push(a);
			}
		}
		let i = [...new Set(e)].sort((e, t) => Nn(e) - Nn(t));
		if (yn.length = r, bn) {
			for (let e = 0; e < i.length; e++) bn.push(i[e]);
			return;
		}
		for (bn = i, xn = 0; xn < bn.length; xn++) {
			let e = bn[xn];
			e.flags & 4 && (e.flags &= -2), e.flags & 8 || e(), e.flags &= -2;
		}
		bn = null, xn = 0;
	}
}
var jn = !1;
function Mn(e, t) {
	if (jn) {
		e();
		return;
	}
	let n = t === void 0 ? void 0 : new Set(yn);
	e(), jn = !0;
	try {
		kn(void 0, t), An(void 0, n, t);
	} finally {
		jn = !1;
	}
}
var Nn = (e) => e.id == null ? e.flags & 2 ? -1 : 1e400 : e.id;
function Pn(e) {
	try {
		for (vn = 0; vn < _n.length; vn++) {
			let e = _n[vn];
			e && !(e.flags & 8) && (e.flags & 4 && (e.flags &= -2), pn(e, e.i, e.i ? 15 : 14), e.flags & 4 || (e.flags &= -2));
		}
	} finally {
		for (; vn < _n.length; vn++) {
			let e = _n[vn];
			e && (e.flags &= -2);
		}
		vn = -1, _n.length = 0, An(e), Cn = null, (_n.length || yn.length) && Pn(e);
	}
}
var Fn = null, In = null;
function Ln(e) {
	let t = Fn;
	return Fn = e, In = e && e.type.__scopeId || null, t;
}
function Rn(e, t = Fn, n) {
	if (!t || e._n) return e;
	let r = (...n) => {
		r._d && Ea(-1);
		let i = Ln(t), a = Sa.length, o;
		try {
			o = e(...n);
		} finally {
			for (let e = Sa.length; e > a; e--) wa();
			Ln(i), r._d && Ea(1);
		}
		return o;
	};
	return r._n = !0, r._c = !0, r._d = !0, r;
}
function zn(e, n) {
	if (Fn === null) return e;
	let r = lo(Fn), i = e.dirs ||= [];
	for (let e = 0; e < n.length; e++) {
		let [a, o, s, c = t] = n[e];
		a && (h(a) && (a = {
			mounted: a,
			updated: a
		}), a.deep && fn(o), i.push({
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
function Bn(e, t, n, r) {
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
		u && (Ve(), mn(u, n, 8, [
			e.el,
			l,
			i,
			t
		]), He());
	}
}
function Vn(e, t) {
	if (Ja) {
		let n = Ja.provides, r = Ja.parent && Ja.parent.provides;
		r === n && (n = Ja.provides = Object.create(r)), n[e] = t;
	}
}
function G(e, t, n = !1) {
	let r = Ya();
	if (r || Di) {
		let i = Di ? Di._context.provides : r ? r.parent == null || r.ce ? r.vnode.appContext && r.vnode.appContext.provides : r.parent.provides : void 0;
		if (i && e in i) return i[e];
		if (arguments.length > 1) return n && h(t) ? t.call(r && r.proxy) : t;
	}
}
var Hn = /* @__PURE__ */ Symbol.for("v-scx"), Un = () => G(Hn);
function Wn(e, t) {
	return Kn(e, null, t);
}
function Gn(e, t, n) {
	return Kn(e, t, n);
}
function Kn(e, n, i = t) {
	let { immediate: a, deep: o, flush: c, once: l } = i, u = s({}, i), d = n && a || !n && c !== "post", f;
	if (to) {
		if (c === "sync") {
			let e = Un();
			f = e.__watcherHandles ||= [];
		} else if (!d) {
			let e = () => {};
			return e.stop = r, e.resume = r, e.pause = r, e;
		}
	}
	let p = Ja, m;
	if (p && Ce() !== p.scope) {
		if (p.scope.active) {
			let e = p.scope.run(() => new Se());
			e.run(() => we(() => Promise.resolve().then(() => {
				p = null, m && (m.i = null);
			}))), u.onStop = () => e.stop();
		} else p = null;
	}
	u.call = (e, t, n) => mn(e, p, t, n);
	let h = !1;
	c === "post" ? u.scheduler = (e) => {
		e.i = p, aa(e, p && p.suspense);
	} : c !== "sync" && (h = !0, u.scheduler = (e, t) => {
		t ? e() : En(e);
	}), u.augmentJob = (e) => {
		m = e, n && (e.flags |= 4), h && (e.flags |= 2, p && (e.id = p.uid, e.i = p));
	};
	let g = dn(e, n, u);
	return to && (f ? f.push(g) : d && g()), g;
}
function qn(e, t, n) {
	let r = this.proxy, i = g(e) ? e.includes(".") ? Jn(r, e) : () => r[e] : e.bind(r, r), a;
	h(t) ? a = t : (a = t.handler, n = t);
	let o = Qa(this), s = Kn(i, a.bind(r), n);
	return o(), s;
}
function Jn(e, t) {
	let n = t.split(".");
	return () => {
		let t = e;
		for (let e = 0; e < n.length && t; e++) t = t[n[e]];
		return t;
	};
}
var Yn = /* @__PURE__ */ new WeakMap(), Xn = /* @__PURE__ */ Symbol("_vte"), Zn = (e) => e.__isTeleport, Qn = (e) => e && (e.disabled || e.disabled === ""), $n = (e) => e && (e.defer || e.defer === ""), er = (e) => typeof SVGElement < "u" && e instanceof SVGElement, tr = (e) => typeof MathMLElement == "function" && e instanceof MathMLElement, nr = (e, t) => {
	let n = e && e.to;
	return g(n) ? t ? t(n) : null : n;
}, rr = {
	name: "Teleport",
	__isTeleport: !0,
	process(e, t, n, r, i, a, o, s, c, l) {
		let { mc: u, pc: d, pbc: f, o: { insert: p, querySelector: m, createText: h, createComment: g, parentNode: _ } } = l, v = Qn(t.props), { dynamicChildren: y } = t, b = (e, t, n) => {
			e.shapeFlag & 16 && u(e.children, t, n, i, a, o, s, c);
		}, x = (e = t) => {
			let n = Qn(e.props), r = e.target = nr(e.props, m), a = cr(r, e, h, p);
			r && (o !== "svg" && er(r) ? o = "svg" : o !== "mathml" && tr(r) && (o = "mathml"), i && i.isCE && (i.ce._teleportTargets || (i.ce._teleportTargets = /* @__PURE__ */ new Set())).add(r), n || (b(e, r, a), sr(e, !1)));
		}, S = (e) => {
			let t = () => {
				if (Yn.get(e) === t) {
					if (Yn.delete(e), Qn(e.props)) {
						let t = _(e.el) || n;
						b(e, t, e.anchor), sr(e, !0);
					}
					x(e);
				}
			};
			Yn.set(e, t), aa(t, a);
		};
		if (e == null) {
			let e = t.el = h(""), i = t.anchor = h("");
			if (p(e, n, r), p(i, n, r), $n(t.props) || a && a.pendingBranch) {
				S(t);
				return;
			}
			v && (b(t, n, i), sr(t, !0)), x();
		} else {
			t.el = e.el;
			let r = t.anchor = e.anchor, u = Yn.get(e);
			if (u) {
				u.flags |= 8, Yn.delete(e), S(t);
				return;
			}
			t.targetStart = e.targetStart;
			let p = t.target = e.target, h = t.targetAnchor = e.targetAnchor, g = Qn(e.props), _ = g ? n : p, b = g ? r : h;
			if (o === "svg" || er(p) ? o = "svg" : (o === "mathml" || tr(p)) && (o = "mathml"), y ? (f(e.dynamicChildren, y, _, i, a, o, s), da(e, t, !0)) : c || d(e, t, _, b, i, a, o, s, !1), v) g ? t.props && e.props && t.props.to !== e.props.to && (t.props.to = e.props.to) : ir(t, n, r, l, 1);
			else if ((t.props && t.props.to) !== (e.props && e.props.to)) {
				let e = nr(t.props, m);
				e && (t.target = e, ir(t, e, null, l, 0));
			} else g && ir(t, p, h, l, 1);
			sr(t, v);
		}
	},
	remove(e, t, n, { um: r, o: { remove: i } }, a) {
		let { shapeFlag: o, children: s, anchor: c, targetStart: l, targetAnchor: u, target: d, props: f } = e, p = Qn(f), m = a || !p, h = Yn.get(e);
		if (h && (h.flags |= 8, Yn.delete(e)), d && (i(l), i(u)), a && i(c), !h && (p || d) && o & 16) for (let e = 0; e < s.length; e++) {
			let i = s[e];
			r(i, t, n, m, !!i.dynamicChildren);
		}
	},
	move: ir,
	hydrate: ar
};
function ir(e, t, n, { o: { insert: r }, m: i }, a = 2) {
	a === 0 && (e.targetStart && r(e.targetStart, t, n), r(e.targetAnchor, t, n), n = e.targetAnchor);
	let { el: o, anchor: s, shapeFlag: c, children: l, props: u } = e, d = a === 2;
	if (d && r(o, t, n), !Yn.has(e) && (!d || Qn(u)) && c & 16) for (let e = 0; e < l.length; e++) i(l[e], t, n, 2);
	d && r(s, t, n);
}
function ar(e, t, n, r, i, a, { o: { nextSibling: o, parentNode: s, querySelector: c, insert: l, createText: u } }, d) {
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
	let m = t.target = nr(t.props, c), h = Qn(t.props);
	if (m) {
		let c = m._lpa || m.firstChild;
		if (t.shapeFlag & 16) {
			if (h) f(m, c), p(e, t), t.targetAnchor || cr(m, t, u, l, s(e) === m ? e : null);
			else {
				t.anchor = o(e), f(m, c);
				let s = !!t.targetAnchor;
				s || cr(m, t, u, l), d(s ? c && o(c) : null, t, m, n, r, i, a, t.targetAnchor);
			}
		}
		sr(t, h);
	} else h && t.shapeFlag & 16 && (p(e, t), t.targetStart = e, t.targetAnchor = o(e));
	return t.anchor && o(t.anchor);
}
var or = rr;
function sr(e, t) {
	let n = e.ctx;
	n && n.ut && (t ? n.ut(e.el, e.anchor) : n.ut(e.targetStart, e.targetAnchor));
}
function cr(e, t, n, r, i = null) {
	let a = t.targetStart = n(""), o = t.targetAnchor = n("");
	return a[Xn] = o, e && (r(a, e, i), r(o, e, i)), o;
}
var lr = /* @__PURE__ */ Symbol("_leaveCb"), ur = /* @__PURE__ */ Symbol("_enterCb");
function dr() {
	let e = {
		isMounted: !1,
		isLeaving: !1,
		isUnmounting: !1,
		leavingVNodes: /* @__PURE__ */ new Map()
	};
	return zr(() => {
		e.isMounted = !0;
	}), Hr(() => {
		e.isUnmounting = !0;
	}), e;
}
var fr = [Function, Array], pr = {
	mode: String,
	appear: Boolean,
	persisted: Boolean,
	onBeforeEnter: fr,
	onEnter: fr,
	onAfterEnter: fr,
	onEnterCancelled: fr,
	onBeforeLeave: fr,
	onLeave: fr,
	onAfterLeave: fr,
	onLeaveCancelled: fr,
	onBeforeAppear: fr,
	onAppear: fr,
	onAfterAppear: fr,
	onAppearCancelled: fr
}, mr = {
	name: "BaseTransition",
	props: pr,
	setup(e, { slots: t }) {
		let n = Ya(), r = dr();
		return () => {
			let i = t.default && Sr(t.default(), !0), a = i && i.length ? hr(i) : n.subTree ? Ra() : void 0;
			if (!a) return;
			let o = /* @__PURE__ */ V(e), { mode: s } = o;
			if (r.isLeaving) return yr(a);
			let c = br(a);
			if (!c) return yr(a);
			let l = vr(c, o, r, n);
			c.type !== ba && xr(c, l);
			let u = n.subTree && br(n.subTree);
			if (u && u.type !== ba && !Aa(u, c) && Cr(n.subTree)) {
				let e = vr(u, o, r, n);
				if (xr(u, e), s === "out-in" && c.type !== ba) return r.isLeaving = !0, e.afterLeave = () => {
					if (r.isLeaving = !1, !(n.job.flags & 8)) {
						if (n.effect.flags & 2) {
							let e = () => {
								n.job.flags & 8 || n.update();
							};
							e.i = n, En(e);
						} else n.update();
					}
					delete e.afterLeave, u = void 0;
				}, yr(a);
				s === "in-out" && c.type !== ba ? e.delayLeave = (t, n, i) => {
					let a = _r(r, u);
					a[String(u.key)] = u, t[lr] = () => {
						n(), t[lr] = void 0, delete l.delayedLeave, delete e.delayLeave, u = void 0;
					}, l.delayedLeave = () => {
						i(), delete l.delayedLeave, delete e.delayLeave, u = void 0;
					};
				} : u = void 0;
			} else u &&= void 0;
			return a;
		};
	}
};
function hr(e) {
	let t = e[0];
	if (e.length > 1) {
		for (let n of e) if (n.type !== ba) {
			t = n;
			break;
		}
	}
	return t;
}
var gr = mr;
function _r(e, t) {
	let { leavingVNodes: n } = e, r = n.get(t.type);
	return r || (r = /* @__PURE__ */ Object.create(null), n.set(t.type, r)), r;
}
function vr(e, t, n, r) {
	let { appear: i, mode: a, persisted: o = !1, onBeforeEnter: s, onEnter: c, onAfterEnter: l, onEnterCancelled: u, onBeforeLeave: f, onLeave: p, onAfterLeave: m, onLeaveCancelled: h, onBeforeAppear: g, onAppear: _, onAfterAppear: v, onAppearCancelled: y } = t, b = String(e.key), x = _r(n, e), S = (e, t) => {
		e && mn(e, r, 9, t);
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
			t[lr] && t[lr](!0);
			let a = x[b];
			if (a && Aa(e, a)) {
				let e = a.el[lr];
				if (!e) {
					let t = Cr(a);
					e = t && t.el[lr];
				}
				e && e();
			}
			S(r, [t]);
		},
		enter(e) {
			if (e[lr]) {
				w.delayedLeave && w.delayedLeave();
				return;
			}
			let t = c, r = l, a = u;
			if (!n.isMounted) {
				if (i) t = _ || c, r = v || l, a = y || u;
				else return;
			}
			let o = !1;
			e[ur] = (t) => {
				o || (o = !0, S(t ? a : r, [e]), w.delayedLeave && w.delayedLeave(), e[ur] = void 0);
			};
			let s = e[ur].bind(null, !1);
			t ? C(t, [e, s]) : s();
		},
		leave(t, r) {
			let i = String(e.key);
			if (t[ur] && t[ur](!0), n.isUnmounting) return r();
			S(f, [t]);
			let a = !1;
			t[lr] = (n) => {
				a || (a = !0, r(), S(n ? h : m, [t]), t[lr] = void 0, x[i] === e && delete x[i]);
			};
			let o = t[lr].bind(null, !1);
			x[i] = e, p ? C(p, [t, o]) : o();
		},
		clone(e) {
			let i = vr(e, t, n, r);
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
function yr(e) {
	if (jr(e)) return e = Fa(e), e.children = null, e;
}
function br(e) {
	if (!jr(e)) return Zn(e.type) && e.children ? hr(e.children) : e;
	if (e.component) return e.component.subTree;
	let { shapeFlag: t, children: n } = e;
	if (n) {
		if (t & 16) return n[0];
		if (t & 32 && h(n.default)) return n.default();
	}
}
function xr(e, t) {
	if (e.shapeFlag & 6 && e.component) {
		e.transition = t;
		let n = e.component.subTree;
		xr(Zn(n.type) && br(n) || n, t);
	} else if (e.shapeFlag & 128) {
		let n = e.suspense;
		if (n) {
			let e = n.isHydrating ? n.pendingBranch : n.activeBranch;
			e && xr(e, t.clone(e));
		} else e.ssContent.transition = t.clone(e.ssContent), e.ssFallback.transition = t.clone(e.ssFallback);
	} else if (e.transition = t, e.type === K && d(e.children)) {
		let n = Pi(e.children, !1);
		n && xr(n, t);
	}
}
function Sr(e, t = !1, n) {
	let r = [], i = 0;
	for (let a = 0; a < e.length; a++) {
		let o = e[a], s = n == null ? o.key : String(n) + String(o.key == null ? a : o.key);
		o.type === K ? (o.patchFlag & 128 && i++, r = r.concat(Sr(o.children, t, s))) : (t || o.type !== ba) && r.push(s == null ? o : Fa(o, { key: s }));
	}
	if (i > 1) for (let e = 0; e < r.length; e++) r[e].patchFlag = -2;
	return r;
}
function Cr(e) {
	if (e.component) return Cr(e.component.subTree);
	if (e.type === K) {
		let t = d(e.children) && Pi(e.children, !1);
		return t ? Cr(t) : void 0;
	}
	if (e.type !== ba) return e;
}
// @__NO_SIDE_EFFECTS__
function wr(e, t) {
	return h(e) ? /* @__PURE__ */ s({ name: e.name }, t, { setup: e }) : e;
}
function Tr(e) {
	e.ids = [
		e.ids[0] + e.ids[2]++ + "-",
		0,
		0
	];
}
function Er(e, t) {
	let n;
	return !!((n = Object.getOwnPropertyDescriptor(e, t)) && !n.configurable);
}
var Dr = /* @__PURE__ */ new WeakMap();
function Or(e, n, r, a, o = !1) {
	if (d(e)) {
		e.forEach((e, t) => Or(e, n && (d(n) ? n[t] : n), r, a, o));
		return;
	}
	if (Ar(a) && !o) {
		a.shapeFlag & 512 && a.type.__asyncResolved && a.component.subTree.component && Or(e, n, r, a.component.subTree);
		return;
	}
	let s = a.shapeFlag & 4 ? lo(a.component) : a.el, l = o ? null : s, { i: f, r: p } = e, m = n && n.r, _ = f.refs === t ? f.refs = {} : f.refs, v = f.setupState, y = /* @__PURE__ */ V(v), b = v === t ? i : (e) => !Er(_, e) && u(y, e), x = (e, t) => !(t && Er(_, t));
	if (m != null && m !== p) {
		if (kr(n), g(m)) _[m] = null, b(m) && (v[m] = null);
		else if (/* @__PURE__ */ H(m)) {
			let e = n;
			x(m, e.k) && (m.value = null), e.k && (_[e.k] = null);
		}
	}
	if (h(p)) pn(p, f, 12, [l, _]);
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
					i(), Dr.delete(e);
				};
				t.id = -1, Dr.set(e, t), aa(t, r);
			} else kr(e), i();
		}
	}
}
function kr(e) {
	let t = Dr.get(e);
	t && (t.flags |= 8, Dr.delete(e));
}
te().requestIdleCallback, te().cancelIdleCallback;
var Ar = (e) => !!e.type.__asyncLoader, jr = (e) => e.type.__isKeepAlive;
function Mr(e, t) {
	Pr(e, "a", t);
}
function Nr(e, t) {
	Pr(e, "da", t);
}
function Pr(e, t, n = Ja) {
	let r = e.__wdc ||= () => {
		let t = n;
		for (; t;) {
			if (t.isDeactivated) return;
			t = t.parent;
		}
		return e();
	};
	if (Ir(t, r, n), n) {
		let e = n.parent;
		for (; e && e.parent;) jr(e.parent.vnode) && Fr(r, t, n, e), e = e.parent;
	}
}
function Fr(e, t, n, r) {
	let i = Ir(t, e, r, !0), a = Ir("um", () => c(r[t], i), n);
	a.flags = 16;
}
function Ir(e, t, n = Ja, r = !1) {
	if (n) {
		let i = n[e] || (n[e] = []), a = t.__weh ||= (...r) => {
			Ve();
			let i = Qa(n), a = mn(t, n, e, r);
			return i(), He(), a;
		};
		return r ? i.unshift(a) : i.push(a), a;
	}
}
var Lr = (e) => (t, n = Ja) => {
	to && e !== "sp" || Ir(e, (...e) => t(...e), n);
}, Rr = Lr("bm"), zr = Lr("m"), Br = Lr("bu"), Vr = Lr("u"), Hr = Lr("bum"), Ur = Lr("um"), Wr = Lr("sp"), Gr = Lr("rtg"), Kr = Lr("rtc");
function qr(e, t = Ja) {
	Ir("ec", e, t);
}
var Jr = "components", Yr = /* @__PURE__ */ Symbol.for("v-ndc");
function Xr(e) {
	return g(e) ? Zr(Jr, e, !1) || e : e || Yr;
}
function Zr(e, t, n = !0, r = !1) {
	let i = Fn || Ja;
	if (i) {
		let n = i.type;
		if (e === Jr) {
			let e = uo(n, !1);
			if (e && (e === t || e === k(t) || e === M(k(t)))) return n;
		}
		let a = Qr(i[e] || n[e], t) || Qr(i.appContext[e], t);
		return !a && r ? n : a;
	}
}
function Qr(e, t) {
	return e && (e[t] || e[k(t)] || e[M(k(t))]);
}
function $r(e, t, n, r) {
	let i, a = n && n[r], o = d(e);
	if (o || g(e)) {
		let n = o && /* @__PURE__ */ Bt(e), r = !1, s = !1;
		n && (r = !/* @__PURE__ */ Ht(e), s = /* @__PURE__ */ Vt(e), e = nt(e)), i = Array(e.length);
		for (let n = 0, o = e.length; n < o; n++) i[n] = t(r ? s ? Kt(Gt(e[n])) : Gt(e[n]) : e[n], n, void 0, a && a[n]);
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
function ei(e, t, n, r, i, a) {
	if (n ??= {}, Fn.ce || Fn.parent && Ar(Fn.parent) && Fn.parent.ce) {
		let e = a != null && n.key == null ? s({}, n, { key: a }) : n, i = Object.keys(e).length > 0;
		return t !== "default" && (e.name = t), q(), Oa(K, null, [X("slot", e, r && r())], i ? -2 : 64);
	}
	let o = e[t];
	o && o._c && (o._d = !1);
	let c = Sa.length;
	q();
	let l;
	try {
		let i = o && ti(o(n)), s = n.key || a || i && i.key;
		l = Oa(K, { key: (s && !_(s) ? s : `_${t}`) + (!i && r ? "_fb" : "") }, i || (r ? r() : []), i && e._ === 1 ? 64 : -2);
	} catch (e) {
		for (let e = Sa.length; e > c; e--) wa();
		throw e;
	} finally {
		o && o._c && (o._d = !0);
	}
	return !i && l.scopeId && (l.slotScopeIds = [l.scopeId + "-s"]), l;
}
function ti(e) {
	return e.some((e) => !ka(e) || !(e.type === ba || e.type === K && !ti(e.children))) ? e : null;
}
var ni = (e) => e ? eo(e) ? lo(e) : ni(e.parent) : null, ri = /* @__PURE__ */ s(/* @__PURE__ */ Object.create(null), {
	$: (e) => e,
	$el: (e) => e.vnode.el,
	$data: (e) => e.data,
	$props: (e) => e.props,
	$attrs: (e) => e.attrs,
	$slots: (e) => e.slots,
	$refs: (e) => e.refs,
	$parent: (e) => ni(e.parent),
	$root: (e) => ni(e.root),
	$host: (e) => e.ce,
	$emit: (e) => e.emit,
	$options: (e) => mi(e),
	$forceUpdate: (e) => e.f ||= () => {
		En(e.update);
	},
	$nextTick: (e) => e.n ||= wn.bind(e.proxy),
	$watch: (e) => qn.bind(e)
}), ii = (e, n) => e !== t && !e.__isScriptSetup && u(e, n), ai = {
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
			else if (ii(i, n)) return s[n] = 1, i[n];
			else if (a !== t && u(a, n)) return s[n] = 2, a[n];
			else if (u(o, n)) return s[n] = 3, o[n];
			else if (r !== t && u(r, n)) return s[n] = 4, r[n];
			else li && (s[n] = 0);
		}
		let d = ri[n], f, p;
		if (d) return n === "$attrs" && Qe(e.attrs, "get", ""), d(e);
		if ((f = c.__cssModules) && (f = f[n])) return f;
		if (r !== t && u(r, n)) return s[n] = 4, r[n];
		if (p = l.config.globalProperties, u(p, n)) return p[n];
	},
	set({ _: e }, n, r) {
		let { data: i, setupState: a, ctx: o } = e;
		return ii(a, n) ? (a[n] = r, !0) : i !== t && u(i, n) ? (i[n] = r, !0) : u(e.props, n) || n[0] === "$" && n.slice(1) in e ? !1 : (o[n] = r, !0);
	},
	has({ _: { data: e, setupState: n, accessCache: r, ctx: i, appContext: a, props: o, type: s } }, c) {
		let l;
		return !!(r[c] || e !== t && c[0] !== "$" && u(e, c) || ii(n, c) || u(o, c) || u(i, c) || u(ri, c) || u(a.config.globalProperties, c) || (l = s.__cssModules) && l[c]);
	},
	defineProperty(e, t, n) {
		return n.get == null ? u(n, "value") && this.set(e, t, n.value, null) : e._.accessCache[t] = 0, Reflect.defineProperty(e, t, n);
	}
};
function oi() {
	return si("useSlots").slots;
}
function si(e) {
	let t = Ya();
	return t.setupContext ||= co(t);
}
function ci(e) {
	return d(e) ? e.reduce((e, t) => (e[t] = null, e), {}) : e;
}
var li = !0;
function ui(e) {
	let t = mi(e), n = e.proxy, i = e.ctx;
	li = !1, t.beforeCreate && fi(t.beforeCreate, e, "bc");
	let { data: a, computed: o, methods: s, watch: c, provide: l, inject: u, created: f, beforeMount: p, mounted: m, beforeUpdate: g, updated: _, activated: y, deactivated: b, beforeDestroy: x, beforeUnmount: S, destroyed: C, unmounted: w, render: T, renderTracked: E, renderTriggered: D, errorCaptured: O, serverPrefetch: k, expose: A, inheritAttrs: j, components: M, directives: N, filters: P } = t;
	if (u && di(u, i, null), s) for (let e in s) {
		let t = s[e];
		h(t) && (i[e] = t.bind(n));
	}
	if (a) {
		let t = a.call(n, n);
		v(t) && (e.data = /* @__PURE__ */ It(t));
	}
	if (li = !0, o) for (let e in o) {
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
	if (c) for (let e in c) pi(c[e], i, n, e);
	if (l) {
		let e = h(l) ? l.call(n) : l;
		Reflect.ownKeys(e).forEach((t) => {
			Vn(t, e[t]);
		});
	}
	f && fi(f, e, "c");
	function F(e, t) {
		d(t) ? t.forEach((t) => e(t.bind(n))) : t && e(t.bind(n));
	}
	if (F(Rr, p), F(zr, m), F(Br, g), F(Vr, _), F(Mr, y), F(Nr, b), F(qr, O), F(Kr, E), F(Gr, D), F(Hr, S), F(Ur, w), F(Wr, k), d(A)) {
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
	T && e.render === r && (e.render = T), j != null && (e.inheritAttrs = j), M && (e.components = M), N && (e.directives = N), k && Tr(e);
}
function di(e, t, n = r) {
	d(e) && (e = yi(e));
	for (let n in e) {
		let r = e[n], i;
		i = v(r) ? "default" in r ? G(r.from || n, r.default, !0) : G(r.from || n) : G(r), /* @__PURE__ */ H(i) ? Object.defineProperty(t, n, {
			enumerable: !0,
			configurable: !0,
			get: () => i.value,
			set: (e) => i.value = e
		}) : t[n] = i;
	}
}
function fi(e, t, n) {
	mn(d(e) ? e.map((e) => e.bind(t.proxy)) : e.bind(t.proxy), t, n);
}
function pi(e, t, n, r) {
	let i = r.includes(".") ? Jn(n, r) : () => n[r];
	if (g(e)) {
		let n = t[e];
		h(n) && Gn(i, n);
	} else if (h(e)) Gn(i, e.bind(n));
	else if (v(e)) {
		if (d(e)) e.forEach((e) => pi(e, t, n, r));
		else {
			let r = h(e.handler) ? e.handler.bind(n) : t[e.handler];
			h(r) && Gn(i, r, e);
		}
	}
}
function mi(e) {
	let t = e.type, { mixins: n, extends: r } = t, { mixins: i, optionsCache: a, config: { optionMergeStrategies: o } } = e.appContext, s = a.get(t), c;
	return s ? c = s : !i.length && !n && !r ? c = t : (c = {}, i.length && i.forEach((e) => hi(c, e, o, !0)), hi(c, t, o)), v(t) && a.set(t, c), c;
}
function hi(e, t, n, r = !1) {
	let { mixins: i, extends: a } = t;
	a && hi(e, a, n, !0), i && i.forEach((t) => hi(e, t, n, !0));
	for (let i in t) if (!(r && i === "expose")) {
		let r = gi[i] || n && n[i];
		e[i] = r ? r(e[i], t[i]) : t[i];
	}
	return e;
}
var gi = {
	data: _i,
	props: Si,
	emits: Si,
	methods: xi,
	computed: xi,
	beforeCreate: bi,
	created: bi,
	beforeMount: bi,
	mounted: bi,
	beforeUpdate: bi,
	updated: bi,
	beforeDestroy: bi,
	beforeUnmount: bi,
	destroyed: bi,
	unmounted: bi,
	activated: bi,
	deactivated: bi,
	errorCaptured: bi,
	serverPrefetch: bi,
	components: xi,
	directives: xi,
	watch: Ci,
	provide: _i,
	inject: vi
};
function _i(e, t) {
	return t ? e ? function() {
		return s(h(e) ? e.call(this, this) : e, h(t) ? t.call(this, this) : t);
	} : t : e;
}
function vi(e, t) {
	return xi(yi(e), yi(t));
}
function yi(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) t[e[n]] = e[n];
		return t;
	}
	return e;
}
function bi(e, t) {
	return e ? [...new Set([].concat(e, t))] : t;
}
function xi(e, t) {
	return e ? s(/* @__PURE__ */ Object.create(null), e, t) : t;
}
function Si(e, t) {
	return e ? d(e) && d(t) ? [.../* @__PURE__ */ new Set([...e, ...t])] : s(/* @__PURE__ */ Object.create(null), ci(e), ci(t ?? {})) : t;
}
function Ci(e, t) {
	if (!e) return t;
	if (!t) return e;
	let n = s(/* @__PURE__ */ Object.create(null), e);
	for (let r in t) n[r] = bi(e[r], t[r]);
	return n;
}
function wi() {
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
var Ti = 0;
function Ei(e, t) {
	return function(n, r = null) {
		h(n) || (n = s({}, n)), r != null && !v(r) && (r = null);
		let i = wi(), a = /* @__PURE__ */ new WeakSet(), o = [], c = !1, l = i.app = {
			_uid: Ti++,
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
				c && (mn(o, l._instance, 16), e(null, l._container), delete l._container.__vue_app__);
			},
			provide(e, t) {
				return i.provides[e] = t, l;
			},
			runWithContext(e) {
				let t = Di;
				Di = l;
				try {
					return e();
				} finally {
					Di = t;
				}
			}
		};
		return l;
	};
}
var Di = null, Oi = (e, t) => t === "modelValue" || t === "model-value" ? e.modelModifiers : e[`${t}Modifiers`] || e[`${k(t)}Modifiers`] || e[`${j(t)}Modifiers`];
function ki(e, n, ...r) {
	if (e.isUnmounted) return;
	let i = e.vnode.props || t, a = r, o = n.startsWith("update:"), s = o && Oi(i, n.slice(7));
	s && (s.trim && (a = r.map((e) => g(e) ? e.trim() : e)), s.number && (a = a.map(L)));
	let c, l = i[c = N(n)] || i[c = N(k(n))];
	!l && o && (l = i[c = N(j(n))]), l && mn(l, e, 6, a);
	let u = i[c + "Once"];
	if (u) {
		if (!e.emitted) e.emitted = {};
		else if (e.emitted[c]) return;
		e.emitted[c] = !0, mn(u, e, 6, a);
	}
}
var Ai = /* @__PURE__ */ new WeakMap();
function ji(e, t, n = !1) {
	let r = n ? Ai : t.emitsCache, i = r.get(e);
	if (i !== void 0) return i;
	let a = e.emits, o = {}, c = !1;
	if (!h(e)) {
		let r = (e) => {
			let n = ji(e, t, !0);
			n && (c = !0, s(o, n));
		};
		!n && t.mixins.length && t.mixins.forEach(r), e.extends && r(e.extends), e.mixins && e.mixins.forEach(r);
	}
	return !a && !c ? (v(e) && r.set(e, null), null) : (d(a) ? a.forEach((e) => o[e] = null) : s(o, a), v(e) && r.set(e, o), o);
}
function Mi(e, t) {
	return !e || !a(t) ? !1 : (t = t.slice(2), t = t === "Once" ? t : t.replace(/Once$/, ""), u(e, t[0].toLowerCase() + t.slice(1)) || u(e, j(t)) || u(e, t));
}
function Ni(e) {
	let { type: t, vnode: n, proxy: r, withProxy: i, propsOptions: [a], slots: s, attrs: c, emit: l, render: u, renderCache: d, props: f, data: p, setupState: m, ctx: h, inheritAttrs: g } = e, _ = Ln(e), v, y;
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
			}) : e(f, null)), y = t.props ? c : Fi(c);
		}
	} catch (t) {
		Sa.length = 0, hn(t, e, 1), v = X(ba);
	}
	let b = v;
	if (y && g !== !1) {
		let e = Object.keys(y), { shapeFlag: t } = b;
		e.length && t & 7 && (a && e.some(o) && (y = Ii(y, a)), b = Fa(b, y, !1, !0));
	}
	return n.dirs && (b = Fa(b, null, !1, !0), b.dirs = b.dirs ? b.dirs.concat(n.dirs) : n.dirs), n.transition && xr(Zn(b.type) && br(b) || b, n.transition), v = b, Ln(_), v;
}
function Pi(e, t = !0) {
	let n;
	for (let t = 0; t < e.length; t++) {
		let r = e[t];
		if (ka(r)) {
			if (r.type !== ba || r.children === "v-if") {
				if (n) return;
				n = r;
			}
		} else return;
	}
	return n;
}
var Fi = (e) => {
	let t;
	for (let n in e) (n === "class" || n === "style" || a(n)) && ((t ||= {})[n] = e[n]);
	return t;
}, Ii = (e, t) => {
	let n = {};
	for (let r in e) o(r) && r.slice(9) in t || (n[r] = e[r]);
	return n;
};
function Li(e, t, n) {
	let { props: r, children: i, component: a } = e, { props: o, children: s, patchFlag: c } = t, l = a.emitsOptions;
	if (t.dirs || t.transition) return !0;
	if (n && c >= 0) {
		if (c & 1024) return !0;
		if (c & 16) return r ? Ri(r, o, l) : !!o;
		if (c & 8) {
			let e = t.dynamicProps;
			for (let t = 0; t < e.length; t++) {
				let n = e[t];
				if (zi(o, r, n) && !Mi(l, n)) return !0;
			}
		}
	} else return (i || s) && (!s || !s.$stable) ? !0 : r === o ? !1 : r ? !o || Ri(r, o, l) : !!o;
	return !1;
}
function Ri(e, t, n) {
	let r = Object.keys(t);
	if (r.length !== Object.keys(e).length) return !0;
	for (let i = 0; i < r.length; i++) {
		let a = r[i];
		if (!u(e, a) || zi(t, e, a) && !Mi(n, a)) return !0;
	}
	return !1;
}
function zi(e, t, n) {
	let r = e[n], i = t[n];
	return n === "style" && v(r) && v(i) ? !me(r, i) : r !== i;
}
function Bi({ vnode: e, parent: t, suspense: n }, r) {
	for (; t;) {
		let n = t.subTree;
		if (n.suspense && n.suspense.activeBranch === e && (n.suspense.vnode.el = n.el = r, e = n), n === e) (e = t.vnode).el = r, t = t.parent;
		else break;
	}
	n && n.activeBranch === e && (n.vnode.el = r);
}
var Vi = {}, Hi = () => Object.create(Vi), Ui = (e) => Object.getPrototypeOf(e) === Vi;
function Wi(e, t, n, r = !1) {
	let i = {}, a = Hi();
	e.propsDefaults = /* @__PURE__ */ Object.create(null), Ki(e, t, i, a);
	for (let t in e.propsOptions[0]) t in i || (i[t] = void 0);
	e.props = n ? r ? i : /* @__PURE__ */ Lt(i) : e.type.props ? i : a, e.attrs = a;
}
function Gi(e, t, n, r) {
	let { props: i, attrs: a, vnode: { patchFlag: o } } = e, s = /* @__PURE__ */ V(i), [c] = e.propsOptions, l = !1;
	if ((r || o > 0) && !(o & 16)) {
		if (o & 8) {
			let n = e.vnode.dynamicProps;
			for (let r = 0; r < n.length; r++) {
				let o = n[r];
				if (Mi(e.emitsOptions, o)) continue;
				let d = t[o];
				if (c) {
					if (u(a, o)) d !== a[o] && (a[o] = d, l = !0);
					else {
						let t = k(o);
						i[t] = qi(c, s, t, d, e, !1);
					}
				} else d !== a[o] && (a[o] = d, l = !0);
			}
		}
	} else {
		Ki(e, t, i, a) && (l = !0);
		let r;
		for (let a in s) t && (u(t, a) || (r = j(a)) !== a && u(t, r)) || (c ? n && (n[a] !== void 0 || n[r] !== void 0) && (i[a] = qi(c, s, a, void 0, e, !0)) : delete i[a]);
		if (a !== s) for (let e in a) t && u(t, e) || (delete a[e], l = !0);
	}
	l && $e(e.attrs, "set", "");
}
function Ki(e, n, r, i) {
	let [a, o] = e.propsOptions, s = !1, c;
	if (n) for (let t in n) {
		if (T(t)) continue;
		let l = n[t], d;
		a && u(a, d = k(t)) ? !o || !o.includes(d) ? r[d] = l : (c ||= {})[d] = l : Mi(e.emitsOptions, t) || t in i && l === i[t] || (i[t] = l, s = !0);
	}
	if (o) {
		let n = /* @__PURE__ */ V(r), i = c || t;
		for (let t = 0; t < o.length; t++) {
			let s = o[t];
			r[s] = qi(a, n, s, i[s], e, !u(i, s));
		}
	}
	return s;
}
function qi(e, t, n, r, i, a) {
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
var Ji = /* @__PURE__ */ new WeakMap();
function Yi(e, r, i = !1) {
	let a = i ? Ji : r.propsCache, o = a.get(e);
	if (o) return o;
	let c = e.props, l = {}, f = [], p = !1;
	if (!h(e)) {
		let t = (e) => {
			p = !0;
			let [t, n] = Yi(e, r, !0);
			s(l, t), n && f.push(...n);
		};
		!i && r.mixins.length && r.mixins.forEach(t), e.extends && t(e.extends), e.mixins && e.mixins.forEach(t);
	}
	if (!c && !p) return v(e) && a.set(e, n), n;
	if (d(c)) for (let e = 0; e < c.length; e++) {
		let n = k(c[e]);
		Xi(n) && (l[n] = t);
	}
	else if (c) for (let e in c) {
		let t = k(e);
		if (Xi(t)) {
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
function Xi(e) {
	return e[0] !== "$" && !T(e);
}
var Zi = (e) => e === "_" || e === "_ctx" || e === "$stable", Qi = (e) => d(e) ? e.map(za) : [za(e)], $i = (e, t, n) => {
	if (t._n) return t;
	let r = Rn((...e) => Qi(t(...e)), n);
	return r._c = !1, r;
}, ea = (e, t, n) => {
	let r = e._ctx;
	for (let n in e) {
		if (Zi(n)) continue;
		let i = e[n];
		if (h(i)) t[n] = $i(n, i, r);
		else if (i != null) {
			let e = Qi(i);
			t[n] = () => e;
		}
	}
}, ta = (e, t) => {
	let n = Qi(t);
	e.slots.default = () => n;
}, na = (e, t, n) => {
	for (let r in t) (n || !Zi(r)) && (e[r] = t[r]);
}, ra = (e, t, n) => {
	let r = e.slots = Hi();
	if (e.vnode.shapeFlag & 32) {
		let e = t._;
		e ? (na(r, t, n), n && I(r, "_", e, !0)) : ea(t, r);
	} else t && ta(e, t);
}, ia = (e, n, r) => {
	let { vnode: i, slots: a } = e, o = !0, s = t;
	if (i.shapeFlag & 32) {
		let e = n._;
		e ? r && e === 1 ? o = !1 : na(a, n, r) : (o = !n.$stable, ea(n, a)), s = n;
	} else n && (ta(e, n), s = { default: 1 });
	if (o) for (let e in a) !Zi(e) && s[e] == null && delete a[e];
}, aa = va;
function oa(e) {
	return sa(e);
}
function sa(e, i) {
	let a = te();
	a.__VUE__ = !0;
	let { insert: o, remove: s, patchProp: c, createElement: l, createText: u, createComment: d, setText: f, setElementText: p, parentNode: m, nextSibling: h, setScopeId: g = r, insertStaticContent: _ } = e, v = (e, t, r, i = null, a = null, o = null, s = void 0, c = null, l = !!t.dynamicChildren) => {
		if (e === t) return;
		e && !Aa(e, t) && (i = le(e), ae(e, a, o, !0), e = null), t.patchFlag === -2 && (l = !1, t.dynamicChildren = null), t.dynamicChildren && e && e.dynamicChildren && e.dynamicChildren.hasOnce && (t.dynamicChildren === n && (t.dynamicChildren = []), t.dynamicChildren.hasOnce = !0);
		let { type: u, ref: d, shapeFlag: f } = t;
		switch (u) {
			case ya:
				y(e, t, r, i);
				break;
			case ba:
				b(e, t, r, i);
				break;
			case xa:
				e ?? x(t, r, i, s);
				break;
			case K:
				M(e, t, r, i, a, o, s, c, l);
				break;
			default: f & 1 ? w(e, t, r, i, a, o, s, c, l) : f & 6 ? N(e, t, r, i, a, o, s, c, l) : (f & 64 || f & 128) && u.process(e, t, r, i, a, o, s, c, l, de);
		}
		d != null && a ? Or(d, e && e.ref, o, t || e, !t) : d == null && e && e.ref != null && Or(e.ref, null, o, e, !0);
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
		if (d = e.el = l(e.type, a, m && m.is, m), h & 8 ? p(d, e.children) : h & 16 && O(e.children, d, null, r, i, ca(e, a), s, u), _ && Bn(e, null, r, "created"), D(d, e, e.scopeId, s, r), m) {
			for (let e in m) e !== "value" && !T(e) && c(d, e, null, m[e], a, r);
			"value" in m && c(d, "value", null, m.value, a), (f = m.onVnodeBeforeMount) && Ua(f, r, e);
		}
		_ && Bn(e, null, r, "beforeMount");
		let v = ua(i, g);
		v ? g.beforeEnter(d) : g && !g.persisted && (d[_a] = !0), o(d, t, n), ((f = m && m.onVnodeMounted) || v || _) && aa(() => {
			try {
				f && Ua(f, r, e), v && g.enter(d), _ && Bn(e, null, r, "mounted");
			} finally {}
		}, i);
	}, D = (e, t, n, r, i) => {
		if (n && g(e, n), r) for (let t = 0; t < r.length; t++) g(e, r[t]);
		if (i) {
			let n = i.subTree;
			if (t === n || ga(n.type) && (n.ssContent === t || n.ssFallback === t)) {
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
		if (r && la(r, !1), (g = h.onVnodeBeforeUpdate) && Ua(g, r, n, e), f && Bn(n, e, r, "beforeUpdate"), r && la(r, !0), d && (!e.dynamicChildren || e.dynamicChildren.length !== d.length) && (u = 0, s = !1, d = null), (m.innerHTML && h.innerHTML == null || m.textContent && h.textContent == null) && p(l, ""), d ? A(e.dynamicChildren, d, l, r, i, ca(n, a), o) : s || ee(e, n, l, null, r, i, ca(n, a), o, !1), u > 0) {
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
		((g = h.onVnodeUpdated) || f) && aa(() => {
			g && Ua(g, r, n, e), f && Bn(n, e, r, "updated");
		}, i);
	}, A = (e, t, n, r, i, a, o) => {
		for (let s = 0; s < t.length; s++) {
			let c = e[s], l = t[s], u = c.el || ha(c), d = u && (c.type === K || !Aa(c, l) || c.shapeFlag & 198) ? m(u) : n;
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
	}, M = (e, t, n, r, i, a, s, c, l) => {
		let d = t.el = e ? e.el : u(""), f = t.anchor = e ? e.anchor : u(""), { patchFlag: p, dynamicChildren: m, slotScopeIds: h } = t;
		h && (c = c ? c.concat(h) : h), e == null ? (o(d, n, r), o(f, n, r), O(t.children || [], n, f, i, a, s, c, l)) : p > 0 && p & 64 && m && e.dynamicChildren && e.dynamicChildren.length === m.length ? (A(e.dynamicChildren, m, n, i, a, s, c), (t.key != null || i && t === i.subTree) && da(e, t, !0)) : ee(e, t, n, f, i, a, s, c, l);
	}, N = (e, t, n, r, i, a, o, s, c) => {
		t.slotScopeIds = s, e == null ? t.shapeFlag & 512 ? i.ctx.activate(t, n, r, o, c) : P(t, n, r, i, a, o, c) : I(e, t, c);
	}, P = (e, t, n, r, i, a, o) => {
		let s = e.component = qa(e, r, i);
		if (jr(e) && (s.ctx.renderer = de), no(s, !1, o), s.asyncDep) {
			if (i && i.registerDep(s, L, o, a), !e.el) {
				let r = s.subTree = X(ba);
				b(null, r, t, n), e.placeholder = r.el;
			}
		} else L(s, e, t, n, i, a, o);
	}, I = (e, t, n) => {
		let r = t.component = e.component;
		if (Li(e, t, n)) {
			if (r.asyncDep && !r.asyncResolved) {
				t.el = e.el, t.placeholder = e.placeholder, R(r, t, n);
				return;
			}
			r.next = t, r.update();
		} else t.el = e.el, t.placeholder = e.placeholder, r.vnode = t;
	}, L = (e, t, n, r, i, a, o) => {
		let s = () => {
			if (e.isMounted) {
				let { next: t, bu: n, u: r, parent: s, vnode: c } = e;
				{
					let n = pa(e);
					if (n) {
						t && (t.el = c.el, R(e, t, o)), n.asyncDep.then(() => {
							let t = () => {
								e.job.flags & 8 || (i && i.pendingBranch ? aa(t, i) : l());
							};
							t.flags = 48, aa(t, i);
						});
						return;
					}
				}
				let u = t, d;
				la(e, !1), t ? (t.el = c.el, R(e, t, o)) : t = c, n && F(n), (d = t.props && t.props.onVnodeBeforeUpdate) && Ua(d, s, t, c), la(e, !0);
				let f = Ni(e), p = e.subTree;
				e.subTree = f, v(p, f, m(p.el || ha(p)), le(p), e, i, a), t.el = f.el, u === null && Bi(e, f.el), r && aa(r, i), (d = t.props && t.props.onVnodeUpdated) && aa(() => Ua(d, s, t, c), i);
			} else {
				let o, { el: s, props: c } = t, { bm: l, m: u, parent: d, root: f, type: p } = e, m = Ar(t);
				if (la(e, !1), l && F(l), !m && (o = c && c.onVnodeBeforeMount) && Ua(o, d, t), la(e, !0), s && pe) {
					let t = () => {
						e.subTree = Ni(e), pe(s, e.subTree, e, i, null);
					};
					m && p.__asyncHydrate ? p.__asyncHydrate(s, e, t) : t();
				} else {
					f.ce && f.ce._hasShadowRoot() && f.ce._injectChildStyle(p, e.parent ? e.parent.type : void 0);
					let o = e.subTree = Ni(e);
					v(null, o, n, r, e, i, a), t.el = o.el;
				}
				if (u && aa(u, i), !m && (o = c && c.onVnodeMounted)) {
					let e = t;
					aa(() => Ua(o, d, e), i);
				}
				(t.shapeFlag & 256 || d && Ar(d.vnode) && d.vnode.shapeFlag & 256) && e.a && aa(e.a, i), e.isMounted = !0, t = n = r = null;
			}
		};
		e.scope.on();
		let c = e.effect = new Ee(s);
		e.scope.off();
		let l = e.update = c.run.bind(c), u = e.job = c.runIfDirty.bind(c);
		u.i = e, u.id = e.uid, c.scheduler = () => En(u), la(e, !0), l();
	}, R = (e, t, n) => {
		t.component = e;
		let r = e.vnode.props;
		e.vnode = t, e.next = null, Gi(e, t.props, r, n), ia(e, t.children, n), Ve(), kn(e), He();
	}, ee = (e, t, n, r, i, a, o, s, c = !1) => {
		let l = e && e.children, u = e ? e.shapeFlag : 0, d = t.children, { patchFlag: f, shapeFlag: m } = t;
		if (f > 0) {
			if (f & 128) {
				re(l, d, n, r, i, a, o, s, c);
				return;
			}
			if (f & 256) {
				ne(l, d, n, r, i, a, o, s, c);
				return;
			}
		}
		m & 8 ? (u & 16 && ce(l, i, a), d !== l && p(n, d)) : u & 16 ? m & 16 ? re(l, d, n, r, i, a, o, s, c) : ce(l, i, a, !0) : (u & 8 && p(n, ""), m & 16 && O(d, n, r, i, a, o, s, c));
	}, ne = (e, t, r, i, a, o, s, c, l) => {
		e ||= n, t ||= n;
		let u = e.length, d = t.length, f = Math.min(u, d), p = 0;
		for (; p < f; p++) {
			let n = t[p] = l ? Ba(t[p]) : za(t[p]);
			v(e[p], n, r, null, a, o, s, c, l);
		}
		u > d ? ce(e, a, o, !0, !1, f) : O(t, r, i, a, o, s, c, l, f);
	}, re = (e, t, r, i, a, o, s, c, l) => {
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
		} else if (u > p) for (; u <= f;) ae(e[u], a, o, !0), u++;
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
					ae(n, a, o, !0);
					continue;
				}
				let i;
				if (n.key != null) i = g.get(n.key);
				else for (_ = h; _ <= p; _++) if (C[_ - h] === 0 && Aa(n, t[_])) {
					i = _;
					break;
				}
				i === void 0 ? ae(n, a, o, !0) : (C[i - h] = u + 1, i >= S ? S = i : x = !0, v(n, t[i], r, null, a, o, s, c, l), y++);
			}
			let w = x ? fa(C) : n;
			for (_ = w.length - 1, u = b - 1; u >= 0; u--) {
				let e = h + u, n = t[e], f = t[e + 1], p = e + 1 < d ? f.el || ha(f) : i;
				C[u] === 0 ? v(null, n, r, p, a, o, s, c, l) : x && (_ < 0 || u !== w[_] ? ie(n, r, p, 2) : _--);
			}
		}
	}, ie = (e, t, n, r, i = null) => {
		let { el: a, type: c, transition: l, children: u, shapeFlag: d } = e;
		if (d & 6) ie(e.component.subTree, t, n, r);
		else if (d & 128) e.suspense.move(t, n, r);
		else if (d & 64) c.move(e, t, n, de);
		else if (c === K) {
			o(a, t, n);
			for (let e = 0; e < u.length; e++) ie(u[e], t, n, r);
			o(e.anchor, t, n);
		} else if (c === xa) S(e, t, n);
		else if (r !== 2 && d & 1 && l) {
			if (r === 0) l.persisted && !a[lr] ? o(a, t, n) : (l.beforeEnter(a), o(a, t, n), aa(() => l.enter(a), i));
			else {
				let { leave: r, delayLeave: i, afterLeave: c } = l, u = () => {
					e.ctx.isUnmounted ? s(a) : o(a, t, n);
				}, d = () => {
					let e = a._isLeaving || !!a[lr];
					a._isLeaving && a[lr](!0), l.persisted && !e ? u() : r(a, () => {
						u(), c && c();
					});
				};
				i ? i(a, u, d) : d();
			}
		} else o(a, t, n);
	}, ae = (e, t, n, r = !1, i = !1) => {
		let { type: a, props: o, ref: s, children: c, dynamicChildren: l, shapeFlag: u, patchFlag: d, dirs: f, cacheIndex: p, memo: m } = e;
		if ((d === -2 || l && l.hasOnce) && (i = !1), s != null && (Ve(), Or(s, null, n, e, !0), He()), p == null || e.ctx && e.ctx !== t || (t.renderCache[p] = void 0), u & 256 && t.ctx.deactivate(e)) return;
		let h = u & 1 && f, g = !Ar(e), _;
		if (g && (_ = o && o.onVnodeBeforeUnmount) && Ua(_, t, e), u & 6) se(e.component, n, r);
		else {
			if (u & 128) {
				e.suspense.unmount(n, r);
				return;
			}
			h && Bn(e, null, t, "beforeUnmount"), u & 64 ? e.type.remove(e, t, n, de, r) : l && !l.hasOnce && (a !== K || d > 0 && d & 64) ? ce(l, t, n, !1, !0) : (a === K && d & 384 || !i && u & 16) && ce(c, t, n), r && oe(e);
		}
		let v = m != null && p == null;
		(g && (_ = o && o.onVnodeUnmounted) || h || v) && aa(() => {
			_ && Ua(_, t, e), h && Bn(e, null, t, "unmounted"), v && (e.el = null);
		}, n);
	}, oe = (e) => {
		let { type: t, el: n, anchor: r, transition: i } = e, a = t === K;
		if (a && !i) {
			z(n, r);
			return;
		}
		if (t === xa) {
			C(e), i && !i.persisted && i.afterLeave && i.afterLeave();
			return;
		}
		let o = a ? Cr(e) : e, c = () => {
			a ? m(n) && z(n, r) : s(n), i && !i.persisted && i.afterLeave && i.afterLeave();
		};
		if (o && o.shapeFlag & 1 && i && !i.persisted) {
			let { leave: e, delayLeave: t } = i, n = o.el, r = () => e(n, c);
			t ? t(n, c, r) : r();
		} else c();
	}, z = (e, t) => {
		let n;
		for (; e !== t;) n = h(e), s(e), e = n;
		s(t);
	}, se = (e, t, n) => {
		let { bum: r, scope: i, job: a, subTree: o, um: s, m: c, a: l } = e;
		ma(c), ma(l), r && F(r), i.stop(), a ? (a.flags |= 8, ae(o, e, t, n)) : o && (o.transition = e.vnode.transition, ae(o, e, t, n)), s && aa(s, t);
		let u = () => {
			e.isUnmounted = !0;
		};
		u.flags = 16, aa(u, t);
	}, ce = (e, t, n, r = !1, i = !1, a = 0) => {
		for (let o = a; o < e.length; o++) ae(e[o], t, n, r, i);
	}, le = (e) => {
		if (e.shapeFlag & 6) return le(e.component.subTree);
		if (e.shapeFlag & 128) return e.suspense.next();
		let t = h(e.anchor || e.el), n = t && t[Xn];
		return n ? h(n) : t;
	}, ue = (e, t, n) => {
		Mn(() => {
			e == null ? t._vnode && ae(t._vnode, null, null, !0) : v(t._vnode || null, e, t, null, null, null, n), t._vnode = e;
		}, e && t._vnode ? void 0 : e && e.component ? e.component.uid : Ka());
	}, de = {
		p: v,
		um: ae,
		m: ie,
		r: oe,
		mt: P,
		mc: O,
		pc: ee,
		pbc: A,
		n: le,
		o: e
	}, fe, pe;
	return i && ([fe, pe] = i(de)), {
		render: ue,
		hydrate: fe,
		createApp: Ei(ue, fe)
	};
}
function ca({ type: e, props: t }, n) {
	return n === "svg" && e === "foreignObject" || n === "mathml" && e === "annotation-xml" && t && t.encoding && t.encoding.includes("html") ? void 0 : n;
}
function la({ effect: e, job: t }, n) {
	n ? (e.flags |= 32, t.flags |= 4) : (e.flags &= -33, t.flags &= -5);
}
function ua(e, t) {
	return (!e || e && !e.pendingBranch) && t && !t.persisted;
}
function da(e, t, n = !1) {
	let r = e.children, i = t.children;
	if (d(r) && d(i)) for (let e = 0; e < r.length; e++) {
		let t = r[e], a = i[e];
		a.shapeFlag & 1 && !a.dynamicChildren && ((a.patchFlag <= 0 || a.patchFlag === 32) && (a = i[e] = Ba(i[e]), a.el = t.el), !n && a.patchFlag !== -2 && da(t, a)), a.type === ya && (a.patchFlag === -1 && (a = i[e] = Ba(a)), a.el = t.el), a.type === ba && !a.el && (a.el = t.el);
	}
}
function fa(e) {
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
function pa(e) {
	let t = e.subTree.component;
	if (t) return t.asyncDep && !t.asyncResolved ? t : pa(t);
}
function ma(e) {
	if (e) for (let t = 0; t < e.length; t++) e[t].flags |= 8;
}
function ha(e) {
	if (e.placeholder) return e.placeholder;
	let t = e.component;
	if (t) return ha(t.subTree);
	let n = e.suspense;
	return n && n.activeBranch ? ha(n.activeBranch) : null;
}
var ga = (e) => e.__isSuspense, _a = /* @__PURE__ */ Symbol("_deferredEnter");
function va(e, t) {
	t && t.pendingBranch ? d(e) ? t.effects.push(...e) : t.effects.push(e) : On(e);
}
var K = /* @__PURE__ */ Symbol.for("v-fgt"), ya = /* @__PURE__ */ Symbol.for("v-txt"), ba = /* @__PURE__ */ Symbol.for("v-cmt"), xa = /* @__PURE__ */ Symbol.for("v-stc"), Sa = [], Ca = null;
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
var ja = ({ key: e }) => e ?? null, Ma = ({ ref: e, ref_key: t, ref_for: n }) => (typeof e == "number" && (e = "" + e), e == null ? null : g(e) || /* @__PURE__ */ H(e) || h(e) ? {
	i: Fn,
	r: e,
	k: t,
	f: !!n
} : e);
function Y(e, t = null, n = null, r = 0, i = null, a = e === K ? 0 : 1, o = !1, s = !1) {
	let c = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e,
		props: t,
		key: t && ja(t),
		ref: t && Ma(t),
		scopeId: In,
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
		ctx: Fn
	};
	return s ? (Va(c, n), a & 128 && e.normalize(c)) : n && (c.shapeFlag |= g(n) ? 8 : 16), Ta > 0 && !o && Ca && (c.patchFlag > 0 || a & 6) && c.patchFlag !== 32 && Ca.push(c), c;
}
var X = Na;
function Na(e, t = null, n = null, r = 0, i = null, a = !1) {
	if (e && e !== Yr || (e = ba), ka(e)) {
		let r = Fa(e, t, !0);
		return n && Va(r, n), Ta > 0 && !a && Ca && (r.shapeFlag & 6 ? Ca[Ca.indexOf(e)] = r : Ca.push(r)), r.patchFlag = -2, r;
	}
	if (fo(e) && (e = e.__vccOpts), t) {
		t = Pa(t);
		let { class: e, style: n } = t;
		e && !g(e) && (t.class = z(e)), v(n) && (/* @__PURE__ */ Ut(n) && !d(n) && (n = s({}, n)), t.style = ne(n));
	}
	let o = g(e) ? 1 : ga(e) ? 128 : Zn(e) ? 64 : v(e) ? 4 : h(e) ? 2 : 0;
	return Y(e, t, n, r, i, o, a, !0);
}
function Pa(e) {
	return e ? /* @__PURE__ */ Ut(e) ? s({}, e) : Ui(e) ? s({}, e[oo] || e) : e : null;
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
		patchFlag: t && e.type !== K ? o === -1 ? 16 : o | 16 : o,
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
	return c && r && xr(u, c.clone(u)), u;
}
function Ia(e = " ", t = 0) {
	return X(ya, null, e, t);
}
function La(e, t) {
	let n = X(xa, null, e);
	return n.staticCount = t, n;
}
function Ra(e = "", t = !1) {
	return t ? (q(), Oa(ba, null, e)) : X(ba, null, e);
}
function za(e) {
	return e == null || typeof e == "boolean" ? X(ba) : d(e) ? X(K, null, e.slice()) : ka(e) ? Ba(e) : X(ya, null, String(e));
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
			!r && !Ui(t) ? t._ctx = Fn : r === 3 && Fn && (Fn.slots._ === 1 ? t._ = 1 : (t._ = 2, e.patchFlag |= 1024));
		}
	} else if (h(t)) {
		if (r & 65) {
			Va(e, { default: t });
			return;
		}
		t = {
			default: t,
			_ctx: Fn
		}, n = 32;
	} else t = String(t), r & 64 ? (n = 16, t = [Ia(t)]) : n = 8;
	e.children = t, e.shapeFlag |= n;
}
function Ha(...e) {
	let t = {};
	for (let n = 0; n < e.length; n++) {
		let r = e[n];
		for (let e in r) if (e === "class") t.class !== r.class && (t.class = z([t.class, r.class]));
		else if (e === "style") t.style = ne([t.style, r.style]);
		else if (a(e)) {
			let n = t[e], i = r[e];
			i && n !== i && !(d(n) && n.includes(i)) ? t[e] = n ? [].concat(n, i) : i : i == null && n == null && !o(e) && (t[e] = i);
		} else e !== "" && (t[e] = r[e]);
	}
	return t;
}
function Ua(e, t, n, r = null) {
	mn(e, t, 7, [n, r]);
}
var Wa = /* @__PURE__ */ wi(), Ga = 0;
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
		scope: new Se(!0),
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
		propsOptions: Yi(i, a),
		emitsOptions: ji(i, a),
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
	return o.ctx = { _: o }, o.root = n ? n.root : o, o.emit = ki.bind(null, o), e.ce && e.ce(o), o;
}
var Ja = null, Ya = () => Ja || Fn, Xa, Za;
{
	let e = te(), t = (t, n) => {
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
	Wi(e, r, a, t), ra(e, i, n || t);
	let o = a ? ro(e, t) : void 0;
	return t && Za(!1), o;
}
function ro(e, t) {
	let n = e.type;
	e.accessCache = /* @__PURE__ */ Object.create(null), e.proxy = new Proxy(e.ctx, ai);
	let { setup: r } = n;
	if (r) {
		Ve();
		let n = e.setupContext = r.length > 1 ? co(e) : null, i = Qa(e), a = pn(r, e, 0, [e.props, n]), o = y(a);
		if (He(), i(), (o || e.sp) && !Ar(e) && Tr(e), o) {
			if (a.then($a, $a), t) return a.then((n) => {
				Za(!0);
				try {
					io(e, n, t);
				} finally {
					Za(!1);
				}
			}).catch((t) => {
				hn(t, e, 0, void 0, !0), e.ssrRender = (e, t) => t("<!---->");
			});
			e.asyncDep = a;
		} else io(e, a, t);
	} else ao(e, t);
}
function io(e, t, n) {
	h(t) ? e.type.__ssrInlineRender ? e.ssrRender = t : e.render = t : v(t) && (e.setupState = Qt(t)), ao(e, n);
}
function ao(e, t, n) {
	let i = e.type;
	e.render ||= i.render || r;
	{
		let t = Qa(e);
		Ve();
		try {
			ui(e);
		} finally {
			He(), t();
		}
	}
}
var oo = /* @__PURE__ */ Symbol(), so = { get(e, t) {
	return Qe(e, "get", ""), t === oo ? e : e[t];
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
	return e.exposed ? e.exposeProxy ||= new Proxy(Qt(Wt(e.exposed)), {
		get(t, n) {
			if (n in t) return t[n];
			if (n in ri) return ri[n](e);
		},
		has(e, t) {
			return t in e || t in ri;
		}
	}) : e.proxy;
}
function uo(e, t = !0) {
	return h(e) ? e.displayName || e.name : e.name || t && e.__name;
}
function fo(e) {
	return h(e) && "__vccOpts" in e;
}
var Z = (e, t) => /* @__PURE__ */ on(e, t, to);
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
}, Oo = /* @__PURE__ */ s({}, pr, Do), ko = /* @__PURE__ */ ((e) => (e.displayName = "Transition", e.props = Oo, e))((e, { slots: t }) => po(gr, Mo(e), t)), Ao = (e, t = []) => {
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
	return R(e);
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
	r = M(r);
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
function as(e, t, n, r, i, a = ce(t)) {
	r && t.startsWith("xlink:") ? n == null ? e.removeAttributeNS(is, t.slice(6, t.length)) : e.setAttributeNS(is, t, n) : n == null || a && !le(n) ? e.removeAttribute(t) : e.setAttribute(t, a ? "" : _(n) ? String(n) : n);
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
		r === "boolean" ? n = le(n) : n == null && r === "string" ? (n = "", o = !0) : r === "number" && (n = 0, o = !0);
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
				e && mn(e, t, 5, a);
			}
		} else mn(r, t, 5, [e]);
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
	return d(t) ? (e) => F(t, e) : t;
}, Cs = /* @__PURE__ */ Symbol("_assign"), ws = {
	deep: !0,
	created(e, t, n) {
		e[Cs] = Ss(n), ss(e, "change", () => {
			let t = e._modelValue, n = Es(e), r = e.checked, i = e[Cs];
			if (d(t)) {
				let e = he(t, n), a = e !== -1;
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
	if (d(t)) i = he(t, r.props.value) > -1;
	else if (p(t)) i = t.has(r.props.value);
	else {
		if (t === n) return;
		i = me(t, Ds(e, !0));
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
	return Ms ||= oa(js);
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
	let n = /* @__PURE__ */ qt();
	return Wn(() => {
		n.value = e();
	}, {
		...t,
		flush: t?.flush ?? "sync"
	}), /* @__PURE__ */ Rt(n);
}
function vm(e, t) {
	return Ce() ? (we(e, t), !0) : !1;
}
var ym = typeof window < "u" && typeof document < "u";
typeof WorkerGlobalScope < "u" && globalThis instanceof WorkerGlobalScope;
var bm = (e) => e != null, xm = Object.prototype.toString, Sm = (e) => xm.call(e) === "[object Object]", Cm = () => {};
function wm(e) {
	return Array.isArray(e) ? e : [e];
}
function Tm(e, t, n) {
	return Gn(e, t, {
		...n,
		immediate: !0
	});
}
// node_modules/.pnpm/@vueuse+core@15.0.0_vue@3.5.47/node_modules/@vueuse/core/dist/index.js
var Em = ym ? window : void 0;
ym && window.document, ym && window.navigator, ym && window.location;
function Dm(e) {
	let t = Xt(e);
	return t?.$el ?? t;
}
function Om(...e) {
	let t = (e, t, n, r) => (e.addEventListener(t, n, r), () => e.removeEventListener(t, n, r)), n = Z(() => {
		let t = wm(Xt(e[0])).filter((e) => e != null);
		return t.every((e) => typeof e != "string") ? t : void 0;
	});
	return Tm(() => [
		n.value?.map((e) => Dm(e)) ?? [Em].filter((e) => e != null),
		wm(Xt(n.value ? e[1] : e[0])),
		wm(W(n.value ? e[2] : e[1])),
		Xt(n.value ? e[3] : e[2])
	], ([e, n, r, i], a, o) => {
		if (!e?.length || !n?.length || !r?.length) return;
		let s = Sm(i) ? { ...i } : i, c = e.flatMap((e) => n.flatMap((n) => r.map((r) => t(e, n, r, s))));
		o(() => {
			c.forEach((e) => e());
		});
	}, { flush: "post" });
}
function km() {
	let e = /* @__PURE__ */ qt(!1), t = Ya();
	return t && zr(() => {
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
	}, c = Gn(Z(() => {
		let t = wm(Xt(e)).map(Dm).filter(bm);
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
	}, c = Wn(() => {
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
	}, o = /* @__PURE__ */ qt(), s = () => {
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
	}, c = Gn(Z(() => {
		let t = Xt(e);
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
	let t = e || (Ya() ? G(Hm, /* @__PURE__ */ U("el")) : /* @__PURE__ */ U("el"));
	return Z(() => W(t) || "el");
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
}, Xh = "Thumb", Zh = /* @__PURE__ */ wr({
	__name: "thumb",
	props: dm,
	setup(e) {
		let t = e, n = G(fm), r = Wm("scrollbar");
		n || mm(Xh, "can not inject scrollbar context");
		let i = /* @__PURE__ */ U(), a = /* @__PURE__ */ U(), o = /* @__PURE__ */ U({}), s = /* @__PURE__ */ U(!1), c = !1, l = !1, u = 0, d = 0, f = ym ? document.onselectstart : null, p = Z(() => lm[t.vertical ? "vertical" : "horizontal"]), m = Z(() => um({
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
		Hr(() => {
			w(), document.removeEventListener("mouseup", x);
		});
		let w = () => {
			document.onselectstart !== f && (document.onselectstart = f);
		};
		return Om(/* @__PURE__ */ nn(n, "scrollbarElement"), "mousemove", S), Om(/* @__PURE__ */ nn(n, "scrollbarElement"), "mouseleave", C), (t, n) => (q(), Oa(ko, {
			name: W(r).b("fade"),
			persisted: ""
		}, {
			default: Rn(() => [zn(Y("div", {
				ref_key: "instance",
				ref: i,
				class: z([W(r).e("bar"), W(r).is(p.value.key)]),
				onMousedown: v,
				onClick: n[0] ||= As(() => {}, ["stop"])
			}, [Y("div", {
				ref_key: "thumb",
				ref: a,
				class: z(W(r).e("thumb")),
				style: ne(m.value),
				onMousedown: _
			}, null, 38)], 34), [[qo, e.always || s.value]])]),
			_: 1
		}, 8, ["name"]));
	}
}), Qh = /* @__PURE__ */ wr({
	__name: "bar",
	props: Gm,
	setup(e, { expose: t }) {
		let n = e, r = G(fm), i = /* @__PURE__ */ U(0), a = /* @__PURE__ */ U(0), o = /* @__PURE__ */ U(""), s = /* @__PURE__ */ U(""), c = /* @__PURE__ */ U(1), l = /* @__PURE__ */ U(1);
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
		}), (t, n) => (q(), J(K, null, [X(Zh, {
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
var tg = /* @__PURE__ */ wr({
	__name: "mask",
	props: { mask: {
		type: [Boolean, String],
		required: !0
	} },
	setup(e, { expose: t }) {
		let n = Wm("scrollbar"), r = G(fm), i = [
			"top",
			"bottom",
			"left",
			"right"
		], a = /* @__PURE__ */ Lt({
			top: !1,
			bottom: !1,
			left: !1,
			right: !1
		}), o = /* @__PURE__ */ qt({}), s = () => {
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
			class: z(W(n).e("mask")),
			"aria-hidden": "true"
		}, [(q(), J(K, null, $r(i, (t) => X(ko, {
			key: t,
			name: W(n).b("mask-fade")
		}, {
			default: Rn(() => [e.mask === !0 || e.mask === t ? zn((q(), J("div", {
				key: 0,
				class: z(W(n).e(`${t}-mask`)),
				style: ne(o.value[t]),
				"aria-hidden": "true"
			}, null, 6)), [[qo, W(a)[t]]]) : Ra("v-if", !0)]),
			_: 2
		}, 1032, ["name"])), 64))], 2));
	}
}), ng = ["tabindex"], rg = "ElScrollbar", ig = qp(/* @__PURE__ */ wr({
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
		}, m = /* @__PURE__ */ U(), h = /* @__PURE__ */ U(), g = /* @__PURE__ */ U(), _ = /* @__PURE__ */ U(), y = /* @__PURE__ */ U(), b = Z(() => {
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
		return Gn(() => r.noresize, (e) => {
			e ? (o?.(), s?.(), c?.()) : ({stop: o} = Pm(g, A), {stop: s} = Pm(h, A), c = Om("resize", A));
		}, { immediate: !0 }), Gn(() => [r.maxHeight, r.height], () => {
			(!r.native || r.mask) && wn(() => {
				A();
			});
		}), Vn(fm, /* @__PURE__ */ It({
			scrollbarElement: m,
			wrapElement: h
		})), Mr(() => {
			h.value && (h.value.scrollTop = u, h.value.scrollLeft = d, y.value?.update());
		}), zr(() => {
			(!r.native || r.mask) && wn(() => {
				A();
			});
		}), Vr(() => A()), t({
			wrapRef: h,
			update: A,
			scrollTo: D,
			setScrollTop: O,
			setScrollLeft: k,
			handleScroll: E
		}), (t, n) => (q(), J("div", {
			ref_key: "scrollbarRef",
			ref: m,
			class: z(W(a).b())
		}, [
			Y("div", {
				ref_key: "wrapRef",
				ref: h,
				class: z(x.value),
				style: ne(b.value),
				tabindex: e.tabindex,
				onScroll: E,
				onTransitionend: j,
				onAnimationend: j
			}, [(q(), Oa(Xr(e.tag), {
				id: e.id,
				ref_key: "resizeRef",
				ref: g,
				class: z(S.value),
				style: ne(e.viewStyle),
				role: e.role,
				"aria-label": e.ariaLabel,
				"aria-orientation": e.ariaOrientation
			}, {
				default: Rn(() => [ei(t.$slots, "default")]),
				_: 3
			}, 8, [
				"id",
				"class",
				"style",
				"role",
				"aria-label",
				"aria-orientation"
			]))], 46, ng),
			X(ko, { name: W(a).b("mask-fade") }, {
				default: Rn(() => [e.mask ? (q(), Oa(tg, {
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
	let e = G(cg, {});
	return Z(() => W(e.size) || "");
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
	Gn(() => W(o), (o) => {
		o && hm(n, `[${a}] ${e} is about to be deprecated in version ${r}, please use ${t} instead.
For more detail, please visit: ${i}
`);
	}, { immediate: !0 });
}, mg = {
	prefix: Math.floor(Math.random() * 1e4),
	current: 0
}, hg = Symbol("elIdInjection"), gg = () => Ya() ? G(hg, mg) : mg, _g = (e) => {
	let t = gg();
	!ym && t === mg && hm("IdInjection", "Looks like you are using server rendering, you must provide a id provider to ensure the hydration process to be succeed\nusage: app.provide(ID_INJECTION_KEY, {\n  prefix: number,\n  current: number,\n})");
	let n = Um();
	return _m(() => W(e) || `${n.value}-id-${t.prefix}-${t.current++}`);
}, vg = Symbol("formContextKey"), yg = Symbol("formItemContextKey"), bg = () => ({
	form: G(vg, void 0),
	formItem: G(yg, void 0)
}), xg = (e, { formItemContext: t, disableIdGeneration: n, disableIdManagement: r }) => {
	n ||= /* @__PURE__ */ U(!1), r ||= /* @__PURE__ */ U(!1);
	let i = Ya(), a = () => {
		let e = i?.parent;
		for (; e;) {
			if (e.type.name === "ElFormItem") return !1;
			if (e.type.name === "ElLabelWrap") return !0;
			e = e.parent;
		}
		return !1;
	}, o = /* @__PURE__ */ U(), s, c = Z(() => !!(!(e.label || e.ariaLabel) && t && t.inputIds && t.inputIds?.length <= 1));
	return zr(() => {
		s = Gn([/* @__PURE__ */ nn(e, "id"), n], ([e, n]) => {
			let i = e ?? (n ? void 0 : _g().value);
			i !== o.value && (t?.removeInputId && !a() && (o.value && t.removeInputId(o.value), !r?.value && !n && i && t.addInputId(i)), o.value = i);
		}, { immediate: !0 });
	}), Ur(() => {
		s && s(), t?.removeInputId && o.value && t.removeInputId(o.value);
	}), {
		isLabeledByFormItem: c,
		inputId: o
	};
}, Sg = (e) => {
	let t = Ya();
	return Z(() => t?.proxy?.$props?.[e]);
}, Cg = (e, t = {}) => {
	let n = /* @__PURE__ */ U(void 0), r = t.prop ? n : Sg("size"), i = t.global ? n : lg(), a = t.form ? { size: void 0 } : G(vg, void 0), o = t.formItem ? { size: void 0 } : G(yg, void 0);
	return Z(() => r.value || W(e) || o?.size || a?.size || i.value || "");
}, wg = (e) => {
	let t = Sg("disabled"), n = G(vg, void 0);
	return Z(() => t.value ?? W(e) ?? n?.disabled ?? !1);
}, Tg = ({ model: e, isChecked: t }) => {
	let n = G(fg, void 0), r = G(vg, void 0), i = Z(() => {
		let r = n?.max?.value, i = n?.min?.value;
		return !Yp(r) && e.value.length >= r && !t.value || !Yp(i) && e.value.length <= i && t.value;
	});
	return {
		isDisabled: wg(Z(() => n === void 0 ? r?.disabled ?? i.value : n.disabled?.value || i.value)),
		isLimitDisabled: i
	};
}, Eg = (e, { model: t, isLimitExceeded: n, hasOwnLabel: i, isDisabled: a, isLabeledByFormItem: o }) => {
	let s = G(fg, void 0), { formItem: c } = bg(), { emit: l } = Ya();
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
		].includes(t.value)), await wn(), d(t.value, r));
	}
	let m = Z(() => s?.validateEvent || e.validateEvent);
	return Gn(() => e.modelValue, () => {
		m.value && c?.validate("change").catch(r);
	}), {
		handleChange: f,
		onClickRoot: p
	};
}, Dg = (e) => {
	let t = /* @__PURE__ */ U(!1), { emit: n, vnode: r } = Ya(), i = G(fg, void 0), a = Z(() => Yp(i) === !1), o = /* @__PURE__ */ U(!1), s = Z(() => {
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
	let r = G(fg, void 0), i = /* @__PURE__ */ U(!1), a = Z(() => Qp(e.value) ? e.label : e.value), o = Z(() => {
		let t = n.value;
		return Xp(t) ? t : d(t) ? v(a.value) ? t.map(V).some((e) => Np(e, a.value)) : t.map(V).includes(a.value) : t == null ? !!t : t === e.trueValue || t === e.trueLabel;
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
], jg = /* @__PURE__ */ wr({
	name: "ElCheckbox",
	__name: "checkbox",
	props: ug,
	emits: dg,
	setup(e) {
		let t = e, { inputId: n, isLabeledByFormItem: r, isChecked: i, isDisabled: a, isFocused: o, checkboxSize: s, hasOwnLabel: c, model: l, actualValue: u, handleChange: d, onClickRoot: f } = kg(t, oi()), p = Z(() => t.trueValue || t.falseValue || t.trueLabel || t.falseLabel ? {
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
		return (t, i) => (q(), Oa(Xr(!W(c) && W(r) ? "span" : "label"), {
			for: !W(c) && W(r) ? null : W(n),
			class: z(h.value),
			"aria-controls": e.indeterminate ? e.ariaControls : null,
			"aria-checked": e.indeterminate ? "mixed" : void 0,
			"aria-label": e.ariaLabel,
			onClick: W(f)
		}, {
			default: Rn(() => [Y("span", { class: z(g.value) }, [zn(Y("input", Ha({
				id: W(n),
				"onUpdate:modelValue": i[0] ||= (e) => /* @__PURE__ */ H(l) ? l.value = e : null,
				class: W(m).e("original"),
				type: "checkbox",
				indeterminate: e.indeterminate,
				name: e.name,
				tabindex: e.tabindex,
				disabled: W(a)
			}, p.value, {
				onChange: i[1] ||= (...e) => W(d) && W(d)(...e),
				onFocus: i[2] ||= (e) => o.value = !0,
				onBlur: i[3] ||= (e) => o.value = !1,
				onClick: i[4] ||= As(() => {}, ["stop"])
			}), null, 16, Ag), [[ws, W(l)]]), Y("span", { class: z(W(m).e("inner")) }, null, 2)], 2), W(c) ? (q(), J("span", {
				key: 0,
				class: z(W(m).e("label"))
			}, [ei(t.$slots, "default"), t.$slots.default ? Ra("v-if", !0) : (q(), J(K, { key: 0 }, [Ia(ve(e.label), 1)], 64))], 2)) : Ra("v-if", !0)]),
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
], Ng = /* @__PURE__ */ wr({
	name: "ElCheckboxButton",
	__name: "checkbox-button",
	props: ug,
	emits: dg,
	setup(e) {
		let t = e, { isFocused: n, isChecked: r, isDisabled: i, checkboxButtonSize: a, model: o, actualValue: s, handleChange: c } = kg(t, oi()), l = Z(() => t.trueValue || t.falseValue || t.trueLabel || t.falseLabel ? {
			"true-value": t.trueValue ?? t.trueLabel ?? !0,
			"false-value": t.falseValue ?? t.falseLabel ?? !1
		} : { value: s.value }), u = G(fg, void 0), d = Wm("checkbox"), f = Z(() => {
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
		return (t, a) => (q(), J("label", { class: z(p.value) }, [zn(Y("input", Ha({
			"onUpdate:modelValue": a[0] ||= (e) => /* @__PURE__ */ H(o) ? o.value = e : null,
			class: W(d).be("button", "original"),
			type: "checkbox",
			name: e.name,
			tabindex: e.tabindex,
			disabled: W(i)
		}, l.value, {
			onChange: a[1] ||= (...e) => W(c) && W(c)(...e),
			onFocus: a[2] ||= (e) => n.value = !0,
			onBlur: a[3] ||= (e) => n.value = !1,
			onClick: a[4] ||= As(() => {}, ["stop"])
		}), null, 16, Mg), [[ws, W(o)]]), t.$slots.default || e.label ? (q(), J("span", {
			key: 0,
			class: z(W(d).be("button", "inner")),
			style: ne(W(r) ? f.value : void 0)
		}, [ei(t.$slots, "default", {}, () => [Ia(ve(e.label), 1)])], 6)) : Ra("v-if", !0)], 2));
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
}, Lg = /* @__PURE__ */ wr({
	name: "ElCheckboxGroup",
	__name: "checkbox-group",
	props: Pg,
	emits: Fg,
	setup(e, { emit: t }) {
		let n = e, i = t, a = Wm("checkbox"), o = wg(), { formItem: s } = bg(), { inputId: c, isLabeledByFormItem: l } = xg(n, { formItemContext: s }), u = async (e) => {
			i(ag, e), await wn(), i(og, e);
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
		return Vn(fg, {
			...Gp(/* @__PURE__ */ $t(n), [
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
		}), Gn(() => n.modelValue, (e, t) => {
			n.validateEvent && !Np(e, t) && s?.validate("change").catch(r);
		}), (t, n) => (q(), Oa(Xr(e.tag), {
			id: W(c),
			class: z(W(a).b("group")),
			role: "group",
			"aria-label": W(l) ? void 0 : e.ariaLabel || "checkbox-group",
			"aria-labelledby": W(l) ? W(s)?.labelId : void 0
		}, {
			default: Rn(() => [ei(t.$slots, "default", {}, () => [(q(!0), J(K, null, $r(e.options, (e, t) => (q(), Oa(Xr(m.value), Ha({ key: t }, { ref_for: !0 }, p(e)), null, 16))), 128))])]),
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
	["热气球", "Balloons"],
	["叠纸山谷", "Paper Valley"],
	["锦鲤清池", "Koi Pond"],
	["日蚀光冠", "Solar Eclipse"],
	["玫瑰彩窗", "Rose Window"],
	["海角灯塔", "Lighthouse"],
	["天灯夜市", "Sky Lanterns"],
	["琉璃泡影", "Glass Bubbles"],
	["折扇交叠", "Folding Fans"],
	["白沙碧浪", "White Sands"],
	["蒲公英", "Dandelions"],
	["山川等高线", "Contour Lines"],
	["水晶棱镜", "Crystal Prism"],
	["流星天文台", "Observatory"],
	["霞光古塔", "Pagoda at Dusk"],
	["土星之环", "Saturn"],
	["紫藤花雨", "Wisteria"],
	["鎏金街景", "Deco Skyline"],
	["鹦鹉螺", "Nautilus"],
	["萤火森林", "Firefly Woods"],
	["雪夜小镇", "Snow Village"]
], Zg = Xg.length;
function Qg() {
	let e = Xg.map((e, t) => t);
	for (let t = e.length - 1; t > 0; t--) {
		let n = Math.floor(Math.random() * (t + 1));
		[e[t], e[n]] = [e[n], e[t]];
	}
	return e;
}
var $g;
function e_(e) {
	return $g ||= [e, ...Qg().filter((t) => t !== e)];
}
function t_(e) {
	let t = Number.isInteger(e) && e >= 0 && e < Zg, n = Math.floor(Math.random() * (Zg - Number(t)));
	return t && n >= e ? n + 1 : n;
}
var n_ = [
	0,
	8,
	7,
	6,
	5,
	4,
	10,
	11,
	2,
	3,
	1,
	9
], r_ = [
	[
		"#1456bf",
		"#90baff",
		"#6480ea"
	],
	[
		"#006e73",
		"#06e7f0",
		"#039aad"
	],
	[
		"#1d6c00",
		"#98e787",
		"#22a350"
	],
	[
		"#005944",
		"#0dd1a4",
		"#029f8c"
	],
	[
		"#893e01",
		"#f68d4d",
		"#c86f01"
	],
	[
		"#b42538",
		"#ffa3a3",
		"#d95b4a"
	],
	[
		"#920b60",
		"#f080b8",
		"#d45885"
	],
	[
		"#88319b",
		"#e99dfa",
		"#be60b7"
	],
	[
		"#5332a7",
		"#a492fb",
		"#996edb"
	],
	[
		"#2f434d",
		"#a4bfcd",
		"#738da0"
	],
	[
		"#805a00",
		"#ffc763",
		"#a78401"
	],
	[
		"#525201",
		"#c0c13c",
		"#7e9500"
	]
];
function i_(e) {
	let t = typeof e == "string" && /^#[a-f0-9]{6}$/i.test(e) ? [
		e,
		e,
		e
	] : r_[Number(e)];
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
var a_;
function o_(e, t) {
	let { width: n, height: r } = e.canvas;
	if (e.save(), e.resetTransform(), e.globalAlpha = t ? .22 : .1, e.fillStyle = t ? "#000" : "#fff", e.fillRect(0, 0, n, r), e.restore(), n < 400) return;
	if (!a_) {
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
		t.putImageData(n, 0, 0), a_ = e;
	}
	let i = e.createPattern(a_, "repeat");
	i && (e.save(), e.resetTransform(), e.globalAlpha = .033, e.fillStyle = i, e.fillRect(0, 0, n, r), e.restore());
}
function s_(e, t, n, r = -1) {
	let i = e.getContext("2d");
	if (!i || !e.width || !e.height) return;
	let a = i_(r), o = (Math.trunc(t) % Zg + Zg) % Zg, s = 1e3, c = s * e.height / e.width, l = Math.PI * 2;
	if (i.save(), i.globalAlpha = 1, i.setTransform(e.width / s, 0, 0, e.width / s, 0, 0), o >= Yg.length) {
		c_(i, o, n, s, c, a), i.restore(), o_(i, n);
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
		if (a.addColorStop(0, p), a.addColorStop(.36, f), a.addColorStop(.51, d), a.addColorStop(.63, h), a.addColorStop(.71, m), a.addColorStop(.87, f), a.addColorStop(1, p), i.beginPath(), i.moveTo(-50, 100), i.bezierCurveTo(340, -440 + t, 610, 370 + r, 1050, -230), i.lineTo(1050, 55), i.bezierCurveTo(580, 450 + r, 370, -530 + t, -50, 380), i.closePath(), i.globalAlpha = n ? .37 : .58, i.fillStyle = a, i.fill(), i.canvas.width >= 400) {
			i.save(), i.clip(), i.beginPath();
			for (let e = 1; e < 312; e++) {
				let n = e / 312, a = 1 - n, o = -50 * a ** 3 + 1020 * a * a * n + 1830 * a * n * n + 1050 * n ** 3, s = 100 * a ** 3 + 3 * (-440 + t) * a * a * n + 3 * (370 + r) * a * n * n - 230 * n ** 3;
				i.moveTo(o, s), i.lineTo(o + 90 * n * a * (a - n), s + 280 * a ** 3 - 270 * a * a * n + 240 * a * n * n + 285 * n ** 3);
			}
			i.strokeStyle = C, i.lineWidth = .65, i.globalAlpha = .18, i.stroke(), i.restore();
		}
		for (let e = 0; e <= 60; e++) {
			let n = e / 60 + .023 * Math.sin(e * .42) * Math.sin(e * Math.PI / 60);
			i.beginPath(), i.moveTo(-50, 100 + 280 * n), i.bezierCurveTo(340 + 30 * n, -440 + t - 90 * n, 610 - 30 * n, 370 + r + 80 * n, 1050, -230 + 285 * n), i.strokeStyle = e % 15 == 0 ? S : e % 5 ? h : C, i.globalAlpha = e % 15 ? .11 + x() * .29 : .68, i.lineWidth = e % 15 ? .6 + x() : 2, i.stroke(), e % 15 == 0 && (i.setLineDash([
				.6,
				7,
				1.4,
				16,
				3.2,
				13
			]), i.lineCap = "round", i.lineWidth = 3.3, i.globalAlpha = .82, i.strokeStyle = h, i.stroke(), i.setLineDash([]), i.lineCap = "butt");
		}
		let o = .62, c = .38;
		_(i, -50 * c ** 3 + 1020 * c * c * o + 1830 * c * o * o + 1050 * o ** 3, 100 * c ** 3 + 3 * (-440 + t) * c * c * o + 3 * (370 + r) * c * o * o - 230 * o ** 3, 88, h, n ? .2 : .42), i.restore();
	}
	else if (o === 1) for (let e = 0; e < v; e++) {
		i.save(), i.translate(e % 2 ? 846 : 85, (e + .53) * y), i.scale(e % 2 ? -1 : 1, y / 457);
		for (let t = 0; t < 7; t++) {
			i.save(), i.rotate((t - 3) * .32 + .22 * Math.sin(e * 2));
			let r = 515 + 170 * Math.cos(t * 1.3 + e), a = i.createLinearGradient(0, -155, 60, 112);
			a.addColorStop(0, h), a.addColorStop(.31, t % 2 ? f : p), a.addColorStop(.78, t % 3 ? d : m), a.addColorStop(1, u), i.beginPath(), i.moveTo(0, 0), i.bezierCurveTo(r * .26, -90, r * .77, -264, r, -61), i.bezierCurveTo(r * .88, 166, r * .43, 134, 0, 0), i.globalAlpha = n ? .58 : .72, i.fillStyle = a, i.fill(), i.strokeStyle = h, i.lineWidth = 2, i.stroke(), i.clip(), i.beginPath(), i.moveTo(0, 0), i.bezierCurveTo(r * .26, -90, r * .77, -264, r, -61), i.bezierCurveTo(r * .78, -240, r * .26, -63, 0, 0), i.fillStyle = h, i.globalAlpha = .48, i.fill();
			let o = i.createLinearGradient(0, 0, r, 0);
			o.addColorStop(0, S), o.addColorStop(.48, h + "38"), o.addColorStop(.91, h), o.addColorStop(1, m), i.strokeStyle = o, i.globalAlpha = n ? .63 : .85, i.beginPath();
			for (let e = -11; e <= 11; e++) i.moveTo(0, 0), i.bezierCurveTo(r * .3, e * 6, r * .62, e * 17, r, -61);
			if (i.lineWidth = .95, i.stroke(), i.beginPath(), i.moveTo(0, 0), i.bezierCurveTo(r * .32, -12, r * .69, 52, r, -61), i.quadraticCurveTo(r * .74, 104, 0, 0), i.fillStyle = o, i.globalAlpha = .52, i.fill(), i.canvas.width >= 400 && (e + t) % 3 == 0) for (let [e, t, n] of [[
				r * .61,
				-34,
				16
			], [
				r * .66,
				-19,
				6
			]]) {
				let r = i.createRadialGradient(e - .35 * n, t - .38 * n, 0, e, t, n);
				r.addColorStop(0, h), r.addColorStop(.4, h + "22"), r.addColorStop(.82, p + "66"), r.addColorStop(1, m), i.beginPath(), i.arc(e, t, n, 0, l), i.fillStyle = r, i.globalAlpha = .88, i.fill(), i.beginPath(), i.arc(e, t, n * .76, .26, 1.74), i.strokeStyle = h, i.lineWidth = n * .13, i.stroke();
			}
			i.restore();
		}
		_(i, 0, 0, 177, m, .56), _(i, 0, 0, 62, h, .7);
		for (let e = 0; e < 44; e++) {
			let t = (x() - .5) * 3.8, n = 36 + x() * 117, r = n * Math.cos(t), a = n * Math.sin(t);
			i.beginPath(), i.moveTo(0, 0), i.quadraticCurveTo(r * .6, a * .35, r, a), i.strokeStyle = S, i.globalAlpha = .48, i.stroke(), i.beginPath(), i.ellipse(r, a, 6, 3, t, 0, l), i.fillStyle = e % 2 ? h : S, i.globalAlpha = .82, i.fill(), i.beginPath(), i.arc(r - 1, a - 1, 1.7, 0, l), i.fillStyle = h, i.fill();
		}
		i.restore();
	}
	else if (o === 2) {
		let e = y * .48, t = Math.min(88, y * .19);
		_(i, 276, e, t * 3.8, m, .67), i.beginPath(), i.arc(276, e, t, 0, l);
		let r = i.createLinearGradient(0, e - t, 0, e + t);
		r.addColorStop(0, h), r.addColorStop(1, S), i.fillStyle = r, i.globalAlpha = .91, i.fill(), i.save(), i.clip();
		for (let n = 0; n < 6; n++) {
			let r = e + t * (.21 + .12 * n);
			i.fillStyle = h, i.globalAlpha = .19 + .04 * n, i.fillRect(276 - t, r, t * 2, .9 + n * .51);
		}
		i.restore();
		for (let t = 0; t < 11; t++) {
			let r = 460 + t * 26, a = e - 70 + Math.abs(t - 6) * 11 + x() * 33, o = 6 + x() * 11;
			i.beginPath(), i.moveTo(r - o, a - o * .42), i.quadraticCurveTo(r - o * .26, a - o * .56, r, a), i.quadraticCurveTo(r + o * .34, a - o * .75, r + o, a - o * .6), i.quadraticCurveTo(r + .22 * o, a - .44 * o, r, a + .19 * o), i.quadraticCurveTo(r - o * .33, a - .35 * o, r - o, a - o * .42), i.fillStyle = n ? h : C, i.globalAlpha = n ? .84 : .72, i.fill();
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
						l.moveTo(t, s - e), l.lineTo(t + e * .1, s - e * .57), l.lineTo(t + e * .05, s - e * .61), l.lineTo(t + e * .16, s - e * .28), l.lineTo(t + e * .09, s - e * .34), l.lineTo(t + e * .21, s + 2), l.lineTo(t - e * .21, s + 2), l.lineTo(t - e * .09, s - e * .34), l.lineTo(t - e * .16, s - e * .28), l.lineTo(t - e * .05, s - e * .61), l.lineTo(t - e * .1, s - e * .57), l.closePath();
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
			i.save();
			let t = c / (v - 1), n = Math.min(e % 2 ? 85 : 143, t * .45);
			i.translate(e % 2 ? 773 : 237, (e + .51) * t), i.rotate(e % 2 ? .39 : -.27);
			let r = Math.min(.46, y / 1050);
			_(i, 0, 0, n * 1.8, m, .54);
			let a = (e) => {
				let t = e ? 0 : Math.PI, a = e ? Math.PI : l, o = i.createLinearGradient(-3 * n, 0, 3 * n, 0);
				o.addColorStop(0, p), o.addColorStop(.28, f), o.addColorStop(.5, h), o.addColorStop(.76, m), o.addColorStop(1, f);
				for (let e = 0; e < 4; e++) {
					let s = n * (1.48 + e * .53);
					for (let e of [
						0,
						-.18,
						-.14,
						-.06,
						.06,
						.13,
						.18
					]) {
						let c = s + n * e;
						i.beginPath(), i.ellipse(0, 0, c, c * r, 0, t, a), i.lineWidth = e ? 1.25 : n * .36 * r, i.strokeStyle = e === .13 ? S : e ? h : o, i.globalAlpha = e === .13 ? .82 : e ? .54 : .45, i.stroke();
					}
				}
			};
			a(!1);
			let o = i.createRadialGradient(-n * .42, -n * .76, 0, 0, 0, n);
			o.addColorStop(0, h), o.addColorStop(.26, m), o.addColorStop(.58, p), o.addColorStop(.94, C), o.addColorStop(1, f), i.fillStyle = o, i.globalAlpha = 1, i.beginPath(), i.arc(0, 0, n, 0, l), i.fill(), i.strokeStyle = h, i.stroke(), i.save(), i.clip();
			for (let e = 0; e < 40; e++) i.beginPath(), i.ellipse(0, n * (x() * 2 - 1.33), n * 1.24, n * .32, 0, 0, Math.PI), i.globalAlpha = x() * .18, i.lineWidth = x() * 7, i.strokeStyle = e % 2 ? m : f, i.stroke();
			i.beginPath(), i.ellipse(0, n * .15, n * 2.28, n * 2.28 * r, 0, 0, Math.PI), i.strokeStyle = C, i.globalAlpha = .38, i.lineWidth = n * r * 1.5, i.stroke();
			let s = i.createLinearGradient(-n * .66, -n * .74, 0, 0);
			s.addColorStop(0, h), s.addColorStop(.48, h + "00"), i.beginPath(), i.arc(0, 0, n * .98, 0, l), i.strokeStyle = s, i.globalAlpha = .52, i.lineWidth = n * .025, i.stroke(), i.restore(), a(!0), i.restore();
		}
	}
	i.restore(), o_(i, n);
}
function c_(e, t, n, r, i, a) {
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
	if (t >= 20) {
		let a = v("#fffbea", "#f6dcae"), f = v("#354775", "#080f26"), m = v("#248d97", "#16586b"), h = v("#fb7458", "#e45555"), k = v("#fbb754", "#ec9a52"), A = v("#9cd9fa", "#101d45"), j = v("#b097e4", "#594589"), M = v("#ffffff", "#cde8ff"), N = v("#287665", "#103641"), P = l(i * .54, 445), F = l(i * .47, 365);
		function I(t, n, ...r) {
			e.beginPath();
			for (let t = 0; t < r.length; t += 2) e.lineTo(r[t], r[t + 1]);
			e.closePath(), S(t, n);
		}
		function L(t, n, a, c) {
			e.beginPath();
			for (let i = -10; i <= r + 10; i += 5) e.lineTo(i, t + n * (s(i / 148 + c) + .32 * o(i / 61 - c)));
			e.lineTo(r, i), e.lineTo(0, i), S(a, 1);
		}
		function R(t, n, r, i, a, o = 1) {
			e.beginPath(), e.arc(t, n, r, 0, d), C(i, a, o);
		}
		function ee(t, n) {
			for (let r = 0; r < 8; r++) {
				let i = t + r * 37, a = n + s(r * .73) * 35 + _(-18, 18), o = _(7, 19);
				e.beginPath(), e.moveTo(i - o, a - 6), e.quadraticCurveTo(i - 4, a - 6, i, a), e.quadraticCurveTo(i + 4, a - 9, i + o, a - 10), C(f, .68, 2);
			}
		}
		switch (t) {
			case 20: {
				let t = v("#ffc296", "#70436c"), n = v("#84365c", "#251938");
				b(t, v("#fff4c8", "#cd7881"), n);
				let c = P * .39;
				x(326, c, 335, a, .76);
				for (let e = 0; e < 16; e++) R(326, c, 94 + 9 * e + e * e * .4, a, .45 - e * .019, e % 4 == 0 ? 2 : .8);
				D(326, c, 81, k);
				for (let t = 0; t < 13; t++) {
					let t = _(-60, 920), n = _(18, P * .61), r = _(12, 34);
					e.beginPath(), e.moveTo(t - 2 * r, n), e.bezierCurveTo(t - r, n, t - r, n - r * .58, t, n - .42 * r), e.bezierCurveTo(t + r * .6, n - r * 1.5, t + 1.8 * r, n - r * .55, t + 2 * r, n - r * .23), e.lineTo(t + 4 * r, n), S(a, .34), T(t - r, n + 4, 3 * r, 0, a, .6, 1.5);
				}
				ee(590, P * .36);
				let u = [
					v("#f6b496", "#b06271"),
					v("#e78067", "#874166"),
					v("#cd5258", "#632d59"),
					n,
					f
				], d = Math.ceil(i / 161) + 3, p = P * .61;
				for (let n = 0; n < d; n++) {
					let c = p + n * (i - p) / (d - .4), m = n % 2 == 0, h = (e) => c + 82 * (m ? e / r : 1 - e / r) + 43 * s(e / 159 + n * 1.75) + 13 * o(e / 63 - n) + 6 * o(e / 24 + n * 3), g = u[n < 4 ? n : 3 + n % 2], b = [];
					for (let e = -8; e <= r + 8; e += 8) b.push(e, h(e));
					b.push(r + 8, i + 128, -8, i + 128), e.save(), e.translate(0, -15), I(f, .06, ...b), e.translate(0, 7), I(f, .12, ...b), e.translate(0, 5), I(y(c - 43, c + 127, a, t), .89, ...b), e.restore(), I(y(c - 25, c + 132, g, n < 3 ? u[n + 1] : v("#473359", "#121226")), 1, ...b);
					for (let t = 1; t < 5; t++) {
						e.beginPath();
						for (let n = -8; n <= r + 8; n += 10) e.lineTo(n, h(n) + 6 * t + 1.5 * t * s(n / 66));
						C(a, .19 / t, 1.2);
					}
					if (n < 2) continue;
					let x = m ? _(-8, 180) : _(610, 806);
					e.beginPath();
					for (let t = 0; t < 28; t++) {
						let r = x + t * 8, i = h(r) + 4, a = _(5, 33) * l(2.1, 1 + .2 * n);
						for (let t = 0; t < 3; t++) {
							let n = i - a * t * .24, o = a * (.25 - t * .062);
							e.moveTo(r, n - a * .52), e.lineTo(r - o, n), e.lineTo(r, n - a * .064), e.lineTo(r + o, n), e.closePath();
						}
					}
					S(g, .99), e.canvas.width >= 400 && C(a, .07, .72);
				}
				break;
			}
			case 21: {
				b(v("#afeedf", "#13404e"), m, v("#296881", "#101f38")), x(746, 178, 446, a, .34);
				for (let e = 0; e < 16 * p; e++) {
					let e = g() * r, t = g() * i, n = _(22, 74);
					for (let r = 0; r < 3; r++) R(e, t, n + 12 * r, M, .27 - .07 * r, 1.7);
				}
				for (let t = 0; t < 18 * p; t++) {
					let t = g() * r, n = g() * i;
					for (let r = 0; r < 3; r++) e.beginPath(), e.arc(t + r * 2, n + r * 5, _(33, 84), 2.3, 5.6), C(a, .18, 1.5);
				}
				for (let t = 0; t < Math.ceil(i / 375) * 3; t++) {
					e.save();
					let n = _(.78, 1.38);
					e.translate([
						213,
						541,
						799
					][t % 3] + _(-42, 42), [
						178,
						279,
						120
					][t % 3] + Math.floor(t / 3) * 371), e.rotate(t * 2.4 + .7), e.scale(n, n);
					let r = t % 3 == 2 ? k : v("#ef5326", "#ed5b36"), i = () => {
						e.beginPath(), e.moveTo(18, 97), e.bezierCurveTo(-4, 58, -41, 32, -37, -17), e.bezierCurveTo(-34, -63, -6, -103, 17, -79), e.bezierCurveTo(66, -27, 4, 28, 29, 93), e.closePath();
					};
					e.save(), e.translate(13, 15), i(), S(f, .19), e.restore();
					for (let t of [-1, 1]) {
						e.save(), e.scale(t, 1), e.beginPath(), e.moveTo(22, -31), e.bezierCurveTo(39, -23, 78, -12, 68, 19), e.quadraticCurveTo(39, 15, 20, -10), S(y(-31, 21, a, M + "98"), .71), C(a, .75, .9), e.clip();
						for (let t = 0; t < 6; t++) e.beginPath(), e.moveTo(26, -26), e.quadraticCurveTo(42, -23 + t * 4, 64 - t * 3, 13 - t * .7), C(r, .56, .95);
						e.restore(), e.save(), e.translate(22, 88), e.rotate(-.24), e.scale(t, 1), e.beginPath(), e.moveTo(-2, -8), e.bezierCurveTo(11, 1, 38, 13, 42, 55), e.quadraticCurveTo(13, 44, -2, 9), e.closePath(), S(y(-8, 55, a, a + "a8"), .96), e.clip();
						for (let t = 1; t <= 5; t++) e.beginPath(), e.moveTo(0, 0), e.quadraticCurveTo(5 + 4 * t, 12, 27 + 4 * t, 61 - t * 3), C(r, .6, .9);
						e.restore();
					}
					i();
					let o = e.createLinearGradient(-37, 0, 40, 0);
					o.addColorStop(0, v("#b6d5d3", "#749fa7")), o.addColorStop(.48, a), o.addColorStop(1, v("#ecd7ab", "#cebfaa")), S(o, .99), e.save(), e.clip();
					for (let [e, t, n] of [
						[
							4,
							-63,
							18
						],
						[
							-20,
							-30,
							21
						],
						[
							10,
							-14,
							26
						],
						[
							-15,
							35,
							20
						],
						[
							20,
							63,
							18
						]
					]) w(e, t, n, n * .96, r, 1), w(e + 9, t + 11, n * .55, n * .45, r, .92);
					if (t % 3 != 2) for (let [e, t, n] of [
						[
							-20,
							-32,
							11
						],
						[
							25,
							2,
							13
						],
						[
							8,
							43,
							8
						],
						[
							-8,
							6,
							6
						]
					]) w(e, t, n, n * 1.2, f, .91);
					let s = e.createLinearGradient(-37, 0, 37, 0);
					s.addColorStop(0, f + "aa"), s.addColorStop(.42, M + "27"), s.addColorStop(.72, M + "00"), s.addColorStop(1, f + "66"), e.fillStyle = s, e.globalAlpha = .7, e.fillRect(-39, -90, 92, 190);
					for (let t = 0; t < 15; t++) {
						e.beginPath();
						for (let n = -5; n <= 5; n++) {
							let r = n * 9 + t % 2 * 4.5, i = -32 + 8 * t;
							e.moveTo(r - 4, i), e.quadraticCurveTo(r, i + 8, r + 4, i);
						}
						C(f, .31, 1.9), C(M, .62, .78);
					}
					e.beginPath(), e.moveTo(0, -32), e.bezierCurveTo(-9, 10, 2, 30, 15, 60), C(M, .64, 2.4);
					for (let t of [-1, 1]) e.beginPath(), e.moveTo(t * 12, -37), e.quadraticCurveTo(t * 30, -39, t * 29, -51), C(f, .52, 1.2);
					e.restore();
					for (let t of [-1, 1]) w(t * 22, -62, 4, 5, f, 1), w(t * 22 - 1, -64, 1.35, 1.35, M, 1), e.beginPath(), e.moveTo(t * 10, -78), e.quadraticCurveTo(t * 28, -88, t * 30, -72), C(a, .8, 1.2);
					e.restore();
				}
				let t = Math.ceil(i / 196);
				for (let n = 0; n < 2 * t; n++) {
					let r = n % 2 ? _(883, 1010) : _(-10, 127), c = (Math.floor(n / 2) + _(.23, .77)) * i / t, u = l(i / t * .36, _(29, 78));
					w(r + 4, c + 8, u, u, f, .24), e.save(), e.translate(r, c), e.rotate(g() * d), e.beginPath(), e.moveTo(0, 0), e.arc(0, 0, u, .22, d - .22), e.closePath(), S(y(-u, u, v("#9bca72", "#528c75"), N), .94), C(a, .58, 1.6);
					for (let e = 1; e < 15; e++) T(0, 0, u * .94 * o(e * d / 15), u * .94 * s(e * d / 15), a, .34, .93);
					e.beginPath(), e.arc(0, 0, u * .85, .26, d - .26), C(a, .34, .94);
					for (let [e, t, n] of [
						[
							-.2,
							-.25,
							.096
						],
						[
							-.4,
							-.19,
							.047
						],
						[
							.24,
							.5,
							.062
						]
					]) w(u * e, u * t, u * n, u * n, f, .35), R(u * e, u * t, u * n, a, .91, .72), w(u * (e - n * .36), u * (t - n * .35), u * n * .31, u * n * .31, M, .95);
					e.restore();
				}
				break;
			}
			case 22: {
				let t = l(F, 315);
				b(v("#65559b", "#08091d"), v("#b75e8d", "#2f2147"), f), x(562, t, 681, v("#ffc46a", "#bc4d5c"), .95), E(i);
				let n = e.createRadialGradient(562, t, 142, 562, t, 144 * 2.4);
				for (let [e, t] of [
					M,
					a,
					k + "b6",
					h + "33",
					h + "00"
				].entries()) n.addColorStop([
					0,
					.055,
					.26,
					.62,
					1
				][e], t);
				w(562, t, 144 * 2.4, 144 * 2.4, n, .9);
				for (let n = 0; n < 330; n++) {
					let r = g() * d, i = _(28, 169) * (1 + .47 * o(5 * r) + .18 * s(11 * r));
					e.save(), e.translate(562, t), e.rotate(r), e.beginPath(), e.moveTo(144, 0), e.quadraticCurveTo(144 + i * .44, i * .19 * s(r * 7), 144 + i, i * .14 * o(r * 6)), C(n % 3 ? a : M, _(.07, .38), _(.55, 2.5)), e.restore();
				}
				for (let n = 0; n < 14; n++) {
					let r = d * g();
					e.save(), e.translate(562, t), e.rotate(r), e.scale(1, .32 + .55 * s(n * 2.49) ** 2);
					for (let t = 0; t < 5; t++) e.beginPath(), e.moveTo(136, 0), e.bezierCurveTo(150 + t * 4, 5, 159 + t * 3, 25, 133, 35), C(t === 4 ? k : h, .49, 1.4);
					e.restore();
				}
				w(562, t, 144, 144, y(t - 144, t + 144, f, v("#402950", "#1d182d")), 1), R(562, t, 142, j, .45, 1.65), R(562, t, 145, a, 1, 3);
				for (let e = 0; e < 17; e++) {
					let n = -.99 + e * .043, r = 1.5 + 1.1 * o(e * 2.3);
					w(562 + 144 * o(n), t + 144 * s(n), r, r, M, 1);
				}
				let p = 677.2, m = t - .6 * 144;
				x(p, m, 86, M, 1);
				for (let e = 0; e < 4; e++) {
					let t = .13 + e * c / 4, n = e % 2 ? 39 : 106;
					for (let e of [-1, 1]) I(M, .83, p + 3 * o(t + c / 2), m + 3 * s(t + c / 2), p - 3 * o(t + c / 2), m - 3 * s(t + c / 2), p + e * n * o(t), m + e * n * s(t));
				}
				w(p, m, 7, 7, M, 1);
				let T = t + 144 + 72, D = u(5, Math.ceil((i - T) / 158)), O = e.canvas.width >= 400 ? 300 : 100;
				for (let t = 0; t < D; t++) {
					let n = T + t * (i - T) / D, c = 1 + l(1, (i - T) / 950) * t / D, u = .5 + .24 * s(t * 1.92);
					e.beginPath();
					for (let r = 0; r <= O; r++) {
						let i = 100 * r / O, a = n - 123 * Math.abs(i / 100 - u) * c + 28 * s(i / (8 + 2 * o(t)) + t * 1.8) + 10 * o(i / 4 - t) + 4 * s(i * 2.3 + t) + 2 * o(4.9 * i + 2 * t) + s(8.3 * i);
						e.lineTo(i * 10, a);
					}
					C(a, .54, 2.4), e.lineTo(r, i), e.lineTo(0, i), S(y(n - 110, n + 97, f, t + 1 === D ? f : j), .8), t + 1 < D && S(f, t / D * .62);
				}
				break;
			}
			case 23: {
				let t = v("#223552", "#080d1d"), n = v("#335bba", "#213d82"), r = v("#bd3155", "#892645"), l = v("#219f93", "#136867"), u = [
					n,
					l,
					r,
					j
				];
				b(t, n, t);
				for (let e = -3; e < (i - F) / 172 + 1; e++) for (let r = -3; r <= 3; r++) {
					let i = 500 + r * 172, l = F + e * 172;
					if (!((i - 500) ** 2 + (l - F) ** 2 < 360 ** 2)) {
						I(n, .89, i, l - 86, i + 86, l, i, l + 86, i - 86, l), C(k, .67, 2.5);
						for (let n = 0; n < 4; n++) {
							let d = n * c / 2;
							w(i + 30 * o(d), l + 30 * s(d), 23, 19, u[(Math.abs(e) + Math.abs(r)) % 3 + 1], .92, d), C(t, 1, 4), w(i + 34 * o(d), l + 34 * s(d), 11, 8, a, .67, d);
						}
						w(i, l, 16, 16, k, 1), R(i, l, 17, t, 1, 3);
					}
				}
				e.save(), e.translate(500, F), w(0, 0, 454, 454, t, 1);
				for (let e of [
					65,
					206,
					222,
					333,
					402,
					440,
					450
				]) R(0, 0, e, k, .95, e === 440 ? 6 : 2.6);
				function f(n, r, i, a, o) {
					e.beginPath(), e.moveTo(0, n), e.bezierCurveTo(-i, n + (r - n) * .41, -i, n + (r - n) * .69, 0, r), e.bezierCurveTo(i, n + (r - n) * .69, i, n + (r - n) * .41, 0, n), S(y(n, r, a, o, a), .97), C(t, 1, 4), T(0, n, 0, r, t, .67, 1.5), e.save(), e.translate(0, n), e.beginPath(), e.moveTo(0, 3), e.quadraticCurveTo(-i * 1.26, (r - n) * .57, 0, r - n - 3), C(M, .49, 1.5), e.restore();
				}
				for (let i = 0; i < 12; i++) {
					e.rotate(d / 12);
					let u = i % 2 ? n : r;
					f(62, 211, 49, u, i % 2 ? A : h), f(84, 191, 31, k, a), w(0, 143, 9, 17, u, .98), C(t, 1, 3), e.beginPath(), e.arc(0, 273, 54, 0, d), S(l, 1), C(t, 1, 5), R(0, 273, 45, a, .72, 2);
					for (let e = 0; e < 6; e++) {
						let n = e * d / 6;
						w(24 * o(n), 273 + 24 * s(n), 16, 10, u, .95, n), C(t, 1, 2), w(29 * o(n), 273 + 29 * s(n), 6, 3, M, .65, n);
					}
					w(0, 273, 13, 13, k, 1), e.save(), e.rotate(c / 12), f(127, 204, 21, l, A), f(204, 332, 28, u, j), w(0, 270, 8, 16, a, .82), e.restore();
				}
				for (let i = 0; i < 48; i++) e.rotate(d / 48), I(i % 2 ? n : u[i / 2 % 4], 1, 0, 334, 25, 370, 0, 403, -25, 370), C(t, 1, 4), I(a, .69, 0, 347, 10, 370, 0, 391, -10, 370), w(0, 421, 12, 12, i % 2 ? r : l, 1), R(0, 421, 14, k, .94, 2), w(-3, 417, 3, 3, M, .93), i % 4 == 0 && (w(0, 216, 7, 7, a, 1), w(0, 73, 5, 5, a, 1));
				for (let n = 0; n < 12; n++) e.rotate(c / 6), w(0, 35, 9, 23, n % 2 ? h : k, .95), C(t, 1, 2);
				D(0, 0, 17, a);
				let p = e.createLinearGradient(-310, 0, 280, 0);
				p.addColorStop(0, M + "00"), p.addColorStop(.5, M + "88"), p.addColorStop(1, M + "00"), e.beginPath(), e.arc(0, 0, 450, 0, d), e.clip();
				for (let e = 0; e < 4; e++) {
					let t = -270 + e * 115;
					I(p, .29, t - 340, 460, t + 295, -460, t + 371, -460, t - 265, 460);
				}
				e.restore();
				break;
			}
			case 24: {
				let t = v("#225179", "#09162f"), l = v("#ffd4ab", "#7d537d"), d = v("#9bd8de", "#1d5577"), E = P + 16;
				b(A, l, m), e.fillStyle = y(0, P, A, l), e.fillRect(0, 0, r, P), D(730, P * .51, 57, a);
				for (let e = 0; e < 18; e++) {
					let e = g() * r, t = _(21, P * .72), n = _(18, 74);
					w(e, t, n, 4, a, .31), w(e + n * .57, t + 6, n * .65, 2.1, M, .41);
				}
				ee(370, P * .38), e.beginPath(), e.moveTo(438, P);
				for (let t = 44; t <= 100; t++) e.lineTo(10 * t, P - (t - 44) * (.48 + .35 * s(t * .19)) + _(-5, 5));
				e.lineTo(r, P), S(j, .61), e.fillStyle = y(P, i, d, m, t), e.globalAlpha = 1, e.fillRect(0, P, r, i - P), O(P, 730, m, a);
				for (let e = 0; e < 108; e++) {
					let e = g(), t = _(3, 17) + e * 34;
					T(730 + _(-1, 1) * (14 + e * 134), P + e * (i - P), t, 0, a, .39, _(.8, 3));
				}
				for (let t = 0; t < 7 * p; t++) {
					let n = P + (.09 + t * .13 / p) * (i - P);
					e.beginPath();
					for (let r = 0; r <= 1e3; r += 14) e.lineTo(r, n + 8 * s(r * .019 + t) + 2 * o(r * .058 - t));
					C(M, .29, 1.4);
				}
				for (let [e, t, n] of [[
					542,
					P + 38,
					33
				], [
					860,
					P + 93,
					51
				]]) {
					T(e, t, 0, -n, f, .7, 1.5), I(a, .96, e - 2, t - n, e - 2, t - 3, e - n * .51, t - 3), I(a, .8, e + 2, t - n * .77, e + n * .36, t - 3, e + 2, t - 3), I(f, .95, e - n * .64, t, e + n * .54, t, e + n * .37, t + n * .14, e - n * .44, t + n * .14), I(h, 1, e, t - n, e + .31 * n, t - n * .92, e, t - n * .84), T(e - n * .37, t + n * .23, n * .95, 0, M, .92, 1.6);
					for (let r = 0; r < 7; r++) {
						let i = n * .06 * s(r * 2.6), o = n * (.79 - r * .095);
						T(e - o / 2 + i, t + n * (.32 + r * .088), o, 0, a, .51 - r * .064, 1.6);
					}
				}
				let F = E - 211, L = E - 23;
				I(l, 1, 76, L - 53, 175, L - 53, 175, L, 76, L), I(a, 1, 64, L - 53, 99, L - 82, 130, L - 53, 130, L, 64, L), T(148, L - 67, 0, -28, f, 1, 9), T(141, L - 94, 14, 0, a, 1, 4), I(h, 1, 99, L - 82, 162, L - 82, 188, L - 51, 127, L - 51);
				for (let e = 1; e < 8; e++) T(99 + e * 8, L - 82, 27, 31, f, .23, 1);
				T(61, L - 51, 38, -31, f, .91, 4), T(99, L - 82, 30, 31, f, .91, 4), T(99, L - 32, 0, 32, f, .9, 14);
				for (let e of [
					78,
					118,
					145,
					164
				]) T(e, L - 39, 0, 17, f, 1, 11), T(e, L - 37, 0, 13, n ? k : A, 1, 7), T(e - 4, L - 31, 8, 0, f, 1, 1.6);
				w(99, L - 57, 6, 6, f, 1), w(99, L - 57, 4, 4, n ? k : A, 1), T(64, L + 3, 111, 0, f, 1, 9);
				let R = e.createLinearGradient(209, 0, 285, 0);
				R.addColorStop(0, f), R.addColorStop(.52, v("#eddfcf", "#90a4bf")), R.addColorStop(.83, a), R.addColorStop(1, l), I(R, 1, 226, F, 268, F, 286, E, 208, E);
				for (let e = 1; e < 4; e++) {
					let t = F + 42 * e + 10, n = 21 + (t - F) * 18 / 211;
					I(h, 1, 247 - n, t, 247 + n, t, 247 + n + 2.5, t + 28, 247 - n - 2.5, t + 28), I(f, .32, 247 - n, t, 243, t, 243, t + 28, 247 - n - 2.5, t + 28);
				}
				for (let e = 0; e < 4; e++) {
					let r = F + 13 + e * 42;
					T(256, r - 2, 0, 15, t, .92, 8), T(256, r, 0, 10, n ? k : A, .96, 4.5), T(251, r + 13, 10, 0, M, .88, 1.7);
				}
				T(247, E - 43, 0, 29, f, .92, 16), T(237, E - 43, 20, 0, a, .93, 3), I(f, 1, 217, F - 42, 247, F - 64, 277, F - 42), w(247, F - 64, 4, 4, a, 1), T(247, F - 64, 0, -19, f, 1, 2), T(247, F - 78, 13, 0, f, .85, 1.7), I(f, 1, 226, F - 42, 268, F - 42, 268, F, 226, F), I(k, 1, 229, F - 38, 265, F - 38, 265, F - 12, 229, F - 12), I(a, n ? .33 : .26, 247, F - 25, r, 20, r, P * .85), x(247, F - 25, 115, a, .72), w(247, F - 25, 8, 8, a, 1);
				for (let e = -1; e <= 1; e++) T(247 + 11 * e, F - 40, 0, 29, f, .59, 1.4);
				for (let e = -4; e <= 4; e++) T(247 + e * 9, F - 15, 0, 16, f, .93, 2);
				T(210, F - 15, 74, 0, f, 1, 2), T(207, F, 80, 0, f, 1, 7);
				let te = (e) => E - 8 + 5 * s(e * .04) + u(0, e - 288) * .41, ne = v("#554763", "#171b31"), re = (e) => E + 172 - e * .113;
				e.save(), I(ne, 1, 0, E - 19, 285, E - 17, 491, re(491), 0, re(0)), e.clip();
				for (let e = 0; e < 23; e++) {
					let n = e * 21, r = te(n), i = _(65, 162);
					I(e % 2 ? f : ne, 1, n - 24, r + 3, n - 3, r - 12, n + 31, r + 4, n + 13, r + i, n - 26, r + i + 8), I(j, .52, n - 3, r - 12, n + 31, r + 4, n + 13, r + i, n + 6, r + 27), T(n + 20, r + 16, -15, i * .65, a, .43, 1.4), T(n - 9, r + 2, -11, i * .71, t, .6, 3);
				}
				e.restore();
				for (let e = 0; e < 24; e++) {
					let t = e * 14;
					w(t, te(t) - 9, 21, 8, e % 3 ? N : m, .94);
				}
				for (let e = 0; e < 122; e++) {
					let e = _(-8, 498);
					w(e, re(e) + _(-12, 9), _(5, 28), _(1, 5), M, _(.22, .83));
				}
				for (let t = 0; t < 20 * p; t++) {
					let t = g() * r, n = E + _(128, u(129, i - E)), o = _(14, 69);
					w(t, n + 2, o * 1.4, o * .25, M, .32), e.beginPath(), e.ellipse(t, n, o * 1.22, o * .15, 0, .13, c * .82), C(M, .73, 1.65), I(ne, 1, t - o, n, t - o * .39, n - o * .43, t + o * .41, n - o * .31, t + o, n), I(j, .67, t - o, n, t - o * .39, n - o * .43, t + o * .14, n - o * .35, t - o * .6, n), I(f, .65, t + o * .14, n - o * .35, t + o * .41, n - o * .31, t + o, n, t + o * .53, n), T(t - o * .4, n - o * .43, o * .79, o * .12, a, .7, 1);
				}
				break;
			}
			case 25: {
				let t = l(i * .79, 535), n = v("#916eab", "#402553"), c = v("#be3946", "#982c44");
				b(v("#393c83", "#0b112d"), n), e.globalAlpha = 1, e.fillStyle = y(0, t, v("#4e569f", "#0e1231"), n, v("#ffc397", "#bd5961")), e.fillRect(0, 0, r, t), E(t), D(710, t * .27, 42, a);
				for (let e = 0; e < 18; e++) {
					let e = _(40, t * .72);
					w(g() * r, e, _(30, 178), _(1, 6), a, .09);
				}
				L(t - 98, 34, n, 2), L(t - 69, 27, f, 4);
				function u(n, r, i) {
					I(f, 1, n - i * .72, r, n + i * .72, r, n + i * .72, t, n - i * .72, t);
					for (let e = -2; e <= 2; e++) {
						let t = n + e * i * .26;
						T(t, r + 5, 0, i * .26, g() < .18 ? h : a, .88, i * .19), T(t, r + 5, 0, i * .26, c, .68, 1.1);
					}
					if (T(n - i * .7, r + i * .22, 1.4 * i, 0, f, .7, 1.3), e.beginPath(), e.moveTo(n - i, r - 10), e.quadraticCurveTo(n - i * .69, r + 2, n - i * .25, r - i * .36), e.lineTo(n + i * .25, r - i * .36), e.quadraticCurveTo(n + i * .69, r + 2, n + i, r - 10), e.quadraticCurveTo(n + i * .91, r + 7, n, r + 4), e.quadraticCurveTo(n - i * .9, r + 7, n - i, r - 10), S(f, 1), C(k, .78, 1.2), e.canvas.width >= 400) {
						e.save(), e.clip(), e.beginPath();
						for (let t = -7; t <= 7; t++) e.moveTo(n + i * t * .031, r - i * .36), e.quadraticCurveTo(n + i * t * .054, r - 4, n + i * t * .137, r + 7);
						C(k, .48, .94), e.restore();
					}
					for (let e of [-1, 1]) T(n + e * i * .8, r + 1, 0, 7, f, 1, 1), w(n + e * i * .8, r + 10, 3.4, 4.5, h, .96), x(n + e * i * .8, r + 10, 10, k, .65);
				}
				T(816, t - 239, 0, 64, f, 1, 2.5);
				for (let e = 0; e < 7; e++) w(816, t - 232 + e * 4.4, 2 + e * .71, 1.35, k, .92);
				for (let e = 5; e >= 0; e--) u(816, t - 32 - e * 31, 76 - e * 7);
				for (let e = 0; e < r + 64; e += 76) {
					let n = t - _(23, 59);
					u(e, n, _(37, 63));
				}
				e.globalAlpha = 1, e.fillStyle = y(t, i, f, n, f), e.fillRect(0, t, r, i - t);
				for (let e = 0; e < 94; e++) {
					let n = e / 94, r = t + n * l(i - t, 317), a = 816 + s(e * 1.41) * (1 + n) * 7, c = (49 - n * 23) * (.64 + .21 * s(e));
					T(a - c, r, 2 * c, 0, f, .57 * (1 - n), 2.8), e % 3 && T(a - c * o(e), r, 4 + c * .45, 0, k, .52 * (1 - n), 1.4);
				}
				for (let e = 0; e < 520 * p; e++) {
					let n = g();
					T(Math.round(g() * 13) * 76 + _(-1, 1) * (8 + n * 42), t + n * (i - t), _(2, 22) * (1 + n), 0, e % 5 == 0 ? M : k, (1 - .64 * n) * _(.06, .64), _(.7, 3));
				}
				function d(t, n, r) {
					e.save(), e.translate(t, n), e.scale(r, r), e.rotate(_(-.19, .19)), x(0, .24, 3.2, k, .49), e.beginPath(), e.moveTo(-.61, 1), e.bezierCurveTo(-.74, .21, -1.32, -1.24, 0, -1.26), e.bezierCurveTo(1.32, -1.24, .74, .21, .61, 1), e.closePath(), S(y(-1.26, 1, c, h, k, a), .99), C(k, .84, .022), e.save(), e.clip();
					let i = e.createLinearGradient(-.94, 0, .94, 0);
					i.addColorStop(0, f + "83"), i.addColorStop(.35, a + "29"), i.addColorStop(.57, k + "09"), i.addColorStop(1, c + "92"), e.fillStyle = i, e.globalAlpha = .91, e.fillRect(-1, -1.3, 2, 2.31);
					for (let t of [
						-.52,
						-.21,
						.21,
						.52
					]) e.beginPath(), e.moveTo(t * .43, -1.21), e.quadraticCurveTo(t * 1.72, -.83, t * .94, 1), C(c, .42, .018);
					for (let t of [
						-.82,
						-.73,
						.71
					]) e.beginPath(), e.moveTo(-.8, t), e.quadraticCurveTo(0, t + .21, .8, t), C(a, .51, .015);
					e.restore(), w(0, 1, .611, .135, c, 1), C(k, 1, .032), T(-.55, 1, 1.1, 0, f, .74, .022), e.beginPath(), e.moveTo(0, 1.09), e.bezierCurveTo(-.2, 1, -.01, .81, .021, .61), e.bezierCurveTo(-.012, .87, .24, .99, 0, 1.09), S(a, 1), x(0, .87, .54, a, 1), e.restore();
				}
				for (let e = 0; e < 24; e++) {
					let e = g() * r, n = _(30, t * .78), i = _(3, 15);
					Math.hypot(e - 710, n - t * .27) > 45 + i * 1.3 && d(e, n, i);
				}
				for (let [e, t, n] of [
					[
						157,
						115,
						61
					],
					[
						284,
						271,
						35
					],
					[
						543,
						171,
						26
					],
					[
						900,
						79,
						41
					],
					[
						640,
						364,
						56
					]
				]) d(e, t, n);
				for (let e = t + 55; e < i; e += 145) {
					let n = _(78, r - 78), i = l(47, 8 + (e - t) * .035);
					for (let t = 0; t < 10; t++) {
						let r = i * _(.2, 1.3);
						T(n - r * .5, e + (t + 1) * i * .24, r, 0, k, .58 - t * .049, i * .08);
					}
					x(n, e, i * 2.4, k, .48);
					for (let t of [-1, 1]) w(n + t * i * .54, e - i * .21, i * .62, i * .24, h, 1, -t * .42), w(n + t * i * .26, e - i * .29, i * .5, i * .2, k, 1, -t * .95);
					w(n, e - i * .64, i * .14, i * .31, a, 1), T(n - i, e, 2 * i, 0, a, .62, 1);
				}
				break;
			}
			case 26: {
				let t = v("#fa8acb", "#f476c4"), n = v("#45e7de", "#42d8dd");
				b(v("#c6c9fa", "#162241"), v("#ffe2ee", "#522a67"), v("#96e0ec", "#0f4664"));
				for (let e = 0; e < 32 * p; e++) x(g() * r, g() * i, _(40, 280), e % 2 ? M : t, _(.07, .44));
				for (let e = 0; e < 72 * p; e++) {
					let e = _(1, 16);
					w(g() * r, g() * i, e, e, M, _(.04, .35));
				}
				function o(r, i, o) {
					e.save(), e.translate(r, i), e.scale(o, o);
					let l = e.createRadialGradient(.05, -.07, 0, 0, 0, 1);
					for (let [e, r] of [
						[0, M + "00"],
						[.52, M + "14"],
						[.76, j + "3d"],
						[.89, t + "63"],
						[.96, n + "74"],
						[1, M + "df"]
					]) l.addColorStop(e, r);
					if (w(0, 0, 1, 1, l, .94), e.clip(), x(.45, .51, .78, n, .52), x(-.68, -.36, .65, M, .54), e.lineCap = "round", o >= 50) {
						let a = s(r * .027 + i * .039);
						for (let r of [-1, 1]) {
							e.save(), e.rotate(a * .37 + (r < 0 ? c : 0));
							let i = e.createLinearGradient(-1, 0, 1, 0);
							for (let [e, r] of [
								M + "00",
								n,
								t,
								k,
								M + "00"
							].entries()) i.addColorStop(e / 4, r);
							for (let t = 0; t < 6; t++) {
								let n = t * .024;
								e.beginPath(), e.moveTo(-1, .23 + n), e.bezierCurveTo(-.6, 1.01 + n, .52, .87 - n, 1, .24 + n), C(i, .32 - .04 * t, t === 1 ? .029 : .01);
							}
							e.restore();
						}
					}
					let u = e.createLinearGradient(-.9, -.4, .9, .4);
					for (let [e, r] of [
						n,
						M,
						t,
						k,
						n,
						j,
						t,
						M
					].entries()) u.addColorStop(e / 7, r);
					for (let t = 0; t < 4; t++) e.beginPath(), e.arc(0, 0, [
						.985,
						.955,
						.844,
						.802
					][t], 0, d), C(u, [
						.96,
						.45,
						.32,
						.14
					][t], [
						.017,
						.029,
						.065,
						.018
					][t]);
					for (let [t, n, r, i] of [
						[
							.887,
							3.48,
							4.47,
							.054
						],
						[
							.811,
							3.78,
							4.29,
							.022
						],
						[
							.922,
							5.34,
							5.66,
							.021
						],
						[
							.947,
							.52,
							1.67,
							.023
						],
						[
							.833,
							.61,
							1.46,
							.066
						]
					]) e.beginPath(), e.arc(0, 0, t, n, r), C(n < 1 ? u : M, .88, i);
					if (w(-.41, -.61, .188, .056, M, .83, -.49), w(-.23, -.71, .031, .024, M, .87), w(-.31, -.68, .019, .012, M, .83), w(-.16, -.735, .012, .009, M, .86), w(.52, .52, .23, .055, a, .61, -.74), e.restore(), o > 83) {
						let e = r - o * .69, t = i - o * .69;
						x(e, t, 42, M, .85), I(M, .93, e - 14, t, e - 2, t - 2, e, t - 24, e + 2, t - 2, e + 14, t, e + 2, t + 2, e, t + 24, e - 2, t + 2);
					}
				}
				for (let e = 0; e < 14 * p; e++) o(g() * r, g() * i, _(8, 53));
				for (let [e, t, n] of [
					[
						155,
						264,
						134
					],
					[
						317,
						111,
						52
					],
					[
						795,
						226,
						192
					],
					[
						565,
						381,
						73
					],
					[
						329,
						502,
						118
					],
					[
						877,
						537,
						46
					]
				]) o(e, t, n);
				for (let e = 760; e < i + 100; e += 290) o(_(80, r - 80), e, _(95, 212));
				break;
			}
			case 27:
				b(v("#f5d9b6", "#28182e"), v("#efafa9", "#673756"));
				for (let t = 0; t < i / 221 + 1; t++) for (let n = 0; n < 4; n++) {
					let i = n * 392 + (t % 2 ? -34 : 162), l = 224 + t * 221;
					if (i > r + 228) continue;
					let u = (t + n) % 4, p = [
						m,
						h,
						j,
						f
					][u];
					if (e.save(), e.translate(i, l), e.beginPath(), e.arc(0, 0, 226, c, d), e.closePath(), S(y(-226, 0, p, p, f), 1), C(k, .92, 4), e.clip(), u % 2 == 0) {
						w(56, -136, 37, 37, a, .92);
						for (let t = 0; t < 3; t++) {
							e.beginPath();
							for (let n = -222; n <= 226; n += 4) e.lineTo(n, -100 + t * 26 + 33 * s(n / 54 + t) + 9 * s(n / 22) + _(-1, 1));
							e.lineTo(226, 0), e.lineTo(-222, 0), S(t === 0 ? M : f, t === 0 ? .43 : .62), C(k, .75, 1.6);
						}
						for (let e = 0; e < 19; e++) T(_(-142, 105), _(-75, -30), _(8, 46), 0, a, .4, 1);
					} else {
						let t = (e) => {
							let t = 1 - e;
							return [-212 * t * t - 110 * t * e + 117 * e * e, -36 * t * t - 138 * t * e - 162 * e * e];
						};
						e.beginPath(), e.moveTo(-212, -36), e.quadraticCurveTo(-55, -69, 117, -162);
						let n = u === 3 ? k : f;
						C(n, .95, 5), C(a, .48, 1);
						for (let r = 0; r < 15; r++) {
							let [i, c] = t(_(.16, .93)), l = i + _(-39, 56), u = c + _(-42, 31);
							T(i, c, l - i, u - c, n, .85, 2);
							let f = Math.atan2(u - c, l - i) + (r % 2 ? .72 : -.72);
							w((i + l) / 2 + 8 * o(f), (c + u) / 2 + 8 * s(f), 8.5, 3.1, k, .88, f);
							for (let e = 0; e < 5; e++) {
								let t = d * e / 5;
								w(l + 7 * o(t), u + 7 * s(t), 6.5, 4.8, a, .9, t);
							}
							if (w(l, u, 4, 4, h, .99), e.canvas.width >= 400) for (let e = 0; e < 5; e++) {
								let t = d * (e + .5) / 5;
								w(l + 4.4 * o(t), u + 4.4 * s(t), 1.1, 1.1, k, 1);
							}
						}
					}
					for (let e = 0; e < 28; e++) {
						let t = c + e * c / 28, n = t + c / 28;
						I(e % 2 ? M : f, .14, 0, 0, 227 * o(t), 227 * s(t), 227 * o(n), 227 * s(n)), T(0, 0, 224 * o(t), 224 * s(t), k, .62, 1.3), w(213 * o(t), 213 * s(t), 2, 2, a, .94);
					}
					for (let t of [
						60,
						68,
						206,
						220
					]) e.beginPath(), e.arc(0, 0, t, c, d), C(a, .83, 1.8);
					w(0, 0, 41, 41, f, .82);
					for (let e = 0; e <= 14; e++) T(0, 0, 61 * o(c * e / 14), -61 * s(c * e / 14), k, .96, 3);
					w(0, 0, 12, 12, k, 1), R(0, 0, 8, f, .77, 1.7), w(0, 0, 5, 5, a, 1), e.restore();
				}
				break;
			case 28: {
				let t = v("#f7d6a2", "#955d4c"), n = v("#54ddd1", "#2b9091"), l = v("#158bb0", "#132d55");
				b(t, v("#ffedc6", "#69475a"), t);
				let u = (e) => 336 + 101 * s(e / 185) + 57 * s(e / 71) + 11 * s(e / 19);
				for (let t = 0; t < 65 * p; t++) {
					let n = g() * i;
					e.beginPath(), e.moveTo(-5, n), e.quadraticCurveTo(116, n + 51, 410, n - 70), C(t % 2 ? a : k, .26, _(1, 3));
				}
				for (let e = 0; e < 690 * p; e++) {
					let t = g() * 455, n = g() * i, r = _(.5, 3.4);
					w(t, n, r, r * .53, e % 2 ? a : f, .28, -.21);
				}
				for (let t = 85; t < i; t += 205) {
					e.save(), e.translate(_(60, 193), t), e.rotate(g() * c);
					let n = _(14, 36);
					if (x(0, -n * .24, n * 1.12, f, .24), g() < .54) for (let t = 0; t < 5; t++) {
						e.rotate(d / 5), e.beginPath(), e.moveTo(-n * .33, 0), e.bezierCurveTo(-n * .17, -n * .5, -n * .07, -n, 0, -n), e.bezierCurveTo(n * .09, -n, n * .17, -n * .46, n * .33, 0), S(y(-n, 0, k, h), 1);
						for (let e = 1; e < 6; e++) w(0, -e * n * .14, n * .04, n * .04, a, .86);
					}
					else {
						e.beginPath(), e.moveTo(0, 0), e.arc(0, 0, n, -2.53, -.61), e.closePath(), S(y(-n, 0, a, h), .92);
						for (let e = -5; e < 6; e++) {
							let t = n * s(e * .18), r = -n * o(e * .18);
							T(0, 0, t, r, M, .86, 1.4), w(t, r, .087 * n, .071 * n, a, .94, e * .18);
						}
					}
					e.restore();
				}
				let E = e.createLinearGradient(160, 0, r, 0);
				[
					M,
					n,
					m,
					l
				].forEach((e, t) => E.addColorStop(t / 3, e));
				for (let t of [-43, 0]) {
					e.beginPath();
					for (let n = 0; n <= i + 4; n += 4) e.lineTo(u(n) + t + 2 * s(n / 3.9), n);
					e.lineTo(r, i), e.lineTo(r, 0), e.closePath(), S(t ? f : E, t ? .13 : 1);
				}
				e.save(), e.clip();
				for (let t = 0; t < 290 * p; t++) {
					let t = _(335, 1e3), n = g() * i, r = _(12, 80);
					e.beginPath(), e.moveTo(t, n), e.bezierCurveTo(t + r * .33, n - 23, t + r * .57, n + 12, t + r, n - 13), C(M, _(.07, .29), _(.5, 2.3));
				}
				e.restore(), e.lineJoin = "round";
				for (let t = 0; t < 3; t++) {
					let n = (e) => u(e) + t * (156 + 33 * s(e / 93 + t)) + 5 * s(e / 4), r = 1 - t * .26;
					for (let t = 0; t < 6; t++) {
						e.beginPath();
						for (let r = 0; r < i + 4; r += 3) e.lineTo(n(r) + t * 7 + _(-2, 2) + t * 3 * o(r / 28 + t), r);
						C(M, r * (t === 0 ? .94 : .32), t === 0 ? 9 : _(1, 4));
					}
					if (e.canvas.width >= 400) {
						e.beginPath();
						for (let t = 0; t < i; t += 9) {
							let r = n(t) + 5, i = 7 + 22 * s(t / 38) ** 2;
							e.moveTo(r, t), e.quadraticCurveTo(r + i, t - 7, n(t + 9) + 5, t + 9);
						}
						C(M, .58 * r, 1.4);
					}
					for (let e = 0; e < 220 * p; e++) {
						let t = g() * i, a = n(t) + g() ** 2 * 93, o = _(.8, 6.6);
						e % 4 == 0 ? R(a, t, o, M, .78 * r, 1.4) : w(a, t, o, o * .67, M, .71 * r);
					}
				}
				break;
			}
			case 29: {
				let t = v("#fff6c9", "#b0d9c7"), n = v("#4e8653", "#163e3d");
				b(v("#7cbdd7", "#162747"), v("#bee3cc", "#2d666a"), n), x(572, F * .4, 451, t, .84);
				for (let e = 0; e < 75 * p; e++) {
					let e = g() * r, t = g() * i, n = _(4, 43);
					w(e, t, n, n, a, _(.045, .18)), R(e, t, n, M, .15, 1.8);
				}
				for (let t = 0; t < 84; t++) {
					let n = g() * r, c = _(i * .61, i), l = _(-160, 83);
					e.beginPath(), e.moveTo(n, i);
					let u = l * .004;
					e.quadraticCurveTo(n + l - 40 * s(u), c + 40 * o(u), n + l, c), C(t % 2 ? N : a, .42, _(.7, 3));
					let d = _(11, 31);
					w(n + l + d * s(u), c - d * o(u), 3, d, k, .67, u);
				}
				function l(t, n, r, i, c) {
					e.beginPath();
					for (let a = -5; a <= 5; a++) {
						let c = i + a * .24;
						e.moveTo(t, n), e.quadraticCurveTo(t + r * .56 * o(c), n + r * .56 * s(c), t + r * (o(c) + .28 * o(i)), n + r * (s(c) + .28 * s(i)));
					}
					C(M, c, u(.75, r * .058)), w(t, n, r * .13, r * .13, a, c);
				}
				let d = [
					[
						768,
						F * .58,
						107
					],
					[
						204,
						F,
						142
					],
					[
						651,
						i * .8,
						126
					]
				];
				for (let [r, c, u] of d) {
					e.beginPath(), e.moveTo(r, c), e.bezierCurveTo(r - 105, c + 195, r + 82, i * .92, r + 60, i), C(n, .96, 8), C(t, .52, 2), x(r, c, 1.7 * u, a, .65), w(r, c, u * .16, u * .16, k, 1);
					let d = Array.from({ length: 116 }, (e, t) => {
						let n = t * 2.399963, i = u * Math.sqrt(1 - ((t + .3) / 116) ** 2) * _(.91, 1.01);
						return {
							a: n,
							u: r + o(n) * i,
							v: c + s(n) * i
						};
					});
					e.beginPath();
					for (let { u: t, v: n } of d) e.moveTo(r, c), e.lineTo(t, n);
					C(a, .86, 1.25);
					for (let { a: n, u: i, v: a } of d) {
						T(r, c, (i - r) * .18, (a - c) * .18, f, .49, 1.3);
						let d = u * (.109 + .027 * o(n * 3.8));
						if (l(i, a, d, n, .97), e.canvas.width >= 400) {
							let e = n + .3 * s(n);
							w(i + d * o(e), a + d * s(e), 1.15, 1.15, t, .91);
						}
					}
				}
				for (let e = 0; e < 24 * p; e++) {
					let e = _(325, 978), t = g() * i, r = _(-1.47, -.49), a = _(10, 26);
					if (d.some(([n, r, i]) => Math.hypot(n - e, r - t) < i + 2 * a)) continue;
					let u = o(r) * a * 1.6, f = s(r) * a * 1.6;
					T(e, t, -u, -f, M, .91, 1.6), w(e - u, t - f, a * .084, a * .29, n, .95, r + c / 2), l(e, t, a, r, .97);
				}
				break;
			}
			case 30: {
				let t = e.canvas.width >= 400 ? 384 : 144, n = v("#63bda8", "#28606a"), u = v("#cee7ba", "#377c76");
				b(v("#b4ebea", "#10253e"), m, v("#86d2c5", "#133f55"));
				for (let e = 0; e < 180 * p; e++) T(g() * r, g() * i, _(6, 38), -3, a, .18, 1);
				for (let r = 0; r < Math.ceil(i / 338) + 1; r++) {
					let i = r % 2 ? 916 : 91, p = 95 + r * 338;
					for (let c = 28; c > 0; c--) {
						let f = c / 28;
						e.beginPath();
						for (let n = 0; n < t; n++) {
							let a = n * d / t, c = f * (332 + 52 * s(a * 3 + r) + 31 * o(a * 5 + r) + 16 * o(a * 9) + 8 * s(a * 17 + r));
							e.lineTo(i + c * o(a) * 1.28 + f * 38 * s(r), p + c * s(a) * .92 + f * 42 * o(a * 2 + r));
						}
						e.closePath(), c === 28 && (C(M, .22, 29), C(a, .58, 10));
						let h = [
							a,
							u,
							n,
							m,
							N
						], g = Math.floor((c - 1) / 6);
						c !== 28 && c % 6 || S(y(p - 325 * f, p + 280 * f, h[g], h[l(4, g + 1)]), 1), C(c % 6 ? a : k, c % 6 ? .6 : .92, c % 6 ? 1 : 2.6);
					}
					I(f, .87, i, p - 14, i + 11, p + 7, i - 11, p + 7), R(i, p, 18, f, .82, 1.5), I(a, .56, i, p - 13, i, p + 2, i - 10, p + 6);
					for (let e = 0; e < 12; e++) {
						let t = e * c / 6, n = e % 3 ? 3 : 7;
						T(i + 20 * o(t), p + 20 * s(t), n * o(t), n * s(t), f, .79, 1.2);
					}
				}
				e.beginPath();
				let h = (e) => 502 + 86 * s((e - 190) / 111) + 23 * o(e / 51);
				for (let t = -5; t <= i + 5; t += 5) e.lineTo(h(t), t);
				C(f, .23, 5), e.setLineDash([2, 10]), e.lineCap = "round", C(a, .94, 3), e.setLineDash([]);
				for (let e = 153; e < i; e += 317) w(h(e), e, 7, 7, f, .94), R(h(e), e, 8, a, .96, 2), w(h(e), e, 3, 3, k, 1);
				break;
			}
			case 31: {
				let t = v("#528ee0", "#233b78"), n = v("#87eee9", "#207c99");
				b(j, A, n, t), x(328, 240, 557, M, .8);
				for (let r = 0; r < Math.ceil(i / 446); r++) for (let i = -1; i < 8; i++) {
					let a = i * 156 + _(-66, 66), o = r * 446 + _(-54, 242), s = _(66, 155);
					e.save(), e.translate(a, o), e.rotate(_(-.56, .56)), e.scale(s / 100, s / 100);
					let c = i % 2 ? j : n;
					I(y(-150, 0, M, c), .96, 0, -150, -26, -30, -100, 0, -64, -103), I(y(-150, 0, t, M), .95, 0, -150, 73, -100, 100, -16, 52, -48), I(y(-150, -30, c, M), .93, 0, -150, 52, -48, -26, -30), I(y(-44, 438, M, t, c), .86, -100, 0, -26, -30, -26, 530, -100, 530), I(y(-48, 413, c, M, t), .74, -26, -30, 52, -48, 52, 530, -26, 530), I(y(-48, 441, t, j, n), .82, 52, -48, 100, -16, 100, 530, 52, 530), e.save(), I(M, 0, -100, 0, -26, -30, 52, -48, 100, -16, 100, 530, -100, 530), e.clip();
					for (let e = 0; e < 9; e++) {
						let t = _(10, 374);
						I(e % 3 ? M : c, _(.07, .36), -100, t, -26, t - 43, 52, t - 84, -26, t - 19), T(-26, t - 19, 78, -65, M, .42, .9);
					}
					if (e.canvas.width >= 400) {
						let t = e.createLinearGradient(-80, 175, 70, 120);
						t.addColorStop(0, M + "00"), t.addColorStop(.46, M + "88"), t.addColorStop(.56, n + "33"), t.addColorStop(1, M + "00");
						for (let e = 0; e < 5; e++) {
							let n = 48 + 68 * e;
							I(t, .68, -100, n, 100, n - 94, 100, n - 75, -100, n + 4), T(-100, n + 10, 200, -87, M, .48, .75);
						}
					}
					e.restore();
					for (let [e, t] of [
						[-100, 0],
						[-26, -30],
						[52, -48],
						[100, -16]
					]) T(e, t, 0, 530 - t, M, .76, 1.6), T(e, t, -e, -150 - t, M, .74, 1.1);
					T(-100, 0, 74, -30, M, .95, 2), T(-26, -30, 78, -18, M, .95, 2), T(52, -48, 48, 32, M, .95, 2), e.restore();
				}
				for (let e = 0; e < 18 * p; e++) {
					let e = g() * r, t = g() * i, n = _(6, 38);
					x(e, t, n * 1.8, M, .64), I(M, .92, e, t - n, e + 2, t, e, t + n, e - 2, t), I(M, .92, e - n * .68, t, e, t - 1.7, e + n * .68, t, e, t + 1.7);
				}
				break;
			}
			case 32: {
				let t = P - 24, n = v("#f5a6ac", "#705678"), c = v("#5369ac", "#293764");
				b(f, c, f), I(y(0, t + 96, f, c, j, n), 1, 0, 0, r, 0, r, t + 96, 0, t + 96);
				for (let e = 0; e < 29; e++) {
					let t = g() * r;
					x(t, 258 - t * .31 + _(-36, 36), _(43, 155), e % 2 ? j : A, .16);
				}
				E(t);
				for (let n = 0; n < 8; n++) {
					let n = _(25, 850), r = _(33, t * .67), i = _(62, 284);
					if (n > 480 && n < 800 && r > t - 186) continue;
					let o = e.createLinearGradient(n, r, n + i, r - i * .48);
					o.addColorStop(0, M), o.addColorStop(1, M + "00"), T(n, r, i, -i * .48, o, .18, 7), T(n, r, i, -i * .48, o, .96, 1.9), x(n, r, 17, a, .94);
				}
				for (let a = 0; a < 3; a++) {
					let l = t - 14 + 49 * a;
					e.beginPath();
					for (let t = 0; t <= r; t += 4) e.lineTo(t, l + 37 * o(t / 114 + a * 2) + 22 * o(t / 47) + 10 * s(t / 15 + a) + g() * 5);
					e.lineTo(r, i), e.lineTo(0, i), S(y(l - 61, l + 76, [
						j,
						c,
						f
					][a], a === 2 ? f : n), .98);
				}
				e.save(), e.translate(682, t);
				let l = v("#71a6c8", "#315277"), u = e.createRadialGradient(-57, -65, 0, 0, 0, 103);
				u.addColorStop(0, M), u.addColorStop(.64, l), u.addColorStop(1, f), w(0, 0, 96, 96, u, 1), e.save(), e.clip();
				for (let t = -4; t <= 4; t++) e.beginPath(), e.moveTo(t * 22, 0), e.quadraticCurveTo(t * 22, -76, t * 7, -95), C(f, .38, 1.5);
				T(-46, -98, 52, 112, f, 1, 29), T(-60, -92, 52, 112, M, .95, 2), e.restore(), e.save(), e.translate(-26, -60), e.rotate(.63), I(y(-11, 12, a, l, f), 1, -139, -11, 2, -11, 2, 12, -139, 12);
				for (let e of [
					-133,
					-122,
					-83,
					-34
				]) T(e, -15, 0, 30, f, 1, 7);
				T(-140, -21, 0, 42, a, 1, 9), w(-144, 0, 5, 19, c, 1), w(-146, -4, 2.3, 9, M, .86), T(-121, -7, 78, 0, M, .58, 1.8), T(-72, -13, 0, -10, f, 1, 4), T(-92, -22, 30, 0, l, 1, 6), e.restore(), I(y(0, 131, f, c, f), 1, -99, 0, 99, 0, 99, 138, -99, 138);
				for (let e = -5; e <= 5; e++) {
					let t = e * 17;
					T(t, 34, 0, 39, a, .15, 12), T(t, 35, 0, 37, e % 3 ? k : A, .9, 8), T(t - 5, 49, 10, 0, f, .85, 2);
				}
				for (let e of [
					0,
					15,
					87
				]) T(-110, e, 220, 0, f, 1, 12), T(-110, e - 6, 220, 0, M, .95, 2);
				for (let e = -7; e <= 7; e++) T(e * 15, -17, 0, 16, f, 1, 2);
				T(-106, -17, 212, 0, f, 1, 2), e.restore();
				for (let e = -4; e <= 4; e++) T(682 + 21 * e, t + 93, 0, 34, f, .35, 1.6);
				T(658, t + 94, 0, 45, f, 1, 28), T(658, t + 96, 0, 40, k, .94, 20), T(658, t + 96, 0, 40, f, .88, 2), L(t + 125, 23, y(t + 95, i, f, c, f), 2);
				let d = (e) => 658 - 270 * s(e * 4.9) - 100 * e, p = t + 124, m = (e) => p + e * (i - p);
				for (let e = 0; e < (i - t - 145) * .28; e++) {
					let t = g(), n = e % 2 ? 1 : -1, r = d(t) + n * _(56, 615), a = m(t), o = _(17, 84) * (.4 + t);
					if (!(a - o < p || [
						.25,
						.5,
						.75,
						1
					].some((e) => Math.abs(r - d(t - e * o / (i - p))) < o * .33 + 13))) {
						w(r, a, o * .42, o * .05, f, .36);
						for (let e = 0; e < 3; e++) {
							let t = a - e * o * .21, n = o * (.29 - e * .055);
							I(f, .76, r - n, t, r, t - o * .62, r + n, t), T(r - n, t, n, -o * .62, j, .38, 1);
						}
					}
				}
				e.beginPath();
				for (let t = 0; t <= 216; t++) e.lineTo(d(t / 216), m(t / 216));
				C(f, .58, 20), C(j, .45, 16), C(f, .62, 12), e.setLineDash([6, 6]), C(k, .82, 1.8), e.setLineDash([]);
				for (let e = 1; e < 18; e++) {
					let t = e / 18, n = -1323 * o(t * 4.9) - 100, r = i - p, s = 10 / Math.hypot(n, r), c = d(t) + r * s, l = m(t) - n * s;
					T(c, l, 0, -9, f, .84, 2), x(c, l - 9, 14, k, .78), w(c, l - 9, 2.4, 2.4, a, 1);
				}
				break;
			}
			case 33: {
				let t = u(147, P - 216), n = v("#554064", "#1c1932"), c = v("#ba4d45", "#772f46"), d = v("#ffe6bd", "#c27770");
				b(v("#df8191", "#402954"), d, j), D(304, F * .66, 107, a);
				for (let e = 0; e < 26; e++) w(g() * r, g() * P, _(23, 174), _(1, 6), a, .24);
				ee(79, F * .44);
				for (let t = 0; t < 5; t++) {
					let a = P - 72 + t * 44;
					e.beginPath();
					for (let n = 0; n <= r; n += 5) e.lineTo(n, a + 58 * o(n / 159 + t * 2) + 24 * s(n / 52 + t) + 7 * o(n / 18) + g() * 4);
					e.lineTo(r, i), e.lineTo(0, i), S(y(a - 65, a + 85, t < 2 ? j : n, d), .87);
				}
				e.save(), e.translate(696, t), T(0, -110, 0, 80, n, 1, 5);
				for (let e = 0; e < 8; e++) w(0, -95 + e * 6, 4 + e, 2.6, k, .96);
				for (let t = 0; t < 5; t++) {
					let r = t * 61, i = 70 + 12 * t;
					I(c, 1, -i * .5, r, i * .5, r, i * .5, r + 73, -i * .5, r + 73);
					for (let e = -2; e <= 2; e++) {
						let t = e * i * .18;
						T(t, r + 12, 0, 36, a, .97, i * .13), T(t, r + 12, 0, 36, n, .69, 1.8);
						for (let e of [
							21,
							32,
							42
						]) T(t - i * .08, r + e, i * .16, 0, n, .69, 2);
					}
					T(-i * .67, r + 45, i * 1.34, 0, n, 1, 8);
					for (let e = -6; e <= 6; e++) T(e * i * .1, r + 31, 0, 14, c, 1, 3);
					T(-i * .65, r + 32, i * 1.3, 0, k, .93, 2), e.beginPath(), e.moveTo(-i, r - 13), e.quadraticCurveTo(-i * .6, r + 6, 0, r - 49), e.quadraticCurveTo(i * .6, r + 6, i, r - 13), e.quadraticCurveTo(0, r + 26, -i, r - 13), S(n, 1), e.save(), e.clip();
					for (let e = -12; e <= 12; e++) T(e * i * .035, r - 35, e * i * .056, 44, a, .28, 1.6);
					e.restore(), e.beginPath(), e.moveTo(-i, r - 13), e.quadraticCurveTo(0, r + 26, i, r - 13), C(k, .91, 2.4);
					for (let e of [-1, 1]) T(e * (i - 7), r - 10, 0, 12, n, 1, 1.8), w(e * (i - 7), r + 4, 3, 5, k, 1), T(e * i * .59, r - 1, 0, 12, n, .95, 1.6), w(e * i * .59, r + 19, 6, 10, h, .98), x(e * i * .59, r + 19, 15, k, .57);
				}
				e.restore();
				let p = t + 335;
				for (let e = 0; e < 4; e++) {
					let r = 73 + e * 9;
					T(696 - r, t + 313 + 6 * e, 2 * r, 0, n, 1, 7), T(696 - r, t + 310 + 6 * e, 2 * r, 0, d, .65, 1.5);
				}
				I(y(p, i, d, j, n), 1, 0, p, r, p, r, i, 0, i), O(p, 305, j, a);
				for (let e = 0; e < 126; e++) {
					let t = e / 126, r = (1 - t * .58) * (55 + 54 * (1 - t * 5 % 1)), a = 696 + s(e * 1.7) * 8, o = p + t * l(284, i - p);
					T(a - r, o, r * 2, 0, n, (1 - t) * .31, 2), e % 3 && T(a - 45 + e % 5 * 21, o, 12, 0, k, (1 - t) * .71, 2);
				}
				for (let t = 0; t < 4; t++) {
					let a = p + 32 + t * (i - p) * .24, c = t % 2 ? 0 : r, l = t % 2 ? 1 : -1, u = _(345, 545);
					e.beginPath();
					let m = (e) => a + (1 - e) * (7 * s(e * 18 + t) + 3 * o(e * 37));
					for (let t = 0; t <= 84; t++) {
						let n = t / 84;
						e.lineTo(c + l * u * n, m(n) - (106 + 9 * s(n * 41)) * (1 - n));
					}
					for (let t = 84; t >= 0; t--) {
						let n = t / 84;
						e.lineTo(c + l * u * n, m(n) + 18 * (1 - n));
					}
					S(y(a - 86, a + 13, n, f), 1);
					for (let e = 0; e < 62; e++) {
						let t = e / 62, r = c + l * u * t, i = m(t) + 18 * (1 - t);
						T(r, i + e % 7, l * (8 + 12 * s(e)), 0, d, .52, 1.4), T(r, i + 12 + 10 * o(e), l * 17, 0, n, .34, 2);
					}
					for (let e = 0; e < 15; e++) {
						let e = g() * u * .77, t = c + l * e, r = m(e / u) - 74 * (1 - e / u), i = _(30, 84);
						T(t, r, 0, -i, n, 1, 3);
						for (let e = 0; e < 5; e++) {
							let a = .12 * i * s(e * 4), o = r - i + e * i * .17, c = i * (.17 + e * .045);
							w(t + a, o, c, i * .116, n, 1);
							for (let r = -2; r <= 2; r++) w(t + a + r * c * .42, o - (e + r + 2) % 3 * 2, c * .36, i * .09, n, 1);
						}
					}
				}
				break;
			}
			case 34: {
				let t = v("#d48659", "#aa5945"), n = v("#594796", "#272141");
				b(v("#49468d", "#080d20"), v("#b283b9", "#271f4e"), f);
				for (let e = 0; e < 31 * p; e++) {
					let t = g() * i;
					x(230 + 270 * s(t / 402) + _(-95, 95), t, _(57, 251), e % 3 ? j : h, .24);
				}
				if (E(i), i > 880) {
					let e = i * .89, t = l(580, i * .22);
					w(390, e + t * .64, t, t, y(e - t * .36, e + t * .48, A, n, f), 1), R(390, e + t * .64, t, M, .78, 2);
				}
				for (let e = 0; e < 370 * p; e++) {
					let e = g() * r;
					w(e, .67 * i - e * .48 + (g() + g() - 1) * 116, .85, .85, a, .43);
				}
				e.translate(530, F), e.rotate(-.34);
				let m = Array.from({ length: 108 }, (e, t) => ({
					r: 187 + t * 2.02,
					a: _(.35, .95),
					color: t < 22 ? j : t < 65 ? a : t % 3 ? k : M
				}));
				for (let n of [!1, !0]) {
					for (let r of m) r.r > 317 && r.r < 332 || r.r > 373 && r.r < 377 || (e.beginPath(), e.ellipse(0, 0, r.r, r.r * .226, 0, n ? 0 : c, n ? c : d), C(r.color, r.a * (r.r < 221 ? .4 : 1), r.r < 221 ? 1.2 : 2.2), n && r.r > 221 && e.canvas.width >= 400 && Math.round(r.r / 2) % 3 == 0 && C(t, .36, .72));
					if (n) break;
					w(0, 0, 165, 165, y(-165, 165, A, a, k, t, j, f), 1), e.save(), e.clip();
					for (let n = 0; n < 82; n++) {
						let r = _(-165, 165);
						e.beginPath();
						for (let t = -165; t <= 165; t += e.canvas.width >= 400 ? 2 : 5) {
							let n = Math.sqrt(u(0, 27225 - t * t - r * r)) * .214;
							e.lineTo(t, r + n + 1.5 * s(t / 21 + r) + s(t / 8 + r));
						}
						C([
							a,
							t,
							M,
							f
						][n % 4], _(.08, .42), _(.45, 6));
					}
					if (e.canvas.width >= 400) for (let t = 0; t < 105; t++) {
						let n = -137 + t * 2.56;
						e.beginPath();
						for (let t = -165; t <= 165; t += 3) {
							let r = Math.sqrt(u(0, 27225 - t * t)) * .15;
							e.lineTo(t, n + r + 1.9 * s(t / 24 + n / 13) + s(t / 5 + n / 9));
						}
						C(t % 3 ? a : f, .18, .7);
					}
					for (let e = 0; e < 8; e++) w(-58, 6, 35 - 4 * e, 12 - e * 1.4, e % 2 ? a : h, .36, -.05);
					e.beginPath(), e.ellipse(0, 11, 301, 68.026, 0, 0, c), C(f, .42, 16);
					let r = e.createRadialGradient(-97, -94, 5, -75, -105, 280);
					r.addColorStop(0, M + "44"), r.addColorStop(.51, f + "00"), r.addColorStop(.88, f + "d8"), r.addColorStop(1, f), I(r, 1, -165, -165, 165, -165, 165, 165, -165, 165), e.restore(), R(0, 0, 165, a, .62, 2);
				}
				for (let [t, n, r] of [
					[
						-255,
						-196,
						28
					],
					[
						243,
						209,
						40
					],
					[
						-328,
						154,
						13
					]
				]) {
					let i = e.createRadialGradient(t - r * .6, n - r * .5, 1, t, n, r);
					i.addColorStop(0, a), i.addColorStop(.57, A), i.addColorStop(1, f), w(t, n, r, r, i, 1), e.save(), e.clip();
					for (let i = 0; i < 11; i++) {
						let l = i * 2.4, u = r * Math.sqrt(i / 12), d = t + u * o(l), p = n + u * s(l), m = r * (.05 + i % 3 * .046);
						w(d, p, m, m * .8, f, .19), e.beginPath(), e.arc(d, p, m, .1, c * .8), C(a, .36, .75);
					}
					e.restore(), R(t, n, r, M, .65, 1);
				}
				break;
			}
			case 35: {
				let t = v("#654790", "#281543"), n = v("#b689de", "#744695"), u = v("#fff1fc", "#d3bdee"), h = v("#699765", "#1f5258");
				b(v("#75bbbe", "#0b2036"), v("#e8f7ec", "#2a4563"), v("#c7b4e9", "#251b44"));
				let E = i * .68;
				x(620, P, 460, a, .68);
				for (let e = 0; e < 3; e++) L(E - 44 + e * 34, 45, y(E - 160, E + 20, m, j), e * 1.74), x(560, E, 370, u, .26);
				O(E + 36, 590, m, a);
				let D = E + 41;
				for (let r = 0; r < 2; r++) {
					e.save(), e.translate(512, D), e.scale(1, r ? -.56 : 1);
					let i = r ? .21 : .72;
					e.beginPath(), e.ellipse(0, 0, 218, 94, 0, c, d), e.ellipse(0, 0, 157, 72, 0, d, c, !0), S(y(-94, 0, n, t, f), i);
					for (let e = 1; e < 24; e++) {
						let t = c + e * c / 24;
						T(157 * o(t), 72 * s(t), 61 * o(t), 22 * s(t), u, i * .48, 1.4);
					}
					e.beginPath(), e.ellipse(0, 0, 218, 94, 0, c, d), C(u, i, 4);
					for (let e = 0; e < 15; e++) {
						let n = c + e * c / 14;
						T(218 * o(n), 94 * s(n), 0, -15, t, i, 3), w(218 * o(n), 94 * s(n) - 15, 3, 3, a, i);
					}
					e.beginPath(), e.ellipse(0, -14, 218, 94, 0, c, d), C(t, i, 2), e.restore();
				}
				for (let e of [-1, 1]) {
					let t = 512 + e * 190, n = e < 0 ? 0 : r;
					I(y(D - 75, D + 18, h, N), .91, t, D + 4, t + e * 19, D - 32, n, D - 84, n, D + 13);
					for (let n = 0; n < 17; n++) w(t + e * (22 + n * 17), D - 24 - n * 3, _(18, 39), _(12, 29), n % 3 ? h : N, .89);
					for (let n = 0; n < 9; n++) T(t, D + n * 5, e * (42 + n * 7), 0, N, .48 - n * .05, 2);
				}
				for (let e = 0; e < 38; e++) {
					let e = g() * r, t = g() * i, n = _(10, 44);
					x(e, t, n * 2, M, .24), w(e, t, n, n, M, .16);
				}
				let k = new Path2D("M0 0 C-4 -9 -18 -8 -15 4 Q-14 10 -3 13 Q0 18 3 13 Q14 10 15 4 C18 -8 4 -9 0 0"), A = y(-6, 17, u, n, t), F = v("#dfebb3", "#a4c4ad");
				for (let n = 0; n < 2; n++) {
					let o = n ? 11 : 20;
					for (let d = 0; d < o; d++) {
						let f = (d + g()) * r / o, p = (n ? _(245, 480) : _(140, 308)) * (1 - .48 * s(f * c / r) ** 4) * l(1.65, i / 645), m = _(-45, 45), h = n ? 34 : 21;
						e.beginPath(), e.moveTo(f, 0), e.quadraticCurveTo(f + m * .25, p * .5, f + m, p), C(N, .5, 1.6);
						for (let r = h; r > 0; r--) {
							let i = r / h, o = r % 2 ? 1 : -1, s = (n ? 1.4 : .91) * (1 - i * .73) * _(.78, 1.14), c = f + m * i * (.5 + .5 * i), l = c + o * s * _(6, 19);
							if (T(c, p * i - 2, l - c, 4, N, n ? .68 : .32, s * 1.6), e.save(), e.translate(l, p * i), e.scale(s, s), e.rotate(-o * _(.12, .83)), e.globalAlpha = n ? .97 : .54, e.fillStyle = A, e.fill(k), n && e.canvas.width >= 400) {
								e.strokeStyle = u, e.lineWidth = .6, e.globalAlpha = .68, e.stroke(k);
								for (let e of [-1, 1]) T(e * 3, 8, e * 8, -10, u, .58, .8);
							}
							w(0, 9, 7, 6, t, .57), w(-2, 11, 4, 7, u, .85, -.39), w(2, 11, 4, 7, j, .95, .39), w(0, 5, 2.5, 1.6, a, .88), e.restore();
						}
					}
					for (let t = 0; t < 9; t++) {
						e.save(), e.translate(120 * t + _(-34, 42), -10), e.rotate(_(-1.24, 1.24));
						let r = _(85, 195);
						T(0, 0, 0, r, N, .82, 2);
						for (let t = 0; t < 8; t++) {
							let i = t * r / 9, a = t % 2 ? -1 : 1, o = (60 - t * 3) * a;
							e.beginPath(), e.moveTo(0, i), e.quadraticCurveTo(o * .68, i - 5, o, i + 32), e.quadraticCurveTo(o * .48, i + 44, 0, i), S(y(i, i + 34, N, h, F), n ? .92 : .6), T(0, i, o, 32, F, .47, 1);
							for (let e = 1; e <= 4; e++) {
								let t = e * .15;
								T(o * t, i + 32 * t, o * .22, -2, F, .5, .7), T(o * t, i + 32 * t, o * .054, 11, F, .45, .7);
							}
						}
						e.restore();
					}
				}
				for (let e = 0; e < 52 * p; e++) {
					let a = g() * r, o = g() * i;
					w(a, o, _(2, 6), _(7, 13), e % 3 ? u : n, .78, g() * c), o > E + 50 && w(a, o + 13, 15, 1, t, .29);
				}
				break;
			}
			case 36: {
				let t = v("#bc5c51", "#8c434e"), c = v("#ffd78a", "#f3a855"), h = v("#df8370", "#593654"), x = v("#a66b7c", "#352744"), j = l(i * .82, 636);
				b(v("#f8b577", "#161c44"), h, f);
				let M = j * .46;
				for (let e = 0; e < 44; e++) {
					let t = e * d / 44;
					I(a, .13, 500, M, 500 + 1320 * o(t), M + 1320 * s(t), 500 + 1320 * o(t + .058), M + 1320 * s(t + .058));
				}
				D(500, M, 116, c);
				for (let e of [
					128,
					136,
					166
				]) R(500, M, e, a, .65, e === 136 ? 3 : 1);
				n && E(M);
				for (let e = 0; e < 24; e++) {
					let e = _(M * .45, j * .7);
					T(g() * r, e, _(-305, 205), 0, a, .22, _(1, 6));
				}
				for (let e = 0; e < 3; e++) {
					let i = [
						39,
						79,
						125
					][e];
					for (let o = 0; o < r / i + 1; o++) {
						let r = o * i + _(-12, 12), s = i * _(.38, .63), l = Math.abs(r - 500) / 500, d = j * (.69 + e * .061 - l * _(.21, .58)) - (e === 2 && (o === 1 || o === 7) ? 123 : 0), p = r < 500 ? 1 : -1, m = [
							x,
							v("#3d6375", "#142337"),
							f
						][e], h = u(1.72 * s + 8, d), y = h - s * .72;
						T(r, y, 0, -s, m, 1, 3), w(r, y - s, 2.5, 2.5, a, 1);
						for (let e = 0; e < 4; e++) {
							let t = s * (.37 + .21 * e), n = y + e * s * .26;
							I(m, 1, r - t, n, r + t, n, r + t, j, r - t, j), T(r - t, n, 2 * t, 0, c, .9, 2), T(r + p * t, n, 0, j - n, k, .65, 1.6);
						}
						if (!e) continue;
						let b = n ? c : a;
						I(t, .35, r + p * s * .36, h, r + p * s, h, r + p * s, j, r + p * s * .36, j);
						for (let t = -3; t <= 3; t++) {
							let n = r + t * s * .228;
							T(n, h + 10, 0, j - h - 10, c, .4, 1.3);
							for (let r = h + 30 + Math.abs(t) * 7; r < j - 9; r += 16) T(n + 3, r, 0, 8, b, g() > .43 ? .84 : .17, e === 2 ? 5 : 3);
							T(r, y + 6, t * s * .23, s * .65 + Math.abs(t) * 7, c, .83, 2);
						}
					}
				}
				I(y(j, i, m, f), .92, 0, j, r, j, r, i, 0, i), O(j, 500, m, c);
				for (let e = 0; e < 19; e++) {
					let t = e * 56;
					for (let n = 0; n < 40 * p; n++) {
						let n = g(), r = _(2, 34);
						T(t + _(-18, 18) - r * .5, j + n * (i - j), r, 0, e % 3 ? k : A, (1 - n) * .72, _(1, 5));
					}
				}
				let N = j * .9, P = r / 5;
				for (let t = 0; t < 5; t++) {
					let n = t * P;
					e.beginPath(), e.moveTo(n, N), e.lineTo(n + P, N), e.lineTo(n + P, N + 86), e.bezierCurveTo(n + P - 17, N - 13, n + 17, N - 13, n, N + 86), S(f, 1), C(c, .89, 2);
					for (let e = 0; e < 8; e++) T(n + e * 25, N, 0, -9, f, 1, 2);
					T(n, N - 9, P, 0, f, 1, 3), T(n, N + 1, 0, 84, f, 1, 16), T(n, N + 8, 0, 67, c, .67, 3), w(n, N + 86, 21, 4, f, .72), T(n, N, 0, -44, f, 1, 6), T(n, N, 0, -44, c, .95, 2);
					for (let e of [-1, 1]) T(n, N - 12, e * 16, -15, c, .9, 1.5), T(n + e * 16, N - 27, 0, -6, f, 1, 2), w(n + e * 16, N - 35, 3.5, 5, a, 1);
					for (let e = 1; e < 24; e++) {
						let t = e / 24, r = 1 - t, i = P * t ** 3 + 3 * r * t * (17 * r + (P - 17) * t), a = 86 - 297 * t * r;
						T(n + i, N + a, (P / 2 - i) * .11, -6, c, .76, 1.2);
					}
					D(n, N - 44, 6, a);
				}
				break;
			}
			case 37: {
				let t = v("#ffefce", "#eed5c9"), n = v("#d2724e", "#9a4154"), l = v("#77ced3", "#348294");
				b(v("#f7e6be", "#2b1d39"), v("#ed9d7c", "#61314d"), m);
				for (let e = 0; e < 66 * p; e++) {
					let e = g() * r, n = g() * i, o = _(2, 17);
					x(e, n, o * 2, t, .33), R(e, n, o, a, .4);
				}
				if (i > 940) for (let n = 0; n < 90; n++) {
					let r = _(-88, 1088), a = _(830, i), o = _(19, 141);
					e.beginPath(), e.ellipse(r, a, o, o * .32, -.3, 0, d), C(n % 3 ? l : t, .32, _(1, 4));
				}
				e.translate(430, F + u(0, i - 1e3) * .16);
				let y = (e) => 7 * Math.exp(e * .175), T = (e, t) => {
					let n = y(e - t * d), r = e + s(t * c) * .32;
					return [n * o(r), n * s(r)];
				}, E = d / 26, D = e.canvas.width >= 400;
				for (let r = 0; r < 117; r++) {
					let i = r * E, o = i + E, s = y(i), c = y(o), d = D && c > 75 ? 48 : 14;
					e.beginPath();
					for (let t = 0; t <= d; t++) {
						let [n, r] = T(i, t / d);
						e.lineTo(n, r);
					}
					for (let t = 1; t < 8; t++) {
						let [n, r] = T(i + t * E / 8, 1);
						e.lineTo(n, r);
					}
					for (let t = d; t >= 0; t--) {
						let [n, r] = T(o, t / d);
						e.lineTo(n, r);
					}
					for (let t = 1; t < 8; t++) {
						let [n, r] = T(o - t * E / 8, 0);
						e.lineTo(n, r);
					}
					e.closePath();
					let p = e.createRadialGradient(0, 0, s * .33, 0, 0, c), m = [
						f,
						n,
						r % 3 ? h : k,
						t,
						l,
						t
					];
					for (let [e, t] of m.entries()) p.addColorStop([
						0,
						.13,
						.49,
						.78,
						.92,
						1
					][e], t);
					S(p, .96), e.save(), e.clip();
					for (let t = 1; t < 7; t++) {
						e.beginPath();
						for (let n = 0; n <= d; n++) {
							let [r, a] = T(i + E * t / 7, n / d);
							e.lineTo(r, a);
						}
						C(t % 2 ? f : a, t === 1 ? .36 : .17, s * (t === 1 ? .022 : .006));
					}
					for (let e = 0; e < 6; e++) {
						let [e, t] = T(i + g() * .22, g() * .89);
						w(e, t, c * .004, c * .004, a, .64);
					}
					e.restore(), e.beginPath();
					for (let t = 0; t <= d; t++) {
						let [n, r] = T(i, t / d);
						e.lineTo(n, r);
					}
					C(t, .98, u(.68, c * .009)), C(M, .86, u(.42, c * .002));
				}
				e.beginPath();
				for (let t = 0; t <= 468; t++) {
					let n = t * E / 4;
					e.lineTo(y(n) * o(n), y(n) * s(n));
				}
				C(t, .89, 2), x(0, 0, 32, a, .74);
				break;
			}
			case 38: {
				let t = v("#73a959", "#357452"), n = v("#fffda4", "#f9fa77"), o = v("#174746", "#0a1a28"), c = v("#bbf0c7", "#35938c");
				b(v("#278a86", "#081b36"), c, m, o);
				let u = l(i * .64, 690);
				x(584, u * .6, 467, n, .47);
				for (let e = 0; e < 35; e++) T(g() * r, 0, _(-38, 38), u, m, .26, _(5, 22));
				for (let e = 0; e < 16; e++) {
					let e = _(396, 848), t = _(28, 125);
					I(y(0, u, a, a + "00"), .12, e, 0, e + t, 0, e + t - 280, u, e - 448, u);
				}
				for (let e = 0; e < 3; e++) {
					let n = u + e * 60;
					L(n, 33, y(n - 60, i, e === 0 ? t : N, o), e * 1.9);
				}
				for (let n = 0; n < 2; n++) for (let r = 0; r < 8; r++) {
					let i = r % 2 ? 1 : -1, a = 500 + i * _(n ? 270 : 135, 565), s = _(14, 38) * (1 + n * .8), l = u + _(-24, 45) + n * 97, d = a + i * _(-65, 125);
					e.beginPath(), e.moveTo(d - s * .7, -2), e.quadraticCurveTo(a - s * .55, l * .67, a - s, l - 55), e.quadraticCurveTo(a - s * 1.4, l - 14, a - s * 2.6, l + 11), e.lineTo(a + 2.7 * s, l + 7), e.bezierCurveTo(a + s, l - 46, a + s * .82, l * .54, d + s * .7, -2);
					let p = e.createLinearGradient(a - s * i, l, a + s * i, l);
					p.addColorStop(0, n ? N : m), p.addColorStop(.53, o), p.addColorStop(1, f), S(p, n ? .97 : .67), e.save(), e.clip();
					for (let e = 0; e < 20; e++) {
						let t = g() * l;
						T(a + _(-s, s), t, _(-6, 6), -_(23, 99), e % 3 ? N : c, .24, _(1, 4));
					}
					e.restore();
					for (let n = 0; n < 4; n++) {
						let n = l * _(.14, .59), r = a + (d - a) * (1 - n / l), c = _(72, 204) * -i;
						e.beginPath(), e.moveTo(r, n), e.quadraticCurveTo(r + c * .48, n - 114, r + c, n - 138), e.quadraticCurveTo(r + c * .5, n - 98, r, n + s * .46), S(o, .87);
						for (let e = 0; e < 17; e++) w(r + c + _(-88, 88), n - 142 + _(-43, 12), _(16, 51), _(9, 23), [
							o,
							N,
							t
						][e % 3], .69, _(-.52, .52));
					}
				}
				let d = (e) => 536 + 128 * s(e * 5) - 73 * e, h = (e, t) => d(e) + t * (34 + 217 * e + 9 * s(21 * e));
				e.beginPath();
				for (let t of [-1, 1]) for (let n = 0; n <= 100; n++) {
					let r = t < 0 ? n / 100 : 1 - n / 100;
					e.lineTo(h(r, t), u + r * (i - u));
				}
				S(y(u, i, c, m, f), .72);
				for (let e = 0; e < 450 * p; e++) {
					let t = g();
					T(d(t) + _(-1, 1) * (22 + t * 190), u + t * (i - u), _(4, 38), 0, e % 9 ? c : n, _(.05, .42), _(1, 4));
				}
				for (let n = 0; n < 42 * p; n++) {
					let r = n % 2 ? 1 : -1;
					e.save();
					let a = _(.08, 1.03);
					e.translate(h(a, r) + r * _(12, 213), u + a * (i - u)), w(0, 0, 39, 7, o, .63);
					for (let e = 0; e < 4; e++) {
						let n = e * 10 - 17;
						w(n, -4, 12, 7 + 2 * s(e * 2), y(-12, 0, N, f), .95), T(n - 7, -8, 8, -1, t, .68, 1.7);
					}
					e.rotate(-r * _(.22, 1.31));
					let c = _(44, 146);
					T(0, 0, 0, -c, t, .94, 2.4);
					for (let e = 0; e < 10; e++) {
						let r = c * (1 - e * .075);
						for (let i of [-1, 1]) w(r * .083 * i, -c * (.22 + .08 * e), r * .129, r * .029, n % 3 ? o : t, .9, -.6 * i);
					}
					e.restore();
				}
				for (let e = 0; e < 78 * p; e++) {
					let t = g() * r, o = g() * i, s = _(1, 4.6);
					if (x(t, o, s * 8, n, .51), w(t, o, s, s, n, 1), e % 6 == 0) for (let e of [-1, 1]) w(t + e * s, o - s * 1.2, s * .62, s * 1.42, a, .74, e * .78);
				}
				break;
			}
			case 39: {
				let t = v("#577fac", "#172c59"), n = v("#fffdfb", "#b8d9f4"), d = v("#acc6e2", "#516689"), m = v("#884049", "#411f39"), h = v("#286784", "#0b1e3e");
				b(v("#659ed2", "#0d1637"), v("#ffdaca", "#5e4974"), d);
				let S = l(i * .56, 535);
				E(S * .77), D(692, S * .36, 55, a);
				for (let e = 0; e < 2; e++) for (let r = -1; r < 5; r++) {
					let i = r * 302 + _(-75, 76), a = S * _(.24, .58) + e * 91, o = _(162, 332), s = S + 129;
					I(e ? t : d, 1, i - o, s, i, a, i + o, s);
					for (let e = 0; e < 6; e++) {
						let e = _(-.9, .9), t = _(.12, .81);
						I(e < 0 ? n : f, .39, i, a, i + e * o * t, a + (s - a) * t, i + e * o * .72, s);
					}
					I(n, .84, i, a, i - .32 * o, a + (s - a) * .32, i - 21, a + 53, i - 14, a + 73, i + 8, a + 34, i + .24 * o, a + (s - a) * .24);
				}
				function O(e, t, r) {
					T(e, t, 0, -r * .79, f, .9, r * .05);
					for (let i = 0; i < 6; i++) {
						let a = t - r + i * r * .136, o = r * (.083 + i * .028);
						I(h, 1, e, a, e - o, a + r * .25, e, a + r * .19, e + o, a + r * .25), I(n, .91, e, a, e - o * .91, a + r * .191, e, a + r * .125, e + o * .59, a + r * .16);
					}
				}
				function A(e, t, n) {
					T(e, t - n * .7, 0, n * 1.4, m, 1, n * 1.42), T(e, t - n * .59, 0, n * 1.18, a, 1, n), T(e, t - n * .6, 0, n * 1.2, m, .94, 1.6), T(e - n * .5, t, n, 0, m, .94, 1.6), x(e, t, n * 1.95, k, .4);
				}
				let j = u(4, Math.ceil((i - S) / 275));
				for (let l = 0; l < j; l++) {
					let u = S - 32 + l * (i - S) / j;
					L(u, 34, y(u - 34, u + 153, n, d), l * 1.62);
					for (let e = 0; e < 19; e++) O(g() * r, u + 43 + g() * 46, _(32, 106) * (1 + l * .12));
					if (l === 0) {
						I(a, 1, 388, u - 126, 434, u - 126, 434, u + 62, 388, u + 62), I(t, 1, 411, u - 225, 378, u - 121, 444, u - 121), T(411, u - 225, -33, 104, n, 1, 5), T(411, u - 223, 0, -34, m, 1, 3), w(411, u - 231, 6, 6, k, 1), w(411, u - 94, 15, 15, f, 1), R(411, u - 94, 13, a, .92, 1.5), T(411, u - 94, 0, -11, a, 1, 2), T(411, u - 94, 7, 5, a, 1, 2);
						for (let e = 0; e < 12; e++) {
							let t = e * c / 6;
							T(411 + 12 * o(t), u - 94 + 12 * s(t), -2 * o(t), -2 * s(t), a, .94, 1);
						}
						for (let e of [-1, 1]) T(411 + e * 20, u - 118, 0, 164, m, .45, 2);
						A(411, u - 44, 15);
					}
					for (let r = 0; r < 4; r++) {
						let i = r * 280 + _(-21, 90) + l % 2 * 69, o = _(32, 55) + l * 9, c = u + _(45, 87), p = c - o, h = r % 2 ? m : v("#cf6551", "#753148");
						w(i + o * .87, c + 4, o * 1.8, o * .19, t, .39), I(h, 1, i - o, c, i - o, p, i, p - o, i + o, p, i + o, c), I(f, .96, i + o, c, i + o, p, i + o * 2, p - o * .25, i + o * 2, c - o * .23);
						for (let e = 1; e < 8; e++) T(i - o, c - o * e / 8, o * 2, 0, f, .29, 2);
						I(y(p - 1.24 * o, p, n, d, t), 1, i, p - o, i + o, p, i + o * 2.18, p - o * .24, i + o * 1.18, p - o * 1.24), C(t, .83, 1.8);
						for (let e = 1; e < 6; e++) {
							let t = e * .19;
							T(i + t * o, p - o - t * o * .2, o, o, n, .38, 1.1), T(i + t * o + o, p - t * o * .2, 0, (e % 3 + 1) * o * .054, n, .93, 1.9);
						}
						T(i, p - o, o * 1.18, -o * .24, n, 1, o * .09), T(i + o, p, o * 1.18, -o * .24, n, 1, o * .09);
						let g = i + o * 1.32, b = p - o * 1.64;
						T(g, b, 0, o * .96, h, 1, o * .28), T(g + o * .09, p - o * .68, 0, -o * .96, f, .35, o * .09), T(g - o * .21, b, o * .42, 0, n, 1, o * .12), w(g, p - o * .68, o * .18, o * .046, n, .95, -.2);
						for (let e = 1; e < 7; e++) x(g + s(e) * 6 + e * 6, p - o * 1.6 - e * 13, 13 + e * 3, M, .49 - e * .06);
						e.beginPath(), e.moveTo(i - 1.15 * o, p + .15 * o), e.lineTo(i, p - o), e.lineTo(i + 1.15 * o, p + .15 * o), C(n, 1, o * .21);
						for (let e of [-1, 1]) A(i + e * o * .61, p + o * .46, o * .31);
						A(i, p - o * .29, o * .26), T(i, c, 0, -o * .66, f, 1, o * .41), T(i, c - o * .42, 0, -o * .15, k, .9, o * .24), w(i + o * .12, c - o * .26, 1.7, 1.7, a, 1), A(i + o * 1.56, p + o * .35, o * .3), w(i + o * .44, c, o * 1.69, o * .095, n, .93);
					}
				}
				L(i * .91, i * .036, y(i * .86, i, n, d), .5), O(80, i * .97, 240), O(947, i * .93, 296);
				for (let e = 0; e < 316 * p; e++) {
					let t = g() * r, a = g() * i, o = _(.6, 3.5);
					w(t, a, o, o, n, _(.36, .94)), e % 12 == 0 && x(t, a, o * 4, M, .45);
				}
				break;
			}
		}
	} else if (t === 16) {
		b(v("#98ceee", "#16253e"), v("#fbe7d3", "#3a3b5d"), v("#a0cdd2", "#0a172e"));
		let t = l(i * .63, u(360, i * .27)), a = v("#fffbfb", "#94b2d5");
		n && E(t), D(724, t * .38, 72 * f, v("#ffdba8", "#e6c28e"));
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
			let l = t * 1.04 + n * (i - t) / c, u = (e) => l + 48 * s(.006 * e + n * 2) + 15 * o(.011 * e - n) + 6 * s(.035 * e + n), d = v("#477796", "#061726");
			e.beginPath();
			for (let t = 0; t <= r; t += 5) e.lineTo(t, u(t));
			if (e.lineTo(r, i), e.lineTo(0, i), S(y(l - 70, l + 185, d, v("#ccdee0", "#2d435b")), .94), e.canvas.width >= 400) {
				e.beginPath();
				for (let t = 0; t <= r + 3; t += 3) e.lineTo(t, u(t) + 1.5);
				C(a, .44, 2);
				for (let t = 1; t <= 2; t++) {
					e.beginPath();
					for (let i = 0; i <= r + 6; i += 6) e.lineTo(i, u(i) + 44 * t + 21 * s(i * .015 + n + t));
					e.lineTo(r, i), e.lineTo(0, i), S(y(l, l + 168, a, a + "00"), .23);
				}
			}
			for (let t = 0; t < r; t += _(8, 23)) {
				let r = _(15, 60) * (1 + .65 * n / c), i = u(t) + 10;
				w(t - r * .13, i, r * .32, r * .047, d, .51, -.08), e.beginPath();
				for (let n of [-1, 1]) {
					e.moveTo(t, i - r);
					for (let a = 1; a <= 9; a++) {
						let o = r * n * _(.012, .024) * a, s = i - r * (.84 - a * .094);
						e.lineTo(t + o, s), e.lineTo(t + o * .37, s - r * .046);
					}
					e.lineTo(t, i), e.closePath();
				}
				if (S(d, .97), r > 37) for (let e = 2; e <= 8; e += 2) T(t, i - r * (.9 - e * .094), r * e * .012, r * .06, a, .62, 1.2);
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
			for (let r = -7; r <= 7; r++) {
				e.beginPath();
				let i = _(180, 382), o = e.canvas.width >= 400 ? 104 : 46;
				for (let t = 0; t <= o; t++) {
					let n = t / o;
					e.lineTo(r * 13 * (1 - n * .58) + s(n * 10 + r * .37) * 26 * n + s(n * 26 + r) * 6, n * i);
				}
				let c = n ? g : r % 3 ? a("#6267ae") : a("#885f9c");
				C(y(0, i, c, c + "00"), n ? .72 : .57, r % 3 ? 1.8 : 6.2), e.canvas.width >= 400 && r % 3 == 0 && C(y(0, i, t, t + "00"), .78, 1.25);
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
			w(0, 0, 134, 21, g, .32), e.beginPath(), e.ellipse(0, 0, 129, 18, 0, 0, c), C(t, .48, 1.4), e.beginPath(), e.moveTo(-138, 0), e.bezierCurveTo(-145, -193, 145, -193, 138, 0);
			for (let t = 0; t < 12; t++) e.quadraticCurveTo(126 - t * 23, 30, 115 - t * 23, 0);
			S(y(-148, 18, v("#ffffff", "#e6e6e6"), g, v("#8d7acc", "#40348c")), .65), C(v("#f1ffff", "#d7e6e6"), .84, 3), e.save(), e.clip(), x(-47, -88, 113, t, .52);
			for (let e = 0; e < 100; e++) {
				let n = .8 + 2.2 * s(e) ** 4;
				w(129 * s(e * 71), -66 + 69 * o(e * 8.87), n, n, t, .61);
			}
			for (let t = 0; t < 4; t++) e.beginPath(), e.ellipse(0, -t * 5, 146, 55 + t * 4, 0, c, d), C(g, .51, 1.4);
			for (let n = -5; n <= 5; n++) e.beginPath(), e.moveTo(0, -144), e.bezierCurveTo(n * 19, -120, n * 26, -42, n * 23, 0), C(g, .64, 2.4), e.canvas.width >= 400 && (e.setLineDash([.9, 5]), C(t, .88, 1.6), e.setLineDash([]));
			for (let e = 0; e < 4; e++) {
				let n = (e + .5) * c / 2;
				w(26 * o(n), -64 + 16 * s(n), 15, 10, g, .24, n), C(t, .55, 1.6);
			}
			w(-40, -103, 37, 10, v("#ffffff", "#e6e6e6"), .5, -.41), e.restore();
			for (let e = -5; e <= 5; e++) w(e * 23, 0, 2.6, 2.6, t, .94);
			e.restore();
		}
	} else if (t === 18) {
		b(v("#def1f2", "#14213c"), v("#b5c3d9", "#193e5b"), v("#fff1ce", "#0d1d29"));
		let t = 2 * Math.ceil(130 * e.canvas.width / r), n = [v("#91c5bd", "#234c5f"), v("#a1b5d5", "#1e314b")].map((n) => {
			let r = document.createElement("canvas");
			r.width = t, r.height = t / 2;
			let i = r.getContext("2d");
			if (!i) return null;
			i.scale(t / 260, t / 260);
			let a = (e, t, n) => {
				i.globalAlpha = t, i.strokeStyle = e, i.lineWidth = n, i.stroke();
			};
			i.beginPath(), i.arc(130, 130, 128, c, d), i.fillStyle = y(2, 130, n, v("#edf5f0", "#0b1729")), i.globalAlpha = .9, i.fill();
			let l = i.createLinearGradient(2, 130, 258, 130);
			l.addColorStop(0, v("#b48445", "#956b44")), l.addColorStop(.36, v("#fff9c7", "#ffe6a7")), l.addColorStop(.63, v("#cb8e56", "#b6734d")), l.addColorStop(1, v("#fff0bc", "#ffdba8")), i.beginPath();
			for (let e = 1; e < 47; e++) {
				let t = c * (1 + e / 47);
				i.moveTo(130 + 24 * o(t), 130 + 24 * s(t)), i.lineTo(130 + 121 * o(t), 130 + 121 * s(t));
			}
			a(l, .28, 1.1);
			for (let e = 0; e < 8; e++) i.beginPath(), i.arc(130, 130, 125 - e * 15, c, d), a(v("#376782", "#091a32"), .44, e ? 6 : 8), a(e % 4 == 0 ? l : v("#ffffff", "#a7cbd5"), e % 4 == 0 ? .96 : .63, e === 0 ? 4 : 2.5);
			i.setLineDash([2, 5]), i.beginPath(), i.arc(130, 130, 117, c, d), i.moveTo(73, 130), i.arc(130, 130, 57, c, d), a(l, .93, 3), i.setLineDash([]);
			for (let e = 1; e < 16; e++) {
				let t = c * (1 + e / 16);
				i.save(), i.translate(130 + 88 * o(t), 130 + 88 * s(t)), i.rotate(t), i.beginPath(), i.moveTo(-4, 0), i.lineTo(0, 2.2), i.lineTo(4, 0), i.lineTo(0, -2.2), i.closePath(), i.fillStyle = l, i.globalAlpha = .92, i.fill(), i.restore();
			}
			if (e.canvas.width >= 400) {
				for (let e = 0; e < 9; e++) {
					let t = c + (e + .5) * c / 9;
					i.beginPath(), i.ellipse(130 + 12 * o(t), 130 + 12 * s(t), 5, 1.9, t, 0, d), i.fillStyle = l, i.globalAlpha = .84, i.fill();
				}
				i.beginPath(), i.arc(130, 130, 7, c, d), a(l, .95, 2);
			}
			return r;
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
		let c = u(3, Math.ceil(i / 335));
		for (let a = 0; a < c; a++) {
			let o = _(-54, 54), s = (a % 3 == 0 ? 1 : _(.31, .69)) * f, u = l(r - 114 * s, [
				640,
				204,
				882,
				392
			][a % 4] + o), d = a === 0 ? l(204, i * .3) : l(i - 183 * s, i * (.19 + .65 * a / (c - 1)));
			e.save(), e.translate(u, d), e.scale(s, s), T(-21, 104, 7, 41, v("#6a5566", "#503b4d"), .7, 2), T(21, 104, -7, 41, v("#6a5566", "#503b4d"), .7, 2), e.globalAlpha = .96, e.fillStyle = v("#9d6a56", "#3c212c"), e.fillRect(-15, 143, 30, 22), e.fillStyle = v("#ffd7a7", "#e6bd8d"), e.fillRect(-17, 143, 34, 4);
			for (let e = -2; e <= 2; e++) T(e * 10, 103, -e * 3, 40, t, .88, 1.1), T(e * 5, 148, 0, 16, t, .52, 1.3);
			for (let e = 151; e < 165; e += 4) T(-15, e, 30, 0, t, .52, 1.2);
			x(0, 118, 54, t, n ? .87 : .58), w(0, 119, 4, 12, t, .94), T(-6, 133, 12, 0, v("#633f36", "#27182c"), 1, 3);
			for (let e of [-1, 1]) T(5 * e, 134, 0, 9, t, .92, 1.7);
			for (let r = 6; r > 0; r--) {
				let i = r * 17;
				e.beginPath(), e.moveTo(0, -115), e.bezierCurveTo(-i * 1.5, -115, -i * 1.11, 31, -i * .23, 112), e.lineTo(i * .23, 112), e.bezierCurveTo(i * 1.11, 31, i * 1.5, -115, 0, -115), S(r % 2 ? y(-105, 112, v("#ffefbc", "#e6d5a3"), v("#fffce0", "#e6e3c7"), v("#e7b47e", "#cd9b65")) : y(-105, 112, v("#ffad90", "#e69477"), a % 2 ? v("#6298b5", "#487f9c") : v("#e36574", "#ca4c5a"), v("#b04d69", "#96334f")), n ? .71 : .99), C(t, .75, 1.3), e.canvas.width >= 400 && (e.setLineDash([1.4, 3.8]), C(v("#8d3b4f", "#67263b"), .86, .83), e.setLineDash([])), r === 6 && (e.save(), e.clip());
			}
			let p = e.createRadialGradient(-43, -62, 5, 0, -27, 131);
			p.addColorStop(0, t), p.addColorStop(.52, t + "00"), p.addColorStop(.88, v("#62223d", "#2f1936")), p.addColorStop(1, t), e.globalAlpha = .52, e.fillStyle = p, e.fillRect(-130, -120, 260, 240);
			for (let n of [
				-65,
				-60,
				16,
				47,
				52,
				99
			]) e.beginPath(), e.moveTo(-123, n), e.quadraticCurveTo(0, n + 38, 123, n), C(t, .86, 2);
			for (let n = -5; n <= 5; n++) {
				let r = n * 15, i = 40 - r * r * .0012;
				e.beginPath(), e.moveTo(r, i - 12), e.lineTo(r + 7, i), e.lineTo(r, i + 12), e.lineTo(r - 7, i), e.closePath(), S(n % 2 ? t : v("#a73255", "#944271"), .92), C(t, .74, .95), w(r, i, 1.8, 2.8, n % 2 ? v("#aa4559", "#954858") : t, .96);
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
			for (let t = 1; t <= 13; t++) {
				let a = d * (t / 13) ** 1.65 * -.67;
				e.beginPath();
				for (let t = -110; t <= r + 50; t += 5) e.lineTo(t, u(t));
				for (let t = r + 50; t >= -110; t -= 5) e.lineTo(t - a * .21, u(t) + a * (1 + .18 * s(t * .012 + n)));
				S(i, .049);
			}
			e.beginPath();
			for (let t = -4; t <= r + 4; t += 2) e.lineTo(t, u(t));
			C(i, .57, 3.5), C(a, .51, .85);
			for (let e = 0; e < 360 * p; e++) {
				let n = e * 137.52 % r, a = e * .417 % 1, o = 2 * t - u(n) + d * a * a;
				T(n - 12, o, 13 + a * 43, 0, i, .38 * (1 - a), 1.6 + a * 2);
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
			for (let n = r; n >= 0; n -= 2) {
				let r = t - c(n), a = 2.2 * s(n * .046 + i) + .84 * s(n * .18);
				e.lineTo(n, t + r + l(1, r / 9) * a);
			}
			S(y(t * .6, t * 1.5, n, n, n + "00"), .43 + i * .17);
			for (let o = 0; o < r; o += _(3, 8)) {
				let r = c(o);
				if (!(r > t - 1)) {
					if (i < 2) {
						let n = u(0, c(o + 16) - r) + g() * 9;
						e.beginPath(), e.moveTo(o, r), e.lineTo(o + 16, l(t, r + n)), e.lineTo(o + 6, l(t, r + n * .74)), S(a, g() * .5);
					} else {
						let t = _(4, 24) * f;
						e.beginPath(), e.moveTo(o - t * .21, r + 3), e.lineTo(o, r - t), e.lineTo(o + t * .21, r + 3), S(n, .85);
					}
				}
			}
		}
		let c = e.createLinearGradient(260, t, 780, t);
		if (c.addColorStop(0, a + "00"), c.addColorStop(.5, a), c.addColorStop(1, a + "00"), T(260, t, 520, 0, c, .56, 1.2), e.canvas.width >= 400) {
			e.save(), e.translate(r * .51, t), e.scale(1, .13), x(0, 46, 250, a, .47), e.restore();
			for (let e = 0; e < 84; e++) {
				let n = e / 84;
				T(505 + 152 * s(e * 4.77) * n, t + 2 + n ** 1.65 * 128, 4 + n * 20, 0, a, (1 - n) * .65, 1);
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
			e.lineTo(n > 0 ? a : r - a, i), S(y(i - 85, i, c, v("#a57491", "#3c2e50")), .44 + t * .13);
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
		for (let [t, r, i] of [[
			471,
			u + 31,
			31
		], [
			831,
			u + 94,
			52
		]]) {
			e.beginPath(), e.moveTo(t - i * .44, r), e.lineTo(t + i * .45, r - 2), e.lineTo(t + i * .27, r + i * .12), e.lineTo(t - i * .3, r + i * .12), S(c, .94), T(t, r, 0, -i, c, .97, 1.4);
			for (let o of [-1, 1]) e.beginPath(), e.moveTo(t + o * 2, r - i * (o > 0 ? .88 : .72)), e.quadraticCurveTo(t + o * i * .26, r - i * .35, t + o * i * .35, r - i * .12), e.lineTo(t + o * 2, r - i * .072), S(o > 0 ? a : n, .91), C(c, .42, .72);
			for (let e = 0; e < 14; e++) T(t - .24 * i + 5 * s(e * 3.1), r + i * .17 + e * 2, i * (.54 - e * .028), 0, e < 4 ? c : a, .57 - e * .036, 1.3);
		}
		for (let e = 1; e < 128 * p; e++) {
			let t = e * .618 % 1;
			T(688 + s(e * 7.23) * (36 + t * 108) * o(e * .73), u + t * (i - u), 4 + t * 24, 0, a, .76 - .46 * t, 1.4);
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
				x(p, m, 8 * e, y, .52), w(p, m, e, e, r, .93), i % 20 == 0 && (T(p - 4 * e, m, 8 * e, 0, y, .74, 1), T(p, m - 5 * e, 0, 10 * e, y, .74, 1));
			}
		}
		for (let n of [19, 29]) e.beginPath(), e.arc(655, t, n, 0, d), C(r, .42, .84);
		for (let i = 0; i < 12; i++) e.save(), e.translate(655, t), e.rotate(i * d / 12), e.beginPath(), e.moveTo(-2, 0), e.lineTo(0, i % 3 ? -23 : -68), e.lineTo(2, 0), S(y(-68, 0, n + "00", r), .92), e.restore();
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
			e.beginPath(), e.moveTo(o, c), e.quadraticCurveTo(o - l * .23, c - u * .69, o - l, c - u), e.quadraticCurveTo(o - l * .36, c - u * .58, o - 8, c);
			let d = n % 4 ? t : a;
			S(y(c - u, c, d, d, d + "00"), _(.05, .29));
		}
		for (let n = 0; n < 99 * p; n++) {
			let m = g() * r, h = g() * i, v = n / (99 * p), b = _(7, 15) + 27 * v ** 3, x = 84 + 56 * s(h * .009 + m * .003);
			e.beginPath(), e.moveTo(m, h), e.quadraticCurveTo(m + x, h + b * 3, m + x * .65, h + b * 9), C(y(h, h + b * 9, t, t, t + "00"), .48 + v * .33, b * .07);
			for (let n of [.28, .52]) {
				let r = m + x * (2 * n - 1.35 * n * n), i = h + b * (6 * n + 3 * n * n), o = b * (n < .4 ? 1.4 : -1.96);
				if (e.beginPath(), e.moveTo(r, i), e.quadraticCurveTo(r + o * .16, i - b * 1.7, r + o, i - b * 1.9), e.quadraticCurveTo(r + o * .7, i - b * .42, r, i), S(y(i - b * 2, i, a, t), .73), e.save(), e.clip(), T(r, i, o, -b * 1.9, c, .43, .86), e.canvas.width >= 400 && b > 17) for (let e = 1; e < 6; e++) {
					let t = e / 8;
					for (let e of [-1, 1]) T(r + t * o, i - 1.9 * t * b, e * o * .28, -b * .46, c, .39, .72);
				}
				e.restore();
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
				if (e.beginPath(), e.moveTo(0, 0), e.bezierCurveTo(t * .63, -n, t * 1.16, -n, t, 0), e.bezierCurveTo(t * 1.14, n, t * .7, n, 0, 0), S(O, .47 + v * .45), C(l, .41, .85), b > 18) {
					T(0, 0, t * .81, 0, l, .43, .86);
					for (let r of [-1, 1]) e.beginPath(), e.moveTo(b * .2, 0), e.quadraticCurveTo(t * .44, r * n * .62, t * .9, r * n * .31), C(l, .35, .75);
				}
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
		let p = u(4, Math.round(i / 172)), C = l(88, i * .046), w = (i - C) / p;
		for (let n = 0; n < p; n++) {
			let l = C + (n + 1.15) * w, u = n % 2 ? _(60, 544) : _(548, 952), f = _(183, 430), p = _(-.45, .45), m = _(.48, .82), h = (e) => {
				let t = (e - u) / f;
				return l + w * (.17 * s(3 * t + p) - m * Math.exp(-t * t) + .1 * o(e * .007 + n));
			};
			e.beginPath();
			for (let t = 0; t <= r; t += 5) e.lineTo(t, h(t));
			e.lineTo(r, i + w), e.lineTo(0, i + w), S(y(l - w, l + w, t, n % 2 ? a : t, c), 1), e.save(), e.clip();
			let v = u - f * .13, b = _(.08, .72) * f;
			e.beginPath(), e.moveTo(v, h(v) - 3), e.bezierCurveTo(v + b * .6, l, v - b * 2, l - 22, v - b * 3, l + w * 1.5), e.lineTo(r, l + w * 1.5), e.lineTo(r, l - w), e.lineTo(v, l - w), S(y(l - w, l + w, a, c, a), .73);
			for (let t = 0; t < 21; t++) {
				let i = (t / 20) ** 1.36, a = new Path2D();
				for (let e = 0; e <= r + 6; e += 6) {
					let t = 1 + i * w * (.93 + .37 * s(e * .009 + n));
					a.lineTo(e, h(e + 104 * i) + t);
				}
				e.strokeStyle = d, e.globalAlpha = t ? .34 * (1 - i) : .94, e.lineWidth = t ? .9 : 2.6, e.stroke(a), t > 0 && e.canvas.width >= 400 && (e.save(), e.translate(0, 1.5), e.strokeStyle = c, e.globalAlpha = .26 * (1 - i), e.stroke(a), e.restore());
			}
			e.restore();
			for (let e = 0; e < 35; e++) {
				let t = v + 90 * s(e * 2.47);
				T(t, h(t) - e % 7 * 2.5, 22 + 8 * s(e), -4, d, .16, .9);
			}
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
			if (a) {
				h(19 * p), S(l, .58);
				for (let t = 0; t < f.length; t++) {
					let [n, r] = f[t], [a, s] = f[(t + 1) % f.length];
					if (a >= n) continue;
					let l = i.x + n * p, u = i.y + r * p, d = i.x + a * p, m = i.y + s * p, h = 13 * p;
					e.beginPath(), e.moveTo(l, u), e.lineTo(d, m), e.lineTo(d, m + h), e.lineTo(l, u + h), e.closePath(), S(s < r ? v("#70cad3", "#56b0b9") : o, .94), C(c, .44, 1.2);
				}
			}
			if (h(0), S(y(i.y - d * .6, i.y + d * .55, c, a ? v("#8fcdfb", "#76b3e1") : v("#9dd7b5", "#83bd9c")), (n ? .35 : .85) * _(.52, 1)), C(a ? c : o, a ? .47 : .55, a ? 2 : 1.7), a) {
				for (let t = 0; t < f.length; t++) {
					let [n, r] = f[t], [a, o] = f[(t + 1) % f.length], s = i.x + n * p, u = i.y + r * p;
					e.beginPath(), e.moveTo(s, u), e.lineTo(i.x + a * p, i.y + o * p), e.lineTo(i.x + (n + a) * p * .28, i.y + (r + o) * p * .28), S(r + o < 0 ? c : l, _(.11, .36)), T(s, u, (a - n) * p, (o - r) * p, c, .68, 1.6);
				}
				if (p > .5 && e.canvas.width >= 400) {
					h(0), e.save(), e.clip();
					let [n, a] = f[(r + t) % f.length], o = i.x + n * p, s = i.y + a * p, l = i.x + n * p * .59, u = i.y + a * p * .59;
					e.beginPath(), e.moveTo(o, s), e.lineTo(l - 7, u + 5), e.lineTo(l, u), e.lineTo(i.x + 9, i.y + 3), e.moveTo(l, u), e.lineTo(l + a * .13, u - n * .13), C(c, .51, 1.15), h(0), C(c, .19, 8), e.restore();
				}
				for (let e = 0; e < 13; e++) {
					let [t, n] = f[e % f.length], r = _(.14, .85) * p;
					w(i.x + t * r, i.y + n * r, _(1, 6), 1.3, c, g() * .65, -.4);
				}
			} else {
				if (e.canvas.width >= 400) {
					e.save(), e.clip(), C(l, .21, 7);
					let t = e.createLinearGradient(i.x - 42, i.y - 42, i.x + 42, i.y + 42);
					t.addColorStop(0, c + "00"), t.addColorStop(.34, c), t.addColorStop(.58, c + "00"), S(t, .12), e.restore();
				}
				e.beginPath();
				for (let [t, n] of f) e.lineTo(i.x + t * .955, i.y + n * .955);
				e.closePath(), C(c, .56, .85);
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
			e.globalAlpha = _(.1, .27), e.fillStyle = y(n, i, a + "00", a, a + "00"), e.fillRect(t, n, o, i - n);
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
			let o = g() * r, s = g() * i, l = _(12, 98);
			n % 3 == 0 && T(o, s, l * Math.tan(.31), -l, y(s - l, s, t + "00", t), .42, _(.6, 2.1));
			let u = n % 11 == 0 ? _(11, 19) : _(1.5, 8);
			if (w(o + u * .08, s + u * .16, u * .9, u * 1.19, a, .28, .31), w(o, s, u * .82, u * 1.15, y(s - u, s + u, a, a + "24", t), .72, .31), w(o - u * .25, s - u * .67, u * .32, u * .19, v("#ffffff", "#e6e6e6"), .8, -.4), u > 6) {
				if (e.canvas.width >= 400) {
					e.save(), e.beginPath(), e.ellipse(o, s, u * .8, u * 1.12, .31, 0, d), e.clip();
					let r = n % 2 ? v("#ff958e", "#ff9ab2") : v("#77d6fc", "#7ad8ff");
					x(o - u * .38, s + u * .33, u * .88, r, .64), e.beginPath(), e.moveTo(o - u, s + u * .19), e.quadraticCurveTo(o, s - u * .36, o + u, s + u * .04), C(a, .46, u * .14), C(t, .38, .75), e.restore();
				}
				e.beginPath(), e.ellipse(o, s, u * .69, u, .31, .18, 1.64), C(t, .69, 1.2), e.beginPath(), e.ellipse(o, s, u * .75, u * 1.07, .31, c, c * 1.47), C(t, .57, 1.1), w(o + u * .29, s - u * .56, u * .09, u * .09, t, .85);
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
		let a = [];
		for (let n = 0; n < 21 * p; n++) {
			let r = (n + g()) * i / Math.ceil(21 * p), c = 508 + s(r * .013 + s(n * 3.7) * .93) * 257 + _(-223, 223), l = _(39, 92) * (.76 + r * .54 / i), u = n % 4 == 2;
			if (u) for (let n = 1; n <= 3; n++) {
				let i = l * (1.3 + n * .43);
				e.beginPath(), e.ellipse(c, r, i, i * .37, -.045, -.32 * n, 2.22 + n * .39), C(t, .64 - n * .12, 2);
			}
			w(c + 4, r + 8, l, l * .48, v("#25565e", "#0c3c44"), .29);
			let f = _(0, d), m = _(-.23, .21);
			e.save(), e.translate(c, r), e.rotate(m), e.scale(1, .46), e.beginPath(), e.moveTo(0, 0), e.arc(0, 0, l, f + .34, f + d), e.closePath(), S(y(-l, l, v("#cce587", "#b0ce82"), v("#72ae77", "#42815e"), v("#308576", "#176b5d")), .93), C(v("#e1f7aa", "#c8dd90"), .75, 1.4);
			for (let n = f + .55; n < f + d; n += .41) {
				if (T(0, 0, o(n) * l * .94, s(n) * l * .94, t, .42, 1.5), e.canvas.width >= 400 && l > 45) {
					e.beginPath();
					for (let t of [
						.41,
						.61,
						.76
					]) e.moveTo(o(n) * l * t, s(n) * l * t), e.lineTo(o(n - .15) * l * (t + .15), s(n - .15) * l * (t + .15));
					C(t, .33, 1.1);
				}
				let r = _(.38, .75) * l;
				if (g() < .23) {
					let e = o(n) * r, i = s(n) * r;
					w(e + .7, i + 2, 2.9, 5.8, v("#174d51", "#0c2535"), .56), w(e, i, 2.5, 5, t, .72), w(e - 1, i - 2, 1.1, 2, t, 1);
				}
			}
			e.restore(), u && a.push([
				c,
				r,
				l
			]);
		}
		for (let [n, r, i] of a) {
			let a = v("#ed7ca6", "#d76e9d"), o = v("#fffdf3", "#ffebeb");
			for (let t = 0; t < 15; t++) {
				let s = t < 9 ? (t - 4) * .39 : (t - 11.5) * .47, c = i * _(.83, 1.05) * (t < 9 ? 1 : .63);
				if (e.save(), e.translate(n, r), e.rotate(s), e.beginPath(), e.moveTo(0, 0), e.quadraticCurveTo(-c * .38, -c * .5, 0, -c), e.quadraticCurveTo(c * .42, -c * .31, 0, 0), S(y(-c, 0, o, t % 2 ? o : v("#ffcbdd", "#e8adbd"), a), .96), C(o, .88, 1.2), e.canvas.width >= 400) {
					e.beginPath();
					for (let t = -2; t <= 2; t++) e.moveTo(0, 0), e.quadraticCurveTo(c * t * .145, -c * .47, 0, -c);
					C(y(-c, 0, a, o, a), .42, .86);
				}
				e.restore();
			}
			w(n, r, i * .15, i * .065, v("#ffd87e", "#e6bf65"), .9);
			for (let e = 0; e < 11; e++) {
				let e = _(-.18, .18) * i, a = _(-.18, -.04) * i;
				T(n, r, e, a, t, .91, 2), w(n + e, r + a, 2.1, 2.7, v("#f8b641", "#ffcf79"), 1);
			}
		}
	} else if (t === 13) {
		b(v("#b6b6eb", "#121530"), v("#f8c5d4", "#452449"), v("#9dc7f1", "#0e2843"));
		let t = v("#fff1d2", "#ffdfa0"), a = v("#505c92", "#0d162d");
		E(m), D(653, m * .48, l(115, m * .42), v("#ff81aa", "#e66891"));
		for (let e = 0; e < 12; e++) T(515, _(m * .37, m * .85), _(172, 320), 0, v("#c676ac", "#722753"), .32, _(1, 5));
		O(m, 650, v("#98b7e5", "#111732"), v("#ffd4f6", "#e6badd"));
		for (let n = 0; n < 3; n++) for (let c = -10; c < r;) {
			let u = _(18, 61), d = (.14 + .54 * Math.abs(c / r - .65) + .25 * g()) * l(490, m) * (.99 - n * .18), f = m - d, p = g() < .5 ? v("#4cf3ff", "#32dae6") : v("#ff74a7", "#e65a8d");
			if (d > 85 && g() < .48) {
				let e = f - _(11, 37), n = c + u / 2;
				T(n, f, 0, e - f, a, .8, 2), T(n, f, 0, -9, a, .8, u * .48), x(n, e, 11, p, .7), w(n, e, 1.8, 1.8, t, .95);
			}
			e.globalAlpha = .9, e.fillStyle = y(f, m, v("#878bc2", "#0e132a"), v("#b9c8ea", "#2f3357")), e.fillRect(c, f, u, d), T(c, f, u, 0, p, .83, 2.2), g() < .4 && T(c + 3, f, 0, d, p, .85, 1.6);
			for (let e = c + 6; e < c + u - 4; e += 8) for (let t = f + 9; t < m - 5; t += 10) g() < .42 && T(e, t, 3, 0, g() < .5 ? p : v("#ffebb5", "#e6d29c"), .72, 2);
			if (n === 2) {
				let t = _(m + 60, i);
				e.beginPath();
				for (let n = 0; n < 36; n++) {
					let r = n / 36, i = c + u * (.5 + .22 * s(n * 49 + c)), a = m + (t - m) * r, l = u * (.24 + .21 * o(n * 7.5 + c));
					e.moveTo(i - l, a), e.lineTo(i + l, a);
				}
				C(y(m, t, p, p + "00"), .38, 2.5);
				for (let e = 0; e < 32; e++) T(c + g() * u, _(m, t), _(3, 18), 0, p, .47, 1.4);
			}
			c += u + _(1, 6);
		}
		let u = m + 13;
		for (let e of [
			175,
			551,
			927
		]) T(e, u + 14, 0, -122, a, 1, 9), T(e + 4, u, 0, -109, t, .84, 2), x(e, u - 108, 20, t, .56);
		let d = (e) => u - 11 - 87 * o((e - 175) * c / 376) ** 2;
		e.beginPath();
		for (let t = 0; t <= r; t += 2) e.lineTo(t, d(t));
		C(t, .8, 2.4);
		for (let e = -13; e < r; e += 8) {
			let n = d(e);
			T(e, n, 0, u - n, a, .88, 1.6), w(e, n, 1.8, 1.8, t, .98);
		}
		T(0, u, r, 0, a, 1, 8), T(0, u - 4, r, 0, t, .93, 2);
		for (let e of [
			175,
			551,
			927
		]) {
			T(e - 12, u + 15, 24, 0, a, 1, 5);
			for (let n = 0; n < 14; n++) T(e - 12 + 7 * s(n * 21), u + 19 + n * 4, 19, 0, t, .58 - n * .04, 1.7);
		}
		if (e.canvas.width >= 400) for (let e = 3; e < r; e += 18) T(e, u - 4, 0, -4, a, 1, 1.2), w(e, u - 8, 1.4, 1.4, t, .92);
		for (let e = 0; e < 480 * p; e++) {
			let n = g();
			T(650 + (g() + g() - 1) * (95 + 334 * n), u + 12 + n * (i - u), _(1, 9) + 19 * n, 0, e % 3 ? v("#ff7ca8", "#f565a0") : t, _(.12, .61) * (1 - .77 * n), _(1, 3));
		}
		for (let [r, o, s] of [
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
			let c = u + o * (i - u);
			if (T(r, c, 0, -s * 1.75, a, .92, 2), e.beginPath(), e.moveTo(r + 3, c - s * 1.68), e.quadraticCurveTo(r + s * .5, c - s, r + s * .78, c - s * .16), e.lineTo(r + 3, c - s * .26), S(y(c - s * 1.68, c, t, v("#b65a89", "#ce74a8")), .96), C(n ? t : a, .68, 1.6), e.canvas.width >= 400) {
				e.save(), e.clip();
				for (let n = 1; n < 6; n++) e.beginPath(), e.moveTo(r, c - s * (.22 + n * .24)), e.quadraticCurveTo(r + .33 * s, c - s * (.13 + n * .24), r + s, c - s * (.22 + n * .24)), C(t, .65, 1.2);
				e.restore();
			}
			e.beginPath(), e.moveTo(r - 2, c - s * 1.43), e.lineTo(r - s * .65, c - s * .15), e.lineTo(r - 2, c - s * .23), e.closePath(), S(y(c - s, c, t, v("#8a97dc", "#7492cc")), .86), C(a, .67, 1.1), e.beginPath(), e.moveTo(r - s, c - s * .09), e.lineTo(r + s, c - s * .09), e.lineTo(r + s * .72, c + s * .11), e.lineTo(r - s * .81, c + s * .11), S(a, .98), T(r - s, c - s * .09, 2 * s, 0, t, .79, 1.5), x(r - s * .44, c, s * .59, t, .36), T(r - s * .68, c, s * .41, 0, t, .98, 3);
			for (let e = 0; e < 15; e++) T(r + _(-s, s * .6), c + _(.16, 1.2) * s, s * .44, 0, t, .37, 1.4);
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
			let l = (n % 2 ? .65 : 0) * r + g() * .38 * r, u = _(-.17, .17), f = _(7, 13) + n * 1.8, p = v("#579978", "#091f20"), m = l < 560 ? 1 : -1, h = (e, t, n, r) => T(l + m * e * f - f * u, -f, (i + 2 * f) * u, i + 2 * f, n, r, t * f), y = e.createLinearGradient(l - m * f / 2, 0, l + m * f / 2, -m * f * u);
			if (y.addColorStop(0, v("#236357", "#031720")), y.addColorStop(.63, p), y.addColorStop(1, a), h(0, 1, y, .33 + n * .045), h(.42, .066, t, .39), e.canvas.width >= 400 && f > 15) for (let e = -3; e <= 3; e++) h(e * .117, .024, e % 2 ? a : t, .17);
			for (let n = _(10, 180); n < i; n += _(156, 298)) {
				let r = l + u * n, i = g() < .5 ? -1 : 1;
				e.save(), e.translate(r, n), e.rotate(-Math.atan(u)), w(0, 0, f * .61, 4.4, p, .93), e.beginPath(), e.ellipse(0, -.8, f * .59, 3.4, 0, c, d), C(v("#eaf1b2", "#d1d798"), .74, 1.9), w(m * f * .37, -2, f * .11, 2, t, .72), e.restore();
				let h = _(118, 221), y = _(49, 133);
				e.beginPath(), e.moveTo(r, n), e.quadraticCurveTo(r + i * h * .5, n - y, r + i * h, n - y), C(p, .64, 2.6);
				for (let c = 0; c < 9; c++) {
					let l = .28 + c * .09, u = (c % 2 ? 1 : -1) * _(.27, 1.23) - (1 - l) * .43, d = _(41, 108), f = r + i * h * l, m = n - y * (2 * l - l * l), g = i * o(u) * d, v = s(u) * d, b = _(5, 18);
					e.beginPath(), e.moveTo(f, m), e.quadraticCurveTo(f + g * .5 + i * v * .16, m + v * .5 - b - i * g * .16, f + g, m + v), e.quadraticCurveTo(f + g * .5 - i * v * .16, m + v * .5 - b + i * g * .16, f, m), S(c % 3 ? p : a, _(.54, .94)), e.beginPath(), e.moveTo(f, m), e.quadraticCurveTo(f + g * .5, m + v * .5 - b, f + g, m + v), C(t, .38, .93);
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
		for (let r = 0; r < 38; r++) {
			let r = g() * d, i = Math.sqrt(g()) * n * .76, c = _(1, 15) * f, l = 700 + o(r) * i, u = t + s(r) * i;
			w(l, u, c, c * .88, v("#c89c83", "#926e77"), .14), c > 5 && (e.beginPath(), e.ellipse(l, u, c, c * .88, 0, .23, 2.27), C(a, .43, 1.1));
		}
		for (let r of [
			1.11,
			1.28,
			1.58
		]) e.beginPath(), e.arc(700, t, n * r, 0, d), C(a, .23, 1.2);
		for (let e = 0; e < 12; e++) w(_(318, 935), t + _(.28, 1.44) * n, _(33, 182), _(1, 6), a, _(.07, .24), -.048);
		let p = u(2, Math.ceil(i / 225));
		for (let f = 0; f < p; f++) {
			let m = u(t + n * 1.6, 1.41 * i / p) + f * .91 * i / p, h = f * 2.33, b = v("#fff9ee", "#9b8fb5"), w = v("#a5bce7", "#243357"), T = (e) => m + s(e * .006 + h) * 68 + o(e * .019 + h) * 31;
			for (let e = 0; e < 12; e++) {
				let t = (e + g()) * r / 12;
				x(t, T(t), _(72, 126), b, .37);
			}
			e.beginPath(), e.moveTo(-130, m);
			for (let t = -130; t < 1100;) {
				let n = t + _(29, 166), r = l(T(t), T(n)) - _(6, 49);
				e.bezierCurveTo(t + 4, r, n - 14, r, n, T(n)), t = n;
			}
			let E = e.createLinearGradient(0, 0, r, 0);
			E.addColorStop(0, b + "22"), E.addColorStop(.7, a), E.addColorStop(1, b + "42"), C(E, .24 / (1 + f * .48), 10.5), C(E, .96 / (1 + f * .48), 2.1), e.lineTo(1200, m + 270), e.lineTo(-130, m + 270), S(y(m - 125, m + 260, b, w, w + "00"), .88);
			for (let t = 0; t < 13; t++) {
				let n = (t + g()) * r / 13, i = _(18, 69), a = T(n) + i, o = e.createRadialGradient(n, a, i * .39, n, a, i);
				o.addColorStop(0, w + "00"), o.addColorStop(.88, b), o.addColorStop(1, b + "00"), e.beginPath(), e.arc(n, a, i, c, d), S(o, _(.08, .26));
			}
			for (let e = 0; e < 24; e++) {
				let t = (e + g()) * r / 24;
				x(t, T(t) + _(28, 96), _(54, 117), e % 3 ? w : b, .46);
			}
		}
	}
}
function l_(e, t, n, r = 2.5) {
	let i = Math.min(3, Math.max(r, t * 1.25)), a = n ? 2560 : Math.min(3840, Math.max(3072, e * t));
	return Math.max(1, Math.round(Math.min(e * i, a)));
}
function u_(e, t) {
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
		let l = o(), u = Math.min(2, Math.sqrt(6e6) / l), d = "deviceMemory" in navigator && Number(navigator.deviceMemory) <= 4, f = s ? Math.round(l * u) : l_(l, window.devicePixelRatio || 1, d);
		t.height !== f && (t.height = f), t.width = f;
		let p = t.getContext("2d");
		if (!p) return u;
		if (s) return p.fillStyle = s, p.fillRect(0, 0, f, f), u;
		let m = Number.isInteger(e) && e >= 0 && e < Zg ? e : 0, h = Math.min(f, Math.max(Math.ceil(n * 1.18 * f / l), Math.ceil(f / 2.5)));
		if (h === f) s_(t, m, r, a);
		else {
			let e = document.createElement("canvas");
			e.width = h, e.height = f, s_(e, m, r, a);
			let t = Math.floor((f - h) / 2), n = t + h;
			p.drawImage(e, 0, 0, 1, f, 0, 0, t, f), p.drawImage(e, h - 1, 0, 1, f, n, 0, f - n, f), p.drawImage(e, t, 0), e.width = 0;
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
var d_ = (e) => e.reduce((e, t, n) => {
	let r = t / 255;
	return e + [
		.2126,
		.7152,
		.0722
	][n] * (r <= .04045 ? r / 12.92 : ((r + .055) / 1.055) ** 2.4);
}, 0);
function f_(e, t) {
	if (!/^#[0-9a-f]{6}$/i.test(e)) return e;
	let n = [
		1,
		3,
		5
	].map((t) => parseInt(e.slice(t, t + 2), 16)), r = d_(t ? [
		35,
		46,
		57
	] : [
		239,
		241,
		243
	]);
	for (let e = 0; e <= 100; e++) {
		let i = n.map((n) => Math.round(n + ((t ? 255 : 0) - n) * e / 100)), a = d_(i);
		if ((Math.max(a, r) + .05) / (Math.min(a, r) + .05) >= 4.5) return "#" + i.map((e) => e.toString(16).padStart(2, "0")).join("");
	}
	return t ? "#ffffff" : "#000000";
}
// src/ArtMenu.vue?vue&type=script&setup=true&lang.ts
var p_ = [
	"title",
	"aria-label",
	"aria-expanded"
], m_ = ["aria-label"], h_ = { class: "art-head" }, g_ = { class: "art-title" }, __ = ["title"], v_ = ["aria-label"], y_ = ["aria-label"], b_ = [
	"title",
	"aria-label",
	"aria-pressed",
	"tabindex"
], x_ = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, S_ = { class: "art-swatches" }, C_ = [
	"data-color-id",
	"aria-label",
	"title",
	"aria-pressed",
	"tabindex",
	"onFocus",
	"onClick"
], w_ = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, T_ = { class: "art-head art-background-head" }, E_ = ["title"], D_ = { key: 0 }, O_ = ["aria-label"], k_ = [
	"data-art-id",
	"aria-pressed",
	"tabindex",
	"onFocus",
	"onClick"
], A_ = { class: "art-preview" }, j_ = ["data-art-id"], M_ = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, N_ = /* @__PURE__ */ wr({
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
				"蓝莓 湖蓝 松绿 青碧 琥珀 珊瑚 玫红 葡萄 靛紫 石墨 鎏金 青柠"
			],
			en: [
				"Theme color",
				"Background",
				"Reset",
				"Close",
				"OLED uses a pure black background",
				"Blue Cyan Pine Teal Amber Coral Rose Grape Indigo Graphite Gold Lime"
			],
			ja: [
				"テーマカラー",
				"背景",
				"初期設定",
				"閉じる",
				"OLED では黒い背景を使用します",
				"青 水色 松 緑 琥珀 珊瑚 薔薇 葡萄 藍 黒鉛 黄金 ライム"
			],
			es: [
				"Color del tema",
				"Fondo",
				"Restablecer",
				"Cerrar",
				"OLED usa un fondo negro puro",
				"Azul Cian Pino Turquesa Ámbar Coral Rosa Uva Índigo Grafito Oro Lima"
			],
			pt: [
				"Cor do tema",
				"Fundo",
				"Restaurar",
				"Fechar",
				"OLED usa fundo preto puro",
				"Azul Ciano Pinho Turquesa Âmbar Coral Rosa Uva Índigo Grafite Ouro Lima"
			],
			fr: [
				"Couleur du thème",
				"Fond",
				"Réinitialiser",
				"Fermer",
				"Le fond OLED est noir pur",
				"Bleu Cyan Sapin Turquoise Ambre Corail Rose Raisin Indigo Graphite Or Citron"
			],
			ru: [
				"Цвет темы",
				"Фон",
				"Сбросить",
				"Закрыть",
				"OLED использует чёрный фон",
				"Синий Голубой Хвойный Бирюзовый Янтарь Коралл Роза Виноград Индиго Графит Золото Лайм"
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
		}, o = /* @__PURE__ */ U(!!i("art-remember", 2, 0));
		function s() {
			let e = Number(n.dataset.artwork);
			if (Number.isInteger(e) && e >= 0 && e < Xg.length) return e;
			if (o.value) return i("journal-art", Xg.length, 0);
			let t = -1;
			try {
				t = Number(sessionStorage.getItem("art-last") ?? -1);
			} catch {}
			return t_(t);
		}
		let c = /* @__PURE__ */ U(s()), l = e_(c.value);
		Gn(c, (e) => {
			try {
				sessionStorage.setItem("art-last", String(e));
			} catch {}
			o.value && a("journal-art", e);
		}, {
			immediate: !0,
			flush: "sync"
		});
		function u(e) {
			o.value = e, e && a("journal-art", c.value), a("art-remember", Number(e));
		}
		let d = /* @__PURE__ */ U(i("art-accent", r_.length, -1)), f = /* @__PURE__ */ U(n.lang), p = {
			ja: "潮の絹|磁器の花|霧の山|星環|オーロラ|夕日の湾|星の軌跡|花の草原|砂丘|青磁|雨の窓|流氷|睡蓮|ネオン港|竹林|月と雲海|雪峰と松林|深海のクラゲ|青海波|熱気球|紙の谷|錦鯉|日食|薔薇窓|岬の灯台|天灯|ガラスの泡|扇子|白い砂浜|タンポポ|等高線|水晶|天文台|夕暮れの塔|土星|藤の花|黄金の街|オウムガイ|蛍の森|雪の村".split("|"),
			es: "Seda marina|Porcelana|Niebla|Órbitas|Aurora|Ocaso|Estelas|Pradera|Dunas|Celadón|Lluvia|Témpanos|Nenúfares|Neón|Bambú|Mar de nubes|Pinos alpinos|Medusas|Seigaiha|Globos|Valle de papel|Estanque koi|Eclipse solar|Rosetón|Faro|Farolillos|Burbujas|Abanicos|Arena blanca|Dientes de león|Curvas de nivel|Prisma|Observatorio|Pagoda|Saturno|Glicinas|Ciudad dorada|Nautilo|Luciérnagas|Aldea nevada".split("|"),
			pt: "Seda das marés|Porcelana|Neblina|Órbitas|Aurora|Pôr do sol|Rastros|Prado|Dunas|Celadon|Chuva|Gelo|Nenúfares|Néon|Bambu|Mar de nuvens|Pinhal alpino|Medusas|Seigaiha|Balões|Vale de papel|Lago de carpas|Eclipse solar|Rosácea|Farol|Lanternas|Bolhas|Leques|Areia branca|Dentes-de-leão|Curvas de nível|Prisma|Observatório|Pagode|Saturno|Glicínias|Cidade dourada|Náutilo|Pirilampos|Vila nevada".split("|"),
			fr: "Soie marine|Porcelaine|Brume|Orbites|Aurore|Crépuscule|Étoiles|Prairie|Dunes|Céladon|Pluie|Banquise|Nénuphars|Néons|Bambou|Mer de nuages|Pins alpins|Méduses|Seigaiha|Montgolfières|Vallée de papier|Bassin de carpes|Éclipse solaire|Rosace|Phare|Lanternes|Bulles|Éventails|Sable blanc|Pissenlits|Courbes de niveau|Prisme|Observatoire|Pagode|Saturne|Glycine|Cité dorée|Nautile|Lucioles|Village enneigé".split("|"),
			ru: "Шёлк|Фарфор|Туман|Орбиты|Сияние|Закат|Звёзды|Луг|Дюны|Селадон|Дождь|Льдины|Кувшинки|Неон|Бамбук|Облака|Горные сосны|Медузы|Сэйгайха|Аэростаты|Бумажная долина|Карпы кои|Затмение|Витраж|Маяк|Фонарики|Пузыри|Веера|Белый песок|Одуванчики|Изолинии|Кристалл|Обсерватория|Пагода|Сатурн|Глициния|Золотой город|Наутилус|Светлячки|Снежная деревня".split("|")
		}, m = Z(() => r[f.value.split("-")[0]] || r.en), h = matchMedia("(prefers-color-scheme: dark)"), g = /* @__PURE__ */ U(!1), _ = /* @__PURE__ */ U(!1), v = /* @__PURE__ */ U(!1), y = /* @__PURE__ */ U(!1), b = /* @__PURE__ */ U(), x = /* @__PURE__ */ U(), S = /* @__PURE__ */ U(d.value), C = /* @__PURE__ */ U(c.value), w = Z(() => p[f.value.split("-")[0]] ?? Xg.map((e) => e[+!f.value.startsWith("zh")]));
		function T(e) {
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
		function E() {
			let e = b.value?.querySelector(".art-gallery button[aria-pressed=true]");
			e?.focus({ preventScroll: !0 }), e?.scrollIntoView({
				block: "nearest",
				behavior: Gg.matches ? "instant" : "smooth"
			});
		}
		let D = /* @__PURE__ */ U(!!i("art-follow", 2, 0)), O = {
			zh: "记住背景",
			en: "Remember background",
			ja: "背景を記憶",
			es: "Recordar fondo",
			pt: "Lembrar fundo",
			fr: "Mémoriser le fond",
			ru: "Запомнить фон"
		}, k = Z(() => {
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
			return e[f.value.split("-")[0]] || e.en;
		}), A = /* @__PURE__ */ U(""), j = /* @__PURE__ */ U("-1"), M = /* @__PURE__ */ U(""), N = Z(() => m.value[5].split(" ")), P = Z(() => M.value || (d.value < 0 ? k.value[0] : N.value[d.value]));
		try {
			let e = t.customColorKey && localStorage.getItem(t.customColorKey) || "";
			/^#[a-f0-9]{6}$/i.test(e) && (M.value = e);
		} catch {}
		function F() {
			let e = r_[0][Number(g.value)];
			if (!CSS.supports("color", "AccentColor")) return e;
			let t = document.createElement("span");
			t.style.cssText = "position:fixed;visibility:hidden;color:AccentColor!important", n.append(t);
			let r = getComputedStyle(t).color;
			t.remove();
			let i = r.match(/^rgb\((\d+), (\d+), (\d+)\)$/);
			return i ? f_("#" + i.slice(1).map((e) => Number(e).toString(16).padStart(2, "0")).join(""), g.value) : e;
		}
		function I() {
			f.value = n.lang;
			let e = getComputedStyle(n).colorScheme.replace(/\bonly\b/g, "").trim();
			g.value = e === "dark" || e !== "light" && h.matches, _.value = (n.dataset.mode || n.dataset.theme) === "oled", v.value = !!n.dataset.background, A.value = F();
			let t = M.value || (d.value < 0 ? A.value : r_[d.value][Number(g.value)]);
			n.style.setProperty("--art-accent", f_(t, g.value)), j.value = D.value ? M.value || (d.value < 0 ? t : String(d.value)) : "-1", n.dataset.artColor !== j.value && (n.dataset.artColor = j.value), window.dispatchEvent(new Event("palette-updated"));
		}
		function L(e) {
			D.value = e, a("art-follow", Number(e)), I();
		}
		function R() {
			S.value = -1, u(!1), a("journal-art", 0), D.value = !1, a("art-follow", 0), ee(-1), te(0);
		}
		function ee(e) {
			M.value = "", d.value = e, a("art-accent", e), I(), window.dispatchEvent(new Event("art-color"));
		}
		function te(e) {
			if (C.value = e, c.value !== e || n.dataset.artwork !== String(e)) c.value = e, n.dataset.artwork = String(e);
			else if (!n.dataset.background) return;
			window.dispatchEvent(new Event("art-background"));
		}
		function re(e) {
			let t = e.detail;
			(!t || typeof t == "string" && /^#[a-f0-9]{6}$/i.test(t)) && (M.value = t || "", d.value = -1, a("art-accent", -1), I());
		}
		window.addEventListener("custom-accent", re), Gn([
			y,
			_,
			g,
			j
		], (e, t, n) => {
			if (!y.value || _.value || !b.value) return;
			let r = String(g.value) + ":" + j.value, i = new IntersectionObserver((e) => {
				for (let { target: t, isIntersecting: n } of e) n && t instanceof HTMLCanvasElement && (i.unobserve(t), t.dataset.variant !== r && (s_(t, Number(t.dataset.artId), g.value, j.value), t.dataset.variant = r));
			}, {
				root: b.value.querySelector(".art-content"),
				rootMargin: "120px 0px"
			});
			b.value.querySelectorAll(".art-gallery canvas").forEach((e) => i.observe(e)), n(() => {
				i.disconnect(), i.takeRecords();
			});
		}, { flush: "post" });
		function ie() {
			if (!y.value || !b.value || !x.value) return;
			let e = x.value.getBoundingClientRect(), t = b.value;
			t.style.zoom = String(1 / (document.body.currentCSSZoom || 1));
			let n = t.currentCSSZoom || 1;
			t.style.left = Math.max(4, Math.min((innerWidth - 4) / n, e.right / n + 24) - t.offsetWidth) + "px", t.style.top = Math.max(8, Math.min((innerHeight - 8) / n - t.offsetHeight, e.bottom / n + 10)) + "px";
		}
		let ae = [{
			opacity: 0,
			transform: "translateY(-8px) scale(.95)"
		}, {
			opacity: 1,
			transform: "none"
		}], oe, se = !1;
		async function ce() {
			let e = b.value;
			if (e?.open && !se) {
				if (se = !0, e.classList.add("art-closing"), !Gg.matches) {
					let { opacity: t, transform: n } = getComputedStyle(e);
					oe?.cancel(), await qg(e, [{
						opacity: t,
						transform: n
					}, ae[0]], {
						duration: 145,
						easing: "ease-in"
					})?.finished.catch(() => {});
				}
				e.close(), e.classList.remove("art-closing"), se = !1;
			}
		}
		function le(e) {
			let t = b.value;
			if (!t?.open || Gg.matches) return;
			let n = t.querySelector(e)?.getBoundingClientRect();
			n && wn(() => {
				let r = t.querySelector(e);
				if (!r || !t.open || se || Gg.matches) return;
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
		Gn(d, () => le(".art-colors .art-marker")), Gn(c, () => le(".art-gallery .art-marker"));
		function ue() {
			b.value?.open || (oe = void 0, y.value = !1);
		}
		async function de() {
			if (y.value || se) return;
			S.value = d.value, C.value = c.value, y.value = !0, await wn();
			let e = b.value;
			e?.isConnected && (e.showModal(), I(), ie(), oe = qg(e, ae, {
				duration: 230,
				easing: "cubic-bezier(.2,.8,.25,1)"
			}));
		}
		function fe({ scrollTop: e }) {
			b.value?.querySelector(".art-options")?.classList.toggle("art-scrolled", e > 0);
		}
		function pe(e) {
			if (!b.value || e.target !== b.value) return;
			let t = b.value.getBoundingClientRect();
			(e.clientX < t.left || e.clientX > t.right || e.clientY < t.top || e.clientY > t.bottom) && ce();
		}
		n.dataset.artwork = String(c.value), I();
		let me = new MutationObserver(I);
		return me.observe(n, {
			attributes: !0,
			attributeFilter: [
				"data-mode",
				"data-theme",
				"data-background",
				"lang",
				"data-darkreader-scheme"
			]
		}), h.addEventListener("change", I), window.addEventListener("focus", I), document.addEventListener("visibilitychange", I), window.addEventListener("resize", ie), Hr(() => {
			oe?.cancel(), b.value?.close(), window.removeEventListener("custom-accent", re), window.removeEventListener("focus", I), document.removeEventListener("visibilitychange", I), me.disconnect(), h.removeEventListener("change", I), window.removeEventListener("resize", ie);
		}), (e, t) => (q(), J(K, null, [Y("button", {
			ref_key: "trigger",
			ref: x,
			type: "button",
			class: "art-trigger",
			title: m.value[0],
			"aria-label": m.value[0],
			"aria-haspopup": "dialog",
			"aria-expanded": y.value,
			onClick: de
		}, [...t[5] ||= [La("<svg width=\"21\" height=\"21\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.7\" aria-hidden=\"true\"><path d=\"M12 2a10 10 0 1 0 0 20c2 0 2.8-1.4 1.8-3.2-1.2-2.2.3-3.8 2.3-3.8H18c2.7 0 4-1.7 4-4 0-5-5-9-10-9Z\"></path><g stroke=\"none\"><circle cx=\"7\" cy=\"10\" r=\"1.6\" fill=\"#22b99e\"></circle><circle cx=\"11\" cy=\"6.8\" r=\"1.6\" fill=\"#629eff\"></circle><circle cx=\"16\" cy=\"8\" r=\"1.6\" fill=\"#ff7595\"></circle><circle cx=\"7.7\" cy=\"15\" r=\"1.6\" fill=\"#f7af38\"></circle></g></svg>", 1)]], 8, p_), (q(), Oa(or, { to: "body" }, [Y("dialog", {
			class: z(["art-popup", { "art-dim": g.value }]),
			ref_key: "popup",
			ref: b,
			translate: "no",
			"aria-label": m.value[0],
			onClick: pe,
			onCancel: As(ce, ["prevent"]),
			onClose: ue
		}, [y.value ? (q(), Oa(W(ig), {
			key: 0,
			always: "",
			class: "art-scroll",
			"wrap-class": "art-content",
			"view-class": "art-options",
			tabindex: -1,
			"max-height": "calc(100dvh - 18px)",
			onScroll: fe
		}, {
			default: Rn(() => [
				Y("div", h_, [
					Y("div", g_, [Y("strong", null, ve(m.value[0]), 1), Y("small", { title: P.value }, ve(P.value), 9, __)]),
					Y("button", {
						type: "button",
						class: "art-reset",
						onClick: R
					}, ve(m.value[2]), 1),
					Y("button", {
						type: "button",
						class: "art-close",
						autofocus: "",
						"aria-label": m.value[3],
						onClick: t[0] ||= (e) => ce()
					}, "×", 8, v_)
				]),
				Y("div", {
					class: "art-colors",
					role: "toolbar",
					"aria-label": m.value[0],
					onKeydown: T
				}, [Y("button", {
					type: "button",
					class: "art-system",
					title: k.value[0],
					"aria-label": k.value[0],
					"aria-pressed": !M.value && d.value < 0,
					tabindex: S.value === -1 ? 0 : -1,
					onFocus: t[1] ||= (e) => S.value = -1,
					onClick: t[2] ||= (e) => ee(-1)
				}, [Y("i", { style: ne({ "--swatch": A.value }) }, [t[6] ||= Ia("AUTO", -1), !M.value && d.value < 0 ? (q(), J("b", x_)) : Ra("v-if", !0)], 4)], 40, b_), Y("div", S_, [(q(!0), J(K, null, $r(W(n_), (e) => (q(), J("button", {
					"data-color-id": e,
					key: e,
					type: "button",
					style: ne({ "--swatch": W(r_)[e][Number(g.value)] }),
					"aria-label": N.value[e],
					title: N.value[e],
					"aria-pressed": !M.value && d.value === e,
					tabindex: S.value === e ? 0 : -1,
					onFocus: (t) => S.value = e,
					onClick: (t) => ee(e)
				}, [Y("i", null, [!M.value && d.value === e ? (q(), J("b", w_)) : Ra("v-if", !0)])], 44, C_))), 128))])], 40, y_),
				Y("div", T_, [
					Y("strong", null, ve(m.value[1]), 1),
					!_.value && !v.value ? (q(), J("button", {
						key: 0,
						type: "button",
						class: "art-current",
						onClick: E,
						title: w.value[c.value]
					}, [Y("span", null, ve(w.value[c.value]), 1), Y("small", null, ve(W(l).indexOf(c.value) + 1) + "/" + ve(W(Xg).length), 1)], 8, E_)) : Ra("v-if", !0),
					X(W(Rg), {
						class: "art-remember",
						"model-value": o.value,
						onChange: t[3] ||= (e) => u(!!e)
					}, {
						default: Rn(() => [Ia(ve(O[f.value.split("-")[0]] || O.en), 1)]),
						_: 1
					}, 8, ["model-value"]),
					X(W(Rg), {
						class: "art-follow",
						title: k.value[1],
						"model-value": D.value,
						"aria-label": k.value[1],
						onChange: t[4] ||= (e) => L(!!e)
					}, {
						default: Rn(() => [Ia(ve(k.value[2]), 1)]),
						_: 1
					}, 8, [
						"title",
						"model-value",
						"aria-label"
					])
				]),
				_.value ? (q(), J("p", D_, ve(m.value[4]), 1)) : (q(), J("div", {
					key: 1,
					class: "art-gallery",
					role: "toolbar",
					"aria-label": m.value[1],
					onKeydown: T
				}, [(q(!0), J(K, null, $r(W(l), (e) => (q(), J("button", {
					"data-art-id": e,
					key: e,
					type: "button",
					"aria-pressed": c.value === e && !v.value,
					tabindex: C.value === e ? 0 : -1,
					onFocus: (t) => C.value = e,
					onClick: (t) => te(e)
				}, [Y("span", A_, [Y("canvas", {
					"data-art-id": e,
					width: "320",
					height: "200",
					"aria-hidden": "true"
				}, null, 8, j_), c.value === e && !v.value ? (q(), J("b", M_)) : Ra("v-if", !0)]), Y("span", null, ve(w.value[e]), 1)], 40, k_))), 128))], 40, O_))
			]),
			_: 1
		})) : Ra("v-if", !0)], 42, m_)]))], 64));
	}
}), P_ = {
	label: "label",
	value: "value",
	disabled: "disabled"
}, F_ = im({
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
		default: () => P_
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
}), I_ = {
	[ag]: (e) => g(e) || Zp(e) || Xp(e),
	[og]: (e) => g(e) || Zp(e) || Xp(e)
}, L_ = [
	"id",
	"aria-label",
	"aria-labelledby"
], R_ = [
	"name",
	"disabled",
	"checked",
	"onChange"
], z_ = qp(/* @__PURE__ */ wr({
	name: "ElSegmented",
	__name: "segmented",
	props: F_,
	emits: I_,
	setup(e, { emit: t }) {
		let n = e, i = t, a = Wm("segmented"), o = _g(), s = Cg(), c = wg(), { formItem: l } = bg(), { inputId: u, isLabeledByFormItem: d } = xg(n, { formItemContext: l }), f = /* @__PURE__ */ U(null), p = Nm(), m = /* @__PURE__ */ It({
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
			...P_,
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
		return Pm(f, w), Gn(p, w), Gn(() => n.options, w, {
			deep: !0,
			flush: "post"
		}), Gn(() => n.modelValue, () => {
			w(), n.validateEvent && l?.validate?.("change").catch(r);
		}, { flush: "post" }), (t, n) => e.options.length ? (q(), J("div", {
			key: 0,
			id: W(u),
			ref_key: "segmentedRef",
			ref: f,
			class: z(T.value),
			role: "radiogroup",
			"aria-label": W(d) ? void 0 : e.ariaLabel || "segmented",
			"aria-labelledby": W(d) ? W(l).labelId : void 0
		}, [Y("div", { class: z([W(a).e("group"), W(a).m(e.direction)]) }, [Y("div", {
			style: ne(E.value),
			class: z(D.value)
		}, null, 6), (q(!0), J(K, null, $r(e.options, (e, n) => (q(), J("label", {
			key: n,
			class: z(C(e))
		}, [Y("input", {
			class: z(W(a).e("item-input")),
			type: "radio",
			name: O.value,
			disabled: b(e),
			checked: x(e),
			onChange: (t) => h(t, e)
		}, null, 42, R_), Y("div", { class: z(W(a).e("item-label")) }, [ei(t.$slots, "default", { item: e }, () => [Ia(ve(y(e)), 1)])], 2)], 2))), 128))], 2)], 10, L_)) : Ra("v-if", !0);
	}
})), B_ = ["data-choice", "data-tone"], V_ = ["title"], H_ = {
	"aria-hidden": "true",
	viewBox: "0 0 24 24"
}, U_ = ["d"], W_ = { class: "hh-caption" }, G_ = ["aria-label"], K_ = ["d"], q_ = /* @__PURE__ */ wr({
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
		}))), s = matchMedia("(max-width:760px)"), c = /* @__PURE__ */ U(s.matches), l = /* @__PURE__ */ U(), u = matchMedia("(prefers-color-scheme: dark)"), d = /* @__PURE__ */ U(u.matches), f = Z(() => i.includes(n.modelValue) ? n.modelValue : d.value ? "dark" : "light"), p = Z(() => (i.indexOf(f.value) + 1) % i.length);
		function m(e) {
			n.modelValue === "system" && e.target instanceof Element && e.target.closest("input:checked") && r("update:modelValue", f.value);
		}
		function h() {
			let e = s.matches !== c.value && l.value?.contains(document.activeElement);
			c.value = s.matches, d.value = u.matches, e && wn(() => l.value?.querySelector("button,input:checked")?.focus({ preventScroll: !0 }));
		}
		return zr(() => {
			h(), s.addEventListener("change", h), u.addEventListener("change", h);
		}), Hr(() => {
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
		}, [Y("path", { d: a[i.indexOf(f.value)] }, null, 8, K_)]))], 8, G_)) : (q(), Oa(W(z_), {
			key: 0,
			"model-value": f.value,
			options: o.value,
			"aria-label": e.labels[3],
			onClickCapture: m,
			onChange: n[0] ||= (e) => r("update:modelValue", String(e))
		}, {
			default: Rn(({ item: e }) => [Y("span", {
				class: "hh-symbol",
				title: e.label
			}, [(q(), J("svg", H_, [Y("path", { d: e.icon }, null, 8, U_)])), Y("span", W_, ve(e.label), 1)], 8, V_)]),
			_: 1
		}, 8, [
			"model-value",
			"options",
			"aria-label"
		]))], 8, B_));
	}
}), J_ = {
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
}, Y_ = {
	...J_,
	shadow: !0,
	tilt: !1,
	tiltFactor: 0,
	interaction: "none"
}, X_ = {
	...J_,
	tiltFactor: 1.5,
	tiltEase: 650
}, Z_ = {
	...J_,
	tilt: !1,
	tiltFactor: .6,
	magnify: 1.02
}, Q_ = {
	...Z_,
	magnify: 1,
	refraction: .003,
	bevelDepth: .028,
	bevelWidth: .04,
	tiltFactor: .12,
	interactionStrength: .045,
	interactionRadius: .32
};
function $_(e) {
	return e ? "rgba(0,0,0,0.32)" : "rgba(255,255,255,0.32)";
}
// src/static.ts
function e1(e) {
	return Ps(N_).mount(e);
}
function t1(e) {
	let t = [...e.childNodes], n = Ps(ig, { tabindex: 0 }), r = n.mount(e), i = e.querySelector(".el-scrollbar__view");
	return i.append(...t), r.update(), () => {
		let t = [...i.childNodes];
		n.unmount(), e.replaceChildren(...t);
	};
}
function n1(e, t) {
	let n = /* @__PURE__ */ It({ ...t }), r = Ps(() => po(q_, {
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
export { qg as animateUI, u_ as createArtSurface, J_ as display, s_ as drawArtwork, $_ as glassTint, e1 as mountPalette, t1 as mountScrollbar, n1 as mountThemeChoice, Gg as reducedMotion, X_ as shortcut, Y_ as slim, Z_ as stable, Q_ as viewportProfile };
