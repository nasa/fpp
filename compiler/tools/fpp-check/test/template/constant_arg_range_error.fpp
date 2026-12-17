module template M(constant x: U8 in [0, 10]) {
  constant c = x
}

expand M(constant 11)
