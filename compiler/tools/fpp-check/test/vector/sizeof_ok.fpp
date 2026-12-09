type FwSizeStoreType = U16

# Implicit length representation type (FwSizeStoreType = U16): 2 + 3 * 1 = 5
vector V = [] U8 size 3
# Explicit U16 length representation type: 2 + 3 * 2 = 8
vector W = [] U16 size 3: U16

constant a = sizeof(V)
constant b = sizeof(W)
