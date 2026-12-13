public final class SalesHeap {
    private Product[] heap = new Product[11];
    private int size;
    private final boolean maxHeap;

    public SalesHeap(boolean maxHeap) {
        this.maxHeap = maxHeap;
    }

    public void rebuild(Product[] products) {
        heap = new Product[Math.max(11, products.length)];
        size = products.length;
        for (int index = 0; index < products.length; index++) {
            heap[index] = products[index];
        }
        for (int index = size / 2 - 1; index >= 0; index--) {
            reheapDown(index);
        }
    }

    public Product root() {
        return size == 0 ? null : heap[0];
    }

    public void add(Product product) {
        if (size == heap.length) {
            Product[] expanded = new Product[heap.length * 2];
            for (int index = 0; index < size; index++) {
                expanded[index] = heap[index];
            }
            heap = expanded;
        }
        heap[size] = product;
        reheapUp(size);
        size++;
    }

    public void reheapUp(int index) {
        int current = index;
        while (current > 0) {
            int parent = (current - 1) / 2;
            if (!hasHigherPriority(heap[current], heap[parent])) {
                return;
            }
            swap(current, parent);
            current = parent;
        }
    }

    public void reheapDown(int index) {
        int current = index;
        while (true) {
            int left = current * 2 + 1;
            int right = left + 1;
            int preferred = current;

            if (left < size && hasHigherPriority(heap[left], heap[preferred])) {
                preferred = left;
            }
            if (right < size && hasHigherPriority(heap[right], heap[preferred])) {
                preferred = right;
            }
            if (preferred == current) {
                return;
            }
            swap(current, preferred);
            current = preferred;
        }
    }

    private boolean hasHigherPriority(Product first, Product second) {
        if (first.getUnitsSold() != second.getUnitsSold()) {
            return maxHeap
                    ? first.getUnitsSold() > second.getUnitsSold()
                    : first.getUnitsSold() < second.getUnitsSold();
        }
        return first.getProductId() < second.getProductId();
    }

    private void swap(int first, int second) {
        Product temporary = heap[first];
        heap[first] = heap[second];
        heap[second] = temporary;
    }
}
