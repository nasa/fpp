type FwSizeStoreType = U16

enum E { X, Y }
array A = [2] U8

# A scalar default value is converted to a vector of length one
vector V1 = [] U8 size 3 default 1
vector V2 = [] bool size 3 default true
vector V3 = [] E size 3 default E.Y
vector V4 = [] string size 10 size 3 default "abc"
vector V5 = [] A size 3 default 1
