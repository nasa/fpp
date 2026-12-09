type FwSizeStoreType = U16

vector V3 = [] U8 size 3
vector V4 = [] U8 size 4

module template M(constant v: V4) {
  # The length of the value must not exceed the maximum size
  vector W = [] U8 size 3 default v
}

expand M(constant [ 1, 2, 3, 4 ])
