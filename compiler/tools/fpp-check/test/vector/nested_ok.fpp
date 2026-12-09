type FwSizeStoreType = U16

# A vector of vectors, and an array of vectors
vector Inner = [] U8 size 2
vector Outer = [] Inner size 3 default [ [ 1, 2 ], [ 3, 4 ] ]
array A = [2] Inner default [ [ 1 ], [ 1 ] ]
