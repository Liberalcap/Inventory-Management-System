public final class LocationNode {
    private final String locationName;
    private int quantity;
    private LocationNode next;

    public LocationNode(String locationName, int quantity) {
        this.locationName = locationName;
        this.quantity = quantity;
    }

    public String getLocationName() {
        return locationName;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocationNode getNext() {
        return next;
    }

    void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    void setNext(LocationNode next) {
        this.next = next;
    }
}
