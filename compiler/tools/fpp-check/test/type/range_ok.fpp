type B = U8
constant N = 10
enum E { A = 1, B = 2 }
type T1 = U8 in [0, 10]
type T2 = B in [0, 10]
type T3 = F32 in [0, 10]
type T4 = U8 in [0.5, 10.5]
type T5 = I16 in (--, --)
type T6 = U8 in [0, N]
type T7 = U8 in [1 + 1, 2 * 5]
type T8 = U8 in [E.A, E.B]
array A = [3] T1
