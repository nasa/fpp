type FwSizeStoreType = U16

vector V3 = [] U8 size 3
vector V4 = [] U16 size 4

module template M(constant v: V3) {
  vector W = [] U16 size 4 default v
}

expand M(constant [ 1, 2 ])
