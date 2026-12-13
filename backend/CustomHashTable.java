public final class CustomHashTable {
    private static final double MAX_LOAD_FACTOR = 0.75;

    private static final class Entry {
        private final Product product;

        private Entry(Product product) {
            this.product = product;
        }
    }

    public static final class BucketInfo {
        public final int bucketIndex;
        public final Product product;
        public final int homeIndex;
        public final boolean collision;

        private BucketInfo(int bucketIndex, Product product, int homeIndex, boolean collision) {
            this.bucketIndex = bucketIndex;
            this.product = product;
            this.homeIndex = homeIndex;
            this.collision = collision;
        }
    }

    private Entry[] buckets = new Entry[11];
    private int size;

    public int getSize() {
        return size;
    }

    public int getCapacity() {
        return buckets.length;
    }

    public Product get(int key) {
        int homeIndex = hash(key, buckets.length);
        for (int probes = 0; probes < buckets.length; probes++) {
            int index = (homeIndex + probes) % buckets.length;
            Entry entry = buckets[index];
            if (entry == null) {
                return null;
            }
            if (entry.product.getProductId() == key) {
                return entry.product;
            }
        }
        return null;
    }

    public InsertResult insert(Product product) {
        if (get(product.getProductId()) != null) {
            throw new IllegalArgumentException("A product with this ID already exists.");
        }

        boolean rehashed = false;
        int previousCapacity = buckets.length;
        if ((size + 1.0) / buckets.length > MAX_LOAD_FACTOR) {
            rehash(nextPrime(buckets.length * 2 + 1));
            rehashed = true;
        }

        int homeIndex = hash(product.getProductId(), buckets.length);
        for (int probes = 0; probes < buckets.length; probes++) {
            int index = (homeIndex + probes) % buckets.length;
            if (buckets[index] == null) {
                buckets[index] = new Entry(product);
                size++;
                return new InsertResult(homeIndex, index, probes > 0, rehashed, previousCapacity, buckets.length);
            }
        }
        throw new IllegalStateException("The hash table is full.");
    }

    public BucketInfo[] rawBuckets() {
        BucketInfo[] result = new BucketInfo[buckets.length];
        for (int index = 0; index < buckets.length; index++) {
            Entry entry = buckets[index];
            if (entry == null) {
                result[index] = new BucketInfo(index, null, -1, false);
            } else {
                int homeIndex = hash(entry.product.getProductId(), buckets.length);
                result[index] = new BucketInfo(index, entry.product, homeIndex, index != homeIndex);
            }
        }
        return result;
    }

    public Product[] products() {
        Product[] result = new Product[size];
        int next = 0;
        for (Entry entry : buckets) {
            if (entry != null) {
                result[next++] = entry.product;
            }
        }
        return result;
    }

    public static int hash(int key, int capacity) {
        return key % capacity;
    }

    private void rehash(int newCapacity) {
        Entry[] previousBuckets = buckets;
        buckets = new Entry[newCapacity];
        size = 0;
        for (Entry entry : previousBuckets) {
            if (entry != null) {
                insertWithoutResize(entry.product);
            }
        }
    }

    private void insertWithoutResize(Product product) {
        int homeIndex = hash(product.getProductId(), buckets.length);
        for (int probes = 0; probes < buckets.length; probes++) {
            int index = (homeIndex + probes) % buckets.length;
            if (buckets[index] == null) {
                buckets[index] = new Entry(product);
                size++;
                return;
            }
        }
        throw new IllegalStateException("Unable to rehash the inventory.");
    }

    private static int nextPrime(int candidate) {
        while (!isPrime(candidate)) {
            candidate++;
        }
        return candidate;
    }

    private static boolean isPrime(int number) {
        if (number < 2) {
            return false;
        }
        for (int divisor = 2; divisor * divisor <= number; divisor++) {
            if (number % divisor == 0) {
                return false;
            }
        }
        return true;
    }

    public static final class InsertResult {
        public final int homeIndex;
        public final int bucketIndex;
        public final boolean collision;
        public final boolean rehashed;
        public final int previousCapacity;
        public final int capacity;

        private InsertResult(int homeIndex, int bucketIndex, boolean collision, boolean rehashed,
                int previousCapacity, int capacity) {
            this.homeIndex = homeIndex;
            this.bucketIndex = bucketIndex;
            this.collision = collision;
            this.rehashed = rehashed;
            this.previousCapacity = previousCapacity;
            this.capacity = capacity;
        }
    }
}
