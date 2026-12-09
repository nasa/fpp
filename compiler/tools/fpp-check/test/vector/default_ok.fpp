type FwSizeStoreType = U16

vector V = [] U8 size 4 default [ 1, 2 ]

passive component C {
  vector V = [] U8 size 4 default [ 1, 2 ]
}

module M {
  vector V = [] U8 size 4 default [ 1, 2 ]
}
