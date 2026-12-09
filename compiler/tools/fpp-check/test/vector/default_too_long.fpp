type FwSizeStoreType = U16

# The length of the default value must not exceed the maximum size
vector V = [] U8 size 2 default [ 1, 2, 3 ]
