public final class Product {
    private final int productId;
    private final String name;
    private int unitsSold;
    private LocationNode locations;

    public Product(int productId, String name) {
        this(productId, name, 0);
    }

    public Product(int productId, String name, int unitsSold) {
        if (unitsSold < 0) {
            throw new IllegalArgumentException("unitsSold cannot be negative.");
        }
        this.productId = productId;
        this.name = name;
        this.unitsSold = unitsSold;
    }

    public int getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public int getUnitsSold() {
        return unitsSold;
    }

    public LocationNode getLocations() {
        return locations;
    }

    public String addStock(String locationName, int quantity) {
        LocationNode current = locations;
        LocationNode previous = null;
        while (current != null) {
            if (current.getLocationName().equals(locationName)) {
                if (current.getQuantity() > Integer.MAX_VALUE - quantity) {
                    throw new IllegalArgumentException("The resulting stock exceeds the supported quantity.");
                }
                current.setQuantity(current.getQuantity() + quantity);
                return "restocked " + locationName + " to " + current.getQuantity();
            }
            previous = current;
            current = current.getNext();
        }

        LocationNode node = new LocationNode(locationName, quantity);
        if (previous == null) {
            locations = node;
        } else {
            previous.setNext(node);
        }
        return "appended " + locationName + " (" + quantity + ") -> null";
    }

    public void sellFrom(String locationName, int quantity) {
        LocationNode current = locations;
        while (current != null && !current.getLocationName().equals(locationName)) {
            current = current.getNext();
        }
        if (current == null) {
            throw new IllegalArgumentException("This product is not stocked at " + locationName + ".");
        }
        if (current.getQuantity() < quantity) {
            throw new IllegalArgumentException("Insufficient stock at " + locationName + ".");
        }
        if (unitsSold > Integer.MAX_VALUE - quantity) {
            throw new IllegalArgumentException("The resulting units sold exceeds the supported quantity.");
        }
        current.setQuantity(current.getQuantity() - quantity);
        unitsSold += quantity;
    }

    public int getTotalQuantity() {
        int total = 0;
        LocationNode current = locations;
        while (current != null) {
            total += current.getQuantity();
            current = current.getNext();
        }
        return total;
    }
}
