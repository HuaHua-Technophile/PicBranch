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
}, O = /-\w/g, k = /* @__PURE__ */ D((e) => e.replace(O, (e) => e.slice(1).toUpperCase())), A = /\B([A-Z])/g, j = /* @__PURE__ */ D((e) => e.replace(A, "-$1").toLowerCase()), ee = /* @__PURE__ */ D((e) => e.charAt(0).toUpperCase() + e.slice(1)), te = /* @__PURE__ */ D((e) => e ? `on${ee(e)}` : ""), ne = (e, t) => !Object.is(e, t), M = (e, ...t) => {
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
}, ae = (e) => {
	let t = g(e) ? Number(e) : NaN;
	return isNaN(t) ? e : t;
}, oe, se = () => oe ||= typeof globalThis < "u" ? globalThis : typeof self < "u" ? self : typeof window < "u" ? window : typeof global < "u" ? global : {};
function ce(e) {
	if (d(e)) {
		let t = {};
		for (let n = 0; n < e.length; n++) {
			let r = e[n], i = g(r) ? fe(r) : ce(r);
			if (i) for (let e in i) t[e] = i[e];
		}
		return t;
	}
	if (g(e) || v(e)) return e;
}
var le = /;(?![^(]*\))/g, ue = /:([^]+)/, de = /"(?:[^"\\]|\\[^])*"|'(?:[^'\\]|\\[^])*'|\\[^]|\/\*[^]*?\*\//g;
function fe(e) {
	let t = {};
	return e.replace(de, (e) => e.startsWith("/*") ? "" : e).split(le).forEach((e) => {
		if (e) {
			let n = e.split(ue);
			n.length > 1 && (t[n[0].trim()] = n[1].trim());
		}
	}), t;
}
function N(e) {
	let t = "";
	if (g(e)) t = e;
	else if (d(e)) for (let n = 0; n < e.length; n++) {
		let r = N(e[n]);
		r && (t += r + " ");
	}
	else if (v(e)) for (let n in e) e[n] && (t += n + " ");
	return t.trim();
}
var pe = "itemscope,allowfullscreen,disablepictureinpicture,disableremoteplayback,formnovalidate,ismap,nomodule,novalidate,playsinline,readonly", me = /* @__PURE__ */ e(pe);
pe + "";
function he(e) {
	return !!e || e === "";
}
function ge(e, t, n) {
	if (e.length !== t.length) return !1;
	let r = !0;
	for (let i = 0; r && i < e.length; i++) r = be(e[i], t[i], n);
	return r;
}
function _e(e, t, n) {
	if (e.size !== t.size) return !1;
	let r = Array.from(t), i = new Uint8Array(r.length);
	for (let t of e) {
		let e = -1;
		for (let a = 0; a < r.length; a++) if (!i[a] && be(t, r[a], n)) {
			e = a;
			break;
		}
		if (e < 0) return !1;
		i[e] = 1;
	}
	return !0;
}
function ve(e, t, n) {
	let r = f(e), i = f(t);
	if (r || i || (r = p(e), i = p(t), r || i)) return r && i ? _e(e, t, n) : !1;
	if (Object.keys(e).length !== Object.keys(t).length) return !1;
	for (let r in e) {
		let i = u(e, r), a = u(t, r);
		if (i && !a || !i && a || !be(e[r], t[r], n)) return !1;
	}
	return Se(e) === Se(t);
}
function ye(e, t, n, r) {
	n ||= [/* @__PURE__ */ new Map(), /* @__PURE__ */ new Map()];
	let [i, a] = n;
	if (i.has(e) || a.has(t)) return i.get(e) === t && a.get(t) === e;
	i.set(e, t), a.set(t, e);
	let o = r(e, t, n);
	return i.delete(e), a.delete(t), o;
}
function be(e, t, n) {
	if (e === t) return !0;
	let r = m(e), i = m(t);
	return r || i ? r && i ? e.getTime() === t.getTime() : !1 : (r = _(e), i = _(t), r || i ? e === t : (r = d(e), i = d(t), r || i ? r && i ? ye(e, t, n, ge) : !1 : (r = v(e), i = v(t), r || i ? !r || !i ? !1 : ye(e, t, n, ve) : String(e) === String(t))));
}
function xe(e, t) {
	return e.findIndex((e) => be(e, t));
}
function Se(e) {
	return Object.getPrototypeOf(e) === null && e[Symbol.toPrimitive] == null && typeof e.toString != "function" && typeof e.valueOf != "function" ? x(e) : String(e);
}
var Ce = (e) => !!(e && e.__v_isRef === !0), we = (e) => g(e) ? e : e == null ? "" : d(e) || v(e) && (e.toString === b || !h(e.toString)) ? Ce(e) ? we(e.value) : JSON.stringify(e, Te, 2) : String(e), Te = (e, t) => Ce(t) ? Te(e, t.value) : f(t) ? { [`Map(${t.size})`]: [...t.entries()].reduce((e, [t, n], r) => (e[Ee(t, r) + " =>"] = n, e), {}) } : p(t) ? { [`Set(${t.size})`]: [...t.values()].map((e) => Ee(e)) } : _(t) ? Ee(t) : v(t) && !d(t) && !C(t) ? String(t) : t, Ee = (e, t = "") => _(e) ? `Symbol(${e.description ?? t})` : e, P, De = class {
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
function Oe() {
	return P;
}
function ke(e, t = !1) {
	P && (P.active ? P.cleanups.push(e) : e());
}
var F, Ae = /* @__PURE__ */ new WeakSet(), je = class {
	constructor(e) {
		this.fn = e, this.deps = void 0, this.depsTail = void 0, this.flags = 5, this.next = void 0, this.cleanup = void 0, this.scheduler = void 0, P && (P.active ? P.effects.push(this) : this.flags &= -2);
	}
	pause() {
		this.flags |= 64;
	}
	resume() {
		this.flags & 64 && (this.flags &= -65, Ae.has(this) && (Ae.delete(this), this.trigger()));
	}
	notify() {
		this.flags & 2 && !(this.flags & 32) || this.flags & 8 || Fe(this);
	}
	run() {
		if (!(this.flags & 1)) return this.fn();
		this.flags |= 2, Je(this), Re(this);
		let e = F, t = We;
		F = this, We = !0;
		try {
			return this.fn();
		} finally {
			ze(this), F = e, We = t, this.flags &= -3;
		}
	}
	stop() {
		if (this.flags & 1) {
			for (let e = this.deps; e; e = e.nextDep) He(e);
			this.deps = this.depsTail = void 0, Je(this), this.onStop && this.onStop(), this.flags &= -2;
		}
	}
	trigger() {
		this.flags & 64 ? Ae.add(this) : this.scheduler ? this.scheduler() : this.runIfDirty();
	}
	runIfDirty() {
		Be(this) && this.run();
	}
	get dirty() {
		return Be(this);
	}
}, Me = 0, Ne, Pe;
function Fe(e, t = !1) {
	e.flags |= 8, t ? (e.next = Pe, Pe = e) : (e.next = Ne, Ne = e);
}
function Ie() {
	Me++;
}
function Le() {
	if (--Me > 0) return;
	if (Pe) {
		let e = Pe;
		for (Pe = void 0; e;) {
			let t = e.next;
			e.next = void 0, e.flags &= -9, e = t;
		}
	}
	let e;
	for (; Ne;) {
		let t = Ne;
		for (Ne = void 0; t;) {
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
function Re(e) {
	for (let t = e.deps; t; t = t.nextDep) t.version = -1, t.prevActiveLink = t.dep.activeLink, t.dep.activeLink = t;
}
function ze(e) {
	let t, n = e.depsTail, r = n;
	for (; r;) {
		let e = r.prevDep;
		r.version === -1 ? (r === n && (n = e), He(r), Ue(r)) : t = r, r.dep.activeLink = r.prevActiveLink, r.prevActiveLink = void 0, r = e;
	}
	e.deps = t, e.depsTail = n;
}
function Be(e) {
	for (let t = e.deps; t; t = t.nextDep) if (t.dep.version !== t.version || t.dep.computed && (Ve(t.dep.computed) || t.dep.version !== t.version)) return !0;
	return !!e._dirty;
}
function Ve(e) {
	if (e.flags & 4 && !(e.flags & 16) || (e.flags &= -17, e.globalVersion === Ye) || (e.globalVersion = Ye, !e.isSSR && e.flags & 128 && (!e.deps && !e._dirty || !Be(e)))) return;
	e.flags |= 2;
	let t = e.dep, n = F, r = We;
	F = e, We = !0;
	try {
		Re(e);
		let n = e.fn(e._value);
		(t.version === 0 || ne(n, e._value)) && (e.flags |= 128, e._value = n, t.version++);
	} catch (e) {
		throw t.version++, e;
	} finally {
		F = n, We = r, ze(e), e.flags &= -3;
	}
}
function He(e, t = !1) {
	let { dep: n, prevSub: r, nextSub: i } = e;
	if (r && (r.nextSub = i, e.prevSub = void 0), i && (i.prevSub = r, e.nextSub = void 0), n.subs === e && (n.subs = r, !r && n.computed)) {
		n.computed.flags &= -5;
		for (let e = n.computed.deps; e; e = e.nextDep) He(e, !0);
	}
	!t && !--n.sc && n.map && n.map.delete(n.key);
}
function Ue(e) {
	let { prevDep: t, nextDep: n } = e;
	t && (t.nextDep = n, e.prevDep = void 0), n && (n.prevDep = t, e.nextDep = void 0);
}
var We = !0, Ge = [];
function Ke() {
	Ge.push(We), We = !1;
}
function qe() {
	let e = Ge.pop();
	We = e === void 0 || e;
}
function Je(e) {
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
var Ye = 0, Xe = class {
	constructor(e, t) {
		this.sub = e, this.dep = t, this.version = t.version, this.nextDep = this.prevDep = this.nextSub = this.prevSub = this.prevActiveLink = void 0;
	}
}, Ze = class {
	constructor(e) {
		this.computed = e, this.version = 0, this.activeLink = void 0, this.subs = void 0, this.map = void 0, this.key = void 0, this.sc = 0, this.__v_skip = !0;
	}
	track(e) {
		if (!F || !We || F === this.computed) return;
		let t = this.activeLink;
		if (t === void 0 || t.sub !== F) t = this.activeLink = new Xe(F, this), F.deps ? (t.prevDep = F.depsTail, F.depsTail.nextDep = t, F.depsTail = t) : F.deps = F.depsTail = t, Qe(t);
		else if (t.version === -1 && (t.version = this.version, t.nextDep)) {
			let e = t.nextDep;
			e.prevDep = t.prevDep, t.prevDep && (t.prevDep.nextDep = e), t.prevDep = F.depsTail, t.nextDep = void 0, F.depsTail.nextDep = t, F.depsTail = t, F.deps === t && (F.deps = e);
		}
		return t;
	}
	trigger(e) {
		this.version++, Ye++, this.notify(e);
	}
	notify(e) {
		Ie();
		try {
			for (let e = this.subs; e; e = e.prevSub) e.sub.notify() && e.sub.dep.notify();
		} finally {
			Le();
		}
	}
};
function Qe(e) {
	if (e.dep.sc++, e.sub.flags & 4) {
		let t = e.dep.computed;
		if (t && !e.dep.subs) {
			t.flags |= 20;
			for (let e = t.deps; e; e = e.nextDep) Qe(e);
		}
		let n = e.dep.subs;
		n !== e && (e.prevSub = n, n && (n.nextSub = e)), e.dep.subs = e;
	}
}
var $e = /* @__PURE__ */ new WeakMap(), et = /* @__PURE__ */ Symbol(""), tt = /* @__PURE__ */ Symbol(""), nt = /* @__PURE__ */ Symbol("");
function I(e, t, n) {
	if (We && F) {
		let t = $e.get(e);
		t || $e.set(e, t = /* @__PURE__ */ new Map());
		let r = t.get(n);
		r || (t.set(n, r = new Ze()), r.map = t, r.key = n), r.track();
	}
}
function rt(e, t, n, r, i, a) {
	let o = $e.get(e);
	if (!o) {
		Ye++;
		return;
	}
	let s = (e) => {
		e && e.trigger();
	};
	if (Ie(), t === "clear") o.forEach(s);
	else {
		let i = d(e), a = i && w(n);
		if (i && n === "length") {
			let e = Number(r);
			o.forEach((t, n) => {
				(n === "length" || n === nt || !_(n) && n >= e) && s(t);
			});
		} else switch ((n !== void 0 || o.has(void 0)) && s(o.get(n)), a && s(o.get(nt)), t) {
			case "add":
				i ? a && s(o.get("length")) : (s(o.get(et)), f(e) && s(o.get(tt)));
				break;
			case "delete":
				i || (s(o.get(et)), f(e) && s(o.get(tt)));
				break;
			case "set": f(e) && s(o.get(et));
		}
	}
	Le();
}
function it(e, t) {
	let n = $e.get(e);
	return n && n.get(t);
}
function at(e) {
	let t = /* @__PURE__ */ L(e);
	return t === e || (I(t, "iterate", nt), /* @__PURE__ */ Kt(e)) ? t : /* @__PURE__ */ Gt(e) ? /* @__PURE__ */ Wt(e) ? t.map((e) => Xt(Yt(e))) : t.map(Xt) : t.map(Yt);
}
function ot(e) {
	return I(e = /* @__PURE__ */ L(e), "iterate", nt), e;
}
var st = (e) => Xt(Yt(e));
function ct(e) {
	return /* @__PURE__ */ Gt(e) ? /* @__PURE__ */ Wt(e) ? st : Xt : Yt;
}
var lt = {
	__proto__: null,
	[Symbol.iterator]() {
		return ut(this, Symbol.iterator, ct(this));
	},
	concat(...e) {
		return at(this).concat(...e.map((e) => d(e) ? at(e) : e));
	},
	entries() {
		let e = ct(this);
		return ut(this, "entries", (t) => (t[1] = e(t[1]), t));
	},
	every(e, t) {
		return pt(this, "every", e, t, void 0, arguments);
	},
	filter(e, t) {
		return pt(this, "filter", e, t, (e) => e.map(ct(this)), arguments);
	},
	find(e, t) {
		return pt(this, "find", e, t, (e) => ct(this)(e), arguments);
	},
	findIndex(e, t) {
		return pt(this, "findIndex", e, t, void 0, arguments);
	},
	findLast(e, t) {
		return pt(this, "findLast", e, t, (e) => ct(this)(e), arguments);
	},
	findLastIndex(e, t) {
		return pt(this, "findLastIndex", e, t, void 0, arguments);
	},
	forEach(e, t) {
		return pt(this, "forEach", e, t, void 0, arguments);
	},
	includes(...e) {
		return ht(this, "includes", e);
	},
	indexOf(...e) {
		return ht(this, "indexOf", e);
	},
	join(e) {
		return at(this).join(e);
	},
	lastIndexOf(...e) {
		return ht(this, "lastIndexOf", e);
	},
	map(e, t) {
		return pt(this, "map", e, t, void 0, arguments);
	},
	pop() {
		return gt(this, "pop");
	},
	push(...e) {
		return gt(this, "push", e);
	},
	reduce(e, ...t) {
		return mt(this, "reduce", e, t);
	},
	reduceRight(e, ...t) {
		return mt(this, "reduceRight", e, t);
	},
	shift() {
		return gt(this, "shift");
	},
	some(e, t) {
		return pt(this, "some", e, t, void 0, arguments);
	},
	splice(...e) {
		return gt(this, "splice", e);
	},
	toReversed() {
		return at(this).toReversed();
	},
	toSorted(e) {
		return at(this).toSorted(e);
	},
	toSpliced(...e) {
		return at(this).toSpliced(...e);
	},
	unshift(...e) {
		return gt(this, "unshift", e);
	},
	values() {
		return ut(this, "values", ct(this));
	}
};
function ut(e, t, n) {
	let r = ot(e), i = r[t], a = i.call(r);
	if (r !== e && !/* @__PURE__ */ Kt(e)) {
		if (a[Symbol.toStringTag] === "Array Iterator") {
			let e = Object.create(Object.getPrototypeOf(a));
			return e.next = () => dt(a.next(), n), i !== ft[t] && Object.defineProperties(e, {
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
		a._next = a.next, a.next = () => dt(a._next(), n);
	}
	return a;
}
function dt(e, t) {
	return e.done || (e.value = t(e.value)), e;
}
var ft = Array.prototype;
function pt(e, t, n, r, i, a) {
	let o = ot(e), s = o !== e && !/* @__PURE__ */ Kt(e), c = o[t];
	if (c !== ft[t]) {
		let t = c.apply(e, a);
		return s ? Yt(t) : t;
	}
	let l = n;
	if (o !== e) {
		if (s) {
			let t = ct(e);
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
function mt(e, t, n, r) {
	let i = ot(e), a = i !== e && !/* @__PURE__ */ Kt(e), o = n, s = !1;
	if (i !== e) {
		if (a) {
			let t = ct(e);
			s = r.length === 0, o = function(r, i, a) {
				return s && (s = !1, r = t(r)), n.call(this, r, t(i), a, e);
			};
		} else n.length > 3 && (o = function(t, r, i) {
			return n.call(this, t, r, i, e);
		});
	}
	let c = i[t](o, ...r);
	return s ? ct(e)(c) : c;
}
function ht(e, t, n) {
	let r = /* @__PURE__ */ L(e);
	I(r, "iterate", nt);
	let i = r[t](...n);
	return (i === -1 || i === !1) && /* @__PURE__ */ qt(n[0]) ? (n[0] = /* @__PURE__ */ L(n[0]), r[t](...n)) : i;
}
function gt(e, t, n = []) {
	Ke(), Ie();
	let r = (/* @__PURE__ */ L(e))[t].apply(e, n);
	return Le(), qe(), r;
}
var _t = /* @__PURE__ */ e("__proto__,__v_isRef,__isVue"), vt = /* @__PURE__ */ new Set(/* @__PURE__ */ Object.getOwnPropertyNames(Symbol).filter((e) => e !== "arguments" && e !== "caller").map((e) => Symbol[e]).filter(_));
function yt(e) {
	_(e) || (e = String(e));
	let t = /* @__PURE__ */ L(this);
	return I(t, "has", e), t.hasOwnProperty(e);
}
var bt = class {
	constructor(e = !1, t = !1) {
		this._isReadonly = e, this._isShallow = t;
	}
	get(e, t, n) {
		if (t === "__v_skip") return e.__v_skip;
		let r = this._isReadonly, i = this._isShallow;
		if (t === "__v_isReactive") return !r;
		if (t === "__v_isReadonly") return r;
		if (t === "__v_isShallow") return i;
		if (t === "__v_raw") return n === (r ? i ? Rt : Lt : i ? It : Ft).get(e) || Object.getPrototypeOf(e) === Object.getPrototypeOf(n) ? e : void 0;
		let a = d(e);
		if (!r) {
			let e;
			if (a && (e = lt[t])) return e;
			if (t === "hasOwnProperty") return yt;
		}
		let o = Reflect.get(e, t, /* @__PURE__ */ R(e) ? e : n);
		if ((_(t) ? vt.has(t) : _t(t)) || (r || I(e, "get", t), i)) return o;
		if (/* @__PURE__ */ R(o)) {
			let e = a && w(t) ? o : o.value;
			return r && v(e) ? /* @__PURE__ */ Ht(e) : e;
		}
		return v(o) ? r ? /* @__PURE__ */ Ht(o) : /* @__PURE__ */ Bt(o) : o;
	}
}, xt = class extends bt {
	constructor(e = !1) {
		super(!1, e);
	}
	set(e, t, n, r) {
		let i = e[t], a = d(e) && w(t);
		if (!this._isShallow) {
			let e = /* @__PURE__ */ Gt(i);
			if (!/* @__PURE__ */ Kt(n) && !/* @__PURE__ */ Gt(n) && (i = /* @__PURE__ */ L(i), n = /* @__PURE__ */ L(n)), !a && /* @__PURE__ */ R(i) && !/* @__PURE__ */ R(n)) return e || (i.value = n), !0;
		}
		let o = a ? Number(t) < e.length : u(e, t), s = Reflect.set(e, t, n, /* @__PURE__ */ R(e) ? e : r);
		return e === /* @__PURE__ */ L(r) && s && (o ? ne(n, i) && rt(e, "set", t, n, i) : rt(e, "add", t, n)), s;
	}
	deleteProperty(e, t) {
		let n = u(e, t), r = e[t], i = Reflect.deleteProperty(e, t);
		return i && n && rt(e, "delete", t, void 0, r), i;
	}
	has(e, t) {
		let n = Reflect.has(e, t);
		return _(t) && vt.has(t) || I(e, "has", t), n;
	}
	ownKeys(e) {
		return I(e, "iterate", d(e) ? "length" : et), Reflect.ownKeys(e);
	}
}, St = class extends bt {
	constructor(e = !1) {
		super(!0, e);
	}
	set(e, t) {
		return !0;
	}
	deleteProperty(e, t) {
		return !0;
	}
}, Ct = /* @__PURE__ */ new xt(), wt = /* @__PURE__ */ new St(), Tt = /* @__PURE__ */ new xt(!0), Et = (e) => e, Dt = (e) => Reflect.getPrototypeOf(e);
function Ot(e, t, n) {
	return function(...r) {
		let i = this.__v_raw, a = /* @__PURE__ */ L(i), o = f(a), c = e === "entries" || e === Symbol.iterator && o, l = e === "keys" && o, u = i[e](...r), d = n ? Et : t ? Xt : Yt;
		return !t && I(a, "iterate", l ? tt : et), s(Object.create(u), { next() {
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
function kt(e) {
	return function(...t) {
		return e === "delete" ? !1 : e === "clear" ? void 0 : this;
	};
}
function At(e, t) {
	let n = {
		get(n) {
			let r = this.__v_raw, i = /* @__PURE__ */ L(r), a = /* @__PURE__ */ L(n);
			e || (ne(n, a) && I(i, "get", n), I(i, "get", a));
			let { has: o } = Dt(i), s = t ? Et : e ? Xt : Yt;
			if (o.call(i, n)) return s(r.get(n));
			if (o.call(i, a)) return s(r.get(a));
			r !== i && r.get(n);
		},
		get size() {
			let t = this.__v_raw;
			return !e && I(/* @__PURE__ */ L(t), "iterate", et), t.size;
		},
		has(t) {
			let n = this.__v_raw, r = /* @__PURE__ */ L(n), i = /* @__PURE__ */ L(t);
			return e || (ne(t, i) && I(r, "has", t), I(r, "has", i)), t === i ? n.has(t) : n.has(t) || n.has(i);
		},
		forEach(n, r) {
			let i = this, a = i.__v_raw, o = /* @__PURE__ */ L(a), s = t ? Et : e ? Xt : Yt;
			return !e && I(o, "iterate", et), a.forEach((e, t) => n.call(r, s(e), s(t), i));
		}
	};
	return s(n, e ? {
		add: kt("add"),
		set: kt("set"),
		delete: kt("delete"),
		clear: kt("clear")
	} : {
		add(e) {
			let n = /* @__PURE__ */ L(this), r = Dt(n), i = /* @__PURE__ */ L(e), a = !t && !/* @__PURE__ */ Kt(e) && !/* @__PURE__ */ Gt(e) ? i : e;
			return r.has.call(n, a) || ne(e, a) && r.has.call(n, e) || ne(i, a) && r.has.call(n, i) || (n.add(a), rt(n, "add", a, a)), this;
		},
		set(e, n) {
			t || /* @__PURE__ */ Kt(n) || /* @__PURE__ */ Gt(n) || (n = /* @__PURE__ */ L(n));
			let r = /* @__PURE__ */ L(this), { has: i, get: a } = Dt(r), o = i.call(r, e);
			o ||= (e = /* @__PURE__ */ L(e), i.call(r, e));
			let s = a.call(r, e);
			return r.set(e, n), o ? ne(n, s) && rt(r, "set", e, n, s) : rt(r, "add", e, n), this;
		},
		delete(e) {
			let t = /* @__PURE__ */ L(this), { has: n, get: r } = Dt(t), i = n.call(t, e);
			i ||= (e = /* @__PURE__ */ L(e), n.call(t, e));
			let a = r ? r.call(t, e) : void 0, o = t.delete(e);
			return i && rt(t, "delete", e, void 0, a), o;
		},
		clear() {
			let e = /* @__PURE__ */ L(this), t = e.size !== 0, n = e.clear();
			return t && rt(e, "clear", void 0, void 0, void 0), n;
		}
	}), [
		"keys",
		"values",
		"entries",
		Symbol.iterator
	].forEach((r) => {
		n[r] = Ot(r, e, t);
	}), n;
}
function jt(e, t) {
	let n = At(e, t);
	return (r, i, a) => i === "__v_isReactive" ? !e : i === "__v_isReadonly" ? e : i === "__v_isShallow" ? t : i === "__v_raw" ? r : Reflect.get(u(n, i) && i in r ? n : r, i, a);
}
var Mt = { get: /* @__PURE__ */ jt(!1, !1) }, Nt = { get: /* @__PURE__ */ jt(!1, !0) }, Pt = { get: /* @__PURE__ */ jt(!0, !1) }, Ft = /* @__PURE__ */ new WeakMap(), It = /* @__PURE__ */ new WeakMap(), Lt = /* @__PURE__ */ new WeakMap(), Rt = /* @__PURE__ */ new WeakMap();
function zt(e) {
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
function Bt(e) {
	return /* @__PURE__ */ Gt(e) ? e : Ut(e, !1, Ct, Mt, Ft);
}
// @__NO_SIDE_EFFECTS__
function Vt(e) {
	return Ut(e, !1, Tt, Nt, It);
}
// @__NO_SIDE_EFFECTS__
function Ht(e) {
	return Ut(e, !0, wt, Pt, Lt);
}
function Ut(e, t, n, r, i) {
	if (!v(e) || e.__v_raw && !(t && e.__v_isReactive) || e.__v_skip || !Object.isExtensible(e)) return e;
	let a = i.get(e);
	if (a) return a;
	let o = zt(S(e));
	if (o === 0) return e;
	let s = new Proxy(e, o === 2 ? r : n);
	return i.set(e, s), s;
}
// @__NO_SIDE_EFFECTS__
function Wt(e) {
	return /* @__PURE__ */ Gt(e) ? /* @__PURE__ */ Wt(e.__v_raw) : !!(e && e.__v_isReactive);
}
// @__NO_SIDE_EFFECTS__
function Gt(e) {
	return !!(e && e.__v_isReadonly);
}
// @__NO_SIDE_EFFECTS__
function Kt(e) {
	return !!(e && e.__v_isShallow);
}
// @__NO_SIDE_EFFECTS__
function qt(e) {
	return e ? !!e.__v_raw : !1;
}
// @__NO_SIDE_EFFECTS__
function L(e) {
	let t = e && e.__v_raw;
	return t ? /* @__PURE__ */ L(t) : e;
}
function Jt(e) {
	return !u(e, "__v_skip") && Object.isExtensible(e) && re(e, "__v_skip", !0), e;
}
var Yt = (e) => v(e) ? /* @__PURE__ */ Bt(e) : e, Xt = (e) => v(e) ? /* @__PURE__ */ Ht(e) : e;
// @__NO_SIDE_EFFECTS__
function R(e) {
	return e ? e.__v_isRef === !0 : !1;
}
// @__NO_SIDE_EFFECTS__
function z(e) {
	return Qt(e, !1);
}
// @__NO_SIDE_EFFECTS__
function Zt(e) {
	return Qt(e, !0);
}
function Qt(e, t) {
	return /* @__PURE__ */ R(e) ? e : new $t(e, t);
}
var $t = class {
	constructor(e, t) {
		this.dep = new Ze(), this.__v_isRef = !0, this.__v_isShallow = !1, this._rawValue = t ? e : /* @__PURE__ */ L(e), this._value = t ? e : Yt(e), this.__v_isShallow = t;
	}
	get value() {
		return this.dep.track(), this._value;
	}
	set value(e) {
		let t = this._rawValue, n = this.__v_isShallow || /* @__PURE__ */ Kt(e) || /* @__PURE__ */ Gt(e);
		e = n ? e : /* @__PURE__ */ L(e), ne(e, t) && (this._rawValue = e, this._value = n ? e : Yt(e), this.dep.trigger());
	}
};
function B(e) {
	return /* @__PURE__ */ R(e) ? e.value : e;
}
function en(e) {
	return h(e) ? e() : B(e);
}
var tn = {
	get: (e, t, n) => t === "__v_raw" ? e : B(Reflect.get(e, t, n)),
	set: (e, t, n, r) => {
		let i = e[t];
		return /* @__PURE__ */ R(i) && !/* @__PURE__ */ R(n) ? (i.value = n, !0) : Reflect.set(e, t, n, r);
	}
};
function nn(e) {
	return /* @__PURE__ */ Wt(e) ? e : new Proxy(e, tn);
}
// @__NO_SIDE_EFFECTS__
function rn(e) {
	let t = d(e) ? Array(e.length) : {};
	for (let n in e) t[n] = cn(e, n);
	return t;
}
var an = class {
	constructor(e, t, n) {
		this._object = e, this._defaultValue = n, this.__v_isRef = !0, this._value = void 0, this._key = _(t) ? t : String(t), this._raw = /* @__PURE__ */ L(e);
		let r = !0, i = e;
		if (!d(e) || _(this._key) || !w(this._key)) do
			r = !/* @__PURE__ */ qt(i) || /* @__PURE__ */ Kt(i);
		while (r && (i = i.__v_raw));
		this._shallow = r;
	}
	get value() {
		let e = this._object[this._key];
		return this._shallow && (e = B(e)), this._value = e === void 0 ? this._defaultValue : e;
	}
	set value(e) {
		if (this._shallow && /* @__PURE__ */ R(this._raw[this._key])) {
			let t = this._object[this._key];
			if (/* @__PURE__ */ R(t)) {
				t.value = e;
				return;
			}
		}
		this._object[this._key] = e;
	}
	get dep() {
		return it(this._raw, this._key);
	}
}, on = class {
	constructor(e) {
		this._getter = e, this.__v_isRef = !0, this.__v_isReadonly = !0, this._value = void 0;
	}
	get value() {
		return this._value = this._getter();
	}
};
// @__NO_SIDE_EFFECTS__
function sn(e, t, n) {
	return /* @__PURE__ */ R(e) ? e : h(e) ? new on(e) : v(e) && arguments.length > 1 ? cn(e, t, n) : /* @__PURE__ */ z(e);
}
function cn(e, t, n) {
	return new an(e, t, n);
}
var ln = class {
	constructor(e, t, n) {
		this.fn = e, this.setter = t, this._value = void 0, this.dep = new Ze(this), this.__v_isRef = !0, this.deps = void 0, this.depsTail = void 0, this.flags = 16, this.globalVersion = Ye - 1, this.next = void 0, this.effect = this, this.__v_isReadonly = !t, this.isSSR = n;
	}
	notify() {
		if (this.flags |= 16, !(this.flags & 8) && F !== this) return Fe(this, !0), !0;
	}
	get value() {
		let e = this.dep.track();
		return Ve(this), e && (e.version = this.dep.version), this._value;
	}
	set value(e) {
		this.setter && this.setter(e);
	}
};
// @__NO_SIDE_EFFECTS__
function un(e, t, n = !1) {
	let r, i;
	return h(e) ? r = e : (r = e.get, i = e.set), new ln(r, i, n);
}
var dn = {}, fn = /* @__PURE__ */ new WeakMap(), pn = void 0;
function mn(e, t = !1, n = pn) {
	if (n) {
		let t = fn.get(n);
		t || fn.set(n, t = []), t.push(e);
	}
}
function hn(e, n, i = t) {
	let { immediate: a, deep: o, once: s, scheduler: l, augmentJob: u, call: f, onStop: p } = i, m = (e) => o ? e : /* @__PURE__ */ Kt(e) || o === !1 || o === 0 ? gn(e, 1) : gn(e), g, _, v, y, b = !1, x = !1;
	if (/* @__PURE__ */ R(e) ? (_ = () => e.value, b = /* @__PURE__ */ Kt(e)) : /* @__PURE__ */ Wt(e) ? (_ = () => m(e), b = !0) : d(e) ? (x = !0, b = e.some((e) => /* @__PURE__ */ Wt(e) || /* @__PURE__ */ Kt(e)), _ = () => e.map((e) => {
		if (/* @__PURE__ */ R(e)) return e.value;
		if (/* @__PURE__ */ Wt(e)) return m(e);
		if (h(e)) return f ? f(e, 2) : e();
	})) : _ = h(e) ? n ? f ? () => f(e, 2) : e : () => {
		if (v) {
			Ke();
			try {
				v();
			} finally {
				qe();
			}
		}
		let t = pn;
		pn = g;
		try {
			return f ? f(e, 3, [y]) : e(y);
		} finally {
			pn = t;
		}
	} : r, n && o) {
		let e = _, t = o === !0 ? 1e400 : o;
		_ = () => gn(e(), x ? t + 1 : t);
	}
	let S = Oe(), C = () => {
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
	let T = x ? Array(e.length).fill(dn) : dn, E = (e) => {
		if (!w && g.flags & 1 && (g.dirty || e)) {
			if (n) {
				let t = g.run();
				if (e || o || b || (x ? t.some((e, t) => ne(e, T[t])) : ne(t, T))) {
					let e = pn;
					Ke();
					try {
						v && v(), pn = g;
						let e = [
							t,
							T === dn ? void 0 : x && T[0] === dn ? [] : T,
							y
						];
						T = t, f ? f(n, 3, e) : n(...e);
					} finally {
						pn = e, qe();
					}
				}
			} else g.run();
		}
	};
	return u && u(E), g = new je(_), g.scheduler = l ? () => l(E, !1) : E, y = (e) => mn(e, !1, g), v = g.onStop = () => {
		let e = fn.get(g);
		if (e) {
			if (f) f(e, 4);
			else for (let t of e) t();
			fn.delete(g);
		}
	}, p && (g.onStop = () => {
		v(), p();
	}), n ? a ? E(!0) : T = g.run() : l ? l(E.bind(null, !0), !0) : g.run(), C.pause = g.pause.bind(g), C.resume = g.resume.bind(g), C.stop = C, C;
}
function gn(e, t = 1e400, n) {
	if (t <= 0 || !v(e) || e.__v_skip || (n ||= /* @__PURE__ */ new Map(), (n.get(e) || 0) >= t)) return e;
	if (n.set(e, t), t--, /* @__PURE__ */ R(e)) gn(e.value, t, n);
	else if (d(e)) {
		if (/* @__PURE__ */ Wt(e) && !/* @__PURE__ */ Gt(e) && !/* @__PURE__ */ Kt(e)) {
			let r = /* @__PURE__ */ L(e);
			I(r, "iterate", nt);
			for (let e = 0; e < r.length; e++) {
				let i = r[e];
				gn(/* @__PURE__ */ R(i) ? i : Yt(i), t, n);
			}
		} else for (let r = 0; r < e.length; r++) gn(e[r], t, n);
	} else if (p(e) || f(e)) e.forEach((e) => {
		gn(e, t, n);
	});
	else if (C(e)) {
		for (let r in e) gn(e[r], t, n);
		let r = /* @__PURE__ */ L(e);
		for (let i of Object.getOwnPropertySymbols(r)) Object.prototype.propertyIsEnumerable.call(r, i) && gn(e[i], t, n);
	}
	return e;
}
// node_modules/.pnpm/@vue+runtime-core@3.5.47/node_modules/@vue/runtime-core/dist/runtime-core.esm-bundler.js
function _n(e, t, n, r) {
	try {
		return r ? e(...r) : e();
	} catch (e) {
		yn(e, t, n);
	}
}
function vn(e, t, n, r) {
	if (h(e)) {
		let i = _n(e, t, n, r);
		return i && y(i) && i.catch((e) => {
			yn(e, t, n, void 0, !0);
		}), i;
	}
	if (d(e)) {
		let i = [];
		for (let a = 0; a < e.length; a++) i.push(vn(e[a], t, n, r));
		return i;
	}
}
function yn(e, n, r, i = !0, a = !1) {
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
			Ke(), _n(s, null, 10, [
				e,
				i,
				o
			]), qe();
			return;
		}
	}
	bn(e, r, o, i, c);
}
function bn(e, t, n, r = !0, i = !1) {
	if (i) throw e;
	console.error(e);
}
var xn = [], Sn = -1, Cn = [], wn = null, Tn = 0, En = /* @__PURE__ */ Promise.resolve(), Dn = null;
function On(e) {
	let t = Dn || En;
	return e ? t.then(this ? e.bind(this) : e) : t;
}
function kn(e) {
	let t = Sn + 1, n = xn.length;
	for (; t < n;) {
		let r = t + n >>> 1, i = xn[r], a = Ln(i);
		a < e || a === e && i.flags & 2 ? t = r + 1 : n = r;
	}
	return t;
}
function An(e) {
	if (!(e.flags & 1)) {
		let t = Ln(e), n = xn[xn.length - 1];
		!n || !(e.flags & 2) && t >= Ln(n) ? xn.push(e) : xn.splice(kn(t), 0, e), e.flags |= 1, jn();
	}
}
function jn() {
	Dn ||= En.then(Rn);
}
function Mn(e) {
	if (!d(e)) wn && e.id === -1 ? wn.splice(Tn + 1, 0, e) : e.flags & 1 || (Cn.push(e), e.flags |= 1);
	else for (let t = 0; t < e.length; t++) Cn.push(e[t]);
	jn();
}
function Nn(e, t, n, r = Sn + 1) {
	for (; r < xn.length; r++) {
		let n = xn[r];
		if (n && n.flags & 2) {
			if (e && n.id !== e.uid || t !== void 0 && !(n.id >= t)) continue;
			xn.splice(r, 1), r = e ? r - 1 : Sn, n.flags & 4 && (n.flags &= -2), n(), n.flags & 4 || (n.flags &= -2);
		}
	}
}
function Pn(e, t, n = 0) {
	if (Cn.length) {
		let e = Cn, r = 0;
		if (t) {
			e = [];
			for (let i = 0; i < Cn.length; i++) {
				let a = Cn[i];
				(a.i === void 0 ? t.has(a) : !a.i || a.i.uid < n) ? Cn[r++] = a : e.push(a);
			}
		}
		let i = [...new Set(e)].sort((e, t) => Ln(e) - Ln(t));
		if (Cn.length = r, wn) {
			for (let e = 0; e < i.length; e++) wn.push(i[e]);
			return;
		}
		for (wn = i, Tn = 0; Tn < wn.length; Tn++) {
			let e = wn[Tn];
			e.flags & 4 && (e.flags &= -2), e.flags & 8 || e(), e.flags &= -2;
		}
		wn = null, Tn = 0;
	}
}
var Fn = !1;
function In(e, t) {
	if (Fn) {
		e();
		return;
	}
	let n = t === void 0 ? void 0 : new Set(Cn);
	e(), Fn = !0;
	try {
		Nn(void 0, t), Pn(void 0, n, t);
	} finally {
		Fn = !1;
	}
}
var Ln = (e) => e.id == null ? e.flags & 2 ? -1 : 1e400 : e.id;
function Rn(e) {
	try {
		for (Sn = 0; Sn < xn.length; Sn++) {
			let e = xn[Sn];
			e && !(e.flags & 8) && (e.flags & 4 && (e.flags &= -2), _n(e, e.i, e.i ? 15 : 14), e.flags & 4 || (e.flags &= -2));
		}
	} finally {
		for (; Sn < xn.length; Sn++) {
			let e = xn[Sn];
			e && (e.flags &= -2);
		}
		Sn = -1, xn.length = 0, Pn(e), Dn = null, (xn.length || Cn.length) && Rn(e);
	}
}
var V = null, zn = null;
function Bn(e) {
	let t = V;
	return V = e, zn = e && e.type.__scopeId || null, t;
}
function Vn(e, t = V, n) {
	if (!t || e._n) return e;
	let r = (...n) => {
		r._d && Ta(-1);
		let i = Bn(t), a = xa.length, o;
		try {
			o = e(...n);
		} finally {
			for (let e = xa.length; e > a; e--) Ca();
			Bn(i), r._d && Ta(1);
		}
		return o;
	};
	return r._n = !0, r._c = !0, r._d = !0, r;
}
function Hn(e, n) {
	if (V === null) return e;
	let r = so(V), i = e.dirs ||= [];
	for (let e = 0; e < n.length; e++) {
		let [a, o, s, c = t] = n[e];
		a && (h(a) && (a = {
			mounted: a,
			updated: a
		}), a.deep && gn(o), i.push({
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
function Un(e, t, n, r) {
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
		u && (Ke(), vn(u, n, 8, [
			e.el,
			l,
			i,
			t
		]), qe());
	}
}
function Wn(e, t) {
	if (X) {
		let n = X.provides, r = X.parent && X.parent.provides;
		r === n && (n = X.provides = Object.create(r)), n[e] = t;
	}
}
function H(e, t, n = !1) {
	let r = qa();
	if (r || Oi) {
		let i = Oi ? Oi._context.provides : r ? r.parent == null || r.ce ? r.vnode.appContext && r.vnode.appContext.provides : r.parent.provides : void 0;
		if (i && e in i) return i[e];
		if (arguments.length > 1) return n && h(t) ? t.call(r && r.proxy) : t;
	}
}
var Gn = /* @__PURE__ */ Symbol.for("v-scx"), Kn = () => H(Gn);
function qn(e, t) {
	return Yn(e, null, t);
}
function Jn(e, t, n) {
	return Yn(e, t, n);
}
function Yn(e, n, i = t) {
	let { immediate: a, deep: o, flush: c, once: l } = i, u = s({}, i), d = n && a || !n && c !== "post", f;
	if ($a) {
		if (c === "sync") {
			let e = Kn();
			f = e.__watcherHandles ||= [];
		} else if (!d) {
			let e = () => {};
			return e.stop = r, e.resume = r, e.pause = r, e;
		}
	}
	let p = X, m;
	if (p && Oe() !== p.scope) {
		if (p.scope.active) {
			let e = p.scope.run(() => new De());
			e.run(() => ke(() => Promise.resolve().then(() => {
				p = null, m && (m.i = null);
			}))), u.onStop = () => e.stop();
		} else p = null;
	}
	u.call = (e, t, n) => vn(e, p, t, n);
	let h = !1;
	c === "post" ? u.scheduler = (e) => {
		e.i = p, U(e, p && p.suspense);
	} : c !== "sync" && (h = !0, u.scheduler = (e, t) => {
		t ? e() : An(e);
	}), u.augmentJob = (e) => {
		m = e, n && (e.flags |= 4), h && (e.flags |= 2, p && (e.id = p.uid, e.i = p));
	};
	let g = hn(e, n, u);
	return $a && (f ? f.push(g) : d && g()), g;
}
function Xn(e, t, n) {
	let r = this.proxy, i = g(e) ? e.includes(".") ? Zn(r, e) : () => r[e] : e.bind(r, r), a;
	h(t) ? a = t : (a = t.handler, n = t);
	let o = Xa(this), s = Yn(i, a.bind(r), n);
	return o(), s;
}
function Zn(e, t) {
	let n = t.split(".");
	return () => {
		let t = e;
		for (let e = 0; e < n.length && t; e++) t = t[n[e]];
		return t;
	};
}
var Qn = /* @__PURE__ */ new WeakMap(), $n = /* @__PURE__ */ Symbol("_vte"), er = (e) => e.__isTeleport, tr = (e) => e && (e.disabled || e.disabled === ""), nr = (e) => e && (e.defer || e.defer === ""), rr = (e) => typeof SVGElement < "u" && e instanceof SVGElement, ir = (e) => typeof MathMLElement == "function" && e instanceof MathMLElement, ar = (e, t) => {
	let n = e && e.to;
	return g(n) ? t ? t(n) : null : n;
};
function or(e, t, n, { o: { insert: r }, m: i }, a = 2) {
	a === 0 && (e.targetStart && r(e.targetStart, t, n), r(e.targetAnchor, t, n), n = e.targetAnchor);
	let { el: o, anchor: s, shapeFlag: c, children: l, props: u } = e, d = a === 2;
	if (d && r(o, t, n), !Qn.has(e) && (!d || tr(u)) && c & 16) for (let e = 0; e < l.length; e++) i(l[e], t, n, 2);
	d && r(s, t, n);
}
function sr(e, t, n, r, i, a, { o: { nextSibling: o, parentNode: s, querySelector: c, insert: l, createText: u } }, d) {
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
	let m = t.target = ar(t.props, c), h = tr(t.props);
	if (m) {
		let c = m._lpa || m.firstChild;
		if (t.shapeFlag & 16) {
			if (h) f(m, c), p(e, t), t.targetAnchor || ur(m, t, u, l, s(e) === m ? e : null);
			else {
				t.anchor = o(e), f(m, c);
				let s = !!t.targetAnchor;
				s || ur(m, t, u, l), d(s ? c && o(c) : null, t, m, n, r, i, a, t.targetAnchor);
			}
		}
		lr(t, h);
	} else h && t.shapeFlag & 16 && (p(e, t), t.targetStart = e, t.targetAnchor = o(e));
	return t.anchor && o(t.anchor);
}
var cr = {
	name: "Teleport",
	__isTeleport: !0,
	process(e, t, n, r, i, a, o, s, c, l) {
		let { mc: u, pc: d, pbc: f, o: { insert: p, querySelector: m, createText: h, createComment: g, parentNode: _ } } = l, v = tr(t.props), { dynamicChildren: y } = t, b = (e, t, n) => {
			e.shapeFlag & 16 && u(e.children, t, n, i, a, o, s, c);
		}, x = (e = t) => {
			let n = tr(e.props), r = e.target = ar(e.props, m), a = ur(r, e, h, p);
			r && (o !== "svg" && rr(r) ? o = "svg" : o !== "mathml" && ir(r) && (o = "mathml"), i && i.isCE && (i.ce._teleportTargets || (i.ce._teleportTargets = /* @__PURE__ */ new Set())).add(r), n || (b(e, r, a), lr(e, !1)));
		}, S = (e) => {
			let t = () => {
				if (Qn.get(e) === t) {
					if (Qn.delete(e), tr(e.props)) {
						let t = _(e.el) || n;
						b(e, t, e.anchor), lr(e, !0);
					}
					x(e);
				}
			};
			Qn.set(e, t), U(t, a);
		};
		if (e == null) {
			let e = t.el = h(""), i = t.anchor = h("");
			if (p(e, n, r), p(i, n, r), nr(t.props) || a && a.pendingBranch) {
				S(t);
				return;
			}
			v && (b(t, n, i), lr(t, !0)), x();
		} else {
			t.el = e.el;
			let r = t.anchor = e.anchor, u = Qn.get(e);
			if (u) {
				u.flags |= 8, Qn.delete(e), S(t);
				return;
			}
			t.targetStart = e.targetStart;
			let p = t.target = e.target, h = t.targetAnchor = e.targetAnchor, g = tr(e.props), _ = g ? n : p, b = g ? r : h;
			if (o === "svg" || rr(p) ? o = "svg" : (o === "mathml" || ir(p)) && (o = "mathml"), y ? (f(e.dynamicChildren, y, _, i, a, o, s), da(e, t, !0)) : c || d(e, t, _, b, i, a, o, s, !1), v) g ? t.props && e.props && t.props.to !== e.props.to && (t.props.to = e.props.to) : or(t, n, r, l, 1);
			else if ((t.props && t.props.to) !== (e.props && e.props.to)) {
				let e = ar(t.props, m);
				e && (t.target = e, or(t, e, null, l, 0));
			} else g && or(t, p, h, l, 1);
			lr(t, v);
		}
	},
	remove(e, t, n, { um: r, o: { remove: i } }, a) {
		let { shapeFlag: o, children: s, anchor: c, targetStart: l, targetAnchor: u, target: d, props: f } = e, p = tr(f), m = a || !p, h = Qn.get(e);
		if (h && (h.flags |= 8, Qn.delete(e)), d && (i(l), i(u)), a && i(c), !h && (p || d) && o & 16) for (let e = 0; e < s.length; e++) {
			let i = s[e];
			r(i, t, n, m, !!i.dynamicChildren);
		}
	},
	move: or,
	hydrate: sr
};
function lr(e, t) {
	let n = e.ctx;
	n && n.ut && (t ? n.ut(e.el, e.anchor) : n.ut(e.targetStart, e.targetAnchor));
}
function ur(e, t, n, r, i = null) {
	let a = t.targetStart = n(""), o = t.targetAnchor = n("");
	return a[$n] = o, e && (r(a, e, i), r(o, e, i)), o;
}
var dr = /* @__PURE__ */ Symbol("_leaveCb"), fr = /* @__PURE__ */ Symbol("_enterCb");
function pr() {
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
var mr = [Function, Array], hr = {
	mode: String,
	appear: Boolean,
	persisted: Boolean,
	onBeforeEnter: mr,
	onEnter: mr,
	onAfterEnter: mr,
	onEnterCancelled: mr,
	onBeforeLeave: mr,
	onLeave: mr,
	onAfterLeave: mr,
	onLeaveCancelled: mr,
	onBeforeAppear: mr,
	onAppear: mr,
	onAfterAppear: mr,
	onAppearCancelled: mr
};
function gr(e) {
	let t = e[0];
	if (e.length > 1) {
		for (let n of e) if (n.type !== G) {
			t = n;
			break;
		}
	}
	return t;
}
var _r = {
	name: "BaseTransition",
	props: hr,
	setup(e, { slots: t }) {
		let n = qa(), r = pr();
		return () => {
			let i = t.default && Cr(t.default(), !0), a = i && i.length ? gr(i) : n.subTree ? La() : void 0;
			if (!a) return;
			let o = /* @__PURE__ */ L(e), { mode: s } = o;
			if (r.isLeaving) return br(a);
			let c = xr(a);
			if (!c) return br(a);
			let l = yr(c, o, r, n);
			c.type !== G && Sr(c, l);
			let u = n.subTree && xr(n.subTree);
			if (u && u.type !== G && !ka(u, c) && wr(n.subTree)) {
				let e = yr(u, o, r, n);
				if (Sr(u, e), s === "out-in" && c.type !== G) return r.isLeaving = !0, e.afterLeave = () => {
					if (r.isLeaving = !1, !(n.job.flags & 8)) {
						if (n.effect.flags & 2) {
							let e = () => {
								n.job.flags & 8 || n.update();
							};
							e.i = n, An(e);
						} else n.update();
					}
					delete e.afterLeave, u = void 0;
				}, br(a);
				s === "in-out" && c.type !== G ? e.delayLeave = (t, n, i) => {
					let a = vr(r, u);
					a[String(u.key)] = u, t[dr] = () => {
						n(), t[dr] = void 0, delete l.delayedLeave, delete e.delayLeave, u = void 0;
					}, l.delayedLeave = () => {
						i(), delete l.delayedLeave, delete e.delayLeave, u = void 0;
					};
				} : u = void 0;
			} else u &&= void 0;
			return a;
		};
	}
};
function vr(e, t) {
	let { leavingVNodes: n } = e, r = n.get(t.type);
	return r || (r = /* @__PURE__ */ Object.create(null), n.set(t.type, r)), r;
}
function yr(e, t, n, r) {
	let { appear: i, mode: a, persisted: o = !1, onBeforeEnter: s, onEnter: c, onAfterEnter: l, onEnterCancelled: u, onBeforeLeave: f, onLeave: p, onAfterLeave: m, onLeaveCancelled: h, onBeforeAppear: g, onAppear: _, onAfterAppear: v, onAppearCancelled: y } = t, b = String(e.key), x = vr(n, e), S = (e, t) => {
		e && vn(e, r, 9, t);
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
			t[dr] && t[dr](!0);
			let a = x[b];
			if (a && ka(e, a)) {
				let e = a.el[dr];
				if (!e) {
					let t = wr(a);
					e = t && t.el[dr];
				}
				e && e();
			}
			S(r, [t]);
		},
		enter(e) {
			if (e[dr]) {
				w.delayedLeave && w.delayedLeave();
				return;
			}
			let t = c, r = l, a = u;
			if (!n.isMounted) {
				if (i) t = _ || c, r = v || l, a = y || u;
				else return;
			}
			let o = !1;
			e[fr] = (t) => {
				o || (o = !0, S(t ? a : r, [e]), w.delayedLeave && w.delayedLeave(), e[fr] = void 0);
			};
			let s = e[fr].bind(null, !1);
			t ? C(t, [e, s]) : s();
		},
		leave(t, r) {
			let i = String(e.key);
			if (t[fr] && t[fr](!0), n.isUnmounting) return r();
			S(f, [t]);
			let a = !1;
			t[dr] = (n) => {
				a || (a = !0, r(), S(n ? h : m, [t]), t[dr] = void 0, x[i] === e && delete x[i]);
			};
			let o = t[dr].bind(null, !1);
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
	if (Mr(e)) return e = Pa(e), e.children = null, e;
}
function xr(e) {
	if (!Mr(e)) return er(e.type) && e.children ? gr(e.children) : e;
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
		Sr(er(n.type) && xr(n) || n, t);
	} else if (e.shapeFlag & 128) {
		let n = e.suspense;
		if (n) {
			let e = n.isHydrating ? n.pendingBranch : n.activeBranch;
			e && Sr(e, t.clone(e));
		} else e.ssContent.transition = t.clone(e.ssContent), e.ssFallback.transition = t.clone(e.ssFallback);
	} else if (e.transition = t, e.type === W && d(e.children)) {
		let n = Fi(e.children, !1);
		n && Sr(n, t);
	}
}
function Cr(e, t = !1, n) {
	let r = [], i = 0;
	for (let a = 0; a < e.length; a++) {
		let o = e[a], s = n == null ? o.key : String(n) + String(o.key == null ? a : o.key);
		o.type === W ? (o.patchFlag & 128 && i++, r = r.concat(Cr(o.children, t, s))) : (t || o.type !== G) && r.push(s == null ? o : Pa(o, { key: s }));
	}
	if (i > 1) for (let e = 0; e < r.length; e++) r[e].patchFlag = -2;
	return r;
}
function wr(e) {
	if (e.component) return wr(e.component.subTree);
	if (e.type === W) {
		let t = d(e.children) && Fi(e.children, !1);
		return t ? wr(t) : void 0;
	}
	if (e.type !== G) return e;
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
	let s = a.shapeFlag & 4 ? so(a.component) : a.el, l = o ? null : s, { i: f, r: p } = e, m = n && n.r, _ = f.refs === t ? f.refs = {} : f.refs, v = f.setupState, y = /* @__PURE__ */ L(v), b = v === t ? i : (e) => !Dr(_, e) && u(y, e), x = (e, t) => !(t && Dr(_, t));
	if (m != null && m !== p) {
		if (Ar(n), g(m)) _[m] = null, b(m) && (v[m] = null);
		else if (/* @__PURE__ */ R(m)) {
			let e = n;
			x(m, e.k) && (m.value = null), e.k && (_[e.k] = null);
		}
	}
	if (h(p)) _n(p, f, 12, [l, _]);
	else {
		let t = g(p), n = /* @__PURE__ */ R(p);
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
				t.id = -1, Or.set(e, t), U(t, r);
			} else Ar(e), i();
		}
	}
}
function Ar(e) {
	let t = Or.get(e);
	t && (t.flags |= 8, Or.delete(e));
}
se().requestIdleCallback, se().cancelIdleCallback;
var jr = (e) => !!e.type.__asyncLoader, Mr = (e) => e.type.__isKeepAlive;
function Nr(e, t) {
	Fr(e, "a", t);
}
function Pr(e, t) {
	Fr(e, "da", t);
}
function Fr(e, t, n = X) {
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
function Lr(e, t, n = X, r = !1) {
	if (n) {
		let i = n[e] || (n[e] = []), a = t.__weh ||= (...r) => {
			Ke();
			let i = Xa(n), a = vn(t, n, e, r);
			return i(), qe(), a;
		};
		return r ? i.unshift(a) : i.push(a), a;
	}
}
var Rr = (e) => (t, n = X) => {
	$a && e !== "sp" || Lr(e, (...e) => t(...e), n);
}, zr = Rr("bm"), Br = Rr("m"), Vr = Rr("bu"), Hr = Rr("u"), Ur = Rr("bum"), Wr = Rr("um"), Gr = Rr("sp"), Kr = Rr("rtg"), qr = Rr("rtc");
function Jr(e, t = X) {
	Lr("ec", e, t);
}
var Yr = "components", Xr = /* @__PURE__ */ Symbol.for("v-ndc");
function Zr(e) {
	return g(e) ? Qr(Yr, e, !1) || e : e || Xr;
}
function Qr(e, t, n = !0, r = !1) {
	let i = V || X;
	if (i) {
		let n = i.type;
		if (e === Yr) {
			let e = co(n, !1);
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
		let n = o && /* @__PURE__ */ Wt(e), r = !1, s = !1;
		n && (r = !/* @__PURE__ */ Kt(e), s = /* @__PURE__ */ Gt(e), e = ot(e)), i = Array(e.length);
		for (let n = 0, o = e.length; n < o; n++) i[n] = t(r ? s ? Xt(Yt(e[n])) : Yt(e[n]) : e[n], n, void 0, a && a[n]);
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
	if (n ??= {}, V.ce || V.parent && jr(V.parent) && V.parent.ce) {
		let e = a != null && n.key == null ? s({}, n, { key: a }) : n, i = Object.keys(e).length > 0;
		return t !== "default" && (e.name = t), K(), Da(W, null, [Y("slot", e, r && r())], i ? -2 : 64);
	}
	let o = e[t];
	o && o._c && (o._d = !1);
	let c = xa.length;
	K();
	let l;
	try {
		let i = o && ni(o(n)), s = n.key || a || i && i.key;
		l = Da(W, { key: (s && !_(s) ? s : `_${t}`) + (!i && r ? "_fb" : "") }, i || (r ? r() : []), i && e._ === 1 ? 64 : -2);
	} catch (e) {
		for (let e = xa.length; e > c; e--) Ca();
		throw e;
	} finally {
		o && o._c && (o._d = !0);
	}
	return !i && l.scopeId && (l.slotScopeIds = [l.scopeId + "-s"]), l;
}
function ni(e) {
	return e.some((e) => !Oa(e) || !(e.type === G || e.type === W && !ni(e.children))) ? e : null;
}
var ri = (e) => e ? Qa(e) ? so(e) : ri(e.parent) : null, ii = /* @__PURE__ */ s(/* @__PURE__ */ Object.create(null), {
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
		An(e.update);
	},
	$nextTick: (e) => e.n ||= On.bind(e.proxy),
	$watch: (e) => Xn.bind(e)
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
		if (d) return n === "$attrs" && I(e.attrs, "get", ""), d(e);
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
	let t = qa();
	return t.setupContext ||= oo(t);
}
function li(e) {
	return d(e) ? e.reduce((e, t) => (e[t] = null, e), {}) : e;
}
var ui = !0;
function di(e) {
	let t = hi(e), n = e.proxy, i = e.ctx;
	ui = !1, t.beforeCreate && pi(t.beforeCreate, e, "bc");
	let { data: a, computed: o, methods: s, watch: c, provide: l, inject: u, created: f, beforeMount: p, mounted: m, beforeUpdate: g, updated: _, activated: y, deactivated: b, beforeDestroy: x, beforeUnmount: S, destroyed: C, unmounted: w, render: T, renderTracked: E, renderTriggered: D, errorCaptured: O, serverPrefetch: k, expose: A, inheritAttrs: j, components: ee, directives: te, filters: ne } = t;
	if (u && fi(u, i, null), s) for (let e in s) {
		let t = s[e];
		h(t) && (i[e] = t.bind(n));
	}
	if (a) {
		let t = a.call(n, n);
		v(t) && (e.data = /* @__PURE__ */ Bt(t));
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
			Wn(t, e[t]);
		});
	}
	f && pi(f, e, "c");
	function M(e, t) {
		d(t) ? t.forEach((t) => e(t.bind(n))) : t && e(t.bind(n));
	}
	if (M(zr, p), M(Br, m), M(Vr, g), M(Hr, _), M(Nr, y), M(Pr, b), M(Jr, O), M(qr, E), M(Kr, D), M(Ur, S), M(Wr, w), M(Gr, k), d(A)) {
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
		i = v(r) ? "default" in r ? H(r.from || n, r.default, !0) : H(r.from || n) : H(r), /* @__PURE__ */ R(i) ? Object.defineProperty(t, n, {
			enumerable: !0,
			configurable: !0,
			get: () => i.value,
			set: (e) => i.value = e
		}) : t[n] = i;
	}
}
function pi(e, t, n) {
	vn(d(e) ? e.map((e) => e.bind(t.proxy)) : e.bind(t.proxy), t, n);
}
function mi(e, t, n, r) {
	let i = r.includes(".") ? Zn(n, r) : () => n[r];
	if (g(e)) {
		let n = t[e];
		h(n) && Jn(i, n);
	} else if (h(e)) Jn(i, e.bind(n));
	else if (v(e)) {
		if (d(e)) e.forEach((e) => mi(e, t, n, r));
		else {
			let r = h(e.handler) ? e.handler.bind(n) : t[e.handler];
			h(r) && Jn(i, r, e);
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
			version: fo,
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
					let u = l._ceVNode || Y(n, r);
					return u.appContext = i, s === !0 ? s = "svg" : s === !1 && (s = void 0), o && t ? t(u, a) : e(u, a, s), c = !0, l._container = a, a.__vue_app__ = l, so(u.component);
				}
			},
			onUnmount(e) {
				o.push(e);
			},
			unmount() {
				c && (vn(o, l._instance, 16), e(null, l._container), delete l._container.__vue_app__);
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
	s && (s.trim && (a = r.map((e) => g(e) ? e.trim() : e)), s.number && (a = a.map(ie)));
	let c, l = i[c = te(n)] || i[c = te(k(n))];
	!l && o && (l = i[c = te(j(n))]), l && vn(l, e, 6, a);
	let u = i[c + "Once"];
	if (u) {
		if (!e.emitted) e.emitted = {};
		else if (e.emitted[c]) return;
		e.emitted[c] = !0, vn(u, e, 6, a);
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
	let { type: t, vnode: n, proxy: r, withProxy: i, propsOptions: [a], slots: s, attrs: c, emit: l, render: u, renderCache: d, props: f, data: p, setupState: m, ctx: h, inheritAttrs: g } = e, _ = Bn(e), v, y;
	try {
		if (n.shapeFlag & 4) {
			let e = i || r, t = e;
			v = Ra(u.call(t, e, d, f, m, p, h)), y = c;
		} else {
			let e = t;
			v = Ra(e.length > 1 ? e(f, {
				attrs: c,
				slots: s,
				emit: l
			}) : e(f, null)), y = t.props ? c : Ii(c);
		}
	} catch (t) {
		xa.length = 0, yn(t, e, 1), v = Y(G);
	}
	let b = v;
	if (y && g !== !1) {
		let e = Object.keys(y), { shapeFlag: t } = b;
		e.length && t & 7 && (a && e.some(o) && (y = Li(y, a)), b = Pa(b, y, !1, !0));
	}
	return n.dirs && (b = Pa(b, null, !1, !0), b.dirs = b.dirs ? b.dirs.concat(n.dirs) : n.dirs), n.transition && Sr(er(b.type) && xr(b) || b, n.transition), v = b, Bn(_), v;
}
function Fi(e, t = !0) {
	let n;
	for (let t = 0; t < e.length; t++) {
		let r = e[t];
		if (Oa(r)) {
			if (r.type !== G || r.children === "v-if") {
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
	return n === "style" && v(r) && v(i) ? !be(r, i) : r !== i;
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
	e.props = n ? r ? i : /* @__PURE__ */ Vt(i) : e.type.props ? i : a, e.attrs = a;
}
function Ki(e, t, n, r) {
	let { props: i, attrs: a, vnode: { patchFlag: o } } = e, s = /* @__PURE__ */ L(i), [c] = e.propsOptions, l = !1;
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
	l && rt(e.attrs, "set", "");
}
function qi(e, n, r, i) {
	let [a, o] = e.propsOptions, s = !1, c;
	if (n) for (let t in n) {
		if (T(t)) continue;
		let l = n[t], d;
		a && u(a, d = k(t)) ? !o || !o.includes(d) ? r[d] = l : (c ||= {})[d] = l : Ni(e.emitsOptions, t) || t in i && l === i[t] || (i[t] = l, s = !0);
	}
	if (o) {
		let n = /* @__PURE__ */ L(r), i = c || t;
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
					let o = Xa(i);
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
var Qi = (e) => e === "_" || e === "_ctx" || e === "$stable", $i = (e) => d(e) ? e.map(Ra) : [Ra(e)], ea = (e, t, n) => {
	if (t._n) return t;
	let r = Vn((...e) => $i(t(...e)), n);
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
		e ? (ra(r, t, n), n && re(r, "_", e, !0)) : ta(t, r);
	} else t && na(e, t);
}, aa = (e, n, r) => {
	let { vnode: i, slots: a } = e, o = !0, s = t;
	if (i.shapeFlag & 32) {
		let e = n._;
		e ? r && e === 1 ? o = !1 : ra(a, n, r) : (o = !n.$stable, ta(n, a)), s = n;
	} else n && (na(e, n), s = { default: 1 });
	if (o) for (let e in a) !Qi(e) && s[e] == null && delete a[e];
}, U = va;
function oa(e) {
	return sa(e);
}
function sa(e, i) {
	let a = se();
	a.__VUE__ = !0;
	let { insert: o, remove: s, patchProp: c, createElement: l, createText: u, createComment: d, setText: f, setElementText: p, parentNode: m, nextSibling: h, setScopeId: g = r, insertStaticContent: _ } = e, v = (e, t, r, i = null, a = null, o = null, s = void 0, c = null, l = !!t.dynamicChildren) => {
		if (e === t) return;
		e && !ka(e, t) && (i = he(e), de(e, a, o, !0), e = null), t.patchFlag === -2 && (l = !1, t.dynamicChildren = null), t.dynamicChildren && e && e.dynamicChildren && e.dynamicChildren.hasOnce && (t.dynamicChildren === n && (t.dynamicChildren = []), t.dynamicChildren.hasOnce = !0);
		let { type: u, ref: d, shapeFlag: f } = t;
		switch (u) {
			case ya:
				y(e, t, r, i);
				break;
			case G:
				b(e, t, r, i);
				break;
			case ba:
				e ?? x(t, r, i, s);
				break;
			case W:
				ee(e, t, r, i, a, o, s, c, l);
				break;
			default: f & 1 ? w(e, t, r, i, a, o, s, c, l) : f & 6 ? te(e, t, r, i, a, o, s, c, l) : (f & 64 || f & 128) && u.process(e, t, r, i, a, o, s, c, l, _e);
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
		if (d = e.el = l(e.type, a, m && m.is, m), h & 8 ? p(d, e.children) : h & 16 && O(e.children, d, null, r, i, ca(e, a), s, u), _ && Un(e, null, r, "created"), D(d, e, e.scopeId, s, r), m) {
			for (let e in m) e !== "value" && !T(e) && c(d, e, null, m[e], a, r);
			"value" in m && c(d, "value", null, m.value, a), (f = m.onVnodeBeforeMount) && Ha(f, r, e);
		}
		_ && Un(e, null, r, "beforeMount");
		let v = ua(i, g);
		v ? g.beforeEnter(d) : g && !g.persisted && (d[_a] = !0), o(d, t, n), ((f = m && m.onVnodeMounted) || v || _) && U(() => {
			try {
				f && Ha(f, r, e), v && g.enter(d), _ && Un(e, null, r, "mounted");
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
			let c = e[l] = s ? za(e[l]) : Ra(e[l]);
			v(null, c, t, n, r, i, a, o, s);
		}
	}, k = (e, n, r, i, a, o, s) => {
		let l = n.el = e.el, { patchFlag: u, dynamicChildren: d, dirs: f } = n;
		u |= e.patchFlag & 16;
		let m = e.props || t, h = n.props || t, g;
		if (r && la(r, !1), (g = h.onVnodeBeforeUpdate) && Ha(g, r, n, e), f && Un(n, e, r, "beforeUpdate"), r && la(r, !0), d && (!e.dynamicChildren || e.dynamicChildren.length !== d.length) && (u = 0, s = !1, d = null), (m.innerHTML && h.innerHTML == null || m.textContent && h.textContent == null) && p(l, ""), d ? A(e.dynamicChildren, d, l, r, i, ca(n, a), o) : s || oe(e, n, l, null, r, i, ca(n, a), o, !1), u > 0) {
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
		((g = h.onVnodeUpdated) || f) && U(() => {
			g && Ha(g, r, n, e), f && Un(n, e, r, "updated");
		}, i);
	}, A = (e, t, n, r, i, a, o) => {
		for (let s = 0; s < t.length; s++) {
			let c = e[s], l = t[s], u = c.el || ha(c), d = u && (c.type === W || !ka(c, l) || c.shapeFlag & 198) ? m(u) : n;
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
		h && (c = c ? c.concat(h) : h), e == null ? (o(d, n, r), o(f, n, r), O(t.children || [], n, f, i, a, s, c, l)) : p > 0 && p & 64 && m && e.dynamicChildren && e.dynamicChildren.length === m.length ? (A(e.dynamicChildren, m, n, i, a, s, c), (t.key != null || i && t === i.subTree) && da(e, t, !0)) : oe(e, t, n, f, i, a, s, c, l);
	}, te = (e, t, n, r, i, a, o, s, c) => {
		t.slotScopeIds = s, e == null ? t.shapeFlag & 512 ? i.ctx.activate(t, n, r, o, c) : ne(t, n, r, i, a, o, c) : re(e, t, c);
	}, ne = (e, t, n, r, i, a, o) => {
		let s = e.component = Ka(e, r, i);
		if (Mr(e) && (s.ctx.renderer = _e), eo(s, !1, o), s.asyncDep) {
			if (i && i.registerDep(s, ie, o, a), !e.el) {
				let r = s.subTree = Y(G);
				b(null, r, t, n), e.placeholder = r.el;
			}
		} else ie(s, e, t, n, i, a, o);
	}, re = (e, t, n) => {
		let r = t.component = e.component;
		if (Ri(e, t, n)) {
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
					let n = pa(e);
					if (n) {
						t && (t.el = c.el, ae(e, t, o)), n.asyncDep.then(() => {
							let t = () => {
								e.job.flags & 8 || (i && i.pendingBranch ? U(t, i) : l());
							};
							t.flags = 48, U(t, i);
						});
						return;
					}
				}
				let u = t, d;
				la(e, !1), t ? (t.el = c.el, ae(e, t, o)) : t = c, n && M(n), (d = t.props && t.props.onVnodeBeforeUpdate) && Ha(d, s, t, c), la(e, !0);
				let f = Pi(e), p = e.subTree;
				e.subTree = f, v(p, f, m(p.el || ha(p)), he(p), e, i, a), t.el = f.el, u === null && Vi(e, f.el), r && U(r, i), (d = t.props && t.props.onVnodeUpdated) && U(() => Ha(d, s, t, c), i);
			} else {
				let o, { el: s, props: c } = t, { bm: l, m: u, parent: d, root: f, type: p } = e, m = jr(t);
				if (la(e, !1), l && M(l), !m && (o = c && c.onVnodeBeforeMount) && Ha(o, d, t), la(e, !0), s && ye) {
					let t = () => {
						e.subTree = Pi(e), ye(s, e.subTree, e, i, null);
					};
					m && p.__asyncHydrate ? p.__asyncHydrate(s, e, t) : t();
				} else {
					f.ce && f.ce._hasShadowRoot() && f.ce._injectChildStyle(p, e.parent ? e.parent.type : void 0);
					let o = e.subTree = Pi(e);
					v(null, o, n, r, e, i, a), t.el = o.el;
				}
				if (u && U(u, i), !m && (o = c && c.onVnodeMounted)) {
					let e = t;
					U(() => Ha(o, d, e), i);
				}
				(t.shapeFlag & 256 || d && jr(d.vnode) && d.vnode.shapeFlag & 256) && e.a && U(e.a, i), e.isMounted = !0, t = n = r = null;
			}
		};
		e.scope.on();
		let c = e.effect = new je(s);
		e.scope.off();
		let l = e.update = c.run.bind(c), u = e.job = c.runIfDirty.bind(c);
		u.i = e, u.id = e.uid, c.scheduler = () => An(u), la(e, !0), l();
	}, ae = (e, t, n) => {
		t.component = e;
		let r = e.vnode.props;
		e.vnode = t, e.next = null, Ki(e, t.props, r, n), aa(e, t.children, n), Ke(), Nn(e), qe();
	}, oe = (e, t, n, r, i, a, o, s, c = !1) => {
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
			let n = t[p] = l ? za(t[p]) : Ra(t[p]);
			v(e[p], n, r, null, a, o, s, c, l);
		}
		u > d ? me(e, a, o, !0, !1, f) : O(t, r, i, a, o, s, c, l, f);
	}, le = (e, t, r, i, a, o, s, c, l) => {
		let u = 0, d = t.length, f = e.length - 1, p = d - 1;
		for (; u <= f && u <= p;) {
			let n = e[u], i = t[u] = l ? za(t[u]) : Ra(t[u]);
			if (ka(n, i)) v(n, i, r, null, a, o, s, c, l);
			else break;
			u++;
		}
		for (; u <= f && u <= p;) {
			let n = e[f], i = t[p] = l ? za(t[p]) : Ra(t[p]);
			if (ka(n, i)) v(n, i, r, null, a, o, s, c, l);
			else break;
			f--, p--;
		}
		if (u > f) {
			if (u <= p) {
				let e = p + 1, n = e < d ? t[e].el : i;
				for (; u <= p;) v(null, t[u] = l ? za(t[u]) : Ra(t[u]), r, n, a, o, s, c, l), u++;
			}
		} else if (u > p) for (; u <= f;) de(e[u], a, o, !0), u++;
		else {
			let m = u, h = u, g = /* @__PURE__ */ new Map();
			for (u = h; u <= p; u++) {
				let e = t[u] = l ? za(t[u]) : Ra(t[u]);
				e.key != null && g.set(e.key, u);
			}
			let _, y = 0, b = p - h + 1, x = !1, S = 0, C = Array(b);
			for (u = 0; u < b; u++) C[u] = 0;
			for (u = m; u <= f; u++) {
				let n = e[u];
				if (y >= b) {
					de(n, a, o, !0);
					continue;
				}
				let i;
				if (n.key != null) i = g.get(n.key);
				else for (_ = h; _ <= p; _++) if (C[_ - h] === 0 && ka(n, t[_])) {
					i = _;
					break;
				}
				i === void 0 ? de(n, a, o, !0) : (C[i - h] = u + 1, i >= S ? S = i : x = !0, v(n, t[i], r, null, a, o, s, c, l), y++);
			}
			let w = x ? fa(C) : n;
			for (_ = w.length - 1, u = b - 1; u >= 0; u--) {
				let e = h + u, n = t[e], f = t[e + 1], p = e + 1 < d ? f.el || ha(f) : i;
				C[u] === 0 ? v(null, n, r, p, a, o, s, c, l) : x && (_ < 0 || u !== w[_] ? ue(n, r, p, 2) : _--);
			}
		}
	}, ue = (e, t, n, r, i = null) => {
		let { el: a, type: c, transition: l, children: u, shapeFlag: d } = e;
		if (d & 6) ue(e.component.subTree, t, n, r);
		else if (d & 128) e.suspense.move(t, n, r);
		else if (d & 64) c.move(e, t, n, _e);
		else if (c === W) {
			o(a, t, n);
			for (let e = 0; e < u.length; e++) ue(u[e], t, n, r);
			o(e.anchor, t, n);
		} else if (c === ba) S(e, t, n);
		else if (r !== 2 && d & 1 && l) {
			if (r === 0) l.persisted && !a[dr] ? o(a, t, n) : (l.beforeEnter(a), o(a, t, n), U(() => l.enter(a), i));
			else {
				let { leave: r, delayLeave: i, afterLeave: c } = l, u = () => {
					e.ctx.isUnmounted ? s(a) : o(a, t, n);
				}, d = () => {
					let e = a._isLeaving || !!a[dr];
					a._isLeaving && a[dr](!0), l.persisted && !e ? u() : r(a, () => {
						u(), c && c();
					});
				};
				i ? i(a, u, d) : d();
			}
		} else o(a, t, n);
	}, de = (e, t, n, r = !1, i = !1) => {
		let { type: a, props: o, ref: s, children: c, dynamicChildren: l, shapeFlag: u, patchFlag: d, dirs: f, cacheIndex: p, memo: m } = e;
		if ((d === -2 || l && l.hasOnce) && (i = !1), s != null && (Ke(), kr(s, null, n, e, !0), qe()), p == null || e.ctx && e.ctx !== t || (t.renderCache[p] = void 0), u & 256 && t.ctx.deactivate(e)) return;
		let h = u & 1 && f, g = !jr(e), _;
		if (g && (_ = o && o.onVnodeBeforeUnmount) && Ha(_, t, e), u & 6) pe(e.component, n, r);
		else {
			if (u & 128) {
				e.suspense.unmount(n, r);
				return;
			}
			h && Un(e, null, t, "beforeUnmount"), u & 64 ? e.type.remove(e, t, n, _e, r) : l && !l.hasOnce && (a !== W || d > 0 && d & 64) ? me(l, t, n, !1, !0) : (a === W && d & 384 || !i && u & 16) && me(c, t, n), r && fe(e);
		}
		let v = m != null && p == null;
		(g && (_ = o && o.onVnodeUnmounted) || h || v) && U(() => {
			_ && Ha(_, t, e), h && Un(e, null, t, "unmounted"), v && (e.el = null);
		}, n);
	}, fe = (e) => {
		let { type: t, el: n, anchor: r, transition: i } = e, a = t === W;
		if (a && !i) {
			N(n, r);
			return;
		}
		if (t === ba) {
			C(e), i && !i.persisted && i.afterLeave && i.afterLeave();
			return;
		}
		let o = a ? wr(e) : e, c = () => {
			a ? m(n) && N(n, r) : s(n), i && !i.persisted && i.afterLeave && i.afterLeave();
		};
		if (o && o.shapeFlag & 1 && i && !i.persisted) {
			let { leave: e, delayLeave: t } = i, n = o.el, r = () => e(n, c);
			t ? t(n, c, r) : r();
		} else c();
	}, N = (e, t) => {
		let n;
		for (; e !== t;) n = h(e), s(e), e = n;
		s(t);
	}, pe = (e, t, n) => {
		let { bum: r, scope: i, job: a, subTree: o, um: s, m: c, a: l } = e;
		ma(c), ma(l), r && M(r), i.stop(), a ? (a.flags |= 8, de(o, e, t, n)) : o && (o.transition = e.vnode.transition, de(o, e, t, n)), s && U(s, t);
		let u = () => {
			e.isUnmounted = !0;
		};
		u.flags = 16, U(u, t);
	}, me = (e, t, n, r = !1, i = !1, a = 0) => {
		for (let o = a; o < e.length; o++) de(e[o], t, n, r, i);
	}, he = (e) => {
		if (e.shapeFlag & 6) return he(e.component.subTree);
		if (e.shapeFlag & 128) return e.suspense.next();
		let t = h(e.anchor || e.el), n = t && t[$n];
		return n ? h(n) : t;
	}, ge = (e, t, n) => {
		In(() => {
			e == null ? t._vnode && de(t._vnode, null, null, !0) : v(t._vnode || null, e, t, null, null, null, n), t._vnode = e;
		}, e && t._vnode ? void 0 : e && e.component ? e.component.uid : Ga());
	}, _e = {
		p: v,
		um: de,
		m: ue,
		r: fe,
		mt: ne,
		mc: O,
		pc: oe,
		pbc: A,
		n: he,
		o: e
	}, ve, ye;
	return i && ([ve, ye] = i(_e)), {
		render: ge,
		hydrate: ve,
		createApp: Di(ge, ve)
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
		a.shapeFlag & 1 && !a.dynamicChildren && ((a.patchFlag <= 0 || a.patchFlag === 32) && (a = i[e] = za(i[e]), a.el = t.el), !n && a.patchFlag !== -2 && da(t, a)), a.type === ya && (a.patchFlag === -1 && (a = i[e] = za(a)), a.el = t.el), a.type === G && !a.el && (a.el = t.el);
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
	t && t.pendingBranch ? d(e) ? t.effects.push(...e) : t.effects.push(e) : Mn(e);
}
var W = /* @__PURE__ */ Symbol.for("v-fgt"), ya = /* @__PURE__ */ Symbol.for("v-txt"), G = /* @__PURE__ */ Symbol.for("v-cmt"), ba = /* @__PURE__ */ Symbol.for("v-stc"), xa = [], Sa = null;
function K(e = !1) {
	xa.push(Sa = e ? null : []);
}
function Ca() {
	xa.pop(), Sa = xa[xa.length - 1] || null;
}
var wa = 1;
function Ta(e, t = !1) {
	wa += e, e < 0 && Sa && t && (Sa.hasOnce = !0);
}
function Ea(e) {
	return e.dynamicChildren = wa > 0 ? Sa || n : null, Ca(), wa > 0 && Sa && Sa.push(e), e;
}
function q(e, t, n, r, i, a) {
	return Ea(J(e, t, n, r, i, a, !0));
}
function Da(e, t, n, r, i) {
	return Ea(Y(e, t, n, r, i, !0));
}
function Oa(e) {
	return e ? e.__v_isVNode === !0 : !1;
}
function ka(e, t) {
	return e.type === t.type && e.key === t.key;
}
var Aa = ({ key: e }) => e ?? null, ja = ({ ref: e, ref_key: t, ref_for: n }) => (typeof e == "number" && (e = "" + e), e == null ? null : g(e) || /* @__PURE__ */ R(e) || h(e) ? {
	i: V,
	r: e,
	k: t,
	f: !!n
} : e);
function J(e, t = null, n = null, r = 0, i = null, a = e === W ? 0 : 1, o = !1, s = !1) {
	let c = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e,
		props: t,
		key: t && Aa(t),
		ref: t && ja(t),
		scopeId: zn,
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
		ctx: V
	};
	return s ? (Ba(c, n), a & 128 && e.normalize(c)) : n && (c.shapeFlag |= g(n) ? 8 : 16), wa > 0 && !o && Sa && (c.patchFlag > 0 || a & 6) && c.patchFlag !== 32 && Sa.push(c), c;
}
var Y = Ma;
function Ma(e, t = null, n = null, r = 0, i = null, a = !1) {
	if (e && e !== Xr || (e = G), Oa(e)) {
		let r = Pa(e, t, !0);
		return n && Ba(r, n), wa > 0 && !a && Sa && (r.shapeFlag & 6 ? Sa[Sa.indexOf(e)] = r : Sa.push(r)), r.patchFlag = -2, r;
	}
	if (lo(e) && (e = e.__vccOpts), t) {
		t = Na(t);
		let { class: e, style: n } = t;
		e && !g(e) && (t.class = N(e)), v(n) && (/* @__PURE__ */ qt(n) && !d(n) && (n = s({}, n)), t.style = ce(n));
	}
	let o = g(e) ? 1 : ga(e) ? 128 : er(e) ? 64 : v(e) ? 4 : h(e) ? 2 : 0;
	return J(e, t, n, r, i, o, a, !0);
}
function Na(e) {
	return e ? /* @__PURE__ */ qt(e) ? s({}, e) : Wi(e) ? s({}, e[io] || e) : e : null;
}
function Pa(e, t, n = !1, r = !1) {
	let { props: i, ref: a, patchFlag: o, children: s, transition: c } = e, l = t ? Va(i || {}, t) : i, u = {
		__v_isVNode: !0,
		__v_skip: !0,
		type: e.type,
		props: l,
		key: l && Aa(l),
		ref: t && t.ref ? n && a ? d(a) ? a.concat(ja(t)) : [a, ja(t)] : ja(t) : a,
		scopeId: e.scopeId,
		slotScopeIds: e.slotScopeIds,
		children: s,
		target: e.target,
		targetStart: e.targetStart,
		targetAnchor: e.targetAnchor,
		staticCount: e.staticCount,
		shapeFlag: e.shapeFlag,
		patchFlag: t && e.type !== W ? o === -1 ? 16 : o | 16 : o,
		dynamicProps: e.dynamicProps,
		dynamicChildren: e.dynamicChildren,
		appContext: e.appContext,
		dirs: e.dirs,
		transition: c,
		component: e.component,
		suspense: e.suspense,
		ssContent: e.ssContent && Pa(e.ssContent),
		ssFallback: e.ssFallback && Pa(e.ssFallback),
		placeholder: e.placeholder,
		el: e.el,
		anchor: e.anchor,
		ctx: e.ctx,
		ce: e.ce,
		cacheIndex: e.cacheIndex
	};
	return c && r && Sr(u, c.clone(u)), u;
}
function Fa(e = " ", t = 0) {
	return Y(ya, null, e, t);
}
function Ia(e, t) {
	let n = Y(ba, null, e);
	return n.staticCount = t, n;
}
function La(e = "", t = !1) {
	return t ? (K(), Da(G, null, e)) : Y(G, null, e);
}
function Ra(e) {
	return e == null || typeof e == "boolean" ? Y(G) : d(e) ? Y(W, null, e.slice()) : Oa(e) ? za(e) : Y(ya, null, String(e));
}
function za(e) {
	return e.el === null && e.patchFlag !== -1 || e.memo ? e : Pa(e);
}
function Ba(e, t) {
	let n = 0, { shapeFlag: r } = e;
	if (t == null) t = null;
	else if (d(t)) n = 16;
	else if (typeof t == "object") {
		if (r & 65) {
			let n = t.default;
			n && (n._c && (n._d = !1), Ba(e, n()), n._c && (n._d = !0));
			return;
		}
		{
			n = 32;
			let r = t._;
			!r && !Wi(t) ? t._ctx = V : r === 3 && V && (V.slots._ === 1 ? t._ = 1 : (t._ = 2, e.patchFlag |= 1024));
		}
	} else if (h(t)) {
		if (r & 65) {
			Ba(e, { default: t });
			return;
		}
		t = {
			default: t,
			_ctx: V
		}, n = 32;
	} else t = String(t), r & 64 ? (n = 16, t = [Fa(t)]) : n = 8;
	e.children = t, e.shapeFlag |= n;
}
function Va(...e) {
	let t = {};
	for (let n = 0; n < e.length; n++) {
		let r = e[n];
		for (let e in r) if (e === "class") t.class !== r.class && (t.class = N([t.class, r.class]));
		else if (e === "style") t.style = ce([t.style, r.style]);
		else if (a(e)) {
			let n = t[e], i = r[e];
			i && n !== i && !(d(n) && n.includes(i)) ? t[e] = n ? [].concat(n, i) : i : i == null && n == null && !o(e) && (t[e] = i);
		} else e !== "" && (t[e] = r[e]);
	}
	return t;
}
function Ha(e, t, n, r = null) {
	vn(e, t, 7, [n, r]);
}
var Ua = /* @__PURE__ */ Ti(), Wa = 0;
function Ga() {
	return Wa;
}
function Ka(e, n, r) {
	let i = e.type, a = (n ? n.appContext : e.appContext) || Ua, o = {
		uid: Wa++,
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
		scope: new De(!0),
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
var X = null, qa = () => X || V, Ja, Ya;
{
	let e = se(), t = (t, n) => {
		let r;
		return (r = e[t]) || (r = e[t] = []), r.push(n), (e) => {
			r.length > 1 ? r.forEach((t) => t(e)) : r[0](e);
		};
	};
	Ja = t("__VUE_INSTANCE_SETTERS__", (e) => X = e), Ya = t("__VUE_SSR_SETTERS__", (e) => $a = e);
}
var Xa = (e) => {
	let t = X;
	return Ja(e), e.scope.on(), () => {
		e.scope.off(), Ja(t);
	};
}, Za = () => {
	X && X.scope.off(), Ja(null);
};
function Qa(e) {
	return e.vnode.shapeFlag & 4;
}
var $a = !1;
function eo(e, t = !1, n = !1) {
	t && Ya(t);
	let { props: r, children: i } = e.vnode, a = Qa(e);
	Gi(e, r, a, t), ia(e, i, n || t);
	let o = a ? to(e, t) : void 0;
	return t && Ya(!1), o;
}
function to(e, t) {
	let n = e.type;
	e.accessCache = /* @__PURE__ */ Object.create(null), e.proxy = new Proxy(e.ctx, oi);
	let { setup: r } = n;
	if (r) {
		Ke();
		let n = e.setupContext = r.length > 1 ? oo(e) : null, i = Xa(e), a = _n(r, e, 0, [e.props, n]), o = y(a);
		if (qe(), i(), (o || e.sp) && !jr(e) && Er(e), o) {
			if (a.then(Za, Za), t) return a.then((n) => {
				Ya(!0);
				try {
					no(e, n, t);
				} finally {
					Ya(!1);
				}
			}).catch((t) => {
				yn(t, e, 0, void 0, !0), e.ssrRender = (e, t) => t("<!---->");
			});
			e.asyncDep = a;
		} else no(e, a, t);
	} else ro(e, t);
}
function no(e, t, n) {
	h(t) ? e.type.__ssrInlineRender ? e.ssrRender = t : e.render = t : v(t) && (e.setupState = nn(t)), ro(e, n);
}
function ro(e, t, n) {
	let i = e.type;
	e.render ||= i.render || r;
	{
		let t = Xa(e);
		Ke();
		try {
			di(e);
		} finally {
			qe(), t();
		}
	}
}
var io = /* @__PURE__ */ Symbol(), ao = { get(e, t) {
	return I(e, "get", ""), t === io ? e : e[t];
} };
function oo(e) {
	return {
		attrs: new Proxy(e.attrs, ao),
		slots: e.slots,
		emit: e.emit,
		expose: (t) => {
			e.exposed = t || {};
		}
	};
}
function so(e) {
	return e.exposed ? e.exposeProxy ||= new Proxy(nn(Jt(e.exposed)), {
		get(t, n) {
			if (n in t) return t[n];
			if (n in ii) return ii[n](e);
		},
		has(e, t) {
			return t in e || t in ii;
		}
	}) : e.proxy;
}
function co(e, t = !0) {
	return h(e) ? e.displayName || e.name : e.name || t && e.__name;
}
function lo(e) {
	return h(e) && "__vccOpts" in e;
}
var Z = (e, t) => /* @__PURE__ */ un(e, t, $a);
function uo(e, t, n) {
	try {
		Ta(-1);
		let r = arguments.length;
		return r === 2 ? v(t) && !d(t) ? Oa(t) ? Y(e, null, [t]) : Y(e, t) : Y(e, null, t) : (r > 3 ? n = Array.prototype.slice.call(arguments, 2) : r === 3 && Oa(n) && (n = [n]), Y(e, t, n));
	} finally {
		Ta(1);
	}
}
var fo = "3.5.47", po = r, mo = void 0, ho = typeof window < "u" && window.trustedTypes;
if (ho) try {
	mo = /* @__PURE__ */ ho.createPolicy("vue", { createHTML: (e) => e });
} catch {}
var go = mo ? (e) => mo.createHTML(e) : (e) => e, _o = "http://www.w3.org/2000/svg", vo = "http://www.w3.org/1998/Math/MathML", yo = typeof document < "u" ? document : null, bo = yo && /* @__PURE__ */ yo.createElement("template"), xo = {
	insert: (e, t, n) => {
		t.insertBefore(e, n || null);
	},
	remove: (e) => {
		let t = e.parentNode;
		t && t.removeChild(e);
	},
	createElement: (e, t, n, r) => {
		let i = t === "svg" ? yo.createElementNS(_o, e) : t === "mathml" ? yo.createElementNS(vo, e) : n ? yo.createElement(e, { is: n }) : yo.createElement(e);
		return e === "select" && r && r.multiple != null && i.setAttribute("multiple", r.multiple), i;
	},
	createText: (e) => yo.createTextNode(e),
	createComment: (e) => yo.createComment(e),
	setText: (e, t) => {
		e.nodeValue = t;
	},
	setElementText: (e, t) => {
		e.textContent = t;
	},
	parentNode: (e) => e.parentNode,
	nextSibling: (e) => e.nextSibling,
	querySelector: (e) => yo.querySelector(e),
	setScopeId(e, t) {
		e.setAttribute(t, "");
	},
	insertStaticContent(e, t, n, r, i, a) {
		let o = n ? n.previousSibling : t.lastChild;
		if (i && (i === a || i.nextSibling)) for (; t.insertBefore(i.cloneNode(!0), n), i !== a && (i = i.nextSibling););
		else {
			bo.innerHTML = go(r === "svg" ? `<svg>${e}</svg>` : r === "mathml" ? `<math>${e}</math>` : e);
			let i = bo.content;
			if (r === "svg" || r === "mathml") {
				let e = i.firstChild;
				for (; e.firstChild;) i.appendChild(e.firstChild);
				i.removeChild(e);
			}
			t.insertBefore(i, n);
		}
		return [o ? o.nextSibling : t.firstChild, n ? n.previousSibling : t.lastChild];
	}
}, So = "transition", Co = "animation", wo = /* @__PURE__ */ Symbol("_vtc"), To = {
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
}, Eo = /* @__PURE__ */ s({}, hr, To), Do = /* @__PURE__ */ ((e) => (e.displayName = "Transition", e.props = Eo, e))((e, { slots: t }) => uo(_r, Ao(e), t)), Oo = (e, t = []) => {
	d(e) ? e.forEach((e) => e(...t)) : e && e(...t);
}, ko = (e) => e ? d(e) ? e.some((e) => e.length > 1) : e.length > 1 : !1;
function Ao(e) {
	let t = {};
	for (let n in e) n in To || (t[n] = e[n]);
	if (e.css === !1) return t;
	let { name: n = "v", type: r, duration: i, enterFromClass: a = `${n}-enter-from`, enterActiveClass: o = `${n}-enter-active`, enterToClass: c = `${n}-enter-to`, appearFromClass: l = a, appearActiveClass: u = o, appearToClass: d = c, leaveFromClass: f = `${n}-leave-from`, leaveActiveClass: p = `${n}-leave-active`, leaveToClass: m = `${n}-leave-to` } = e, h = jo(i), g = h && h[0], _ = h && h[1], { onBeforeEnter: v, onEnter: y, onEnterCancelled: b, onLeave: x, onLeaveCancelled: S, onBeforeAppear: C = v, onAppear: w = y, onAppearCancelled: T = b } = t, E = (e, t, n, r) => {
		e._enterResolve = void 0, e._enterCancelled = r, Po(e, t ? d : c), Po(e, t ? u : o), n && n();
	}, D = (e, t) => {
		e._leaveResolve = void 0, e._isLeaving = !1, Po(e, f), Po(e, m), Po(e, p), t && t();
	}, O = (e) => (t, n) => {
		let i = e ? w : y, o = () => {
			t._enterResolve === o && E(t, e, n);
		};
		t._enterResolve = o, Oo(i, [t, o]), Fo(() => {
			Po(t, e ? l : a), t._enterResolve === o && (No(t, e ? d : c), ko(i) || Lo(t, r, g, o));
		});
	};
	return s(t, {
		onBeforeEnter(e) {
			Oo(v, [e]), No(e, a), No(e, o);
		},
		onBeforeAppear(e) {
			Oo(C, [e]), No(e, l), No(e, u);
		},
		onEnter: O(!1),
		onAppear: O(!0),
		onLeave(e, t) {
			e._isLeaving = !0;
			let n = () => {
				e._leaveResolve === n && D(e, t);
			};
			e._leaveResolve = n, No(e, f), e._enterCancelled ? (No(e, p), Vo(e)) : (Vo(e), No(e, p)), Fo(() => {
				e._leaveResolve === n && (Po(e, f), No(e, m), ko(x) || Lo(e, r, _, n));
			}), Oo(x, [e, n]);
		},
		onEnterCancelled(e) {
			E(e, !1, void 0, !0), Oo(b, [e]);
		},
		onAppearCancelled(e) {
			E(e, !0, void 0, !0), Oo(T, [e]);
		},
		onLeaveCancelled(e) {
			D(e), Oo(S, [e]);
		}
	});
}
function jo(e) {
	if (e == null) return null;
	if (v(e)) return [Mo(e.enter), Mo(e.leave)];
	{
		let t = Mo(e);
		return [t, t];
	}
}
function Mo(e) {
	return ae(e);
}
function No(e, t) {
	t.split(/\s+/).forEach((t) => t && e.classList.add(t)), (e[wo] || (e[wo] = /* @__PURE__ */ new Set())).add(t);
}
function Po(e, t) {
	t.split(/\s+/).forEach((t) => t && e.classList.remove(t));
	let n = e[wo];
	n && (n.delete(t), n.size || (e[wo] = void 0));
}
function Fo(e) {
	requestAnimationFrame(() => {
		requestAnimationFrame(e);
	});
}
var Io = 0;
function Lo(e, t, n, r) {
	let i = e._endId = ++Io, a = () => {
		i === e._endId && r();
	};
	if (n != null) return setTimeout(a, n);
	let { type: o, timeout: s, propCount: c } = Ro(e, t);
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
function Ro(e, t) {
	let n = window.getComputedStyle(e), r = (e) => (n[e] || "").split(", "), i = r(`${So}Delay`), a = r(`${So}Duration`), o = zo(i, a), s = r(`${Co}Delay`), c = r(`${Co}Duration`), l = zo(s, c), u = null, d = 0, f = 0;
	t === So ? o > 0 && (u = So, d = o, f = a.length) : t === Co ? l > 0 && (u = Co, d = l, f = c.length) : (d = Math.max(o, l), u = d > 0 ? o > l ? So : Co : null, f = u ? u === So ? a.length : c.length : 0);
	let p = u === So && /\b(?:transform|all)(?:,|$)/.test(r(`${So}Property`).toString());
	return {
		type: u,
		timeout: d,
		propCount: f,
		hasTransform: p
	};
}
function zo(e, t) {
	for (; e.length < t.length;) e = e.concat(e);
	return Math.max(...t.map((t, n) => Bo(t) + Bo(e[n])));
}
function Bo(e) {
	return e === "auto" ? 0 : Number(e.slice(0, -1).replace(",", ".")) * 1e3;
}
function Vo(e) {
	return (e ? e.ownerDocument : document).body.offsetHeight;
}
function Ho(e, t, n) {
	let r = e[wo];
	r && (t = (t ? [t, ...r] : [...r]).join(" ")), t == null ? e.removeAttribute("class") : n ? e.setAttribute("class", t) : e.className = t;
}
var Uo = /* @__PURE__ */ Symbol("_vod"), Wo = /* @__PURE__ */ Symbol("_vsh"), Go = {
	name: "show",
	beforeMount(e, { value: t }, { transition: n }) {
		e[Uo] = e.style.display === "none" ? "" : e.style.display, n && t ? n.beforeEnter(e) : Ko(e, t);
	},
	mounted(e, { value: t }, { transition: n }) {
		n && t && n.enter(e);
	},
	updated(e, { value: t, oldValue: n }, { transition: r }) {
		!t != !n && (r ? t ? (r.beforeEnter(e), Ko(e, !0), r.enter(e)) : r.leave(e, () => {
			Ko(e, !1);
		}) : Ko(e, t));
	},
	beforeUnmount(e, { value: t }) {
		Ko(e, t);
	}
};
function Ko(e, t) {
	e.style.display = t ? e[Uo] : "none", e[Wo] = !t;
}
var qo = /* @__PURE__ */ Symbol(""), Jo = /(?:^|;)\s*display\s*:/;
function Yo(e, t, n) {
	let r = e.style, i = g(n), a = !1;
	if (n && !i) {
		if (t) {
			if (g(t)) for (let e of t.split(";")) {
				let t = e.slice(0, e.indexOf(":")).trim();
				n[t] ?? Zo(r, t, "");
			}
			else for (let e in t) n[e] ?? Zo(r, e, "");
		}
		for (let i in n) {
			i === "display" && (a = !0);
			let o = n[i];
			o == null ? Zo(r, i, "") : ts(e, i, !g(t) && t ? t[i] : void 0, o) || Zo(r, i, o);
		}
	} else if (i) {
		if (t !== n) {
			let e = r[qo];
			e && (n += ";" + e), r.cssText = n, a = Jo.test(n);
		}
	} else t && e.removeAttribute("style");
	Uo in e && (i && t === n || (e[Uo] = a ? r.display : ""), e[Wo] && (r.display = "none"));
}
var Xo = /\s*!important$/;
function Zo(e, t, n) {
	if (d(n)) n.forEach((n) => Zo(e, t, n));
	else if (n ??= "", t.startsWith("--")) Xo.test(n) ? e.setProperty(t, n.replace(Xo, ""), "important") : e.setProperty(t, n);
	else {
		let r = es(e, t);
		Xo.test(n) ? e.setProperty(j(r), n.replace(Xo, ""), "important") : e[r] = n;
	}
}
var Qo = [
	"Webkit",
	"Moz",
	"ms"
], $o = {};
function es(e, t) {
	let n = $o[t];
	if (n) return n;
	let r = k(t);
	if (r !== "filter" && r in e) return $o[t] = r;
	r = ee(r);
	for (let n = 0; n < Qo.length; n++) {
		let i = Qo[n] + r;
		if (i in e) return $o[t] = i;
	}
	return t;
}
function ts(e, t, n, r) {
	return e.tagName === "TEXTAREA" && (t === "width" || t === "height") && g(r) && n === r;
}
var ns = "http://www.w3.org/1999/xlink";
function rs(e, t, n, r, i, a = me(t)) {
	r && t.startsWith("xlink:") ? n == null ? e.removeAttributeNS(ns, t.slice(6, t.length)) : e.setAttributeNS(ns, t, n) : n == null || a && !he(n) ? e.removeAttribute(t) : e.setAttribute(t, a ? "" : _(n) ? String(n) : n);
}
function is(e, t, n, r, i) {
	if (t === "innerHTML" || t === "textContent") {
		n != null && (e[t] = t === "innerHTML" ? go(n) : n);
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
		r === "boolean" ? n = he(n) : n == null && r === "string" ? (n = "", o = !0) : r === "number" && (n = 0, o = !0);
	}
	try {
		e[t] = n;
	} catch {}
	o && e.removeAttribute(i || t);
}
function as(e, t, n, r) {
	e.addEventListener(t, n, r);
}
function os(e, t, n, r) {
	e.removeEventListener(t, n, r);
}
var ss = /* @__PURE__ */ Symbol("_vei");
function cs(e, t, n, r, i = null) {
	let a = e[ss] || (e[ss] = {}), o = a[t];
	if (r && o) o.value = r;
	else {
		let [n, s] = ds(t);
		r ? as(e, n, a[t] = hs(r, i), s) : o && (os(e, n, o, s), a[t] = void 0);
	}
}
var ls = /(Once|Passive|Capture)$/, us = /^on:?(?:Once|Passive|Capture)$/;
function ds(e) {
	let t, n;
	for (; (n = e.match(ls)) && !us.test(e);) t ||= {}, e = e.slice(0, e.length - n[1].length), t[n[1].toLowerCase()] = !0;
	return [e[2] === ":" ? e.slice(3) : j(e.slice(2)), t];
}
var fs = 0, ps = /* @__PURE__ */ Promise.resolve(), ms = () => fs ||= (ps.then(() => fs = 0), Date.now());
function hs(e, t) {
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
				e && vn(e, t, 5, a);
			}
		} else vn(r, t, 5, [e]);
	};
	return n.value = e, n.attached = ms(), n;
}
var gs = (e) => e.charCodeAt(0) === 111 && e.charCodeAt(1) === 110 && e.charCodeAt(2) > 96 && e.charCodeAt(2) < 123, _s = (e, t, n, r, i, s) => {
	let c = i === "svg";
	t === "class" ? Ho(e, r, c) : t === "style" ? Yo(e, n, r) : a(t) ? o(t) || cs(e, t, n, r, s) : (t[0] === "." ? (t = t.slice(1), 1) : t[0] === "^" ? (t = t.slice(1), 0) : vs(e, t, r, c)) ? (is(e, t, r), e.tagName.includes("-") || t !== "value" && t !== "checked" && t !== "selected" || rs(e, t, r, c, s, t !== "value")) : e._isVueCE && (ys(e, t) || e._def.__asyncLoader && (/[A-Z]/.test(t) || !g(r))) ? is(e, k(t), r, s, t) : (t === "true-value" ? e._trueValue = r : t === "false-value" && (e._falseValue = r), rs(e, t, r, c));
};
function vs(e, t, n, r) {
	if (r) return !!(t === "innerHTML" || t === "textContent" || t in e && gs(t) && h(n));
	if (t === "spellcheck" || t === "draggable" || t === "translate" || t === "autocorrect" || t === "sandbox" && e.tagName === "IFRAME" || t === "form" || t === "list" && e.tagName === "INPUT" || t === "type" && e.tagName === "TEXTAREA") return !1;
	if (t === "width" || t === "height") {
		let t = e.tagName;
		if (t === "IMG" || t === "VIDEO" || t === "CANVAS" || t === "SOURCE") return !1;
	}
	return gs(t) && g(n) ? !1 : t in e;
}
function ys(e, t) {
	let n = e._def.props;
	if (!n) return !1;
	let r = k(t);
	return Array.isArray(n) ? n.some((e) => k(e) === r) : Object.keys(n).some((e) => k(e) === r);
}
var bs = (e) => {
	let t = e.props["onUpdate:modelValue"] || !1;
	return d(t) ? (e) => M(t, e) : t;
}, xs = /* @__PURE__ */ Symbol("_assign"), Ss = {
	deep: !0,
	created(e, t, n) {
		e[xs] = bs(n), as(e, "change", () => {
			let t = e._modelValue, n = ws(e), r = e.checked, i = e[xs];
			if (d(t)) {
				let e = xe(t, n), a = e !== -1;
				if (r && !a) i(t.concat(n));
				else if (!r && a) {
					let n = [...t];
					n.splice(e, 1), i(n);
				}
			} else if (p(t)) {
				let e = new Set(t);
				r ? e.add(n) : e.delete(n), i(e);
			} else i(Ts(e, r));
		});
	},
	mounted: Cs,
	beforeUpdate(e, t, n) {
		e[xs] = bs(n), Cs(e, t, n);
	}
};
function Cs(e, { value: t, oldValue: n }, r) {
	e._modelValue = t;
	let i;
	if (d(t)) i = xe(t, r.props.value) > -1;
	else if (p(t)) i = t.has(r.props.value);
	else {
		if (t === n) return;
		i = be(t, Ts(e, !0));
	}
	e.checked !== i && (e.checked = i);
}
function ws(e) {
	return "_value" in e ? e._value : e.value;
}
function Ts(e, t) {
	let n = t ? "_trueValue" : "_falseValue";
	return n in e ? e[n] : t;
}
var Es = [
	"ctrl",
	"shift",
	"alt",
	"meta"
], Ds = {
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
	exact: (e, t) => Es.some((n) => e[`${n}Key`] && !t.includes(n))
}, Os = (e, t) => {
	if (!e) return e;
	let n = e._withMods ||= {}, r = t.join(".");
	return n[r] || (n[r] = ((n, ...r) => {
		for (let e = 0; e < t.length; e++) {
			let r = Ds[t[e]];
			if (r && r(n, t)) return;
		}
		return e(n, ...r);
	}));
}, ks = /* @__PURE__ */ s({ patchProp: _s }, xo), As;
function js() {
	return As ||= oa(ks);
}
var Ms = ((...e) => {
	let t = js().createApp(...e), { mount: n } = t;
	return t.mount = (e) => {
		let r = Ps(e);
		if (!r) return;
		let i = t._component;
		h(i) || i.render || i.template || (i.template = r.innerHTML), r.nodeType === 1 && (r.textContent = "");
		let a = n(r, !1, Ns(r));
		return r instanceof Element && (r.removeAttribute("v-cloak"), r.setAttribute("data-v-app", "")), a;
	}, t;
});
function Ns(e) {
	if (e instanceof SVGElement) return "svg";
	if (typeof MathMLElement == "function" && e instanceof MathMLElement) return "mathml";
}
function Ps(e) {
	return g(e) ? document.querySelector(e) : e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_freeGlobal.js
var Fs = typeof global == "object" && global && global.Object === Object && global, Is = typeof self == "object" && self && self.Object === Object && self, Ls = Fs || Is || Function("return this")(), Rs = Ls.Symbol, zs = Object.prototype, Bs = zs.hasOwnProperty, Vs = zs.toString, Hs = Rs ? Rs.toStringTag : void 0;
function Us(e) {
	var t = Bs.call(e, Hs), n = e[Hs];
	try {
		e[Hs] = void 0;
		var r = !0;
	} catch {}
	var i = Vs.call(e);
	return r && (t ? e[Hs] = n : delete e[Hs]), i;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_objectToString.js
var Ws = Object.prototype.toString;
function Gs(e) {
	return Ws.call(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseGetTag.js
var Ks = "[object Null]", qs = "[object Undefined]", Js = Rs ? Rs.toStringTag : void 0;
function Ys(e) {
	return e == null ? e === void 0 ? qs : Ks : Js && Js in Object(e) ? Us(e) : Gs(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isObjectLike.js
function Xs(e) {
	return typeof e == "object" && !!e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isSymbol.js
var Zs = "[object Symbol]";
function Qs(e) {
	return typeof e == "symbol" || Xs(e) && Ys(e) == Zs;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayMap.js
function $s(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length, i = Array(r); ++n < r;) i[n] = t(e[n], n, e);
	return i;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isArray.js
var ec = Array.isArray, tc = 1 / 0, nc = Rs ? Rs.prototype : void 0, rc = nc ? nc.toString : void 0;
function ic(e) {
	if (typeof e == "string") return e;
	if (ec(e)) return $s(e, ic) + "";
	if (Qs(e)) return rc ? rc.call(e) : "";
	var t = e + "";
	return t == "0" && 1 / e == -tc ? "-0" : t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isObject.js
function ac(e) {
	var t = typeof e;
	return e != null && (t == "object" || t == "function");
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/identity.js
function oc(e) {
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isFunction.js
var sc = "[object AsyncFunction]", cc = "[object Function]", lc = "[object GeneratorFunction]", uc = "[object Proxy]";
function dc(e) {
	if (!ac(e)) return !1;
	var t = Ys(e);
	return t == cc || t == lc || t == sc || t == uc;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_coreJsData.js
var fc = Ls["__core-js_shared__"], pc = function() {
	var e = /[^.]+$/.exec(fc && fc.keys && fc.keys.IE_PROTO || "");
	return e ? "Symbol(src)_1." + e : "";
}();
function mc(e) {
	return !!pc && pc in e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_toSource.js
var hc = Function.prototype.toString;
function gc(e) {
	if (e != null) {
		try {
			return hc.call(e);
		} catch {}
		try {
			return e + "";
		} catch {}
	}
	return "";
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsNative.js
var _c = /[\\^$.*+?()[\]{}|]/g, vc = /^\[object .+?Constructor\]$/, yc = Function.prototype, bc = Object.prototype, xc = yc.toString, Sc = bc.hasOwnProperty, Cc = RegExp("^" + xc.call(Sc).replace(_c, "\\$&").replace(/hasOwnProperty|(function).*?(?=\\\()| for .+?(?=\\\])/g, "$1.*?") + "$");
function wc(e) {
	return !ac(e) || mc(e) ? !1 : (dc(e) ? Cc : vc).test(gc(e));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getValue.js
function Tc(e, t) {
	return e?.[t];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getNative.js
function Ec(e, t) {
	var n = Tc(e, t);
	return wc(n) ? n : void 0;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_WeakMap.js
var Dc = Ec(Ls, "WeakMap"), Oc = Object.create, kc = function() {
	function e() {}
	return function(t) {
		if (!ac(t)) return {};
		if (Oc) return Oc(t);
		e.prototype = t;
		var n = new e();
		return e.prototype = void 0, n;
	};
}();
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_apply.js
function Ac(e, t, n) {
	switch (n.length) {
		case 0: return e.call(t);
		case 1: return e.call(t, n[0]);
		case 2: return e.call(t, n[0], n[1]);
		case 3: return e.call(t, n[0], n[1], n[2]);
	}
	return e.apply(t, n);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copyArray.js
function jc(e, t) {
	var n = -1, r = e.length;
	for (t ||= Array(r); ++n < r;) t[n] = e[n];
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_shortOut.js
var Mc = 800, Nc = 16, Pc = Date.now;
function Fc(e) {
	var t = 0, n = 0;
	return function() {
		var r = Pc(), i = Nc - (r - n);
		if (n = r, i > 0) {
			if (++t >= Mc) return arguments[0];
		} else t = 0;
		return e.apply(void 0, arguments);
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/constant.js
function Ic(e) {
	return function() {
		return e;
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_defineProperty.js
var Lc = function() {
	try {
		var e = Ec(Object, "defineProperty");
		return e({}, "", {}), e;
	} catch {}
}(), Rc = Fc(Lc ? function(e, t) {
	return Lc(e, "toString", {
		configurable: !0,
		enumerable: !1,
		value: Ic(t),
		writable: !0
	});
} : oc);
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayEach.js
function zc(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length; ++n < r && t(e[n], n, e) !== !1;);
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isIndex.js
var Bc = 0x1fffffffffffff, Vc = /^(?:0|[1-9]\d*)$/;
function Hc(e, t) {
	var n = typeof e;
	return t ??= Bc, !!t && (n == "number" || n != "symbol" && Vc.test(e)) && e > -1 && e % 1 == 0 && e < t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseAssignValue.js
function Uc(e, t, n) {
	t == "__proto__" && Lc ? Lc(e, t, {
		configurable: !0,
		enumerable: !0,
		value: n,
		writable: !0
	}) : e[t] = n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/eq.js
function Wc(e, t) {
	return e === t || e !== e && t !== t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_assignValue.js
var Gc = Object.prototype.hasOwnProperty;
function Kc(e, t, n) {
	var r = e[t];
	(!(Gc.call(e, t) && Wc(r, n)) || n === void 0 && !(t in e)) && Uc(e, t, n);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copyObject.js
function qc(e, t, n, r) {
	var i = !n;
	n ||= {};
	for (var a = -1, o = t.length; ++a < o;) {
		var s = t[a], c = r ? r(n[s], e[s], s, n, e) : void 0;
		c === void 0 && (c = e[s]), i ? Uc(n, s, c) : Kc(n, s, c);
	}
	return n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_overRest.js
var Jc = Math.max;
function Yc(e, t, n) {
	return t = Jc(t === void 0 ? e.length - 1 : t, 0), function() {
		for (var r = arguments, i = -1, a = Jc(r.length - t, 0), o = Array(a); ++i < a;) o[i] = r[t + i];
		i = -1;
		for (var s = Array(t + 1); ++i < t;) s[i] = r[i];
		return s[t] = n(o), Ac(e, this, s);
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isLength.js
var Xc = 0x1fffffffffffff;
function Zc(e) {
	return typeof e == "number" && e > -1 && e % 1 == 0 && e <= Xc;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isArrayLike.js
function Qc(e) {
	return e != null && Zc(e.length) && !dc(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isPrototype.js
var $c = Object.prototype;
function el(e) {
	var t = e && e.constructor;
	return e === (typeof t == "function" && t.prototype || $c);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseTimes.js
function tl(e, t) {
	for (var n = -1, r = Array(e); ++n < e;) r[n] = t(n);
	return r;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsArguments.js
var nl = "[object Arguments]";
function rl(e) {
	return Xs(e) && Ys(e) == nl;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isArguments.js
var il = Object.prototype, al = il.hasOwnProperty, ol = il.propertyIsEnumerable, sl = rl(function() {
	return arguments;
}()) ? rl : function(e) {
	return Xs(e) && al.call(e, "callee") && !ol.call(e, "callee");
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/stubFalse.js
function cl() {
	return !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isBuffer.js
var ll = typeof exports == "object" && exports && !exports.nodeType && exports, ul = ll && typeof module == "object" && module && !module.nodeType && module, dl = ul && ul.exports === ll ? Ls.Buffer : void 0, fl = (dl ? dl.isBuffer : void 0) || cl, pl = "[object Arguments]", ml = "[object Array]", hl = "[object Boolean]", gl = "[object Date]", _l = "[object Error]", vl = "[object Function]", yl = "[object Map]", bl = "[object Number]", xl = "[object Object]", Sl = "[object RegExp]", Cl = "[object Set]", wl = "[object String]", Tl = "[object WeakMap]", El = "[object ArrayBuffer]", Dl = "[object DataView]", Ol = "[object Float32Array]", kl = "[object Float64Array]", Al = "[object Int8Array]", jl = "[object Int16Array]", Ml = "[object Int32Array]", Nl = "[object Uint8Array]", Pl = "[object Uint8ClampedArray]", Fl = "[object Uint16Array]", Il = "[object Uint32Array]", Q = {};
Q[Ol] = Q[kl] = Q[Al] = Q[jl] = Q[Ml] = Q[Nl] = Q[Pl] = Q[Fl] = Q[Il] = !0, Q[pl] = Q[ml] = Q[El] = Q[hl] = Q[Dl] = Q[gl] = Q[_l] = Q[vl] = Q[yl] = Q[bl] = Q[xl] = Q[Sl] = Q[Cl] = Q[wl] = Q[Tl] = !1;
function Ll(e) {
	return Xs(e) && Zc(e.length) && !!Q[Ys(e)];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseUnary.js
function Rl(e) {
	return function(t) {
		return e(t);
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nodeUtil.js
var zl = typeof exports == "object" && exports && !exports.nodeType && exports, Bl = zl && typeof module == "object" && module && !module.nodeType && module, Vl = Bl && Bl.exports === zl && Fs.process, Hl = function() {
	try {
		return Bl && Bl.require && Bl.require("util").types || Vl && Vl.binding && Vl.binding("util");
	} catch {}
}(), Ul = Hl && Hl.isTypedArray, Wl = Ul ? Rl(Ul) : Ll, Gl = Object.prototype.hasOwnProperty;
function Kl(e, t) {
	var n = ec(e), r = !n && sl(e), i = !n && !r && fl(e), a = !n && !r && !i && Wl(e), o = n || r || i || a, s = o ? tl(e.length, String) : [], c = s.length;
	for (var l in e) (t || Gl.call(e, l)) && !(o && (l == "length" || i && (l == "offset" || l == "parent") || a && (l == "buffer" || l == "byteLength" || l == "byteOffset") || Hc(l, c))) && s.push(l);
	return s;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_overArg.js
function ql(e, t) {
	return function(n) {
		return e(t(n));
	};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nativeKeys.js
var Jl = ql(Object.keys, Object), Yl = Object.prototype.hasOwnProperty;
function Xl(e) {
	if (!el(e)) return Jl(e);
	var t = [];
	for (var n in Object(e)) Yl.call(e, n) && n != "constructor" && t.push(n);
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/keys.js
function Zl(e) {
	return Qc(e) ? Kl(e) : Xl(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nativeKeysIn.js
function Ql(e) {
	var t = [];
	if (e != null) for (var n in Object(e)) t.push(n);
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseKeysIn.js
var $l = Object.prototype.hasOwnProperty;
function eu(e) {
	if (!ac(e)) return Ql(e);
	var t = el(e), n = [];
	for (var r in e) (r != "constructor" || !t && $l.call(e, r)) && n.push(r);
	return n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/keysIn.js
function tu(e) {
	return Qc(e) ? Kl(e, !0) : eu(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isKey.js
var nu = /\.|\[(?:[^[\]]*|(["'])(?:(?!\1)[^\\]|\\.)*?\1)\]/, ru = /^\w*$/;
function iu(e, t) {
	if (ec(e)) return !1;
	var n = typeof e;
	return n == "number" || n == "symbol" || n == "boolean" || e == null || Qs(e) ? !0 : ru.test(e) || !nu.test(e) || t != null && e in Object(t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_nativeCreate.js
var au = Ec(Object, "create"), ou = "__lodash_hash_undefined__", su = Object.prototype.hasOwnProperty, cu = Object.prototype.hasOwnProperty, lu = "__lodash_hash_undefined__";
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Hash.js
function uu(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.clear(); ++t < n;) {
		var r = e[t];
		this.set(r[0], r[1]);
	}
}
uu.prototype.clear = function() {
	this.__data__ = au ? au(null) : {}, this.size = 0;
}, uu.prototype.delete = function(e) {
	var t = this.has(e) && delete this.__data__[e];
	return this.size -= +!!t, t;
}, uu.prototype.get = function(e) {
	var t = this.__data__;
	if (au) {
		var n = t[e];
		return n === ou ? void 0 : n;
	}
	return su.call(t, e) ? t[e] : void 0;
}, uu.prototype.has = function(e) {
	var t = this.__data__;
	return au ? t[e] !== void 0 : cu.call(t, e);
}, uu.prototype.set = function(e, t) {
	var n = this.__data__;
	return this.size += +!this.has(e), n[e] = au && t === void 0 ? lu : t, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_assocIndexOf.js
function du(e, t) {
	for (var n = e.length; n--;) if (Wc(e[n][0], t)) return n;
	return -1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_listCacheDelete.js
var fu = Array.prototype.splice;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_ListCache.js
function pu(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.clear(); ++t < n;) {
		var r = e[t];
		this.set(r[0], r[1]);
	}
}
pu.prototype.clear = function() {
	this.__data__ = [], this.size = 0;
}, pu.prototype.delete = function(e) {
	var t = this.__data__, n = du(t, e);
	return n < 0 ? !1 : (n == t.length - 1 ? t.pop() : fu.call(t, n, 1), --this.size, !0);
}, pu.prototype.get = function(e) {
	var t = this.__data__, n = du(t, e);
	return n < 0 ? void 0 : t[n][1];
}, pu.prototype.has = function(e) {
	return du(this.__data__, e) > -1;
}, pu.prototype.set = function(e, t) {
	var n = this.__data__, r = du(n, e);
	return r < 0 ? (++this.size, n.push([e, t])) : n[r][1] = t, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Map.js
var mu = Ec(Ls, "Map");
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isKeyable.js
function hu(e) {
	var t = typeof e;
	return t == "string" || t == "number" || t == "symbol" || t == "boolean" ? e !== "__proto__" : e === null;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getMapData.js
function gu(e, t) {
	var n = e.__data__;
	return hu(t) ? n[typeof t == "string" ? "string" : "hash"] : n.map;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_MapCache.js
function _u(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.clear(); ++t < n;) {
		var r = e[t];
		this.set(r[0], r[1]);
	}
}
_u.prototype.clear = function() {
	this.size = 0, this.__data__ = {
		hash: new uu(),
		map: new (mu || pu)(),
		string: new uu()
	};
}, _u.prototype.delete = function(e) {
	var t = gu(this, e).delete(e);
	return this.size -= +!!t, t;
}, _u.prototype.get = function(e) {
	return gu(this, e).get(e);
}, _u.prototype.has = function(e) {
	return gu(this, e).has(e);
}, _u.prototype.set = function(e, t) {
	var n = gu(this, e), r = n.size;
	return n.set(e, t), this.size += n.size == r ? 0 : 1, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/memoize.js
var vu = "Expected a function";
function yu(e, t) {
	if (typeof e != "function" || t != null && typeof t != "function") throw TypeError(vu);
	var n = function() {
		var r = arguments, i = t ? t.apply(this, r) : r[0], a = n.cache;
		if (a.has(i)) return a.get(i);
		var o = e.apply(this, r);
		return n.cache = a.set(i, o) || a, o;
	};
	return n.cache = new (yu.Cache || _u)(), n;
}
yu.Cache = _u;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_memoizeCapped.js
var bu = 500;
function xu(e) {
	var t = yu(e, function(e) {
		return n.size === bu && n.clear(), e;
	}), n = t.cache;
	return t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_stringToPath.js
var Su = /[^.[\]]+|\[(?:(-?\d+(?:\.\d+)?)|(["'])((?:(?!\2)[^\\]|\\.)*?)\2)\]|(?=(?:\.|\[\])(?:\.|\[\]|$))/g, Cu = /\\(\\)?/g, wu = xu(function(e) {
	var t = [];
	return e.charCodeAt(0) === 46 && t.push(""), e.replace(Su, function(e, n, r, i) {
		t.push(r ? i.replace(Cu, "$1") : n || e);
	}), t;
});
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/toString.js
function Tu(e) {
	return e == null ? "" : ic(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_castPath.js
function Eu(e, t) {
	return ec(e) ? e : iu(e, t) ? [e] : wu(Tu(e));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_toKey.js
var Du = 1 / 0;
function Ou(e) {
	if (typeof e == "string" || Qs(e)) return e;
	var t = e + "";
	return t == "0" && 1 / e == -Du ? "-0" : t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseGet.js
function ku(e, t) {
	t = Eu(t, e);
	for (var n = 0, r = t.length; e != null && n < r;) e = e[Ou(t[n++])];
	return n && n == r ? e : void 0;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayPush.js
function Au(e, t) {
	for (var n = -1, r = t.length, i = e.length; ++n < r;) e[i + n] = t[n];
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_isFlattenable.js
var ju = Rs ? Rs.isConcatSpreadable : void 0;
function Mu(e) {
	return ec(e) || sl(e) || !!(ju && e && e[ju]);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseFlatten.js
function Nu(e, t, n, r, i) {
	var a = -1, o = e.length;
	for (n ||= Mu, i ||= []; ++a < o;) {
		var s = e[a];
		t > 0 && n(s) ? t > 1 ? Nu(s, t - 1, n, r, i) : Au(i, s) : r || (i[i.length] = s);
	}
	return i;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/flatten.js
function Pu(e) {
	return e != null && e.length ? Nu(e, 1) : [];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_flatRest.js
function Fu(e) {
	return Rc(Yc(e, void 0, Pu), e + "");
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getPrototype.js
var Iu = ql(Object.getPrototypeOf, Object), Lu = "[object Object]", Ru = Function.prototype, zu = Object.prototype, Bu = Ru.toString, Vu = zu.hasOwnProperty, Hu = Bu.call(Object);
function Uu(e) {
	if (!Xs(e) || Ys(e) != Lu) return !1;
	var t = Iu(e);
	if (t === null) return !0;
	var n = Vu.call(t, "constructor") && t.constructor;
	return typeof n == "function" && n instanceof n && Bu.call(n) == Hu;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseSlice.js
function Wu(e, t, n) {
	var r = -1, i = e.length;
	t < 0 && (t = -t > i ? 0 : i + t), n = n > i ? i : n, n < 0 && (n += i), i = t > n ? 0 : n - t >>> 0, t >>>= 0;
	for (var a = Array(i); ++r < i;) a[r] = e[r + t];
	return a;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_stackSet.js
var Gu = 200;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Stack.js
function Ku(e) {
	var t = this.__data__ = new pu(e);
	this.size = t.size;
}
Ku.prototype.clear = function() {
	this.__data__ = new pu(), this.size = 0;
}, Ku.prototype.delete = function(e) {
	var t = this.__data__, n = t.delete(e);
	return this.size = t.size, n;
}, Ku.prototype.get = function(e) {
	return this.__data__.get(e);
}, Ku.prototype.has = function(e) {
	return this.__data__.has(e);
}, Ku.prototype.set = function(e, t) {
	var n = this.__data__;
	if (n instanceof pu) {
		var r = n.__data__;
		if (!mu || r.length < Gu - 1) return r.push([e, t]), this.size = ++n.size, this;
		n = this.__data__ = new _u(r);
	}
	return n.set(e, t), this.size = n.size, this;
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseAssign.js
function qu(e, t) {
	return e && qc(t, Zl(t), e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseAssignIn.js
function Ju(e, t) {
	return e && qc(t, tu(t), e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneBuffer.js
var Yu = typeof exports == "object" && exports && !exports.nodeType && exports, Xu = Yu && typeof module == "object" && module && !module.nodeType && module, Zu = Xu && Xu.exports === Yu ? Ls.Buffer : void 0, Qu = Zu ? Zu.allocUnsafe : void 0;
function $u(e, t) {
	if (t) return e.slice();
	var n = e.length, r = Qu ? Qu(n) : new e.constructor(n);
	return e.copy(r), r;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arrayFilter.js
function ed(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length, i = 0, a = []; ++n < r;) {
		var o = e[n];
		t(o, n, e) && (a[i++] = o);
	}
	return a;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/stubArray.js
function td() {
	return [];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getSymbols.js
var nd = Object.prototype.propertyIsEnumerable, rd = Object.getOwnPropertySymbols, id = rd ? function(e) {
	return e == null ? [] : (e = Object(e), ed(rd(e), function(t) {
		return nd.call(e, t);
	}));
} : td;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copySymbols.js
function ad(e, t) {
	return qc(e, id(e), t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getSymbolsIn.js
var od = Object.getOwnPropertySymbols ? function(e) {
	for (var t = []; e;) Au(t, id(e)), e = Iu(e);
	return t;
} : td;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_copySymbolsIn.js
function sd(e, t) {
	return qc(e, od(e), t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseGetAllKeys.js
function cd(e, t, n) {
	var r = t(e);
	return ec(e) ? r : Au(r, n(e));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getAllKeys.js
function ld(e) {
	return cd(e, Zl, id);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_getAllKeysIn.js
function ud(e) {
	return cd(e, tu, od);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_DataView.js
var dd = Ec(Ls, "DataView"), fd = Ec(Ls, "Promise"), pd = Ec(Ls, "Set"), md = "[object Map]", hd = "[object Object]", gd = "[object Promise]", _d = "[object Set]", vd = "[object WeakMap]", yd = "[object DataView]", bd = gc(dd), xd = gc(mu), Sd = gc(fd), Cd = gc(pd), wd = gc(Dc), Td = Ys;
(dd && Td(new dd(/* @__PURE__ */ new ArrayBuffer(1))) != yd || mu && Td(new mu()) != md || fd && Td(fd.resolve()) != gd || pd && Td(new pd()) != _d || Dc && Td(new Dc()) != vd) && (Td = function(e) {
	var t = Ys(e), n = t == hd ? e.constructor : void 0, r = n ? gc(n) : "";
	if (r) switch (r) {
		case bd: return yd;
		case xd: return md;
		case Sd: return gd;
		case Cd: return _d;
		case wd: return vd;
	}
	return t;
});
var Ed = Td, Dd = Object.prototype.hasOwnProperty;
function Od(e) {
	var t = e.length, n = new e.constructor(t);
	return t && typeof e[0] == "string" && Dd.call(e, "index") && (n.index = e.index, n.input = e.input), n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_Uint8Array.js
var kd = Ls.Uint8Array;
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneArrayBuffer.js
function Ad(e) {
	var t = new e.constructor(e.byteLength);
	return new kd(t).set(new kd(e)), t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneDataView.js
function jd(e, t) {
	var n = t ? Ad(e.buffer) : e.buffer;
	return new e.constructor(n, e.byteOffset, e.byteLength);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneRegExp.js
var Md = /\w*$/;
function Nd(e) {
	var t = new e.constructor(e.source, Md.exec(e));
	return t.lastIndex = e.lastIndex, t;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneSymbol.js
var Pd = Rs ? Rs.prototype : void 0, Fd = Pd ? Pd.valueOf : void 0;
function Id(e) {
	return Fd ? Object(Fd.call(e)) : {};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cloneTypedArray.js
function Ld(e, t) {
	var n = t ? Ad(e.buffer) : e.buffer;
	return new e.constructor(n, e.byteOffset, e.length);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_initCloneByTag.js
var Rd = "[object Boolean]", zd = "[object Date]", Bd = "[object Map]", Vd = "[object Number]", Hd = "[object RegExp]", Ud = "[object Set]", Wd = "[object String]", Gd = "[object Symbol]", Kd = "[object ArrayBuffer]", qd = "[object DataView]", Jd = "[object Float32Array]", Yd = "[object Float64Array]", Xd = "[object Int8Array]", Zd = "[object Int16Array]", Qd = "[object Int32Array]", $d = "[object Uint8Array]", ef = "[object Uint8ClampedArray]", tf = "[object Uint16Array]", nf = "[object Uint32Array]";
function rf(e, t, n) {
	var r = e.constructor;
	switch (t) {
		case Kd: return Ad(e);
		case Rd:
		case zd: return new r(+e);
		case qd: return jd(e, n);
		case Jd:
		case Yd:
		case Xd:
		case Zd:
		case Qd:
		case $d:
		case ef:
		case tf:
		case nf: return Ld(e, n);
		case Bd: return new r();
		case Vd:
		case Wd: return new r(e);
		case Hd: return Nd(e);
		case Ud: return new r();
		case Gd: return Id(e);
	}
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_initCloneObject.js
function af(e) {
	return typeof e.constructor == "function" && !el(e) ? kc(Iu(e)) : {};
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsMap.js
var of = "[object Map]";
function sf(e) {
	return Xs(e) && Ed(e) == of;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isMap.js
var cf = Hl && Hl.isMap, lf = cf ? Rl(cf) : sf, uf = "[object Set]";
function df(e) {
	return Xs(e) && Ed(e) == uf;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isSet.js
var ff = Hl && Hl.isSet, pf = ff ? Rl(ff) : df, mf = 1, hf = 2, gf = 4, _f = "[object Arguments]", vf = "[object Array]", yf = "[object Boolean]", bf = "[object Date]", xf = "[object Error]", Sf = "[object Function]", Cf = "[object GeneratorFunction]", wf = "[object Map]", Tf = "[object Number]", Ef = "[object Object]", Df = "[object RegExp]", Of = "[object Set]", kf = "[object String]", Af = "[object Symbol]", jf = "[object WeakMap]", Mf = "[object ArrayBuffer]", Nf = "[object DataView]", Pf = "[object Float32Array]", Ff = "[object Float64Array]", If = "[object Int8Array]", Lf = "[object Int16Array]", Rf = "[object Int32Array]", zf = "[object Uint8Array]", Bf = "[object Uint8ClampedArray]", Vf = "[object Uint16Array]", Hf = "[object Uint32Array]", $ = {};
$[_f] = $[vf] = $[Mf] = $[Nf] = $[yf] = $[bf] = $[Pf] = $[Ff] = $[If] = $[Lf] = $[Rf] = $[wf] = $[Tf] = $[Ef] = $[Df] = $[Of] = $[kf] = $[Af] = $[zf] = $[Bf] = $[Vf] = $[Hf] = !0, $[xf] = $[Sf] = $[jf] = !1;
function Uf(e, t, n, r, i, a) {
	var o, s = t & mf, c = t & hf, l = t & gf;
	if (n && (o = i ? n(e, r, i, a) : n(e)), o !== void 0) return o;
	if (!ac(e)) return e;
	var u = ec(e);
	if (u) {
		if (o = Od(e), !s) return jc(e, o);
	} else {
		var d = Ed(e), f = d == Sf || d == Cf;
		if (fl(e)) return $u(e, s);
		if (d == Ef || d == _f || f && !i) {
			if (o = c || f ? {} : af(e), !s) return c ? sd(e, Ju(o, e)) : ad(e, qu(o, e));
		} else {
			if (!$[d]) return i ? e : {};
			o = rf(e, d, s);
		}
	}
	a ||= new Ku();
	var p = a.get(e);
	if (p) return p;
	a.set(e, o), pf(e) ? e.forEach(function(r) {
		o.add(Uf(r, t, n, r, e, a));
	}) : lf(e) && e.forEach(function(r, i) {
		o.set(i, Uf(r, t, n, i, e, a));
	});
	var m = u ? void 0 : (l ? c ? ud : ld : c ? tu : Zl)(e);
	return zc(m || e, function(r, i) {
		m && (i = r, r = e[i]), Kc(o, i, Uf(r, t, n, i, e, a));
	}), o;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_setCacheAdd.js
var Wf = "__lodash_hash_undefined__";
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_SetCache.js
function Gf(e) {
	var t = -1, n = e == null ? 0 : e.length;
	for (this.__data__ = new _u(); ++t < n;) this.add(e[t]);
}
Gf.prototype.add = Gf.prototype.push = function(e) {
	return this.__data__.set(e, Wf), this;
}, Gf.prototype.has = function(e) {
	return this.__data__.has(e);
};
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_arraySome.js
function Kf(e, t) {
	for (var n = -1, r = e == null ? 0 : e.length; ++n < r;) if (t(e[n], n, e)) return !0;
	return !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_cacheHas.js
function qf(e, t) {
	return e.has(t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_equalArrays.js
var Jf = 1, Yf = 2;
function Xf(e, t, n, r, i, a) {
	var o = n & Jf, s = e.length, c = t.length;
	if (s != c && !(o && c > s)) return !1;
	var l = a.get(e), u = a.get(t);
	if (l && u) return l == t && u == e;
	var d = -1, f = !0, p = n & Yf ? new Gf() : void 0;
	for (a.set(e, t), a.set(t, e); ++d < s;) {
		var m = e[d], h = t[d];
		if (r) var g = o ? r(h, m, d, t, e, a) : r(m, h, d, e, t, a);
		if (g !== void 0) {
			if (g) continue;
			f = !1;
			break;
		}
		if (p) {
			if (!Kf(t, function(e, t) {
				if (!qf(p, t) && (m === e || i(m, e, n, r, a))) return p.push(t);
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
function Zf(e) {
	var t = -1, n = Array(e.size);
	return e.forEach(function(e, r) {
		n[++t] = [r, e];
	}), n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_setToArray.js
function Qf(e) {
	var t = -1, n = Array(e.size);
	return e.forEach(function(e) {
		n[++t] = e;
	}), n;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_equalByTag.js
var $f = 1, ep = 2, tp = "[object Boolean]", np = "[object Date]", rp = "[object Error]", ip = "[object Map]", ap = "[object Number]", op = "[object RegExp]", sp = "[object Set]", cp = "[object String]", lp = "[object Symbol]", up = "[object ArrayBuffer]", dp = "[object DataView]", fp = Rs ? Rs.prototype : void 0, pp = fp ? fp.valueOf : void 0;
function mp(e, t, n, r, i, a, o) {
	switch (n) {
		case dp:
			if (e.byteLength != t.byteLength || e.byteOffset != t.byteOffset) return !1;
			e = e.buffer, t = t.buffer;
		case up: return !(e.byteLength != t.byteLength || !a(new kd(e), new kd(t)));
		case tp:
		case np:
		case ap: return Wc(+e, +t);
		case rp: return e.name == t.name && e.message == t.message;
		case op:
		case cp: return e == t + "";
		case ip: var s = Zf;
		case sp:
			var c = r & $f;
			if (s ||= Qf, e.size != t.size && !c) return !1;
			var l = o.get(e);
			if (l) return l == t;
			r |= ep, o.set(e, t);
			var u = Xf(s(e), s(t), r, i, a, o);
			return o.delete(e), u;
		case lp: if (pp) return pp.call(e) == pp.call(t);
	}
	return !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_equalObjects.js
var hp = 1, gp = Object.prototype.hasOwnProperty;
function _p(e, t, n, r, i, a) {
	var o = n & hp, s = ld(e), c = s.length;
	if (c != ld(t).length && !o) return !1;
	for (var l = c; l--;) {
		var u = s[l];
		if (!(o ? u in t : gp.call(t, u))) return !1;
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
var vp = 1, yp = "[object Arguments]", bp = "[object Array]", xp = "[object Object]", Sp = Object.prototype.hasOwnProperty;
function Cp(e, t, n, r, i, a) {
	var o = ec(e), s = ec(t), c = o ? bp : Ed(e), l = s ? bp : Ed(t);
	c = c == yp ? xp : c, l = l == yp ? xp : l;
	var u = c == xp, d = l == xp, f = c == l;
	if (f && fl(e)) {
		if (!fl(t)) return !1;
		o = !0, u = !1;
	}
	if (f && !u) return a ||= new Ku(), o || Wl(e) ? Xf(e, t, n, r, i, a) : mp(e, t, c, n, r, i, a);
	if (!(n & vp)) {
		var p = u && Sp.call(e, "__wrapped__"), m = d && Sp.call(t, "__wrapped__");
		if (p || m) {
			var h = p ? e.value() : e, g = m ? t.value() : t;
			return a ||= new Ku(), i(h, g, n, r, a);
		}
	}
	return f ? (a ||= new Ku(), _p(e, t, n, r, i, a)) : !1;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseIsEqual.js
function wp(e, t, n, r, i) {
	return e === t ? !0 : e == null || t == null || !Xs(e) && !Xs(t) ? e !== e && t !== t : Cp(e, t, n, r, wp, i);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseHasIn.js
function Tp(e, t) {
	return e != null && t in Object(e);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_hasPath.js
function Ep(e, t, n) {
	t = Eu(t, e);
	for (var r = -1, i = t.length, a = !1; ++r < i;) {
		var o = Ou(t[r]);
		if (!(a = e != null && n(e, o))) break;
		e = e[o];
	}
	return a || ++r != i ? a : (i = e == null ? 0 : e.length, !!i && Zc(i) && Hc(o, i) && (ec(e) || sl(e)));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/hasIn.js
function Dp(e, t) {
	return e != null && Ep(e, t, Tp);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/last.js
function Op(e) {
	var t = e == null ? 0 : e.length;
	return t ? e[t - 1] : void 0;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/fromPairs.js
function kp(e) {
	for (var t = -1, n = e == null ? 0 : e.length, r = {}; ++t < n;) {
		var i = e[t];
		Uc(r, i[0], i[1]);
	}
	return r;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_parent.js
function Ap(e, t) {
	return t.length < 2 ? e : ku(e, Wu(t, 0, -1));
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isEqual.js
function jp(e, t) {
	return wp(e, t);
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/isNil.js
function Mp(e) {
	return e == null;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseUnset.js
var Np = Object.prototype.hasOwnProperty;
function Pp(e, t) {
	t = Eu(t, e);
	var n = -1, r = t.length;
	if (!r) return !0;
	for (; ++n < r;) {
		var i = Ou(t[n]);
		if (i === "__proto__" && !Np.call(e, "__proto__") || (i === "constructor" || i === "prototype") && n < r - 1) return !1;
	}
	var a = Ap(e, t);
	return a == null || delete a[Ou(Op(t))];
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_customOmitClone.js
function Fp(e) {
	return Uu(e) ? void 0 : e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/omit.js
var Ip = 1, Lp = 2, Rp = 4, zp = Fu(function(e, t) {
	var n = {};
	if (e == null) return n;
	var r = !1;
	t = $s(t, function(t) {
		return t = Eu(t, e), r ||= t.length > 1, t;
	}), qc(e, ud(e), n), r && (n = Uf(n, Ip | Lp | Rp, Fp));
	for (var i = t.length; i--;) Pp(n, t[i]);
	return n;
});
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_baseSet.js
function Bp(e, t, n, r) {
	if (!ac(e)) return e;
	t = Eu(t, e);
	for (var i = -1, a = t.length, o = a - 1, s = e; s != null && ++i < a;) {
		var c = Ou(t[i]), l = n;
		if (c === "__proto__" || c === "constructor" || c === "prototype") return e;
		if (i != o) {
			var u = s[c];
			l = r ? r(u, c, s) : void 0, l === void 0 && (l = ac(u) ? u : Hc(t[i + 1]) ? [] : {});
		}
		Kc(s, c, l), s = s[c];
	}
	return e;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_basePickBy.js
function Vp(e, t, n) {
	for (var r = -1, i = t.length, a = {}; ++r < i;) {
		var o = t[r], s = ku(e, o);
		n(s, o) && Bp(a, Eu(o, e), s);
	}
	return a;
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/_basePick.js
function Hp(e, t) {
	return Vp(e, t, function(t, n) {
		return Dp(e, n);
	});
}
// node_modules/.pnpm/lodash-es@4.18.1/node_modules/lodash-es/pick.js
var Up = Fu(function(e, t) {
	return e == null ? {} : Hp(e, t);
}), Wp = (e) => {
	let t = e.props, n = d(t) ? kp(t.map((e) => [e, {}])) : t;
	e.setPropsDefaults = (t) => {
		if (n) {
			for (let [e, r] of Object.entries(t)) {
				let t = n[e];
				u(n, e) && (Uu(t) ? n[e] = {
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
}, Gp = (e, t) => {
	if (e.install = (n) => {
		for (let r of [e, ...Object.values(t ?? {})]) n.component(r.name, r);
	}, t) for (let [n, r] of Object.entries(t)) e[n] = r;
	return Wp(e), e;
}, Kp = (e) => (e.install = r, Wp(e), e), qp = (e) => e === void 0, Jp = (e) => typeof e == "boolean", Yp = (e) => typeof e == "number", Xp = (e) => Mp(e), Zp = (e) => g(e) ? !Number.isNaN(Number(e)) : !1, Qp = "__epPropKey", $p = (e) => e, em = (e) => v(e) && !!e.__epPropKey, tm = (e, t) => {
	if (!v(e) || em(e)) return e;
	let { values: n, required: r, default: i, type: a, validator: o } = e, s = {
		type: a,
		required: !!r,
		validator: n || o ? (r) => {
			let a = !1, s = [];
			if (n && (s = Array.from(n), u(e, "default") && s.push(i), a ||= s.includes(r)), o && (a ||= o(r)), !a && s.length > 0) {
				let e = [...new Set(s)].map((e) => JSON.stringify(e)).join(", ");
				po(`Invalid prop: validation failed${t ? ` for prop "${t}"` : ""}. Expected one of [${e}], got value ${JSON.stringify(r)}.`);
			}
			return a;
		} : void 0,
		[Qp]: !0
	};
	return u(e, "default") && (s.default = i), s;
}, nm = (e) => kp(Object.entries(e).map(([e, t]) => [e, tm(t, e)])), rm = nm({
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
}), im = (e) => Up(rm, e), am = nm({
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
		type: $p([
			String,
			Object,
			Array,
			Boolean
		]),
		default: ""
	},
	wrapClass: {
		type: $p([
			String,
			Array,
			Object,
			Boolean
		]),
		default: ""
	},
	viewClass: {
		type: $p([
			String,
			Array,
			Object,
			Boolean
		]),
		default: ""
	},
	viewStyle: {
		type: $p([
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
	...im(["ariaLabel", "ariaOrientation"])
}), om = {
	"end-reached": (e) => [
		"left",
		"right",
		"top",
		"bottom"
	].includes(e),
	scroll: ({ scrollTop: e, scrollLeft: t }) => [e, t].every(Yp)
}, sm = {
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
}, cm = ({ move: e, size: t, bar: n }) => ({
	[n.size]: t,
	transform: `translate${n.axis}(${e}%)`
}), lm = nm({
	vertical: Boolean,
	size: String,
	move: Number,
	ratio: {
		type: Number,
		required: !0
	},
	always: Boolean
}), um = Symbol("scrollbarContextKey"), dm = class extends Error {
	constructor(e) {
		super(e), this.name = "ElementPlusError";
	}
};
function fm(e, t) {
	throw new dm(`[${e}] ${t}`);
}
function pm(e, t) {
	{
		let n = g(e) ? new dm(`[${e}] ${t}`) : e;
		console.warn(n);
	}
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47_typescript@5.9.3_/node_modules/element-plus/es/utils/dom/aria.mjs
var mm = (e) => typeof ShadowRoot > "u" ? !1 : e instanceof ShadowRoot;
// node_modules/.pnpm/@vueuse+shared@15.0.0_vue@3.5.47_typescript@5.9.3_/node_modules/@vueuse/shared/dist/index.js
function hm(e, t) {
	let n = /* @__PURE__ */ Zt();
	return qn(() => {
		n.value = e();
	}, {
		...t,
		flush: t?.flush ?? "sync"
	}), /* @__PURE__ */ Ht(n);
}
function gm(e, t) {
	return Oe() ? (ke(e, t), !0) : !1;
}
var _m = typeof window < "u" && typeof document < "u";
typeof WorkerGlobalScope < "u" && globalThis instanceof WorkerGlobalScope;
var vm = Object.prototype.toString, ym = (e) => vm.call(e) === "[object Object]";
function bm(e) {
	return Array.isArray(e) ? e : [e];
}
function xm(e, t, n) {
	return Jn(e, t, {
		...n,
		immediate: !0
	});
}
// node_modules/.pnpm/@vueuse+core@15.0.0_vue@3.5.47_typescript@5.9.3_/node_modules/@vueuse/core/dist/index.js
var Sm = _m ? window : void 0;
_m && window.document, _m && window.navigator, _m && window.location;
function Cm(e) {
	let t = en(e);
	return t?.$el ?? t;
}
function wm(...e) {
	let t = (e, t, n, r) => (e.addEventListener(t, n, r), () => e.removeEventListener(t, n, r)), n = Z(() => {
		let t = bm(en(e[0])).filter((e) => e != null);
		return t.every((e) => typeof e != "string") ? t : void 0;
	});
	return xm(() => [
		n.value?.map((e) => Cm(e)) ?? [Sm].filter((e) => e != null),
		bm(en(n.value ? e[1] : e[0])),
		bm(B(n.value ? e[2] : e[1])),
		en(n.value ? e[3] : e[2])
	], ([e, n, r, i], a, o) => {
		if (!e?.length || !n?.length || !r?.length) return;
		let s = ym(i) ? { ...i } : i, c = e.flatMap((e) => n.flatMap((n) => r.map((r) => t(e, n, r, s))));
		o(() => {
			c.forEach((e) => e());
		});
	}, { flush: "post" });
}
function Tm() {
	let e = /* @__PURE__ */ Zt(!1), t = qa();
	return t && Br(() => {
		e.value = !0;
	}, t), e;
}
/* @__NO_SIDE_EFFECTS__ */
function Em(e) {
	let t = Tm();
	return Z(() => (t.value, !!e()));
}
function Dm(e, t, n = {}) {
	let { window: r = Sm, ...i } = n, a, o = /* @__PURE__ */ Em(() => r && "ResizeObserver" in r), s = () => {
		a &&= (a.disconnect(), void 0);
	}, c = Jn(Z(() => {
		let t = en(e);
		return Array.isArray(t) ? t.map((e) => Cm(e)) : [Cm(t)];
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
	return gm(l), {
		isSupported: o,
		stop: l
	};
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47_typescript@5.9.3_/node_modules/element-plus/es/utils/dom/style.mjs
var Om = "utils/dom/style", km = (e, t) => {
	if (!_m || !e || !t || mm(e)) return "";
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
function Am(e, t = "px") {
	if (!e && e !== 0) return "";
	if (Yp(e) || Zp(e)) return `${e}${t}`;
	if (g(e)) return e;
	pm(Om, "binding value must be a string or number");
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47_typescript@5.9.3_/node_modules/element-plus/es/utils/numbers.mjs
function jm(e, t, n = .03) {
	return e - t > n;
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47_typescript@5.9.3_/node_modules/element-plus/es/hooks/use-namespace/index.mjs
var Mm = "is-", Nm = (e, t, n, r, i) => {
	let a = `${e}-${t}`;
	return n && (a += `-${n}`), r && (a += `__${r}`), i && (a += `--${i}`), a;
}, Pm = Symbol("namespaceContextKey"), Fm = (e) => {
	let t = e || (qa() ? H(Pm, /* @__PURE__ */ z("el")) : /* @__PURE__ */ z("el"));
	return Z(() => B(t) || "el");
}, Im = (e, t) => {
	let n = Fm(t);
	return {
		namespace: n,
		b: (t = "") => Nm(n.value, e, t, "", ""),
		e: (t) => t ? Nm(n.value, e, "", t, "") : "",
		m: (t) => t ? Nm(n.value, e, "", "", t) : "",
		be: (t, r) => t && r ? Nm(n.value, e, t, r, "") : "",
		em: (t, r) => t && r ? Nm(n.value, e, "", t, r) : "",
		bm: (t, r) => t && r ? Nm(n.value, e, t, "", r) : "",
		bem: (t, r, i) => t && r && i ? Nm(n.value, e, t, r, i) : "",
		is: (e, ...t) => {
			let n = t.length >= 1 ? t[0] : !0;
			return e && n ? `${Mm}${e}` : "";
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
}, Lm = nm({
	always: {
		type: Boolean,
		default: !0
	},
	minSize: {
		type: Number,
		required: !0
	}
}), Rm = Math.min, zm = Math.max, Bm = Math.round, Vm = (e) => ({
	x: e,
	y: e
});
function Hm(e) {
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
// node_modules/.pnpm/@floating-ui+utils@0.2.12/node_modules/@floating-ui/utils/dist/floating-ui.utils.dom.mjs
function Um() {
	return typeof window < "u";
}
function Wm(e) {
	return qm(e) ? (e.nodeName || "").toLowerCase() : "#document";
}
function Gm(e) {
	var t;
	return (e == null || (t = e.ownerDocument) == null ? void 0 : t.defaultView) || window;
}
function Km(e) {
	return ((qm(e) ? e.ownerDocument : e.document) || window.document)?.documentElement;
}
function qm(e) {
	return Um() ? e instanceof Node || e instanceof Gm(e).Node : !1;
}
function Jm(e) {
	return Um() ? e instanceof Element || e instanceof Gm(e).Element : !1;
}
function Ym(e) {
	return Um() ? e instanceof HTMLElement || e instanceof Gm(e).HTMLElement : !1;
}
function Xm(e) {
	return !Um() || typeof ShadowRoot > "u" ? !1 : e instanceof ShadowRoot || e instanceof Gm(e).ShadowRoot;
}
function Zm(e) {
	let { overflow: t, overflowX: n, overflowY: r, display: i } = ch(e);
	return /auto|scroll|overlay|hidden|clip/.test(t + r + n) && i !== "inline" && i !== "contents";
}
function Qm(e) {
	return /^(table|td|th)$/.test(Wm(e));
}
function $m(e) {
	try {
		if (e.matches(":popover-open")) return !0;
	} catch {}
	try {
		return e.matches(":modal");
	} catch {
		return !1;
	}
}
var eh = /transform|translate|scale|rotate|perspective|filter/, th = /paint|layout|strict|content/, nh = (e) => !!e && e !== "none", rh;
function ih(e) {
	let t = Jm(e) ? ch(e) : e;
	return nh(t.transform) || nh(t.translate) || nh(t.scale) || nh(t.rotate) || nh(t.perspective) || !oh() && (nh(t.backdropFilter) || nh(t.filter)) || eh.test(t.willChange || "") || th.test(t.contain || "");
}
function ah(e) {
	let t = uh(e);
	for (; Ym(t) && !sh(t);) {
		if (ih(t)) return t;
		if ($m(t)) return null;
		t = uh(t);
	}
	return null;
}
function oh() {
	return rh ??= typeof CSS < "u" && CSS.supports && CSS.supports("-webkit-backdrop-filter", "none");
}
function sh(e) {
	return /^(html|body|#document)$/.test(Wm(e));
}
function ch(e) {
	return Gm(e).getComputedStyle(e);
}
function lh(e) {
	return Jm(e) ? {
		scrollLeft: e.scrollLeft,
		scrollTop: e.scrollTop
	} : {
		scrollLeft: e.scrollX,
		scrollTop: e.scrollY
	};
}
function uh(e) {
	if (Wm(e) === "html") return e;
	let t = e.assignedSlot || e.parentNode || Xm(e) && e.host || Km(e);
	return Xm(t) ? t.host : t;
}
function dh(e) {
	let t = uh(e);
	return sh(t) ? (e.ownerDocument || e).body : Ym(t) && Zm(t) ? t : dh(t);
}
function fh(e, t, n) {
	t === void 0 && (t = []), n === void 0 && (n = !0);
	let r = dh(e), i = r === e.ownerDocument?.body, a = Gm(r);
	if (i) {
		let e = ph(a);
		return t.concat(a, a.visualViewport || [], Zm(r) ? r : [], e && n ? fh(e) : []);
	}
	return t.concat(r, fh(r, [], n));
}
function ph(e) {
	return e.parent && Object.getPrototypeOf(e.parent) ? e.frameElement : null;
}
// node_modules/.pnpm/@floating-ui+dom@1.8.0/node_modules/@floating-ui/dom/dist/floating-ui.dom.mjs
function mh(e) {
	let t = ch(e), n = parseFloat(t.width) || 0, r = parseFloat(t.height) || 0, i = Ym(e), a = i ? e.offsetWidth : n, o = i ? e.offsetHeight : r, s = Bm(n) !== a || Bm(r) !== o;
	return s && (n = a, r = o), {
		width: n,
		height: r,
		$: s
	};
}
function hh(e) {
	return Jm(e) ? e : e.contextElement;
}
function gh(e) {
	let t = hh(e);
	if (!Ym(t)) return Vm(1);
	let n = t.getBoundingClientRect(), { width: r, height: i, $: a } = mh(t), o = (a ? Bm(n.width) : n.width) / r, s = (a ? Bm(n.height) : n.height) / i;
	return o && Number.isFinite(o) || (o = 1), s && Number.isFinite(s) || (s = 1), {
		x: o,
		y: s
	};
}
var _h = /*#__PURE__*/ Vm(0);
function vh(e) {
	let t = Gm(e);
	return !oh() || !t.visualViewport ? _h : {
		x: t.visualViewport.offsetLeft,
		y: t.visualViewport.offsetTop
	};
}
function yh(e, t, n) {
	return t === void 0 && (t = !1), !!n && t && n === Gm(e);
}
function bh(e, t, n, r) {
	t === void 0 && (t = !1), n === void 0 && (n = !1);
	let i = e.getBoundingClientRect(), a = hh(e), o = Vm(1);
	t && (r ? Jm(r) && (o = gh(r)) : o = gh(e));
	let s = yh(a, n, r) ? vh(a) : Vm(0), c = (i.left + s.x) / o.x, l = (i.top + s.y) / o.y, u = i.width / o.x, d = i.height / o.y;
	if (a && r) {
		let e = Gm(a), t = Jm(r) ? Gm(r) : r, n = e, i = ph(n);
		for (; i && t !== n;) {
			let e = gh(i), t = i.getBoundingClientRect(), r = ch(i), a = t.left + (i.clientLeft + parseFloat(r.paddingLeft)) * e.x, o = t.top + (i.clientTop + parseFloat(r.paddingTop)) * e.y;
			c *= e.x, l *= e.y, u *= e.x, d *= e.y, c += a, l += o, n = Gm(i), i = ph(n);
		}
	}
	return Hm({
		width: u,
		height: d,
		x: c,
		y: l
	});
}
function xh(e, t) {
	let n = lh(e).scrollLeft;
	return t ? t.left + n : bh(Km(e)).left + n;
}
function Sh(e, t) {
	let n = e.getBoundingClientRect();
	return {
		x: n.left + t.scrollLeft - xh(e, n),
		y: n.top + t.scrollTop
	};
}
function Ch(e) {
	let { elements: t, rect: n, offsetParent: r, strategy: i } = e, a = i === "fixed", o = Km(r), s = t ? $m(t.floating) : !1;
	if (r === o || s && a) return n;
	let c = {
		scrollLeft: 0,
		scrollTop: 0
	}, l = Vm(1), u = Vm(0), d = Ym(r);
	if ((d || !a) && ((Wm(r) !== "body" || Zm(o)) && (c = lh(r)), d)) {
		let e = bh(r);
		l = gh(r), u.x = e.x + r.clientLeft, u.y = e.y + r.clientTop;
	}
	let f = o && !d && !a ? Sh(o, c) : Vm(0);
	return {
		width: n.width * l.x,
		height: n.height * l.y,
		x: n.x * l.x - c.scrollLeft * l.x + u.x + f.x,
		y: n.y * l.y - c.scrollTop * l.y + u.y + f.y
	};
}
function wh(e) {
	return e.getClientRects ? Array.from(e.getClientRects()) : [];
}
function Th(e) {
	let t = lh(e), n = e.ownerDocument.body, r = zm(e.scrollWidth, e.clientWidth, n.scrollWidth, n.clientWidth), i = zm(e.scrollHeight, e.clientHeight, n.scrollHeight, n.clientHeight), a = -t.scrollLeft + xh(e), o = -t.scrollTop;
	return ch(n).direction === "rtl" && (a += zm(e.clientWidth, n.clientWidth) - r), {
		width: r,
		height: i,
		x: a,
		y: o
	};
}
var Eh = 25;
function Dh(e, t, n) {
	n === void 0 && (n = "viewport");
	let r = n === "layoutViewport", i = Gm(e), a = Km(e), o = i.visualViewport, s = a.clientWidth, c = a.clientHeight, l = 0, u = 0;
	if (o) {
		let e = !oh() || t === "fixed";
		r ? e || (l = -o.offsetLeft, u = -o.offsetTop) : (s = o.width, c = o.height, e && (l = o.offsetLeft, u = o.offsetTop));
	}
	if (xh(a) <= 0) {
		let e = a.ownerDocument, t = e.body, n = getComputedStyle(t), r = e.compatMode === "CSS1Compat" && parseFloat(n.marginLeft) + parseFloat(n.marginRight) || 0, i = Math.abs(a.clientWidth - t.clientWidth - r), o = getComputedStyle(a).scrollbarGutter === "stable both-edges" ? i / 2 : i;
		o <= Eh && (s -= o);
	}
	return {
		width: s,
		height: c,
		x: l,
		y: u
	};
}
function Oh(e, t) {
	let n = bh(e, !0, t === "fixed"), r = n.top + e.clientTop, i = n.left + e.clientLeft, a = gh(e);
	return {
		width: e.clientWidth * a.x,
		height: e.clientHeight * a.y,
		x: i * a.x,
		y: r * a.y
	};
}
function kh(e, t, n) {
	let r;
	if (t === "viewport" || t === "layoutViewport") r = Dh(e, n, t);
	else if (t === "document") r = Th(Km(e));
	else if (Jm(t)) r = Oh(t, n);
	else {
		let n = vh(e);
		r = {
			x: t.x - n.x,
			y: t.y - n.y,
			width: t.width,
			height: t.height
		};
	}
	return Hm(r);
}
function Ah(e, t) {
	let n = t.get(e);
	if (n) return n;
	let r = fh(e, [], !1).filter((e) => Jm(e) && Wm(e) !== "body"), i = null, a = ch(e).position === "fixed", o = a ? uh(e) : e;
	for (; Jm(o) && !sh(o);) {
		let e = ch(o), t = ih(o), n = i ? i.position : a ? "fixed" : "";
		!t && (n === "fixed" || n === "absolute" && e.position === "static") ? r = r.filter((e) => e !== o) : i = e, o = uh(o);
	}
	return t.set(e, r), r;
}
function jh(e) {
	let { element: t, boundary: n, rootBoundary: r, strategy: i } = e, a = [...n === "clippingAncestors" ? $m(t) ? [] : Ah(t, this._c) : [].concat(n), r], o = kh(t, a[0], i), s = o.top, c = o.right, l = o.bottom, u = o.left;
	for (let e = 1; e < a.length; e++) {
		let n = kh(t, a[e], i);
		s = zm(n.top, s), c = Rm(n.right, c), l = Rm(n.bottom, l), u = zm(n.left, u);
	}
	return {
		width: c - u,
		height: l - s,
		x: u,
		y: s
	};
}
function Mh(e) {
	let { width: t, height: n } = mh(e);
	return {
		width: t,
		height: n
	};
}
function Nh(e, t, n) {
	let r = Ym(t), i = Km(t), a = n === "fixed", o = bh(e, !0, a, t), s = {
		scrollLeft: 0,
		scrollTop: 0
	}, c = Vm(0);
	if ((r || !a) && ((Wm(t) !== "body" || Zm(i)) && (s = lh(t)), r)) {
		let e = bh(t, !0, a, t);
		c.x = e.x + t.clientLeft, c.y = e.y + t.clientTop;
	}
	!r && i && (c.x = xh(i));
	let l = i && !r && !a ? Sh(i, s) : Vm(0);
	return {
		x: o.left + s.scrollLeft - c.x - l.x,
		y: o.top + s.scrollTop - c.y - l.y,
		width: o.width,
		height: o.height
	};
}
function Ph(e) {
	return ch(e).position === "static";
}
function Fh(e, t) {
	if (!Ym(e) || ch(e).position === "fixed") return null;
	if (t) return t(e);
	let n = e.offsetParent;
	return Km(e) === n && (n = n.ownerDocument.body), n;
}
function Ih(e, t) {
	let n = Gm(e);
	if ($m(e)) return n;
	if (!Ym(e)) {
		let t = uh(e);
		for (; t && !sh(t);) {
			if (Jm(t) && !Ph(t)) return t;
			t = uh(t);
		}
		return n;
	}
	let r = Fh(e, t);
	for (; r && Qm(r) && Ph(r);) r = Fh(r, t);
	return r && sh(r) && Ph(r) && !ih(r) ? n : r || ah(e) || n;
}
function Lh(e) {
	return ch(e).direction === "rtl";
}
var Rh = {
	convertOffsetParentRelativeRectToViewportRelativeRect: Ch,
	getDocumentElement: Km,
	getClippingRect: jh,
	getOffsetParent: Ih,
	getElementRects: async function(e) {
		let t = this.getOffsetParent || Ih, n = await (0, this.getDimensions)(e.floating);
		return {
			reference: Nh(e.reference, await t(e.floating), e.strategy),
			floating: {
				x: 0,
				y: 0,
				width: n.width,
				height: n.height
			}
		};
	},
	getClientRects: wh,
	getDimensions: Mh,
	getScale: gh,
	isElement: Jm,
	isRTL: Lh
}, zh = "Thumb", Bh = /* @__PURE__ */ Tr({
	__name: "thumb",
	props: lm,
	setup(e) {
		let t = e, n = H(um), r = Im("scrollbar");
		n || fm(zh, "can not inject scrollbar context");
		let i = /* @__PURE__ */ z(), a = /* @__PURE__ */ z(), o = /* @__PURE__ */ z({}), s = /* @__PURE__ */ z(!1), c = !1, l = !1, u = 0, d = 0, f = _m ? document.onselectstart : null, p = Z(() => sm[t.vertical ? "vertical" : "horizontal"]), m = Z(() => cm({
			size: t.size,
			move: t.move,
			bar: p.value
		})), h = Z(() => i.value[p.value.offset] ** 2 / n.wrapElement[p.value.scrollSize] / t.ratio / a.value[p.value.offset]), g = () => {
			let { x: e, y: n } = Rh.getScale(i.value);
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
		return wm(/* @__PURE__ */ sn(n, "scrollbarElement"), "mousemove", S), wm(/* @__PURE__ */ sn(n, "scrollbarElement"), "mouseleave", C), (t, n) => (K(), Da(Do, {
			name: B(r).b("fade"),
			persisted: ""
		}, {
			default: Vn(() => [Hn(J("div", {
				ref_key: "instance",
				ref: i,
				class: N([B(r).e("bar"), B(r).is(p.value.key)]),
				onMousedown: v,
				onClick: n[0] ||= Os(() => {}, ["stop"])
			}, [J("div", {
				ref_key: "thumb",
				ref: a,
				class: N(B(r).e("thumb")),
				style: ce(m.value),
				onMousedown: _
			}, null, 38)], 34), [[Go, e.always || s.value]])]),
			_: 1
		}, 8, ["name"]));
	}
}), Vh = /* @__PURE__ */ Tr({
	__name: "bar",
	props: Lm,
	setup(e, { expose: t }) {
		let n = e, r = H(um), i = /* @__PURE__ */ z(0), a = /* @__PURE__ */ z(0), o = /* @__PURE__ */ z(""), s = /* @__PURE__ */ z(""), c = /* @__PURE__ */ z(1), l = /* @__PURE__ */ z(1);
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
		}), (t, n) => (K(), q(W, null, [Y(Bh, {
			move: i.value,
			ratio: l.value,
			size: o.value,
			always: e.always
		}, null, 8, [
			"move",
			"ratio",
			"size",
			"always"
		]), Y(Bh, {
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
}), Hh = null;
function Uh(e = !1) {
	if (!_m) return "negative";
	if (Hh === null || e) {
		let e = document.createElement("div"), t = e.style;
		t.width = "50px", t.height = "50px", t.overflow = "scroll", t.direction = "rtl", t.position = "absolute", t.visibility = "hidden", t.top = "-9999px";
		let n = document.createElement("div"), r = n.style;
		r.width = "100px", r.height = "100px", e.appendChild(n), document.body.appendChild(e), e.scrollLeft > 0 ? Hh = "positive-descending" : (e.scrollLeft = 1, Hh = e.scrollLeft === 0 ? "negative" : "positive-ascending"), document.body.removeChild(e);
	}
	return Hh;
}
// node_modules/.pnpm/element-plus@2.14.9_vue@3.5.47_typescript@5.9.3_/node_modules/element-plus/es/components/scrollbar/src/mask.mjs
var Wh = /* @__PURE__ */ Tr({
	__name: "mask",
	props: { mask: {
		type: [Boolean, String],
		required: !0
	} },
	setup(e, { expose: t }) {
		let n = Im("scrollbar"), r = H(um), i = [
			"top",
			"bottom",
			"left",
			"right"
		], a = /* @__PURE__ */ Vt({
			top: !1,
			bottom: !1,
			left: !1,
			right: !1
		}), o = /* @__PURE__ */ Zt({}), s = () => {
			let e = r.wrapElement;
			if (!e) return;
			let { clientHeight: t, scrollHeight: n, scrollTop: i, clientWidth: o, scrollWidth: s, scrollLeft: c } = e, l = n - t, u = s - o, d = t > 0 && l > 1, f = o > 0 && u > 1, p = c;
			if (f && km(e, "direction") === "rtl") switch (Uh()) {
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
		}), (t, r) => (K(), q("div", {
			class: N(B(n).e("mask")),
			"aria-hidden": "true"
		}, [(K(), q(W, null, ei(i, (t) => Y(Do, {
			key: t,
			name: B(n).b("mask-fade")
		}, {
			default: Vn(() => [e.mask === !0 || e.mask === t ? Hn((K(), q("div", {
				key: 0,
				class: N(B(n).e(`${t}-mask`)),
				style: ce(o.value[t]),
				"aria-hidden": "true"
			}, null, 6)), [[Go, B(a)[t]]]) : La("v-if", !0)]),
			_: 2
		}, 1032, ["name"])), 64))], 2));
	}
}), Gh = ["tabindex"], Kh = "ElScrollbar", qh = Gp(/* @__PURE__ */ Tr({
	name: Kh,
	__name: "scrollbar",
	props: am,
	emits: om,
	setup(e, { expose: t, emit: n }) {
		let r = e, i = n, a = Im("scrollbar"), o, s, c, l = 0, u = 0, d = 0, f = "", p = {
			bottom: !1,
			top: !1,
			right: !1,
			left: !1
		}, m = /* @__PURE__ */ z(), h = /* @__PURE__ */ z(), g = /* @__PURE__ */ z(), _ = /* @__PURE__ */ z(), y = /* @__PURE__ */ z(), b = Z(() => {
			let e = {}, t = Am(r.height), n = Am(r.maxHeight);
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
					bottom: !jm(h.value.scrollHeight - r.distance, h.value.clientHeight + u),
					top: u <= r.distance && e !== 0,
					right: !jm(h.value.scrollWidth - r.distance, h.value.clientWidth + d) && t !== d,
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
			v(e) ? h.value.scrollTo(e) : Yp(e) && Yp(t) && h.value.scrollTo(e, t);
		}
		let O = (e) => {
			Yp(e) ? h.value.scrollTop = e : pm(Kh, "value must be a number");
		}, k = (e) => {
			Yp(e) ? h.value.scrollLeft = e : pm(Kh, "value must be a number");
		}, A = () => {
			_.value?.update(), y.value?.update(), p[f] = !1, h.value && _.value?.handleScroll(h.value);
		}, j = () => {
			l ||= requestAnimationFrame(() => {
				l = 0, h.value && (_.value?.update(), _.value?.handleScroll(h.value), y.value?.update());
			});
		};
		return Jn(() => r.noresize, (e) => {
			e ? (o?.(), s?.(), c?.()) : ({stop: o} = Dm(g, A), {stop: s} = Dm(h, A), c = wm("resize", A));
		}, { immediate: !0 }), Jn(() => [r.maxHeight, r.height], () => {
			(!r.native || r.mask) && On(() => {
				A();
			});
		}), Wn(um, /* @__PURE__ */ Bt({
			scrollbarElement: m,
			wrapElement: h
		})), Nr(() => {
			h.value && (h.value.scrollTop = u, h.value.scrollLeft = d, y.value?.update());
		}), Br(() => {
			(!r.native || r.mask) && On(() => {
				A();
			});
		}), Hr(() => A()), t({
			wrapRef: h,
			update: A,
			scrollTo: D,
			setScrollTop: O,
			setScrollLeft: k,
			handleScroll: E
		}), (t, n) => (K(), q("div", {
			ref_key: "scrollbarRef",
			ref: m,
			class: N(B(a).b())
		}, [
			J("div", {
				ref_key: "wrapRef",
				ref: h,
				class: N(x.value),
				style: ce(b.value),
				tabindex: e.tabindex,
				onScroll: E,
				onTransitionend: j,
				onAnimationend: j
			}, [(K(), Da(Zr(e.tag), {
				id: e.id,
				ref_key: "resizeRef",
				ref: g,
				class: N(S.value),
				style: ce(e.viewStyle),
				role: e.role,
				"aria-label": e.ariaLabel,
				"aria-orientation": e.ariaOrientation
			}, {
				default: Vn(() => [ti(t.$slots, "default")]),
				_: 3
			}, 8, [
				"id",
				"class",
				"style",
				"role",
				"aria-label",
				"aria-orientation"
			]))], 46, Gh),
			Y(Do, { name: B(a).b("mask-fade") }, {
				default: Vn(() => [e.mask ? (K(), Da(Wh, {
					key: 0,
					ref_key: "maskRef",
					ref: y,
					mask: e.mask
				}, null, 8, ["mask"])) : La("v-if", !0)]),
				_: 1
			}, 8, ["name"]),
			e.native ? La("v-if", !0) : (K(), Da(Vh, {
				key: 0,
				ref_key: "barRef",
				ref: _,
				always: e.always,
				"min-size": e.minSize
			}, null, 8, ["always", "min-size"]))
		], 2));
	}
})), Jh = "update:modelValue", Yh = "change", Xh = tm({
	type: String,
	values: [
		"",
		"default",
		"small",
		"large"
	],
	required: !1
}), Zh = Symbol("size"), Qh = () => {
	let e = H(Zh, {});
	return Z(() => B(e.size) || "");
}, $h = {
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
	size: Xh,
	tabindex: [String, Number],
	validateEvent: {
		type: Boolean,
		default: !0
	},
	ariaLabel: String,
	...im(["ariaControls"])
}, eg = {
	[Jh]: (e) => g(e) || Yp(e) || Jp(e),
	change: (e) => g(e) || Yp(e) || Jp(e)
}, tg = Symbol("checkboxGroupContextKey"), ng = ({ from: e, replacement: t, scope: n, version: r, ref: i, type: a = "API" }, o) => {
	Jn(() => B(o), (o) => {
		o && pm(n, `[${a}] ${e} is about to be deprecated in version ${r}, please use ${t} instead.
For more detail, please visit: ${i}
`);
	}, { immediate: !0 });
}, rg = {
	prefix: Math.floor(Math.random() * 1e4),
	current: 0
}, ig = Symbol("elIdInjection"), ag = () => qa() ? H(ig, rg) : rg, og = (e) => {
	let t = ag();
	!_m && t === rg && pm("IdInjection", "Looks like you are using server rendering, you must provide a id provider to ensure the hydration process to be succeed\nusage: app.provide(ID_INJECTION_KEY, {\n  prefix: number,\n  current: number,\n})");
	let n = Fm();
	return hm(() => B(e) || `${n.value}-id-${t.prefix}-${t.current++}`);
}, sg = Symbol("formContextKey"), cg = Symbol("formItemContextKey"), lg = () => ({
	form: H(sg, void 0),
	formItem: H(cg, void 0)
}), ug = (e, { formItemContext: t, disableIdGeneration: n, disableIdManagement: r }) => {
	n ||= /* @__PURE__ */ z(!1), r ||= /* @__PURE__ */ z(!1);
	let i = qa(), a = () => {
		let e = i?.parent;
		for (; e;) {
			if (e.type.name === "ElFormItem") return !1;
			if (e.type.name === "ElLabelWrap") return !0;
			e = e.parent;
		}
		return !1;
	}, o = /* @__PURE__ */ z(), s, c = Z(() => !!(!(e.label || e.ariaLabel) && t && t.inputIds && t.inputIds?.length <= 1));
	return Br(() => {
		s = Jn([/* @__PURE__ */ sn(e, "id"), n], ([e, n]) => {
			let i = e ?? (n ? void 0 : og().value);
			i !== o.value && (t?.removeInputId && !a() && (o.value && t.removeInputId(o.value), !r?.value && !n && i && t.addInputId(i)), o.value = i);
		}, { immediate: !0 });
	}), Wr(() => {
		s && s(), t?.removeInputId && o.value && t.removeInputId(o.value);
	}), {
		isLabeledByFormItem: c,
		inputId: o
	};
}, dg = (e) => {
	let t = qa();
	return Z(() => t?.proxy?.$props?.[e]);
}, fg = (e, t = {}) => {
	let n = /* @__PURE__ */ z(void 0), r = t.prop ? n : dg("size"), i = t.global ? n : Qh(), a = t.form ? { size: void 0 } : H(sg, void 0), o = t.formItem ? { size: void 0 } : H(cg, void 0);
	return Z(() => r.value || B(e) || o?.size || a?.size || i.value || "");
}, pg = (e) => {
	let t = dg("disabled"), n = H(sg, void 0);
	return Z(() => t.value ?? B(e) ?? n?.disabled ?? !1);
}, mg = ({ model: e, isChecked: t }) => {
	let n = H(tg, void 0), r = H(sg, void 0), i = Z(() => {
		let r = n?.max?.value, i = n?.min?.value;
		return !qp(r) && e.value.length >= r && !t.value || !qp(i) && e.value.length <= i && t.value;
	});
	return {
		isDisabled: pg(Z(() => n === void 0 ? r?.disabled ?? i.value : n.disabled?.value || i.value)),
		isLimitDisabled: i
	};
}, hg = (e, { model: t, isLimitExceeded: n, hasOwnLabel: i, isDisabled: a, isLabeledByFormItem: o }) => {
	let s = H(tg, void 0), { formItem: c } = lg(), { emit: l } = qa();
	function u(t) {
		return [
			!0,
			e.trueValue,
			e.trueLabel
		].includes(t) ? e.trueValue ?? e.trueLabel ?? !0 : e.falseValue ?? e.falseLabel ?? !1;
	}
	function d(e, t) {
		l(Yh, u(e), t);
	}
	function f(e) {
		if (n.value) return;
		let t = e.target;
		l(Yh, u(t.checked), e);
	}
	async function p(r) {
		n.value || i.value || a.value || !o.value || r.composedPath().some((e) => e.tagName === "LABEL") || (t.value = u([
			!1,
			e.falseValue,
			e.falseLabel
		].includes(t.value)), await On(), d(t.value, r));
	}
	let m = Z(() => s?.validateEvent || e.validateEvent);
	return Jn(() => e.modelValue, () => {
		m.value && c?.validate("change").catch(r);
	}), {
		handleChange: f,
		onClickRoot: p
	};
}, gg = (e) => {
	let t = /* @__PURE__ */ z(!1), { emit: n, vnode: r } = qa(), i = H(tg, void 0), a = Z(() => qp(i) === !1), o = /* @__PURE__ */ z(!1), s = Z(() => {
		let e = r.props ?? {};
		return "modelValue" in e || "model-value" in e;
	}), c = Z({
		get() {
			return a.value ? i?.modelValue?.value : s.value ? e.modelValue : t.value;
		},
		set(e) {
			a.value && d(e) ? (o.value = i?.max?.value !== void 0 && e.length > i?.max.value && e.length > c.value.length, o.value === !1 && i?.changeEvent?.(e)) : (n(Jh, e), t.value = e);
		}
	});
	return {
		model: c,
		isGroup: a,
		isLimitExceeded: o
	};
}, _g = (e, t, { model: n }) => {
	let r = H(tg, void 0), i = /* @__PURE__ */ z(!1), a = Z(() => Xp(e.value) ? e.label : e.value), o = Z(() => {
		let t = n.value;
		return Jp(t) ? t : d(t) ? v(a.value) ? t.map(L).some((e) => jp(e, a.value)) : t.map(L).includes(a.value) : t == null ? !!t : t === e.trueValue || t === e.trueLabel;
	});
	return {
		checkboxButtonSize: fg(Z(() => r?.size?.value), { prop: !0 }),
		isChecked: o,
		isFocused: i,
		checkboxSize: fg(Z(() => r?.size?.value)),
		hasOwnLabel: Z(() => !!t.default || !Xp(a.value)),
		actualValue: a
	};
}, vg = (e, t) => {
	let { formItem: n } = lg(), { model: r, isGroup: i, isLimitExceeded: a } = gg(e), { isFocused: o, isChecked: s, checkboxButtonSize: c, checkboxSize: l, hasOwnLabel: u, actualValue: f } = _g(e, t, { model: r }), { isDisabled: p } = mg({
		model: r,
		isChecked: s
	}), { inputId: m, isLabeledByFormItem: h } = ug(e, {
		formItemContext: n,
		disableIdGeneration: u,
		disableIdManagement: i
	}), { handleChange: g, onClickRoot: _ } = hg(e, {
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
	})(), ng({
		from: "label act as value",
		replacement: "value",
		version: "3.0.0",
		scope: "el-checkbox",
		ref: "https://element-plus.org/en-US/component/checkbox.html"
	}, Z(() => i.value && Xp(e.value))), ng({
		from: "true-label",
		replacement: "true-value",
		version: "3.0.0",
		scope: "el-checkbox",
		ref: "https://element-plus.org/en-US/component/checkbox.html"
	}, Z(() => !!e.trueLabel)), ng({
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
}, yg = [
	"id",
	"indeterminate",
	"name",
	"tabindex",
	"disabled"
], bg = /* @__PURE__ */ Tr({
	name: "ElCheckbox",
	__name: "checkbox",
	props: $h,
	emits: eg,
	setup(e) {
		let t = e, { inputId: n, isLabeledByFormItem: r, isChecked: i, isDisabled: a, isFocused: o, checkboxSize: s, hasOwnLabel: c, model: l, actualValue: u, handleChange: d, onClickRoot: f } = vg(t, si()), p = Z(() => t.trueValue || t.falseValue || t.trueLabel || t.falseLabel ? {
			"true-value": t.trueValue ?? t.trueLabel ?? !0,
			"false-value": t.falseValue ?? t.falseLabel ?? !1
		} : { value: u.value }), m = Im("checkbox"), h = Z(() => [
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
		return (t, i) => (K(), Da(Zr(!B(c) && B(r) ? "span" : "label"), {
			for: !B(c) && B(r) ? null : B(n),
			class: N(h.value),
			"aria-controls": e.indeterminate ? e.ariaControls : null,
			"aria-checked": e.indeterminate ? "mixed" : void 0,
			"aria-label": e.ariaLabel,
			onClick: B(f)
		}, {
			default: Vn(() => [J("span", { class: N(g.value) }, [Hn(J("input", Va({
				id: B(n),
				"onUpdate:modelValue": i[0] ||= (e) => /* @__PURE__ */ R(l) ? l.value = e : null,
				class: B(m).e("original"),
				type: "checkbox",
				indeterminate: e.indeterminate,
				name: e.name,
				tabindex: e.tabindex,
				disabled: B(a)
			}, p.value, {
				onChange: i[1] ||= (...e) => B(d) && B(d)(...e),
				onFocus: i[2] ||= (e) => o.value = !0,
				onBlur: i[3] ||= (e) => o.value = !1,
				onClick: i[4] ||= Os(() => {}, ["stop"])
			}), null, 16, yg), [[Ss, B(l)]]), J("span", { class: N(B(m).e("inner")) }, null, 2)], 2), B(c) ? (K(), q("span", {
				key: 0,
				class: N(B(m).e("label"))
			}, [ti(t.$slots, "default"), t.$slots.default ? La("v-if", !0) : (K(), q(W, { key: 0 }, [Fa(we(e.label), 1)], 64))], 2)) : La("v-if", !0)]),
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
}), xg = [
	"name",
	"tabindex",
	"disabled"
], Sg = /* @__PURE__ */ Tr({
	name: "ElCheckboxButton",
	__name: "checkbox-button",
	props: $h,
	emits: eg,
	setup(e) {
		let t = e, { isFocused: n, isChecked: r, isDisabled: i, checkboxButtonSize: a, model: o, actualValue: s, handleChange: c } = vg(t, si()), l = Z(() => t.trueValue || t.falseValue || t.trueLabel || t.falseLabel ? {
			"true-value": t.trueValue ?? t.trueLabel ?? !0,
			"false-value": t.falseValue ?? t.falseLabel ?? !1
		} : { value: s.value }), u = H(tg, void 0), d = Im("checkbox"), f = Z(() => {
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
		return (t, a) => (K(), q("label", { class: N(p.value) }, [Hn(J("input", Va({
			"onUpdate:modelValue": a[0] ||= (e) => /* @__PURE__ */ R(o) ? o.value = e : null,
			class: B(d).be("button", "original"),
			type: "checkbox",
			name: e.name,
			tabindex: e.tabindex,
			disabled: B(i)
		}, l.value, {
			onChange: a[1] ||= (...e) => B(c) && B(c)(...e),
			onFocus: a[2] ||= (e) => n.value = !0,
			onBlur: a[3] ||= (e) => n.value = !1,
			onClick: a[4] ||= Os(() => {}, ["stop"])
		}), null, 16, xg), [[Ss, B(o)]]), t.$slots.default || e.label ? (K(), q("span", {
			key: 0,
			class: N(B(d).be("button", "inner")),
			style: ce(B(r) ? f.value : void 0)
		}, [ti(t.$slots, "default", {}, () => [Fa(we(e.label), 1)])], 6)) : La("v-if", !0)], 2));
	}
}), Cg = nm({
	modelValue: {
		type: $p(Array),
		default: () => []
	},
	disabled: {
		type: Boolean,
		default: void 0
	},
	min: Number,
	max: Number,
	size: Xh,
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
	options: { type: $p(Array) },
	props: {
		type: $p(Object),
		default: () => Tg
	},
	type: {
		type: String,
		values: ["checkbox", "button"],
		default: "checkbox"
	},
	...im(["ariaLabel"])
}), wg = {
	[Jh]: (e) => d(e),
	change: (e) => d(e)
}, Tg = {
	label: "label",
	value: "value",
	disabled: "disabled"
}, Eg = /* @__PURE__ */ Tr({
	name: "ElCheckboxGroup",
	__name: "checkbox-group",
	props: Cg,
	emits: wg,
	setup(e, { emit: t }) {
		let n = e, i = t, a = Im("checkbox"), o = pg(), { formItem: s } = lg(), { inputId: c, isLabeledByFormItem: l } = ug(n, { formItemContext: s }), u = async (e) => {
			i(Jh, e), await On(), i(Yh, e);
		}, d = Z({
			get() {
				return n.modelValue;
			},
			set(e) {
				u(e);
			}
		}), f = Z(() => ({
			...Tg,
			...n.props
		})), p = (e) => {
			let { label: t, value: n, disabled: r } = f.value, i = {
				label: e[t],
				value: e[n],
				disabled: e[r]
			};
			return {
				...zp(e, [
					t,
					n,
					r
				]),
				...i
			};
		}, m = Z(() => n.type === "button" ? Sg : bg);
		return Wn(tg, {
			...Up(/* @__PURE__ */ rn(n), [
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
		}), Jn(() => n.modelValue, (e, t) => {
			n.validateEvent && !jp(e, t) && s?.validate("change").catch(r);
		}), (t, n) => (K(), Da(Zr(e.tag), {
			id: B(c),
			class: N(B(a).b("group")),
			role: "group",
			"aria-label": B(l) ? void 0 : e.ariaLabel || "checkbox-group",
			"aria-labelledby": B(l) ? B(s)?.labelId : void 0
		}, {
			default: Vn(() => [ti(t.$slots, "default", {}, () => [(K(!0), q(W, null, ei(e.options, (e, t) => (K(), Da(Zr(m.value), Va({ key: t }, { ref_for: !0 }, p(e)), null, 16))), 128))])]),
			_: 3
		}, 8, [
			"id",
			"class",
			"aria-label",
			"aria-labelledby"
		]));
	}
}), Dg = Gp(bg, {
	CheckboxButton: Sg,
	CheckboxGroup: Eg
});
Kp(Sg), Kp(Eg);
// src/ui/artwork.ts
const { artNames: kg, artColors: jg, drawArtwork: Ng, createArtSurface: Fg } = (() => {
// The gallery and full-size scenes share deterministic drawing routines.
const palettes = [
    // Tidal silk
    [
        ['#f4fbfb', '#cee9ee', '#95cddd', '#b8b3e0', '#ffe7c4', '#ffffff'],
        ['#0d1627', '#182b3e', '#246b7d', '#4f4d7a', '#a17e77', '#a9d5e6'],
    ],
    // Porcelain petals
    [
        ['#fff7f2', '#f8ded3', '#f1b4a6', '#caaac8', '#fff2b9', '#ffffff'],
        ['#1e1628', '#3b2133', '#844b4f', '#653e65', '#af7b59', '#e6c7b9'],
    ],
    // Mist in the hills
    [
        ['#f9fbf2', '#d7e7df', '#92c0b4', '#7fa3b5', '#ffd7a6', '#ffffff'],
        ['#071b24', '#16363b', '#31675f', '#20415c', '#a7835d', '#aad4cb'],
    ],
    // Orbital light
    [
        ['#f6f5ff', '#dfdef8', '#a1bcf0', '#c5a5da', '#ffe1b3', '#ffffff'],
        ['#0e1129', '#222544', '#375b8c', '#684274', '#957570', '#c1cde6'],
    ],
];
const artNames = [
    ['潮汐丝绸', 'Tidal Silk'],
    ['瓷光花瓣', 'Porcelain Petals'],
    ['雾山', 'Misty Hills'],
    ['星环', 'Orbital Light'],
    ['极光峡湾', 'Aurora Fjord'],
    ['落日海湾', 'Sunset Bay'],
    ['星轨', 'Star Trails'],
    ['风中花野', 'Wildflower Meadow'],
    ['流金沙丘', 'Golden Dunes'],
    ['青瓷冰裂', 'Celadon Glaze'],
    ['玻璃雨幕', 'Rain on Glass'],
    ['浮冰群岛', 'Ice Floes'],
    ['睡莲水光', 'Water Lilies'],
    ['霓虹海港', 'Neon Harbor'],
    ['竹林', 'Bamboo Grove'],
    ['月下云海', 'Moonlit Clouds'],
    ['雪峰松林', 'Alpine Pines'],
    ['深海水母', 'Jellyfish'],
    ['青海波纹', 'Seigaiha'],
    ['热气球', 'Balloons'],
];
const artCount = artNames.length;
// Light and dark controls share a palette with the background's secondary hue.
const artColors = [
    ['#1557ad', '#98c4ff', '#6860cc'],
    ['#00658c', '#81d4ff', '#00a5b1'],
    ['#206538', '#94e7a2', '#88a12c'],
    ['#00685c', '#68e2ce', '#248baa'],
    ['#8c5200', '#ffd080', '#dc8924'],
    ['#ab401c', '#ffb291', '#e57541'],
    ['#a51e54', '#ffabcb', '#ec6081'],
    ['#812590', '#e5acff', '#ab58d8'],
    ['#4932ad', '#bfafff', '#4a6bda'],
    ['#36455a', '#d0daeb', '#727b85'],
];
// Each day/night swatch already includes its lightness adjustment. Derive
// themed pigments before drawing, retaining luminance and transparency.
function sceneColors(theme) {
    const palette = typeof theme === 'string' && /^#[a-f0-9]{6}$/i.test(theme)
        ? [theme, theme, theme]
        : artColors[Number(theme)];
    if (!palette)
        return (hex) => hex;
    const cache = new Map();
    const rgb = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
    const luminance = (v) => 0.3 * v[0] + 0.59 * v[1] + 0.11 * v[2];
    const primary = rgb(palette[0]);
    const secondary = rgb(palette[2]);
    return (hex) => {
        const saved = cache.get(hex);
        if (saved)
            return saved;
        const base = rgb(hex);
        const light = luminance(base);
        const hue = primary.map((v, i) => v + ((secondary[i] - v) * light) / 255);
        const level = luminance(hue);
        // Compress chroma near the ends of the range instead of clipping channels.
        const scale = Math.min(1, light / Math.max(1, level - Math.min(...hue)), (255 - light) / Math.max(1, Math.max(...hue) - level));
        const channels = base.map((v, i) => {
            const themed = light + (hue[i] - level) * scale;
            return Math.round(v * 0.31 + themed * 0.69)
                .toString(16)
                .padStart(2, '0');
        });
        const pigment = '#' + channels.join('') + hex.slice(7);
        cache.set(hex, pigment);
        return pigment;
    };
}
// A fixed, seamless grain breaks up colour banding without reading back the scene.
let grain;
function finishPaper(ctx) {
    const { width, height } = ctx.canvas;
    if (width < 400)
        return;
    if (!grain) {
        const tile = document.createElement('canvas');
        tile.width = tile.height = 192;
        const brush = tile.getContext('2d');
        if (!brush)
            return;
        const pixels = brush.createImageData(tile.width, tile.height);
        let seed = 7429;
        for (let i = 0; i < pixels.data.length; i += 4) {
            seed = (Math.imul(1664525, seed) + 1013904223) >>> 0;
            const value = seed >>> 24;
            pixels.data[i] = pixels.data[i + 1] = pixels.data[i + 2] = value;
            pixels.data[i + 3] = 255;
        }
        brush.putImageData(pixels, 0, 0);
        grain = tile;
    }
    const pattern = ctx.createPattern(grain, 'repeat');
    if (!pattern)
        return;
    ctx.save();
    ctx.resetTransform();
    ctx.globalAlpha = 0.033;
    ctx.fillStyle = pattern;
    ctx.fillRect(0, 0, width, height);
    ctx.restore();
}
function drawArtwork(canvas, index, dark, theme = -1) {
    const ctx = canvas.getContext('2d');
    if (!ctx || !canvas.width || !canvas.height)
        return;
    const pigment = sceneColors(theme);
    const style = ((Math.trunc(index) % artCount) + artCount) % artCount;
    const w = 1000;
    const h = (w * canvas.height) / canvas.width;
    const tau = Math.PI * 2;
    ctx.save();
    ctx.globalAlpha = 1;
    ctx.setTransform(canvas.width / w, 0, 0, canvas.width / w, 0, 0);
    if (style >= palettes.length) {
        paintScene(ctx, style, dark, w, h, pigment);
        ctx.restore();
        finishPaper(ctx);
        return;
    }
    const [paper, sky, ink, shadow, gold, light] = palettes[style][dark ? 1 : 0].map(pigment);
    const base = ctx.createLinearGradient(0, 0, w * 0.3, h);
    [paper, sky, paper, sky, paper].forEach((c, i) => base.addColorStop(i / 4, c));
    ctx.fillStyle = base;
    ctx.fillRect(0, 0, w, h);
    function glow(c, x, y, r, color, opacity) {
        const g = c.createRadialGradient(x, y, 0, x, y, r);
        g.addColorStop(0, color);
        g.addColorStop(1, color + '00');
        c.fillStyle = g;
        c.globalAlpha = opacity;
        c.fillRect(x - r, y - r, 2 * r, 2 * r);
    }
    const bands = Math.max(3, Math.round(h / 570));
    const step = h / bands;
    for (let i = 0; i < bands; i++) {
        glow(ctx, i % 2 ? 150 : 850, (i + 0.35) * step, 550, ink, 0.47);
        glow(ctx, i % 2 ? 810 : 190, (i + 0.7) * step, 470, gold, dark ? 0.19 : 0.42);
    }
    // Keep the fine detail anchored to the same points in previews and full scenes.
    let state = 71803 + style;
    const sample = () => {
        state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
        return state / 4294967296;
    };
    const gilt = pigment(dark ? '#ffdcac' : '#c27a48');
    const deep = pigment(dark ? '#060c24' : '#466388');
    if (style === 0) {
        // Twisting ribbons with a pinched waist and fine engraved contours.
        for (let i = -1; i <= bands; i++) {
            ctx.save();
            ctx.translate(i % 2 ? w : 0, (i + 0.42 + 0.13 * Math.sin(i * 2)) * step);
            ctx.scale(i % 2 ? -1 : 1, step / (400 + 85 * Math.cos(i * 2)));
            const lift = 190 * Math.sin(i * 2.4 + 0.45);
            const fall = 145 * Math.cos(i * 2.4);
            const ribbon = ctx.createLinearGradient(0, 130, w, -180);
            ribbon.addColorStop(0, shadow);
            ribbon.addColorStop(0.36, ink);
            ribbon.addColorStop(0.51, sky);
            ribbon.addColorStop(0.63, light);
            ribbon.addColorStop(0.71, gold);
            ribbon.addColorStop(0.87, ink);
            ribbon.addColorStop(1, shadow);
            ctx.beginPath();
            ctx.moveTo(-50, 100);
            ctx.bezierCurveTo(340, -440 + lift, 610, 370 + fall, 1050, -230);
            ctx.lineTo(1050, 55);
            ctx.bezierCurveTo(580, 450 + fall, 370, -530 + lift, -50, 380);
            ctx.closePath();
            ctx.globalAlpha = dark ? 0.37 : 0.58;
            ctx.fillStyle = ribbon;
            ctx.fill();
            for (let j = -6; j <= 64; j++) {
                const t = j / 60 + 0.023 * Math.sin(j * 0.42);
                ctx.beginPath();
                ctx.moveTo(-50, 100 + 280 * t);
                ctx.bezierCurveTo(340 + 30 * t, -440 + lift - 90 * t, 610 - 30 * t, 370 + fall + 80 * t, 1050, -230 + 285 * t);
                ctx.strokeStyle = j % 15 === 0 ? gilt : j % 5 ? light : deep;
                ctx.globalAlpha = j % 15 ? 0.11 + sample() * 0.29 : 0.68;
                ctx.lineWidth = j % 15 ? 0.6 + sample() : 2;
                ctx.stroke();
                if (j % 15 === 0) {
                    ctx.setLineDash([1, 9, 2, 5]);
                    ctx.lineWidth = 5;
                    ctx.strokeStyle = light;
                    ctx.stroke();
                    ctx.setLineDash([]);
                }
            }
            ctx.restore();
        }
    }
    else if (style === 1) {
        // Offset, translucent fans. Petals catch light along one folded edge.
        for (let i = 0; i < bands; i++) {
            ctx.save();
            ctx.translate(i % 2 ? 846 : 85, (i + 0.53) * step);
            ctx.scale(i % 2 ? -1 : 1, step / 457);
            for (let j = 0; j < 7; j++) {
                ctx.save();
                ctx.rotate((j - 3) * 0.32 + 0.22 * Math.sin(i * 2));
                const reach = 515 + 170 * Math.cos(j * 1.3 + i);
                const petal = ctx.createLinearGradient(0, -155, 60, 112);
                petal.addColorStop(0, light);
                petal.addColorStop(0.31, j % 2 ? ink : shadow);
                petal.addColorStop(0.78, j % 3 ? sky : gold);
                petal.addColorStop(1, paper);
                ctx.beginPath();
                ctx.moveTo(0, 0);
                ctx.bezierCurveTo(reach * 0.26, -90, reach * 0.77, -264, reach, -61);
                ctx.bezierCurveTo(reach * 0.88, 166, reach * 0.43, 134, 0, 0);
                ctx.globalAlpha = dark ? 0.58 : 0.72;
                ctx.fillStyle = petal;
                ctx.fill();
                ctx.strokeStyle = light;
                ctx.lineWidth = 2;
                ctx.stroke();
                ctx.clip();
                const vein = ctx.createLinearGradient(0, 0, reach, 0);
                vein.addColorStop(0, gilt);
                vein.addColorStop(0.48, light + '38');
                vein.addColorStop(0.91, light);
                vein.addColorStop(1, gold);
                ctx.strokeStyle = vein;
                ctx.beginPath();
                for (let n = -11; n <= 11; n++) {
                    ctx.moveTo(0, 0);
                    ctx.bezierCurveTo(reach * 0.3, n * 6, reach * 0.62, n * 22, reach, -61 + n * 3);
                }
                ctx.lineWidth = 0.95;
                ctx.stroke();
                ctx.beginPath();
                ctx.moveTo(0, 0);
                ctx.bezierCurveTo(reach * 0.32, -12, reach * 0.69, 52, reach, -61);
                ctx.quadraticCurveTo(reach * 0.74, 104, 0, 0);
                ctx.fillStyle = vein;
                ctx.globalAlpha = 0.52;
                ctx.fill();
                ctx.restore();
            }
            glow(ctx, 0, 0, 177, gold, 0.56);
            for (let n = 0; n < 44; n++) {
                const a = (sample() - 0.5) * 3.8;
                const r = 36 + sample() * 117;
                const x = r * Math.cos(a), y = r * Math.sin(a);
                ctx.beginPath();
                ctx.moveTo(0, 0);
                ctx.quadraticCurveTo(x * 0.6, y * 0.35, x, y);
                ctx.strokeStyle = gilt;
                ctx.globalAlpha = 0.48;
                ctx.stroke();
                ctx.beginPath();
                ctx.ellipse(x, y, 6, 3, a, 0, tau);
                ctx.fillStyle = n % 2 ? light : gilt;
                ctx.globalAlpha = 0.82;
                ctx.fill();
            }
            ctx.restore();
        }
    }
    else if (style === 2) {
        const sunX = 276, sunY = step * 0.48, radius = Math.min(88, step * 0.19);
        glow(ctx, sunX, sunY, radius * 3.8, gold, 0.67);
        ctx.beginPath();
        ctx.arc(sunX, sunY, radius, 0, tau);
        const disc = ctx.createLinearGradient(0, sunY - radius, 0, sunY + radius);
        disc.addColorStop(0, light);
        disc.addColorStop(1, gilt);
        ctx.fillStyle = disc;
        ctx.globalAlpha = 0.91;
        ctx.fill();
        for (let k = 0; k < 11; k++) {
            const x = 460 + k * 26, y = sunY - 70 + Math.abs(k - 6) * 11 + sample() * 33;
            const wing = 6 + sample() * 11;
            ctx.beginPath();
            ctx.moveTo(x - wing, y - wing * 0.42);
            ctx.quadraticCurveTo(x - 3, y - wing * 0.56, x, y);
            ctx.quadraticCurveTo(x + 4, y - wing * 0.75, x + wing, y - wing * 0.6);
            ctx.strokeStyle = deep;
            ctx.lineWidth = 2.4;
            ctx.globalAlpha = 0.68;
            ctx.stroke();
        }
        for (let i = 0; i < bands; i++) {
            const y = step * (i + 0.59);
            for (let j = 0; j < 4; j++) {
                const mid = y + step * (0.07 + 0.212 * j);
                const fog = ctx.createLinearGradient(0, mid - step * 0.21, 0, mid + step * 0.61);
                fog.addColorStop(0, j % 2 ? deep : shadow);
                fog.addColorStop(0.25, j % 2 ? shadow : ink);
                fog.addColorStop(0.72, sky);
                fog.addColorStop(1, paper);
                const trees = new Path2D();
                ctx.beginPath();
                for (let x = 0; x <= w; x += 2) {
                    const p = x * 0.006 + i * 2.1 + j * 1.76;
                    const ridge = Math.sin(p) +
                        0.39 * Math.sin(p * 2.8) +
                        0.13 * Math.cos(p * 8.6) +
                        0.044 * Math.sin(p * 23) +
                        0.014 * Math.cos(p * 61);
                    const top = mid + step * (0.14 + 0.041 * j) * ridge;
                    ctx.lineTo(x, top);
                    if (j >= 1 && sample() < 0.36 + ridge * 0.14) {
                        const s = (3 + 2 * j) * (0.53 + sample() * 2.4);
                        trees.moveTo(x - s * 0.19, top + 4);
                        trees.lineTo(x, top - s);
                        trees.lineTo(x + s * 0.19, top + 4);
                    }
                }
                ctx.lineTo(w, h);
                ctx.lineTo(0, h);
                ctx.closePath();
                ctx.globalAlpha = 0.56 + j * 0.12;
                ctx.fillStyle = fog;
                ctx.fill();
                ctx.fill(trees);
                ctx.save();
                ctx.translate(sample() * w, mid + 0.13 * step);
                ctx.scale(1, 0.11);
                glow(ctx, 0, 0, 400, light, dark ? 0.19 : 0.53);
                ctx.restore();
            }
        }
    }
    else {
        // Scatter stars behind the tilted ring system.
        for (let i = 0; i < 520; i++) {
            const x = sample() * w, y = sample() * h, r = 0.6 + sample() * 1.7;
            ctx.globalAlpha = sample() * 0.7 + 0.21;
            ctx.fillStyle = i % 6 ? light : gilt;
            ctx.beginPath();
            ctx.arc(x, y, r, 0, tau);
            ctx.fill();
            if (i % 22 === 0) {
                ctx.fillRect(x - 6, y - 0.5, 12, 1);
                ctx.fillRect(x - 0.5, y - 9, 1, 18);
                glow(ctx, x, y, 23, light, 0.48);
            }
        }
        for (let i = 0; i < bands - 1; i++) {
            ctx.save();
            ctx.translate(i % 2 ? 833 : 275, ((i + 0.43) * h) / (bands - 1));
            ctx.rotate(i % 2 ? 0.53 : -0.39);
            const tilt = Math.min(0.63, step / 1150);
            const radius = i % 2 ? 86 : 162;
            glow(ctx, 0, 0, radius * 1.8, gold, 0.54);
            ctx.save();
            ctx.scale(1, tilt);
            for (let j = 0; j < 4; j++) {
                const r = 235 + 158 * j;
                const sheen = ctx.createLinearGradient(-r, 0, r, 0);
                sheen.addColorStop(0, shadow);
                sheen.addColorStop(0.28, ink);
                sheen.addColorStop(0.5, light);
                sheen.addColorStop(0.76, j % 2 ? shadow : gold);
                sheen.addColorStop(1, ink);
                ctx.beginPath();
                ctx.arc(0, 0, r, 0, tau);
                ctx.arc(0, 32, r - 100, tau, 0, true);
                ctx.closePath();
                ctx.globalAlpha = dark ? 0.29 : 0.52;
                ctx.fillStyle = sheen;
                ctx.fill('evenodd');
                for (const offset of [-59, -46, -23, 0, 9, 16, 38]) {
                    ctx.beginPath();
                    ctx.arc(0, 0, r + offset, 0, tau);
                    ctx.lineWidth = offset ? 1.9 : 4;
                    ctx.strokeStyle = offset === 9 ? gilt : offset ? light : sheen;
                    ctx.globalAlpha = offset === 9 ? 0.83 : 0.5;
                    ctx.stroke();
                }
            }
            ctx.restore();
            const globe = ctx.createRadialGradient(-radius * 0.42, -radius * 0.76, 0, 0, 0, radius);
            globe.addColorStop(0, light);
            globe.addColorStop(0.26, gold);
            globe.addColorStop(0.58, shadow);
            globe.addColorStop(0.94, deep);
            globe.addColorStop(1, ink);
            ctx.fillStyle = globe;
            ctx.globalAlpha = 0.95;
            ctx.beginPath();
            ctx.arc(0, 0, radius, 0, tau);
            ctx.fill();
            ctx.strokeStyle = light;
            ctx.stroke();
            ctx.clip();
            for (let k = 0; k < 40; k++) {
                ctx.beginPath();
                ctx.ellipse(0, radius * (sample() * 2 - 1.33), radius * 1.24, radius * 0.32, 0, 0, Math.PI);
                ctx.globalAlpha = sample() * 0.18;
                ctx.lineWidth = sample() * 7;
                ctx.strokeStyle = k % 2 ? gold : ink;
                ctx.stroke();
            }
            ctx.scale(1, tilt);
            for (let k = 0; k < 6; k++) {
                ctx.beginPath();
                ctx.arc(0, 0, 178 + k * 17, 0, Math.PI);
                ctx.globalAlpha = k === 4 ? 0.8 : 0.36;
                ctx.strokeStyle = k === 4 ? gilt : light;
                ctx.lineWidth = k < 3 ? 16 : 3;
                ctx.stroke();
            }
            ctx.restore();
        }
    }
    ctx.restore();
    finishPaper(ctx);
}
// Work in equal units on both axes. The horizon fits within the first screen;
// more portrait space reveals detail further downstream, without stretching it.
function paintScene(c, style, dark, w, h, pigment) {
    const { cos, sin, PI, min, max } = Math;
    const tau = PI * 2;
    const unit = min(1, h / 630);
    const area = min(6, max(0.6, h / w));
    const horizon = min(h * 0.46, max(210, h * 0.23));
    let seed = style * 71993;
    function rand() {
        seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
        return seed / 4294967296;
    }
    const between = (lo, hi) => lo + (hi - lo) * rand();
    const tone = (day, night) => pigment(dark ? night : day);
    function gradient(y, end, ...colors) {
        const g = c.createLinearGradient(0, y, 0, end);
        colors.forEach((v, i) => g.addColorStop(i / (colors.length - 1), v));
        return g;
    }
    function wash(...colors) {
        c.fillStyle = gradient(0, h, ...colors);
        c.globalAlpha = 1;
        c.fillRect(0, 0, w, h);
    }
    function mist(x, y, r, color, alpha) {
        const g = c.createRadialGradient(x, y, 0, x, y, r);
        g.addColorStop(0, color);
        g.addColorStop(1, color + '00');
        c.globalAlpha = alpha;
        c.fillStyle = g;
        c.fillRect(x - r, y - r, r * 2, r * 2);
    }
    function fill(color, alpha) {
        c.globalAlpha = alpha;
        c.fillStyle = color;
        c.fill();
    }
    function stroke(color, alpha, width) {
        c.globalAlpha = alpha;
        c.strokeStyle = color;
        c.lineWidth = width;
        c.stroke();
    }
    function ellipse(x, y, rx, ry, color, alpha, angle = 0) {
        c.beginPath();
        c.ellipse(x, y, rx, ry, angle, 0, tau);
        fill(color, alpha);
    }
    function line(x, y, dx, dy, color, alpha, width) {
        c.beginPath();
        c.moveTo(x, y);
        c.lineTo(x + dx, y + dy);
        stroke(color, alpha, width);
    }
    function stars(limit) {
        for (let i = 0; i < 220 * area; i++) {
            const x = rand() * w, y = rand() * limit, r = between(0.5, 2.1);
            ellipse(x, y, r, r, tone('#fffbe9', '#e6e2cf'), between(0.24, 0.88));
            if (i % 17 === 0) {
                line(x - r * 3, y, r * 6, 0, tone('#fffdee', '#e6e4d4'), 0.66, 1);
                line(x, y - r * 5, 0, r * 10, tone('#fffdee', '#e6e4d4'), 0.64, 0.8);
            }
        }
    }
    function moon(x, y, r, color) {
        mist(x, y, r * 3.8, color, 0.48);
        ellipse(x, y, r, r, gradient(y - r, y + r, tone('#fffbe0', '#e6e2c7'), color), dark ? 0.77 : 0.99);
    }
    function water(y, sun, color, reflection) {
        c.fillStyle = gradient(y, h, color + '66', color + '08');
        c.globalAlpha = 1;
        c.fillRect(0, y, w, h - y);
        for (let i = 0; i < area * 340; i++) {
            const t = rand(), width = between(2, 15) + t * 38;
            const x = i % 3 ? rand() * w : sun + (rand() + rand() - 1) * (80 + 310 * t);
            line(x - width / 2, y + t * (h - y), width, 0, i % 3 ? tone('#fffffb', '#e6e6e2') : reflection, between(0.07, 0.47), between(0.6, 2.8));
        }
    }
    if (style === 16) {
        // Folded snow faces above a succession of pine ridges.
        wash(tone('#98ceee', '#16253e'), tone('#fbe7d3', '#3a3b5d'), tone('#a0cdd2', '#0a172e'));
        const skyLine = min(h * 0.63, max(360, h * 0.27));
        const snow = tone('#fffbfb', '#94b2d5');
        moon(724, skyLine * 0.38, 72 * unit, tone('#ffdba8', '#e6c28e'));
        if (dark)
            stars(skyLine);
        for (let z = 0; z < 3; z++) {
            const ridge = skyLine * (0.93 + 0.11 * z);
            for (let j = -1; j < 4; j++) {
                const x = 105 + j * 350 + z * 68, top = ridge - min(380, skyLine) * between(0.38, 0.84);
                const depth = ridge - top;
                c.save();
                c.translate(x, top);
                c.scale(depth / 230, depth / 230);
                c.beginPath();
                c.moveTo(-282, 230);
                for (const [x, y] of [
                    [-146, 105],
                    [-120, 101],
                    [-75, 55],
                    [-56, 52],
                    [0, 0],
                    [49, 59],
                    [65, 55],
                    [134, 132],
                    [161, 142],
                    [244, 230],
                ])
                    c.lineTo(x, y);
                c.closePath();
                fill(gradient(0, 220, tone('#8fadd1', '#323d6c'), tone('#ecf2ef', '#15213b')), 1);
                c.clip();
                c.beginPath();
                c.moveTo(0, 0);
                c.lineTo(22, 70);
                c.lineTo(-5, 98);
                c.lineTo(61, 210);
                c.lineTo(-290, 236);
                c.lineTo(-120, 0);
                fill(tone('#457399', '#050d20'), 0.46);
                for (let k = 0; k < 16; k++) {
                    const side = k % 2 ? 1 : -1, start = between(0, 78);
                    c.beginPath();
                    c.moveTo(side * start, -9);
                    c.lineTo(side * (start + between(5, 69)), between(78, 162));
                    c.lineTo(side * (start + 44), 60);
                    c.lineTo(side * (start + 73), -15);
                    fill(snow, side > 0 ? 0.68 : 0.27);
                }
                // Broken snow cornices and shadowed scree follow the slope.
                for (let k = 0; k < 48; k++) {
                    const u = between(-176, 176), v = Math.abs(u) * 0.87 + between(1, 95);
                    const run = between(7, 44) * Math.sign(u);
                    c.beginPath();
                    c.moveTo(u, v);
                    c.lineTo(u + run * 0.27, v + 15);
                    c.lineTo(u + run, v + between(27, 78));
                    c.lineTo(u + run * 0.18, v + 19);
                    fill(k % 3 ? snow : tone('#355369', '#020c20'), between(0.22, 0.66));
                }
                c.restore();
            }
            c.save();
            c.translate(230 + 217 * z, ridge - 40);
            c.scale(1, 0.14);
            mist(0, 0, 675, snow, 0.42);
            c.restore();
        }
        const rows = max(2, Math.ceil((h - skyLine) / 190));
        for (let k = 0; k < rows; k++) {
            const y = skyLine * 1.04 + (k * (h - skyLine)) / rows;
            const edge = (x) => y + 48 * sin(0.006 * x + k * 2) + 15 * cos(0.011 * x - k);
            const pine = tone('#477796', '#061726');
            c.beginPath();
            for (let x = 0; x <= w; x += 5)
                c.lineTo(x, edge(x));
            c.lineTo(w, h);
            c.lineTo(0, h);
            fill(gradient(y - 70, y + 185, pine, tone('#ccdee0', '#2d435b')), 0.94);
            for (let x = 0; x < w; x += between(8, 23)) {
                const size = between(15, 60) * (1 + (0.65 * k) / rows), base = edge(x) + 10;
                c.beginPath();
                c.moveTo(x, base - size);
                for (const side of [-1, 1]) {
                    c.moveTo(x, base - size);
                    for (let j = 1; j <= 9; j++) {
                        const spread = size * side * between(0.012, 0.024) * j;
                        const bough = base - size * (0.84 - j * 0.094);
                        c.lineTo(x + spread, bough);
                        c.lineTo(x + spread * 0.37, bough - size * 0.046);
                    }
                    c.lineTo(x, base);
                    c.closePath();
                }
                fill(pine, 0.97);
                if (size > 37) {
                    for (let j = 2; j <= 8; j += 2)
                        line(x, base - size * (0.93 - j * 0.094), size * j * 0.018, size * 0.083, snow, 0.49, 1.3);
                }
            }
        }
        for (let i = 0; i < area * 380; i++) {
            const r = between(0.5, 2.5);
            ellipse(rand() * w, rand() * h, r, r, snow, between(0.22, 0.86));
        }
    }
    else if (style === 17) {
        // Translucent jellyfish. Draw the filaments behind the fluted bell.
        wash(tone('#a0e8f0', '#104252'), tone('#98c2e2', '#0c1e40'), tone('#ddcff0', '#20123c'));
        const caustic = tone('#fafffe', '#93ffe6');
        const rays = gradient(0, h * 0.75, caustic, caustic + '00');
        for (let j = 0; j < 17; j++) {
            const x = (j * 79) % w, drift = (x - 720) * 0.63;
            c.beginPath();
            c.moveTo(x, 0);
            c.lineTo(x + 6 + 45 * cos(j * 4) ** 2, 0);
            c.lineTo(x + drift + 132, h * 0.75);
            c.lineTo(x + drift, h * 0.75);
            fill(rays, 0.07);
        }
        for (let i = 0; i < 190 * area; i++) {
            const r = between(0.7, 4), x = rand() * w, y = rand() * h;
            ellipse(x, y, r, r, tone('#ebffff', '#d2e6e6'), between(0.12, 0.55));
        }
        for (let i = 0; i < Math.max(3, Math.ceil(h / 290)); i++) {
            const x = (i % 2 ? 0.75 : 0.24) * w + between(-75, 75);
            const y = min(h * 0.37, 235) + i * 275;
            const size = (i % 3 === 0 ? 1.19 : between(0.5, 0.91)) * unit;
            const neon = i % 2 ? tone('#95ffff', '#7be6e6') : tone('#ffd5f1', '#e6bbd7');
            mist(x, y, size * 235, neon, 0.26);
            c.save();
            c.translate(x, y);
            c.rotate(i % 2 ? 0.34 : -0.28);
            c.scale(size, size);
            for (let j = -7; j <= 7; j++) {
                c.beginPath();
                const length = between(180, 382);
                for (let t = 0; t <= 1; t += 0.014)
                    c.lineTo(j * 13 * (1 - t * 0.58) + sin(t * 10 + j * 0.37) * 26 * t + sin(t * 26 + j) * 6, t * length);
                const thread = dark ? neon : j % 3 ? pigment('#6267ae') : pigment('#885f9c');
                stroke(gradient(0, length, thread, thread + '00'), dark ? 0.72 : 0.57, j % 3 ? 2 : 7);
            }
            for (let j = -2; j <= 2; j++) {
                c.beginPath();
                const length = 146 + 65 * cos(j * 4);
                for (let k = 0; k <= 95; k++) {
                    const t = k / 95;
                    const x = 26 * j + 12 * sin(11 * t + j) + 9 * cos(k * 1.1);
                    c.moveTo(x, length * t);
                    c.quadraticCurveTo(x - 8, length * t + 4, x + 16 * (1 - t), length * t + 12);
                }
                stroke(neon, 0.29, 1.2);
            }
            ellipse(0, 0, 134, 21, neon, 0.32);
            c.beginPath();
            c.moveTo(-138, 0);
            c.bezierCurveTo(-145, -193, 145, -193, 138, 0);
            for (let j = 0; j < 12; j++)
                c.quadraticCurveTo(126 - j * 23, 30, 115 - j * 23, 0);
            fill(gradient(-148, 18, tone('#ffffff', '#e6e6e6'), neon, tone('#8d7acc', '#40348c')), 0.65);
            stroke(tone('#f1ffff', '#d7e6e6'), 0.84, 3);
            c.save();
            c.clip();
            mist(-47, -88, 113, caustic, 0.52);
            for (let k = 0; k < 100; k++) {
                const r = 0.8 + 2.2 * sin(k) ** 4;
                ellipse(129 * sin(k * 71), -66 + 69 * cos(k * 8.87), r, r, caustic, 0.61);
            }
            for (let k = 0; k < 4; k++) {
                c.beginPath();
                c.ellipse(0, -k * 5, 146, 55 + k * 4, 0, PI, tau);
                stroke(neon, 0.51, 1.4);
            }
            c.restore();
            for (let j = -5; j <= 5; j++) {
                c.beginPath();
                c.moveTo(0, -142);
                c.bezierCurveTo(j * 19, -120, j * 26, -42, j * 23, 0);
                stroke(neon, 0.64, 2.4);
            }
            ellipse(-40, -103, 37, 10, tone('#ffffff', '#e6e6e6'), 0.5, -0.41);
            c.restore();
        }
    }
    else if (style === 18) {
        // Overlapping seigaiha fans with a gilt rim and a woven underprint.
        wash(tone('#def1f2', '#14213c'), tone('#b5c3d9', '#193e5b'), tone('#fff1ce', '#0d1d29'));
        const radius = 128;
        // Stamp the two fan colours at output resolution instead of tessellating
        // hundreds of identical dashed arcs on the long mobile canvas.
        const edge = 2 * Math.ceil(((radius + 2) * c.canvas.width) / w);
        const fans = [tone('#91c5bd', '#234c5f'), tone('#a1b5d5', '#1e314b')].map((body) => {
            const fan = document.createElement('canvas');
            fan.width = edge;
            fan.height = edge / 2;
            const pen = fan.getContext('2d');
            if (!pen)
                return null;
            const x = radius + 2, y = x;
            pen.scale(edge / (2 * x), edge / (2 * x));
            const trace = (color, opacity, width) => {
                pen.globalAlpha = opacity;
                pen.strokeStyle = color;
                pen.lineWidth = width;
                pen.stroke();
            };
            pen.beginPath();
            pen.arc(x, y, radius, PI, tau);
            pen.fillStyle = gradient(y - radius, y, body, tone('#edf5f0', '#0b1729'));
            pen.globalAlpha = 0.9;
            pen.fill();
            const rim = pen.createLinearGradient(x - radius, y, x + radius, y);
            rim.addColorStop(0, tone('#b48445', '#956b44'));
            rim.addColorStop(0.36, tone('#fff9c7', '#ffe6a7'));
            rim.addColorStop(0.63, tone('#cb8e56', '#b6734d'));
            rim.addColorStop(1, tone('#fff0bc', '#ffdba8'));
            pen.beginPath();
            for (let k = 1; k < 47; k++) {
                const a = PI * (1 + k / 47);
                pen.moveTo(x + 24 * cos(a), y + 24 * sin(a));
                pen.lineTo(x + 121 * cos(a), y + 121 * sin(a));
            }
            trace(rim, 0.28, 1.1);
            for (let band = 0; band < 8; band++) {
                pen.beginPath();
                pen.arc(x, y, radius - 3 - band * 15, PI, tau);
                trace(tone('#376782', '#091a32'), 0.44, band ? 6 : 8);
                trace(band % 4 === 0 ? rim : tone('#ffffff', '#a7cbd5'), band % 4 === 0 ? 0.96 : 0.63, band === 0 ? 4 : 2.5);
            }
            pen.setLineDash([2, 5]);
            pen.beginPath();
            pen.arc(x, y, 117, PI, tau);
            pen.moveTo(x - 57, y);
            pen.arc(x, y, 57, PI, tau);
            trace(rim, 0.93, 3);
            return fan;
        });
        c.globalAlpha = 1;
        for (let row = -1; row < h / 64 + 3; row++) {
            for (let j = -1; j < 5; j++) {
                const x = (2 * j + (row & 1)) * radius, y = row * 64;
                const fan = fans[rand() < 0.2 ? 0 : 1];
                if (fan)
                    c.drawImage(fan, x - radius - 2, y - radius - 2, 2 * (radius + 2), radius + 2);
            }
        }
        for (let i = 0; i < area * 460; i++)
            line(rand() * w, rand() * h, between(2, 14), 0, tone('#ffedc6', '#e6d4ad'), 0.48, 1.2);
    }
    else if (style === 19) {
        wash(tone('#abd0ef', '#1d1e3d'), tone('#ffe0da', '#4f3b52'), tone('#fbeac5', '#163043'));
        const honey = tone('#fff8ca', '#ffd493');
        mist(128, h * 0.68, 442, honey, 0.51);
        if (dark)
            stars(h);
        for (let i = 0; i < 4 * area; i++) {
            const x = rand() * w, y = rand() * h;
            for (let j = 0; j < 9; j++)
                ellipse(x + between(-130, 130), y + between(-20, 20), between(54, 136), between(12, 29), tone('#fff7ec', '#e6ddd3'), dark ? 0.06 : 0.21);
        }
        const ridge = h * 0.78;
        for (let i = 0; i < 5; i++) {
            c.beginPath();
            for (let x = 0; x <= w; x += 4)
                c.lineTo(x, ridge +
                    (h - ridge) * i * 0.23 +
                    unit * (56 * sin(x * 0.006 + i) + 24 * cos(x * 0.015 + i * 2)));
            c.lineTo(w, h + 90);
            c.lineTo(0, h + 90);
            fill(tone('#699f92', '#102034'), 0.22 + i * 0.12);
            for (let j = 0; j < 65; j++) {
                const x = 500 + 485 * sin(j * 7.5 + i);
                const y = ridge + (h - ridge) * i * 0.23 + unit * (56 * sin(x * 0.006 + i) + 24 * cos(x * 0.015 + i * 2));
                line(x, y + 5 + 17 * sin(j * 23) ** 2, 4, 0, honey, 0.68, 2);
            }
        }
        for (let i = 0; i < max(3, Math.ceil(h / 335)); i++) {
            const x = [640, 204, 882, 392][i % 4] + between(-54, 54), y = i === 0 ? min(204, h * 0.3) : i * 302 + 68;
            const size = (i % 3 === 0 ? 1 : between(0.31, 0.69)) * unit;
            c.save();
            c.translate(x, y);
            c.scale(size, size);
            line(-21, 104, 7, 41, tone('#6a5566', '#503b4d'), 0.7, 2);
            line(21, 104, -7, 41, tone('#6a5566', '#503b4d'), 0.7, 2);
            c.globalAlpha = 0.96;
            c.fillStyle = tone('#9d6a56', '#3c212c');
            c.fillRect(-15, 143, 30, 22);
            c.fillStyle = tone('#ffd7a7', '#e6bd8d');
            c.fillRect(-17, 143, 34, 4);
            for (let j = -2; j <= 2; j++) {
                line(j * 10, 103, -j * 3, 40, honey, 0.88, 1.1);
                line(j * 5, 148, 0, 16, honey, 0.52, 1.3);
            }
            mist(0, 118, 64, honey, 0.87);
            ellipse(0, 119, 4, 12, honey, 0.94);
            for (let j = 6; j > 0; j--) {
                const r = j * 17;
                c.beginPath();
                c.moveTo(0, -115);
                c.bezierCurveTo(-r * 1.5, -115, -r * 1.11, 31, -r * 0.23, 112);
                c.lineTo(r * 0.23, 112);
                c.bezierCurveTo(r * 1.11, 31, r * 1.5, -115, 0, -115);
                fill(j % 2
                    ? gradient(-105, 112, tone('#ffefbc', '#e6d5a3'), tone('#fffce0', '#e6e3c7'), tone('#e7b47e', '#cd9b65'))
                    : gradient(-105, 112, tone('#ffad90', '#e69477'), i % 2 ? tone('#6298b5', '#487f9c') : tone('#e36574', '#ca4c5a'), tone('#b04d69', '#96334f')), dark ? 0.71 : 0.99);
                stroke(honey, 0.75, 1.3);
                if (j === 6) {
                    c.save();
                    c.clip();
                }
            }
            const shade = c.createRadialGradient(-43, -62, 5, 0, -27, 131);
            shade.addColorStop(0, honey);
            shade.addColorStop(0.52, honey + '00');
            shade.addColorStop(0.88, tone('#62223d', '#2f1936'));
            shade.addColorStop(1, honey);
            c.globalAlpha = 0.52;
            c.fillStyle = shade;
            c.fillRect(-130, -120, 260, 240);
            for (const y of [-65, -60, 16, 47, 52, 99]) {
                c.beginPath();
                c.moveTo(-123, y);
                c.quadraticCurveTo(0, y + 38, 123, y);
                stroke(honey, 0.86, 2);
            }
            for (let k = -5; k <= 5; k++) {
                const x = k * 17, y = 40 - x * x * 0.0012;
                c.beginPath();
                c.moveTo(x, y - 12);
                c.lineTo(x + 7, y);
                c.lineTo(x, y + 12);
                c.lineTo(x - 7, y);
                c.closePath();
                fill(k % 2 ? honey : tone('#a73255', '#944271'), 0.92);
            }
            c.restore();
            c.restore();
        }
    }
    else if (style === 4) {
        const shore = min(h * 0.45, horizon * 1.8);
        const coast = tone('#476384', '#071525');
        const frost = tone('#f0ffff', '#9adeeb');
        wash(tone('#7997d8', '#0c1238'), tone('#c3faee', '#125665'), tone('#8da5ca', '#171837'));
        mist(600, shore, 480, tone('#fffdf0', '#377d9f'), 0.64);
        stars(shore);
        // Each curtain has a luminous hem, a veil and its own fragmented reflection.
        for (let i = 0; i < 3; i++) {
            const hue = [tone('#89ffce', '#56ffd0'), tone('#e5c2ff', '#b992ff'), tone('#5ee9f9', '#4ce8fe')][i];
            const phase = i * 2.1;
            const edge = (x) => shore *
                (0.41 +
                    i * 0.115 +
                    0.17 * sin(x * 0.006 + phase) +
                    0.063 * cos(x * 0.014 - phase) +
                    0.016 * sin(x * 0.038 + i));
            const depth = min(500, shore);
            for (const reflected of [false, true]) {
                const base = (x) => (reflected ? shore * 2 - edge(x) : edge(x));
                for (let j = 1; j <= 13; j++) {
                    const lift = depth * (j / 13) ** 1.65 * (reflected ? 1.4 : -0.67);
                    c.beginPath();
                    for (let x = -110; x <= w + 50; x += 5)
                        c.lineTo(x, base(x));
                    for (let x = w + 50; x >= -110; x -= 5) {
                        c.lineTo(x - lift * 0.21, base(x) + lift * (1 + 0.18 * sin(x * 0.012 + i)));
                    }
                    fill(hue, reflected ? 0.018 : 0.049);
                }
            }
            for (let x = -110; x <= w; x += between(1, 5)) {
                const y = edge(x);
                const dy = depth * (0.36 + 0.15 * sin(x * 0.029 + i) + rand() * 0.24);
                const strength = 0.09 + 0.06 * sin(x * 0.017 + phase) + 0.11 * rand();
                line(x, y, dy * 0.21, -dy, hue, strength, between(0.6, 3));
                line(x, y, 3, -15, frost, strength * 0.76, 2);
            }
        }
        water(shore, 480, tone('#92d0dc', '#105e68'), frost);
        for (let i = 0; i < 4; i++) {
            const ridge = (x) => {
                const p = x * 0.018 + i * 2;
                const rise = Math.abs(x / w - 0.54) * 0.62 + 0.06 * sin(p) + 0.023 * cos(p * 2.1);
                return min(shore, shore * (0.88 + i * 0.098 - rise - 0.013 * sin(p * 7)));
            };
            c.beginPath();
            for (let x = 0; x <= w; x += 4)
                c.lineTo(x, ridge(x));
            for (let x = w; x >= 0; x -= 4)
                c.lineTo(x, shore * 2 - ridge(x) + 3 * sin(x * 0.39));
            fill(gradient(shore * 0.6, shore * 1.5, coast, coast, coast + '00'), 0.43 + i * 0.17);
            for (let x = 0; x < w; x += between(3, 8)) {
                const y = ridge(x);
                if (y > shore - 1)
                    continue;
                if (i < 2) {
                    line(x, y, 16, max(0, ridge(x + 16) - y) + rand() * 9, frost, rand() * 0.32, 2);
                }
                else {
                    const size = between(4, 24) * unit;
                    c.beginPath();
                    c.moveTo(x - size * 0.21, y + 3);
                    c.lineTo(x, y - size);
                    c.lineTo(x + size * 0.21, y + 3);
                    fill(coast, 0.85);
                }
            }
        }
        for (let i = 0; i < 680 * area; i++) {
            const t = rand(), x = rand() * w, y = shore + t * (h - shore);
            const len = between(4, 37) * (0.6 + 2.3 * t);
            ellipse(x, y, len, between(0.4, 1.7) * (1 + t), i % 3 ? coast : frost, between(0.05, 0.28));
        }
    }
    else if (style === 5) {
        const pink = tone('#ffa698', '#a54258');
        const warm = tone('#ffcf83', '#ff804a');
        const light = tone('#fffde1', '#ffdcac');
        const rock = tone('#716186', '#221d42');
        const bay = min(h * 0.41, horizon * 1.46);
        const sun = 688;
        wash(tone('#a7aadf', '#231d43'), pink, tone('#93d9e5', '#224967'));
        c.fillStyle = gradient(0, bay, tone('#9da6dc', '#251e49'), pink, warm);
        c.fillRect(0, 0, w, bay);
        mist(sun, bay * 0.74, 425, warm, 0.86);
        moon(sun, bay * 0.72, min(84, bay * 0.23), light);
        // Wind-sheared cirrus with gold undersides.
        for (let i = 0; i < 16; i++) {
            const cx = between(-30, w + 30), cy = bay * between(0.03, 0.91);
            const span = between(58, 226);
            for (let j = 0; j < 17; j++) {
                const dx = (rand() + rand() - 1) * span;
                const y = cy - dx * 0.073 - rand() ** 2 * 0.09 * span;
                ellipse(cx + dx, y, span * between(0.1, 0.54), between(0.5, 5), j % 3 ? pink : rock, 0.12, -0.073);
                if (j % 3 === 0)
                    ellipse(cx + dx, y + 4, span * 0.29, 0.95, light, 0.46, -0.073);
            }
        }
        c.fillStyle = gradient(bay, h, pink, tone('#9fc8dd', '#425178'), tone('#67b3c7', '#133655'));
        c.globalAlpha = 1;
        c.fillRect(0, bay, w, h - bay);
        mist(sun, bay, 250, warm, 0.54);
        water(bay, sun, tone('#ffc5ad', '#732f57'), light);
        for (let i = 0; i < 820 * area; i++) {
            const depth = rand() ** 1.7;
            const x = sun + (rand() + rand() - 1) * (83 + 260 * depth);
            const y = bay + depth * (h - bay);
            ellipse(x, y, between(1, 14) * (0.45 + depth), between(0.44, 1.7), i % 4 ? light : warm, (1 - depth) * between(0.22, 0.99));
        }
        // Counterposed headlands and their broken reflections.
        for (let i = 0; i < 5; i++) {
            const dir = i % 2 ? -1 : 1;
            const base = bay + i ** 2 * 4 * unit;
            const span = [548, 230, 380, 155, 218][i];
            c.beginPath();
            c.moveTo(dir > 0 ? 0 : w, base);
            for (let j = 0; j <= span; j += 3) {
                const x = dir > 0 ? j : w - j;
                const relief = 84 + 31 * cos(j * 0.034 + 2 * i) + 11 * sin(j * 0.074) + rand() * 6;
                const rise = unit * (1 - j / span) ** 0.65 * relief;
                c.lineTo(x, base - rise);
            }
            fill(gradient(base - 85, base, rock, tone('#a57491', '#3c2e50')), 0.44 + i * 0.13);
            for (let j = 0; j < 100; j++) {
                const x = rand() * span;
                ellipse(dir > 0 ? x : w - x, base + rand() ** 2 * (1 - x / span) * 88, between(2, 30), 1.5, rock, 0.26);
            }
        }
        // Swells are open paths so the fill cannot leave rectangular seams.
        const waves = Math.ceil(9 * area);
        for (let i = 0; i < waves; i++) {
            const t = (i + 0.5) / waves;
            const y = bay + (h - bay) * t ** 1.44;
            const a = rand() * tau;
            const crest = (x) => y + t * (45 * sin(x * 0.006 + a) + 14 * cos(x * 0.015 + a) + 2 * sin(x * 0.076));
            c.beginPath();
            for (let x = 0; x <= w; x += 4)
                c.lineTo(x, crest(x));
            stroke(light, 0.56, 0.7 + t);
            c.lineTo(w, y + 160);
            c.lineTo(0, y + 160);
            fill(gradient(y - 60, y + 135, tone('#beeaff', '#67aec8'), rock + '00'), 0.58);
            for (let j = 0; j < 95; j++) {
                const x = rand() * w;
                ellipse(x, crest(x) + t * rand() ** 3 * 22, between(0.6, 5), between(0.4, 1.6), light, rand() * 0.64);
            }
        }
        for (let i = 0; i < 7; i++) {
            const x = 252 + 37 * i, y = bay * 0.32 + (i - 4) ** 2 * 3 + between(-14, 14), r = between(6, 16);
            c.beginPath();
            c.moveTo(x - r, y - r * 0.44);
            c.quadraticCurveTo(x - 4, y - 6, x, y);
            c.quadraticCurveTo(x + 4, y - 9, x + r, y - r * 0.54);
            stroke(rock, 0.82, 1.8);
        }
    }
    else if (style === 6) {
        wash(tone('#7186bf', '#07102b'), tone('#b3a6d3', '#312047'), tone('#76adc8', '#08384b'));
        const x = 655, y = min(h * 0.28, 560);
        const gold = tone('#ffefc2', '#ffd997');
        const ice = tone('#f9ffff', '#d3f8ff');
        const lavender = tone('#f7dffb', '#9e77f6');
        // A dusty diagonal Milky Way behind the polar arcs.
        for (let i = 0; i < 80 * area; i++) {
            const cy = rand() * h;
            const cx = 860 - (730 * cy) / h + (rand() + rand() - 1) * 410;
            mist(cx, cy, between(26, 184), i % 3 ? lavender : ice, between(0.04, 0.19));
            for (let j = 0; j < 12; j++) {
                const size = between(0.2, 1.25);
                ellipse(cx + between(-94, 94), cy + between(-76, 76), size, size, ice, between(0.24, 0.8));
            }
        }
        stars(h);
        mist(x, y, 235, tone('#fff0e1', '#776de1'), 0.56);
        const distance = Math.hypot(x, h - y);
        for (let i = 0; i < 440 * area; i++) {
            const r = between(18, distance);
            const start = rand() * tau;
            const arc = between(0.09, 1.42);
            const sx = x + r * cos(start), sy = y + r * sin(start);
            const ex = x + r * cos(start + arc), ey = y + r * sin(start + arc);
            const hue = [gold, ice, ice, lavender, ice][i % 5];
            const beam = c.createLinearGradient(sx, sy, ex, ey);
            beam.addColorStop(0, hue);
            beam.addColorStop(1, hue + '00');
            c.beginPath();
            c.arc(x, y, r, start, start + arc);
            if (i % 7 === 0)
                stroke(beam, 0.1, 6);
            stroke(beam, between(0.26, 0.94), between(0.6, 2.1));
            if (i % 5 === 0) {
                const size = between(0.9, 2.4);
                mist(sx, sy, 8 * size, hue, 0.52);
                ellipse(sx, sy, size, size, ice, 0.93);
            }
        }
        mist(x, y, 52, gold, 0.8);
        ellipse(x, y, 4, 4, ice, 1);
        for (let i = 0; i < 8; i++) {
            const len = i % 2 ? 13 : 36;
            line(x, y, len * cos((i * PI) / 4), len * sin((i * PI) / 4), ice, 0.77, 1.4);
        }
    }
    else if (style === 7) {
        wash(tone('#fef3dd', '#322544'), tone('#c3dccb', '#1e3d44'), tone('#87b7a7', '#102731'));
        const stem = tone('#48775f', '#408475');
        const blade = tone('#9cb968', '#99ba73');
        const pollen = tone('#fff5b1', '#ffe699');
        const blush = tone('#fffdf3', '#ffe3cd');
        const ochre = tone('#b16e4c', '#9c5943');
        const petals = [
            tone('#fc8272', '#f08780'),
            tone('#fffdfa', '#fff4de'),
            tone('#f6ac43', '#f5b355'),
            tone('#ba92e8', '#bf94e6'),
        ];
        for (let i = 0; i < 32 * area; i++) {
            const x = rand() * w, y = rand() * h;
            mist(x, y, between(72, 164), pollen, dark ? 0.1 : 0.3);
        }
        // Layered sweeps of tapered grass organise the field along the wind.
        for (let i = 0; i < 430 * area; i++) {
            const x = between(-50, w + 90), y = between(0, h + 120);
            const lean = 76 + 48 * sin(y * 0.009 + x * 0.003);
            const len = between(55, 214);
            c.beginPath();
            c.moveTo(x, y);
            c.quadraticCurveTo(x - lean * 0.23, y - len * 0.69, x - lean, y - len);
            c.quadraticCurveTo(x - lean * 0.36, y - len * 0.58, x - 8, y);
            fill(i % 4 ? stem : blade, between(0.05, 0.29));
        }
        for (let i = 0; i < 99 * area; i++) {
            const x = rand() * w, y = rand() * h;
            const layer = i / (99 * area);
            const r = between(7, 15) + 27 * layer ** 3;
            const wind = 84 + 56 * sin(y * 0.009 + x * 0.003);
            c.beginPath();
            c.moveTo(x, y);
            c.quadraticCurveTo(x + wind, y + r * 3, x + wind * 0.65, y + r * 9);
            stroke(gradient(y, y + r * 9, stem, stem, stem + '00'), 0.48 + layer * 0.33, r * 0.07);
            for (const t of [0.28, 0.52]) {
                const sx = x + wind * (2 * t - 1.35 * t * t);
                const sy = y + r * (6 * t + 3 * t * t);
                const dx = r * (t < 0.4 ? 1.4 : -1.96);
                c.beginPath();
                c.moveTo(sx, sy);
                c.quadraticCurveTo(sx + dx * 0.16, sy - r * 1.7, sx + dx, sy - r * 1.9);
                c.quadraticCurveTo(sx + dx * 0.7, sy - r * 0.42, sx, sy);
                fill(gradient(sy - r * 2, sy, blade, stem), 0.68);
                line(sx, sy, dx * 0.7, -r * 1.45, pollen, 0.31, 0.86);
            }
            const petal = petals[i % 4];
            const count = [5, 10, 7, 6][i % 4];
            c.save();
            c.translate(x, y);
            c.rotate(between(-0.68, 0.26));
            c.scale(1, between(0.47, 0.96));
            const colour = c.createRadialGradient(0, 0, r * 0.12, 0, 0, r * 1.18);
            colour.addColorStop(0, ochre);
            colour.addColorStop(0.44, petal);
            colour.addColorStop(0.83, petal);
            colour.addColorStop(1, blush);
            for (let j = 0; j < count; j++) {
                c.rotate(tau / count);
                const len = r * between(0.9, 1.18);
                const breadth = (r * 2.55) / count;
                c.beginPath();
                c.moveTo(0, 0);
                c.bezierCurveTo(len * 0.63, -breadth, len * 1.16, -breadth, len, 0);
                c.bezierCurveTo(len * 1.14, breadth, len * 0.7, breadth, 0, 0);
                fill(colour, 0.47 + layer * 0.45);
                stroke(blush, 0.41, 0.85);
                if (r > 18)
                    line(0, 0, len * 0.81, 0, blush, 0.43, 0.86);
            }
            ellipse(0, 0, r * 0.26, r * 0.26, ochre, 0.87);
            for (let k = 0; k < 11; k++) {
                const a = k * 2.4, radius = r * 0.071 * Math.sqrt(k);
                ellipse(radius * cos(a), radius * sin(a), r * 0.044, r * 0.044, pollen, 0.89);
            }
            c.restore();
        }
        for (let i = 0; i < 140 * area; i++) {
            const size = between(0.5, 2.4);
            ellipse(rand() * w, rand() * h, size, size, pollen, between(0.22, 0.77));
        }
    }
    else if (style === 8) {
        const sand = tone('#ffc98e', '#b66a40');
        const rose = tone('#d48077', '#823e4d');
        const shade = tone('#9e6079', '#38213e');
        const gold = tone('#fff4c4', '#f3bf83');
        wash(tone('#cdc3ee', '#221b42'), tone('#ffdbaf', '#71384c'), sand);
        const sunY = min(128, horizon * 0.5);
        mist(323, sunY, 380, gold, 0.33);
        if (dark) {
            const duneSeed = seed;
            stars(horizon);
            seed = duneSeed;
        }
        moon(323, sunY, min(75, horizon * 0.29), tone('#fff1bd', '#e6d7a4'));
        const n = max(4, Math.round(h / 172));
        const sky = min(88, h * 0.046);
        const step = (h - sky) / n;
        for (let i = 0; i < n; i++) {
            const y = sky + (i + 1.15) * step;
            const peak = i % 2 ? between(60, 544) : between(548, 952);
            const width = between(183, 430);
            const phase = between(-0.45, 0.45);
            const height = between(0.48, 0.82);
            const crest = (x) => {
                const p = (x - peak) / width;
                return (y + step * (0.17 * sin(3 * p + phase) - height * Math.exp(-p * p) + 0.1 * cos(x * 0.007 + i)));
            };
            c.beginPath();
            for (let x = 0; x <= w; x += 5)
                c.lineTo(x, crest(x));
            c.lineTo(w, h + step);
            c.lineTo(0, h + step);
            fill(gradient(y - step, y + step, sand, i % 2 ? rose : sand, shade), 1);
            c.save();
            c.clip();
            // The slip face folds away from the sun. Wind ripples trace its shoulder.
            const lip = peak - width * 0.13;
            const bend = between(0.08, 0.72) * width;
            c.beginPath();
            c.moveTo(lip, crest(lip) - 3);
            c.bezierCurveTo(lip + bend * 0.6, y, lip - bend * 2, y - 22, lip - bend * 3, y + step * 1.5);
            c.lineTo(w, y + step * 1.5);
            c.lineTo(w, y - step);
            c.lineTo(lip, y - step);
            fill(gradient(y - step, y + step, rose, shade, rose), 0.73);
            for (let j = 0; j < 21; j++) {
                const depth = (j / 20) ** 1.36;
                c.beginPath();
                for (let x = 0; x <= w; x += 6) {
                    const offset = 1 + depth * step * (0.93 + 0.37 * sin(x * 0.009 + i));
                    c.lineTo(x, crest(x + 104 * depth) + offset);
                }
                stroke(gold, j ? 0.29 * (1 - depth) : 0.94, j ? 0.9 : 2.6);
            }
            c.restore();
            for (let j = 0; j < 128; j++) {
                const x = lip + between(-222, 202);
                const py = crest(x) - 35 * rand() ** 3;
                line(x, py, between(0.8, 4), -0.43, gold, between(0.12, 0.78), between(0.6, 1.8));
            }
        }
    }
    else if (style === 9 || style === 11) {
        // Clip a small neighbourhood of the jittered lattice to bisectors.
        // The resulting cells share an edge exactly; the ice leaves open channels.
        const ice = style === 11;
        const ink = ice ? tone('#6689af', '#19486b') : tone('#5b9394', '#407a78');
        const pearl = ice ? tone('#eeffff', '#d4e6e6') : tone('#edffec', '#d4e6d3');
        wash(tone('#daf1ec', '#10393f'), ink, tone('#b7e0dc', '#13273f'));
        const seam = ice ? tone('#367693', '#06223d') : tone('#347675', '#133b41');
        const gilt = tone('#ba8444', '#e5bf83');
        mist(225, h * 0.27, 545, pearl, 0.36);
        mist(895, h * 0.79, 560, seam, 0.52);
        if (ice) {
            // Fragments and ripples are submerged behind the larger drifting plates.
            for (let n = 0; n < 520 * area; n++) {
                const x = rand() * w, y = rand() * h, r = between(1, 6);
                ellipse(x, y, r, r * 0.5, pearl, between(0.14, 0.71), sin(y * 0.02));
                if (n % 4 === 0)
                    line(x + 6, y, r * 5, -2, pearl, 0.23, 1);
            }
        }
        const pitch = ice ? 162 : 106;
        const site = (x, y) => ({
            x: (x + rand() * 0.86) * pitch,
            y: (y + rand() * 0.86) * pitch,
        });
        const grid = Array.from({ length: Math.ceil(h / pitch) + 6 }, (_, j) => Array.from({ length: Math.ceil(w / pitch) + 6 }, (_, i) => site(i - 3, j - 3)));
        for (let j = 2; j < grid.length - 2; j++)
            for (let i = 2; i < grid[j].length - 2; i++) {
                const p = grid[j][i], r = pitch * 1.6;
                let pts = [
                    [-r, -r],
                    [r, -r],
                    [r, r],
                    [-r, r],
                ];
                for (let a = j - 2; a <= j + 2; a++)
                    for (let b = i - 2; b <= i + 2; b++) {
                        const q = grid[a][b], dx = q.x - p.x, dy = q.y - p.y;
                        if (p === q)
                            continue;
                        const side = ([x, y]) => x * dx + y * dy - (dx * dx + dy * dy) * 0.5;
                        const cut = [];
                        for (let k = 0; k < pts.length; k++) {
                            const v = pts[k], u = pts[(k + 1) % pts.length], f = side(v), g = side(u);
                            if (f <= 0)
                                cut.push(v);
                            if (f > 0 !== g > 0)
                                cut.push([v[0] + ((u[0] - v[0]) * f) / (f - g), v[1] + ((u[1] - v[1]) * f) / (f - g)]);
                        }
                        pts = cut;
                    }
                const scale = ice ? (rand() < 0.18 ? between(0.16, 0.36) : between(0.55, 0.94)) : 1;
                const cell = (drop) => {
                    c.beginPath();
                    for (const [x, y] of pts)
                        c.lineTo(p.x + x * scale, p.y + y * scale + drop);
                    c.closePath();
                };
                if (ice) {
                    cell(19 * scale);
                    fill(seam, 0.58);
                    cell(13 * scale);
                    fill(tone('#70cad3', '#56b0b9'), 0.72);
                    stroke(pearl, 0.32, 1.4);
                }
                cell(0);
                fill(gradient(p.y - pitch * 0.6, p.y + pitch * 0.55, pearl, ice ? tone('#8fcdfb', '#76b3e1') : tone('#9dd7b5', '#83bd9c')), (dark ? 0.35 : 0.85) * between(0.52, 1));
                stroke(ice ? pearl : ink, ice ? 0.47 : 0.55, ice ? 2 : 1.7);
                if (ice) {
                    for (let k = 0; k < pts.length; k++) {
                        const [a, b] = pts[k], [u, v] = pts[(k + 1) % pts.length];
                        const x = p.x + a * scale, y = p.y + b * scale;
                        c.beginPath();
                        c.moveTo(x, y);
                        c.lineTo(p.x + u * scale, p.y + v * scale);
                        c.lineTo(p.x + (a + u) * scale * 0.28, p.y + (b + v) * scale * 0.28);
                        fill(b + v < 0 ? pearl : seam, between(0.11, 0.36));
                        line(x, y, (u - a) * scale, (v - b) * scale, pearl, 0.68, 1.6);
                    }
                    for (let n = 0; n < 13; n++) {
                        const [a, b] = pts[n % pts.length], t = between(0.14, 0.85) * scale;
                        ellipse(p.x + a * t, p.y + b * t, between(1, 6), 1.3, pearl, rand() * 0.65, -0.4);
                    }
                }
                else {
                    cell(2);
                    stroke(pearl, 0.5, 0.76);
                    // Fine secondary fractures run between points on the fired glaze.
                    const [a, b] = pts[0], [u, v] = pts[Math.floor(pts.length / 2)];
                    const x = p.x + (a + u) * 0.26, y = p.y + (b + v) * 0.18;
                    c.beginPath();
                    c.moveTo(p.x + a, p.y + b);
                    c.lineTo(x, y);
                    c.lineTo(p.x + u, p.y + v);
                    c.moveTo(x, y);
                    c.lineTo(p.x + pts[1][0], p.y + pts[1][1]);
                    stroke(seam, 0.36, 0.9);
                    if (rand() < 0.15) {
                        cell(0);
                        stroke(gilt, 0.61, 1.7);
                        ellipse(p.x + a, p.y + b, 3, 2, gilt, 0.85);
                    }
                    for (let n = 0; n < 7; n++) {
                        const r = between(0.5, 2.1);
                        ellipse(p.x + between(-28, 28), p.y + between(-28, 28), r, r, pearl, 0.36);
                    }
                }
            }
        if (!ice) {
            mist(348, h * 0.31, 275, pearl, 0.34);
            mist(716, h * 0.83, 438, ink, 0.31);
        }
    }
    else if (style === 10) {
        wash(tone('#bed9e9', '#132335'), tone('#e0deee', '#2f2643'), tone('#9fc1db', '#0e1b2c'));
        const gleam = tone('#ffffff', '#e6f6ff');
        const shade = tone('#294368', '#061529');
        for (let n = 0; n < 16; n++) {
            const x = rand() * w, y = rand() * h * 0.66, r = between(20, 96);
            c.globalAlpha = between(0.12, 0.39);
            c.fillStyle = gradient(y, h, shade + '00', shade, shade + '00');
            c.fillRect(x, y, r, h - y);
        }
        for (let i = 0; i < 60 * area; i++) {
            const x = rand() * w, y = rand() * h, r = between(8, 77);
            const hue = [
                tone('#fffcef', '#e6e3d5'),
                tone('#7acdff', '#60b3e6'),
                tone('#ffae83', '#e69569'),
                tone('#fe758e', '#e55c74'),
            ][i % 4];
            mist(x, y, r * 2, hue, 0.25);
            const lens = c.createRadialGradient(x, y, 0, x, y, r);
            lens.addColorStop(0, hue + '91');
            lens.addColorStop(0.83, hue + 'd6');
            lens.addColorStop(1, hue + '00');
            ellipse(x, y, r, r, lens, dark ? 0.23 : 0.45);
            stroke(hue, 0.32, 1.1);
        }
        for (let i = 0; i < 240 * area; i++) {
            const x = rand() * w, y = rand() * h, l = between(12, 98);
            if (i % 3 === 0)
                line(x, y, l * 0.24, -l, gleam, 0.24, between(0.6, 2.1));
            const r = i % 11 === 0 ? between(11, 19) : between(1.5, 8);
            ellipse(x + r * 0.08, y + r * 0.16, r * 0.9, r * 1.19, shade, 0.28, 0.31);
            ellipse(x, y, r * 0.82, r * 1.15, gradient(y - r, y + r, shade, shade + '24', gleam), 0.72, 0.31);
            ellipse(x - r * 0.25, y - r * 0.67, r * 0.32, r * 0.19, tone('#ffffff', '#e6e6e6'), 0.8, -0.4);
            if (r > 6) {
                c.beginPath();
                c.ellipse(x, y, r * 0.69, r, 0.31, 0.18, 1.64);
                stroke(gleam, 0.69, 1.2);
                for (let n = 0; n < 4; n++) {
                    const d = between(1, 2.5);
                    ellipse(x + between(-19, 19), y - between(16, 44), d, d * 1.18, gleam, 0.38);
                }
            }
        }
    }
    else if (style === 12) {
        wash(tone('#a4dbd7', '#15404c'), tone('#d4d2ec', '#323256'), tone('#a5cdde', '#17374b'));
        const glint = tone('#fff7cf', '#e8debc');
        mist(365, h * 0.4, 401, glint, 0.32);
        mist(846, h * 0.75, 434, tone('#277671', '#002434'), 0.58);
        const brush = [
            tone('#c6e2f5', '#adc9dc'),
            tone('#77b4bf', '#5e9ba6'),
            tone('#feedc5', '#e5d4ac'),
            tone('#e1b5e6', '#c89ccc'),
            tone('#adeacb', '#94d1b1'),
        ];
        for (let i = 0; i < 1500 * area; i++) {
            ellipse(rand() * w, rand() * h, between(5, 54), between(1, 7), brush[i % 5], between(0.08, 0.31), between(-0.16, 0.16));
        }
        for (let i = 0; i < 21 * area; i++) {
            const y = ((i + rand()) * h) / Math.ceil(21 * area);
            const x = 508 + sin(y * 0.013 + sin(i * 3.7) * 0.93) * 257 + between(-223, 223);
            const r = between(39, 92) * (0.76 + (y * 0.54) / h);
            const bloom = i % 4 === 2;
            if (bloom) {
                for (let n = 1; n <= 3; n++) {
                    const radius = r * (1.3 + n * 0.43);
                    c.beginPath();
                    c.ellipse(x, y, radius, radius * 0.37, -0.045, -0.32 * n, 2.22 + n * 0.39);
                    stroke(glint, 0.64 - n * 0.12, 2);
                }
            }
            ellipse(x + 4, y + 8, r, r * 0.48, tone('#25565e', '#0c3c44'), 0.29);
            const notch = between(0, tau), tilt = between(-0.23, 0.21);
            c.save();
            c.translate(x, y);
            c.rotate(tilt);
            c.scale(1, 0.46);
            c.beginPath();
            c.moveTo(0, 0);
            c.arc(0, 0, r, notch + 0.34, notch + tau);
            c.closePath();
            fill(gradient(-r, r, tone('#cce587', '#b0ce82'), tone('#72ae77', '#42815e'), tone('#308576', '#176b5d')), 0.93);
            stroke(tone('#e1f7aa', '#c8dd90'), 0.75, 1.4);
            for (let a = notch + 0.55; a < notch + tau; a += 0.41) {
                line(0, 0, cos(a) * r * 0.94, sin(a) * r * 0.94, glint, 0.32, 1.6);
                const d = between(0.38, 0.75) * r;
                if (rand() < 0.23)
                    ellipse(cos(a) * d, sin(a) * d, 2.3, 4, glint, 0.83);
            }
            c.restore();
            if (bloom) {
                const petal = tone('#ed7ca6', '#d76e9d');
                const tip = tone('#fffdf3', '#ffebeb');
                for (let j = 0; j < 15; j++) {
                    const a = j < 9 ? (j - 4) * 0.39 : (j - 11.5) * 0.47;
                    const len = r * between(0.83, 1.05) * (j < 9 ? 1 : 0.63);
                    c.save();
                    c.translate(x, y);
                    c.rotate(a);
                    c.beginPath();
                    c.moveTo(0, 0);
                    c.quadraticCurveTo(-len * 0.38, -len * 0.5, 0, -len);
                    c.quadraticCurveTo(len * 0.42, -len * 0.31, 0, 0);
                    fill(gradient(-len, 0, tip, j % 2 ? tip : tone('#ffcbdd', '#e8adbd'), petal), 0.96);
                    stroke(tip, 0.88, 1.2);
                    c.restore();
                }
                ellipse(x, y, r * 0.15, r * 0.065, tone('#ffd87e', '#e6bf65'), 0.9);
                for (let j = 0; j < 11; j++) {
                    line(x, y, between(-0.18, 0.18) * r, between(-0.18, -0.04) * r, glint, 0.91, 2);
                }
            }
        }
    }
    else if (style === 13) {
        wash(tone('#b6b6eb', '#121530'), tone('#f8c5d4', '#452449'), tone('#9dc7f1', '#0e2843'));
        const beacon = tone('#fff1d2', '#ffdfa0');
        const truss = tone('#505c92', '#0d162d');
        stars(horizon);
        moon(653, horizon * 0.48, min(115, horizon * 0.42), tone('#ff81aa', '#e66891'));
        for (let n = 0; n < 12; n++) {
            const y = between(horizon * 0.37, horizon * 0.85);
            line(515, y, between(172, 320), 0, tone('#c676ac', '#722753'), 0.32, between(1, 5));
        }
        water(horizon, 650, tone('#98b7e5', '#111732'), tone('#ffd4f6', '#e6badd'));
        for (let layer = 0; layer < 3; layer++) {
            for (let x = -10; x < w;) {
                const width = between(18, 61);
                const height = (0.14 + 0.54 * Math.abs(x / w - 0.65) + 0.25 * rand()) *
                    min(490, horizon) *
                    (0.99 - layer * 0.18);
                const y = horizon - height;
                const hue = rand() < 0.5 ? tone('#4cf3ff', '#32dae6') : tone('#ff74a7', '#e65a8d');
                if (height > 85 && rand() < 0.48) {
                    const top = y - between(11, 37), mid = x + width / 2;
                    line(mid, y, 0, top - y, truss, 0.8, 2);
                    line(mid, y, 0, -9, truss, 0.8, width * 0.48);
                    mist(mid, top, 11, hue, 0.7);
                    ellipse(mid, top, 1.8, 1.8, beacon, 0.95);
                }
                c.globalAlpha = 0.9;
                c.fillStyle = gradient(y, horizon, tone('#878bc2', '#0e132a'), tone('#b9c8ea', '#2f3357'));
                c.fillRect(x, y, width, height);
                line(x, y, width, 0, hue, 0.83, 2.2);
                if (rand() < 0.4)
                    line(x + 3, y, 0, height, hue, 0.85, 1.6);
                for (let a = x + 6; a < x + width - 4; a += 8)
                    for (let b = y + 9; b < horizon - 5; b += 10) {
                        if (rand() < 0.42)
                            line(a, b, 3, 0, rand() < 0.5 ? hue : tone('#ffebb5', '#e6d29c'), 0.72, 2);
                    }
                if (layer === 2) {
                    const end = between(horizon + 60, h);
                    line(x + width * 0.5, horizon, 0, end - horizon, gradient(horizon, end, hue, hue + '00'), 0.16, width * 0.66);
                    for (let i = 0; i < 32; i++)
                        line(x + rand() * width, between(horizon, end), between(3, 18), 0, hue, 0.47, 1.4);
                }
                x += width + between(1, 6);
            }
        }
        // Suspension lights and their reflections break across the harbour.
        const deck = horizon + 13;
        for (const x of [175, 551, 927]) {
            line(x, deck + 14, 0, -122, truss, 1, 9);
            line(x + 4, deck, 0, -109, beacon, 0.84, 2);
            mist(x, deck - 108, 20, beacon, 0.56);
        }
        for (let x = -13; x < w; x += 8) {
            const y = deck - 11 - 87 * cos(((x - 175) * PI) / 376) ** 2;
            line(x, y, 0, deck - y, truss, 0.88, 1.6);
            ellipse(x, y, 1.8, 1.8, beacon, 0.98);
        }
        line(0, deck, w, 0, truss, 1, 8);
        line(0, deck - 4, w, 0, beacon, 0.93, 2);
        for (let i = 0; i < 480 * area; i++) {
            const t = rand(), x = 650 + (rand() + rand() - 1) * (95 + 334 * t);
            const y = deck + 12 + t * (h - deck);
            line(x, y, between(1, 9) + 19 * t, 0, i % 3 ? tone('#ff7ca8', '#f565a0') : beacon, between(0.12, 0.61) * (1 - 0.77 * t), between(1, 3));
        }
        for (const [x, t, r] of [
            [815, 0.26, 28],
            [232, 0.69, 61],
            [151, 0.43, 18],
        ]) {
            const y = deck + t * (h - deck);
            line(x, y, 0, -r * 1.75, truss, 0.92, 2);
            c.beginPath();
            c.moveTo(x + 3, y - r * 1.68);
            c.quadraticCurveTo(x + r * 0.5, y - r, x + r * 0.78, y - r * 0.16);
            c.lineTo(x + 3, y - r * 0.26);
            fill(gradient(y - r * 1.68, y, beacon, tone('#b65a89', '#ce74a8')), 0.96);
            stroke(dark ? beacon : truss, 0.68, 1.6);
            ellipse(x, y, r, r * 0.11, truss, 0.94);
            mist(x - r * 0.44, y, r * 0.59, beacon, 0.36);
            line(x - r * 0.68, y, r * 0.41, 0, beacon, 0.98, 3);
            for (let i = 0; i < 15; i++)
                line(x + between(-r, r * 0.6), y + between(0.16, 1.2) * r, r * 0.44, 0, beacon, 0.37, 1.4);
        }
    }
    else if (style === 14) {
        wash(tone('#fbf9dc', '#102a2f'), tone('#d0eace', '#1f443a'), tone('#b6dcc5', '#152931'));
        const sun = tone('#fffdd2', '#ddd778');
        const leaf = tone('#8fb270', '#6a9455');
        for (let i = 0; i < 21; i++) {
            line(rand() * w, 0, between(-0.16, 0.16) * h, h, tone('#598961', '#061723'), between(0.05, 0.23), between(6, 32));
        }
        mist(715, h * 0.24, 392, sun, dark ? 0.24 : 0.78);
        for (let i = 0; i < 9; i++) {
            const a = between(560, 911), b = a - h * between(0.46, 0.89);
            c.beginPath();
            c.moveTo(a, 0);
            c.lineTo(a + between(4, 37), 0);
            c.lineTo(b + between(32, 184), h);
            c.lineTo(b, h);
            fill(gradient(0, h, sun, sun + '00'), dark ? 0.08 : 0.32);
        }
        for (let i = 0; i < 12; i++) {
            const x = (i % 2 ? 0.65 : 0) * w + rand() * 0.38 * w, slope = between(-0.17, 0.17), r = between(7, 13) + i * 1.8;
            const trunk = tone('#579978', '#091f20');
            line(x, 0, h * slope, h, trunk, 0.28 + i * 0.044, r);
            const lit = x < 560 ? 1 : -1;
            line(x + lit * r * 0.25, 0, h * slope, h, leaf, 0.28, r * 0.34);
            line(x + lit * r * 0.42, 0, h * slope, h, sun, 0.39, r * 0.066);
            for (let y = between(10, 180); y < h; y += between(156, 298)) {
                const left = x + slope * y, side = rand() < 0.5 ? -1 : 1;
                line(left - r * 0.62, y, r * 1.24, 0, trunk, 0.88, 6);
                line(left - r * 0.61, y - 4, r * 1.22, 0, tone('#eaf1b2', '#d1d798'), 0.55, 2);
                const span = between(118, 221), rise = between(49, 133);
                c.beginPath();
                c.moveTo(left, y);
                c.quadraticCurveTo(left + side * span * 0.5, y - rise, left + side * span, y - rise);
                stroke(trunk, 0.64, 2.6);
                for (let j = 0; j < 9; j++) {
                    const t = 0.28 + j * 0.09;
                    const angle = (j % 2 ? 1 : -1) * between(0.27, 1.23) - (1 - t) * 0.43;
                    const reach = between(41, 108);
                    const a = left + side * span * t, b = y - rise * (2 * t - t * t);
                    const dx = side * cos(angle) * reach, dy = sin(angle) * reach;
                    const bend = between(5, 18);
                    c.beginPath();
                    c.moveTo(a, b);
                    c.quadraticCurveTo(a + dx * 0.5 + side * dy * 0.16, b + dy * 0.5 - bend - side * dx * 0.16, a + dx, b + dy);
                    c.quadraticCurveTo(a + dx * 0.5 - side * dy * 0.16, b + dy * 0.5 - bend + side * dx * 0.16, a, b);
                    fill(j % 3 ? trunk : leaf, between(0.54, 0.94));
                    c.beginPath();
                    c.moveTo(a, b);
                    c.quadraticCurveTo(a + dx * 0.5, b + dy * 0.5 - bend, a + dx, b + dy);
                    stroke(sun, 0.38, 0.93);
                }
            }
        }
        for (let i = 0; i < 137 * area; i++) {
            const x = rand() * w, y = rand() * h, r = between(0.8, 3);
            if (i % 7 === 0)
                mist(x, y, r * 10, sun, 0.38);
            ellipse(x, y, r, r, sun, between(0.24, 0.91));
        }
    }
    else {
        wash(tone('#bfcef8', '#0e1629'), tone('#f4d9ed', '#473255'), tone('#c6ddfb', '#1d3861'));
        stars(h * 0.72);
        const moonY = horizon * 0.54, moonR = 94 * unit;
        const halo = tone('#ffebcb', '#f3d8aa');
        moon(700, moonY, moonR, tone('#fceac5', '#e3d1ac'));
        for (let i = 0; i < 38; i++) {
            const a = rand() * tau, d = Math.sqrt(rand()) * moonR * 0.76, r = between(1, 15) * unit;
            ellipse(700 + cos(a) * d, moonY + sin(a) * d, r, r * 0.88, tone('#c89c83', '#926e77'), 0.096);
        }
        for (const k of [1.11, 1.28, 1.58]) {
            c.beginPath();
            c.arc(700, moonY, moonR * k, 0, tau);
            stroke(halo, 0.23, 1.2);
        }
        for (let i = 0; i < 12; i++) {
            const x = between(318, 935), y = moonY + between(0.28, 1.44) * moonR;
            ellipse(x, y, between(33, 182), between(1, 6), halo, between(0.07, 0.24), -0.048);
        }
        const rows = max(2, Math.ceil(h / 225));
        for (let i = 0; i < rows; i++) {
            const y = ((1.41 + i * 0.91) * h) / rows;
            const phase = i * 2.33;
            const edge = tone('#fff9ee', '#9b8fb5');
            const body = tone('#a5bce7', '#243357');
            // A single scalloped skyline per bank keeps the lower clouds in shade.
            const crest = (x) => y + sin(x * 0.006 + phase) * 68 + cos(x * 0.019 + phase) * 31;
            for (let j = 0; j < 12; j++) {
                const x = ((j + rand()) * w) / 12;
                mist(x, crest(x), between(72, 126), edge, 0.37);
            }
            c.beginPath();
            c.moveTo(-130, y);
            for (let x = -130; x < 1100;) {
                const next = x + between(29, 166);
                const ridge = min(crest(x), crest(next)) - between(6, 49);
                c.bezierCurveTo(x + 4, ridge, next - 14, ridge, next, crest(next));
                x = next;
            }
            c.lineTo(1200, y + 270);
            c.lineTo(-130, y + 270);
            fill(gradient(y - 125, y + 260, edge, body, body + '00'), 0.88);
            const rim = c.createLinearGradient(0, 0, w, 0);
            rim.addColorStop(0, edge + '22');
            rim.addColorStop(0.7, halo);
            rim.addColorStop(1, edge + '42');
            stroke(rim, 0.63 / (1 + i * 0.48), 2.8);
            // Let the soft inner glow taper away above the ridge without a path clip.
            for (let j = 0; j < 13; j++) {
                const x = ((j + rand()) * w) / 13, r = between(18, 69), top = crest(x) + r;
                const glow = c.createRadialGradient(x, top, r * 0.39, x, top, r);
                glow.addColorStop(0, body + '00');
                glow.addColorStop(0.88, edge);
                glow.addColorStop(1, edge + '00');
                c.beginPath();
                c.arc(x, top, r, PI, tau);
                fill(glow, between(0.08, 0.26));
            }
            for (let j = 0; j < 24; j++) {
                const x = ((j + rand()) * w) / 24;
                mist(x, crest(x) + between(28, 96), between(54, 117), j % 3 ? body : edge, 0.46);
            }
        }
    }
}
// Move the same square snapshot liquidGL samples. The reader is the only scroll owner.
function createArtSurface(surface, canvas) {
    let width = 0;
    let height = 0;
    let still = true;
    function position(reader) {
        const vertical = reader ? Math.max(0, reader.scrollHeight - reader.clientHeight) : 0;
        const horizontal = reader ? Math.max(0, reader.scrollWidth - reader.clientWidth) : 0;
        const range = still ? 0 : vertical || horizontal;
        const offset = reader ? (vertical ? reader.scrollTop : Math.abs(reader.scrollLeft)) : 0;
        const progress = range ? Math.max(0, Math.min(1, offset / range)) : 0;
        // Short pages traverse only part of the picture. Longer ones can reach the opposite edge.
        const y = Math.min(Math.max(0, width - height), range * 0.14) * progress;
        const excess = Math.max(0, height - width);
        const pan = Math.min(excess, width * 0.14, range * 0.06);
        const x = excess / 2 + (progress - 0.5) * pan;
        surface.style.transform = `translate(${-x}px, ${-y}px)`;
    }
    // Resize the existing square immediately while the expensive repaint is debounced.
    function layout() {
        const zoom = surface.currentCSSZoom || 1;
        width = innerWidth / zoom;
        height = innerHeight / zoom;
        const side = Math.max(1, width, height);
        surface.style.width = surface.style.height = side + 'px';
        return side;
    }
    function paint(index, dark, tint, solid, reduced) {
        still = reduced || Boolean(solid);
        const side = layout();
        const resolution = Math.min(2, Math.sqrt(6_000_000) / side);
        const pixels = Math.max(1, Math.round(side * resolution));
        canvas.width = canvas.height = pixels;
        const ctx = canvas.getContext('2d');
        if (!ctx)
            return resolution;
        if (solid) {
            ctx.fillStyle = solid;
            ctx.fillRect(0, 0, pixels, pixels);
            return resolution;
        }
        const scene = Number.isInteger(index) && index >= 0 && index < artCount ? index : 0;
        // Keep liquidGL's square texture, but compose the whole height in portrait.
        // The 9% gutters cover the 7% pan on either side, including rounding.
        const size = Math.min(pixels, Math.max(Math.ceil(width * 1.18 * resolution), Math.ceil(pixels / 2.5)));
        if (size === pixels) {
            drawArtwork(canvas, scene, dark, tint);
        }
        else {
            const print = document.createElement('canvas');
            print.width = size;
            print.height = pixels;
            drawArtwork(print, scene, dark, tint);
            const left = Math.floor((pixels - size) / 2);
            const right = left + size;
            // Extend edge colours outside the pan range for refraction and live resizes.
            ctx.drawImage(print, 0, 0, 1, pixels, 0, 0, left, pixels);
            ctx.drawImage(print, size - 1, 0, 1, pixels, right, 0, pixels - right, pixels);
            ctx.drawImage(print, left, 0);
        }
        return resolution;
    }
    return { paint, position, layout };
}
return { artNames, artColors, drawArtwork, createArtSurface };
})();
// src/ui/ArtMenu.vue?vue&type=script&setup=true&lang.ts
var Ig = [
	"title",
	"aria-label",
	"aria-expanded"
], Lg = ["aria-label"], Rg = { class: "art-head" }, zg = ["aria-label"], Bg = { class: "art-colors" }, Vg = [
	"title",
	"aria-label",
	"aria-pressed"
], Hg = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, Ug = { class: "art-swatches" }, Wg = [
	"aria-label",
	"title",
	"aria-pressed",
	"onClick"
], Gg = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, Kg = { class: "art-head art-background-head" }, qg = { key: 0 }, Jg = { key: 0 }, Yg = {
	key: 1,
	class: "art-gallery"
}, Xg = ["aria-pressed", "onClick"], Zg = { class: "art-preview" }, Qg = {
	key: 0,
	"aria-hidden": "true",
	class: "art-marker"
}, $g = /* @__PURE__ */ Tr({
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
		}, o = /* @__PURE__ */ z(i("journal-art", kg.length, 0)), s = /* @__PURE__ */ z(i("art-accent", jg.length, -1)), c = /* @__PURE__ */ z(n.lang), l = {
			ja: "潮の絹|磁器の花|霧の山|星環|オーロラ|夕日の湾|星の軌跡|花の草原|砂丘|青磁|雨の窓|流氷|睡蓮|ネオン港|竹林|月と雲海|雪峰と松林|深海のクラゲ|青海波|熱気球".split("|"),
			es: "Seda marina|Porcelana|Niebla|Órbitas|Aurora|Ocaso|Estelas|Pradera|Dunas|Celadón|Lluvia|Témpanos|Nenúfares|Neón|Bambú|Mar de nubes|Pinos alpinos|Medusas|Seigaiha|Globos".split("|"),
			pt: "Seda das marés|Porcelana|Neblina|Órbitas|Aurora|Pôr do sol|Rastros|Prado|Dunas|Celadon|Chuva|Gelo|Nenúfares|Néon|Bambu|Mar de nuvens|Pinhal alpino|Medusas|Seigaiha|Balões".split("|"),
			fr: "Soie marine|Porcelaine|Brume|Orbites|Aurore|Crépuscule|Étoiles|Prairie|Dunes|Céladon|Pluie|Banquise|Nénuphars|Néons|Bambou|Mer de nuages|Pins alpins|Méduses|Seigaiha|Montgolfières".split("|"),
			ru: "Шёлк|Фарфор|Туман|Орбиты|Сияние|Закат|Звёзды|Луг|Дюны|Селадон|Дождь|Льдины|Кувшинки|Неон|Бамбук|Облака|Горные сосны|Медузы|Сэйгайха|Аэростаты".split("|")
		}, u = Z(() => r[c.value.split("-")[0]] || r.en), d = matchMedia("(prefers-color-scheme: dark)"), f = /* @__PURE__ */ z(!1), p = /* @__PURE__ */ z(!1), m = /* @__PURE__ */ z(!1), h = /* @__PURE__ */ z(), g = /* @__PURE__ */ z(), _ = /* @__PURE__ */ z(!!i("art-follow", 2, 1)), v = Z(() => {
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
		}), y = /* @__PURE__ */ z(""), b = /* @__PURE__ */ z("-1"), x = /* @__PURE__ */ z("");
		try {
			let e = t.customColorKey && localStorage.getItem(t.customColorKey) || "";
			/^#[a-f0-9]{6}$/i.test(e) && (x.value = e);
		} catch {}
		function S() {
			let e = jg[0][Number(f.value)];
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
			let t = x.value || (s.value < 0 ? y.value : jg[s.value][Number(f.value)]);
			n.toggleAttribute("data-system-accent", !x.value && s.value < 0);
			n.style.setProperty("--art-accent", t), b.value = _.value ? x.value || (s.value < 0 ? t : String(s.value)) : "-1", n.dataset.artColor !== b.value && (n.dataset.artColor = b.value), window.dispatchEvent(new Event("palette-updated")), m.value && On(k);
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
				t.dataset.variant !== e && (Ng(t, n, f.value, b.value), t.dataset.variant = e);
			});
		}
		function A() {
			if (!m.value || !h.value || !g.value) return;
			let e = g.value.getBoundingClientRect(), t = h.value;
			t.style.zoom = String(1 / (document.body.currentCSSZoom || 1));
			let n = t.currentCSSZoom || 1;
			t.style.left = Math.max(4, Math.min((innerWidth - 4) / n, e.right / n + 24) - t.offsetWidth) + "px", t.style.top = Math.max(8, Math.min((innerHeight - 8) / n - t.offsetHeight, e.bottom / n + 10)) + "px";
		}
		let j = matchMedia("(prefers-reduced-motion: reduce), (forced-colors: active)"), ee = [{
			opacity: 0,
			transform: "translateY(-8px) scale(.95)"
		}, {
			opacity: 1,
			transform: "none"
		}], te, ne = !1;
		async function M() {
			let e = h.value;
			if (e?.open && !ne) {
				if (ne = !0, e.classList.add("art-closing"), !j.matches) {
					let { opacity: t, transform: n } = getComputedStyle(e);
					te?.cancel(), await e.animate([{
						opacity: t,
						transform: n
					}, ee[0]], {
						duration: 145,
						easing: "ease-in"
					}).finished.catch(() => {});
				}
				e.close(), e.classList.remove("art-closing"), ne = !1;
			}
		}
		function re(e) {
			let t = h.value;
			if (!t?.open || j.matches) return;
			let n = t.querySelector(e)?.getBoundingClientRect();
			n && On(() => {
				let r = t.querySelector(e);
				if (!r || !t.open || j.matches) return;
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
		Jn(s, () => re(".art-colors .art-marker")), Jn(o, () => re(".art-gallery .art-marker"));
		function ie() {
			h.value?.open || (m.value = !1);
		}
		async function ae() {
			m.value = !0, await On();
			let e = h.value;
			e.showModal(), C(), A(), k(), j.matches || (te = e.animate(ee, {
				duration: 230,
				easing: "cubic-bezier(.2,.8,.25,1)"
			}));
		}
		function oe({ scrollTop: e }) {
			h.value?.querySelector(".art-options")?.classList.toggle("art-scrolled", e > 0);
		}
		function se(e) {
			if (!h.value || e.target !== h.value) return;
			let t = h.value.getBoundingClientRect();
			(e.clientX < t.left || e.clientX > t.right || e.clientY < t.top || e.clientY > t.bottom) && M();
		}
		n.dataset.artwork = String(o.value), C();
		let le = new MutationObserver(C);
		return le.observe(n, {
			attributes: !0,
			attributeFilter: [
				"data-mode",
				"data-theme",
				"lang",
				"data-darkreader-scheme"
			]
		}), d.addEventListener("change", C), window.addEventListener("focus", C), document.addEventListener("visibilitychange", C), window.addEventListener("resize", A), Ur(() => {
			window.removeEventListener("custom-accent", O), window.removeEventListener("focus", C), document.removeEventListener("visibilitychange", C), le.disconnect(), d.removeEventListener("change", C), window.removeEventListener("resize", A);
		}), (e, t) => (K(), q(W, null, [J("button", {
			ref_key: "trigger",
			ref: g,
			type: "button",
			class: "art-trigger",
			title: u.value[0],
			"aria-label": u.value[0],
			"aria-haspopup": "dialog",
			"aria-expanded": m.value,
			onClick: ae
		}, [...t[3] ||= [Ia("<svg width=\"21\" height=\"21\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.7\" aria-hidden=\"true\"><path d=\"M12 2a10 10 0 1 0 0 20c2 0 2.8-1.4 1.8-3.2-1.2-2.2.3-3.8 2.3-3.8H18c2.7 0 4-1.7 4-4 0-5-5-9-10-9Z\"></path><g stroke=\"none\"><circle cx=\"7\" cy=\"10\" r=\"1.6\" fill=\"#22b99e\"></circle><circle cx=\"11\" cy=\"6.8\" r=\"1.6\" fill=\"#629eff\"></circle><circle cx=\"16\" cy=\"8\" r=\"1.6\" fill=\"#ff7595\"></circle><circle cx=\"7.7\" cy=\"15\" r=\"1.6\" fill=\"#f7af38\"></circle></g></svg>", 1)]], 8, Ig), (K(), Da(cr, { to: "body" }, [J("dialog", {
			class: N(["art-popup", { "art-dim": f.value }]),
			ref_key: "popup",
			ref: h,
			translate: "no",
			"aria-label": u.value[0],
			onClick: se,
			onCancel: Os(M, ["prevent"]),
			onClose: ie
		}, [m.value ? (K(), Da(B(qh), {
			key: 0,
			class: "art-scroll",
			"wrap-class": "art-content",
			"view-class": "art-options",
			"max-height": "calc(100dvh - 18px)",
			onScroll: oe
		}, {
			default: Vn(() => [
				J("div", Rg, [
					J("strong", null, we(u.value[0]), 1),
					J("button", {
						type: "button",
						class: "art-reset",
						onClick: T
					}, we(u.value[2]), 1),
					J("button", {
						type: "button",
						class: "art-close",
						"aria-label": u.value[3],
						onClick: t[0] ||= (e) => M()
					}, "×", 8, zg)
				]),
				J("div", Bg, [J("button", {
					type: "button",
					class: "art-system",
					title: v.value[0],
					"aria-label": v.value[0],
					"aria-pressed": !x.value && s.value < 0,
					onClick: t[1] ||= (e) => E(-1)
				}, [J("i", { style: ce({ "--swatch": y.value }) }, [t[4] ||= Fa("AUTO", -1), !x.value && s.value < 0 ? (K(), q("b", Hg)) : La("v-if", !0)], 4)], 8, Vg), J("div", Ug, [(K(!0), q(W, null, ei(B(jg), (e, t) => (K(), q("button", {
					key: t,
					type: "button",
					style: ce({ "--swatch": e[Number(f.value)] }),
					"aria-label": u.value[5].split(" ")[t],
					title: u.value[5].split(" ")[t],
					"aria-pressed": !x.value && s.value === t,
					onClick: (e) => E(t)
				}, [J("i", null, [!x.value && s.value === t ? (K(), q("b", Gg)) : La("v-if", !0)])], 12, Wg))), 128))])]),
				J("div", Kg, [
					J("strong", null, we(u.value[1]), 1),
					p.value ? La("v-if", !0) : (K(), q("small", qg, we(o.value + 1) + "/" + we(B(kg).length), 1)),
					Y(B(Dg), {
						class: "art-follow",
						title: v.value[1],
						"model-value": _.value,
						"aria-label": v.value[1],
						onChange: t[2] ||= (e) => w(!!e)
					}, {
						default: Vn(() => [Fa(we(v.value[2]), 1)]),
						_: 1
					}, 8, [
						"title",
						"model-value",
						"aria-label"
					])
				]),
				p.value ? (K(), q("p", Jg, we(u.value[4]), 1)) : (K(), q("div", Yg, [(K(!0), q(W, null, ei(B(kg), (e, n) => (K(), q("button", {
					key: n,
					type: "button",
					"aria-pressed": o.value === n,
					onClick: (e) => D(n)
				}, [J("span", Zg, [t[5] ||= J("canvas", {
					width: "200",
					height: "200",
					"aria-hidden": "true"
				}, null, -1), o.value === n ? (K(), q("b", Qg)) : La("v-if", !0)]), J("span", null, we(l[c.value.split("-")[0]]?.[n] ?? e[+!c.value.startsWith("zh")]), 1)], 8, Xg))), 128))]))
			]),
			_: 1
		})) : La("v-if", !0)], 42, Lg)]))], 64));
	}
});
// src/ui/palette.ts
function e_(e) {
	return Ms($g).mount(e);
}
function t_(e) {
	let t = [...e.childNodes], n = Ms(qh, { tabindex: 0 }), r = n.mount(e), i = e.querySelector(".el-scrollbar__view");
	return i.append(...t), r.update(), () => {
		let t = [...i.childNodes];
		n.unmount(), e.replaceChildren(...t);
	};
}
export { Fg as createArtSurface, Ng as drawArtwork, e_ as mountPalette, t_ as mountScrollbar };
