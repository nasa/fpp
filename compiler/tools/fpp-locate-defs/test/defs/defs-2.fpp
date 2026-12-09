module M {

  array A = [3] U32

  vector V = [] U32 size 3

  constant a = 0

  enum E { X, Y, Z }

  type T

  type Alias = T

  struct S { x: U32 }

  port P

  state machine SM {
    type T
    type X = T
    array A = [3] U32
    vector V = [] U32 size 3
    constant a = 0
    enum E { X, Y, Z }
    struct S { x: U32 }
  }

  passive component C {
    type T
    type Alias = T
    array A = [3] U32
    vector V = [] U32 size 3
    constant a = 0
    enum E { X, Y, Z }
    dictionary enum E2 { A, B, C }
    struct S { x: U32 }
    dictionary struct S2 { a: U32 }
    state machine SM
  }

  instance c: C base id 0x100

  topology T {

  }

  module template Tmpl(constant n: U32) {
    array TArr = [n] U32
  }

  system S: T

}
