type T = U8 in [0, 10]
type U = F32 in [0.0, 1.0]
struct S { x: T format "{d}", y: U format "{.2f}" }
