# The argument is out of range for a nested member
module template M(constant s: S) {
  constant c = s.inner.a
}

expand M(constant { inner = { a = 256 } })

struct S { inner: Inner }

struct Inner { a: U8 } default { a = 3 }
