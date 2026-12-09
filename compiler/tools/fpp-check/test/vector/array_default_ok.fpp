type FwSizeStoreType = U16

constant a = [ 1, 2, 3 ]

# Array values convert to vectors whose maximum size is at least the array size
vector V = [] U16 size 4 default a
